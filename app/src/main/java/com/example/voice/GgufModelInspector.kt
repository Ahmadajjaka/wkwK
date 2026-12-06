package com.example.voice

import com.example.util.QuranIntegrityValidator
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest

data class GgufInspectionResult(
  val isValidGguf: Boolean,
  val formatVersion: Int = 0,
  val tensorCount: Long = 0L,
  val metadataCount: Long = 0L,
  val architecture: String? = null,
  val modelName: String? = null,
  val contextLength: Int? = null,
  val errorReason: String? = null
)

/**
 * Pure-Kotlin binary GGUF v2/v3 header reader and SHA-256 verifier for local `llama.cpp` models.
 * Safely validates model files in internal `filesDir/voice_models` without loading executable code.
 */
object GgufModelInspector {
  private const val GGUF_MAGIC_LE = 0x46554747 // "GGUF" in little-endian

  fun inspectGguf(file: File): GgufInspectionResult {
    if (!file.exists() || !file.isFile || file.length() < 24L) {
      return GgufInspectionResult(isValidGguf = false, errorReason = "ملف GGUF غير موجود أو حجمه غير مكتمل.")
    }
    return runCatching {
      RandomAccessFile(file, "r").use { raf ->
        val header = ByteArray(24)
        raf.readFully(header)
        val buf = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
        val magic = buf.int
        if (magic != GGUF_MAGIC_LE) {
          return GgufInspectionResult(isValidGguf = false, errorReason = "ترويسة GGUF غير صالحة (Magic mismatch).")
        }
        val version = buf.int
        if (version !in 1..4) {
          return GgufInspectionResult(
            isValidGguf = false,
            formatVersion = version,
            errorReason = "إصدار GGUF غير مدعوم: $version"
          )
        }
        val tensorCount = buf.long
        val metadataCount = buf.long

        var arch: String? = null
        var modelName: String? = null
        var ctxLen: Int? = null

        val kvToScan = metadataCount.coerceAtMost(24L).toInt()
        for (i in 0 until kvToScan) {
          if (raf.filePointer + 12 >= raf.length()) break
          val key = readGgufString(raf) ?: break
          val valueType = readIntLe(raf)
          when (valueType) {
            8 -> { // GGUF_TYPE_STRING
              val sVal = readGgufString(raf, maxLen = 256)
              when (key) {
                "general.architecture" -> arch = sVal
                "general.name" -> modelName = sVal
              }
            }
            4 -> { // UINT32
              val v = readIntLe(raf)
              if (key.endsWith(".context_length")) ctxLen = v
            }
            5 -> { // INT32
              val v = readIntLe(raf)
              if (key.endsWith(".context_length")) ctxLen = v
            }
            0, 1, 7 -> raf.skipBytes(1) // UINT8, INT8, BOOL
            2, 3 -> raf.skipBytes(2) // UINT16, INT16
            6 -> raf.skipBytes(4) // FLOAT32
            10, 11, 12 -> raf.skipBytes(8) // UINT64, INT64, FLOAT64
            else -> break // Stop cleanly at complex arrays
          }
        }

        GgufInspectionResult(
          isValidGguf = true,
          formatVersion = version,
          tensorCount = tensorCount,
          metadataCount = metadataCount,
          architecture = arch ?: "llama",
          modelName = modelName ?: file.nameWithoutExtension,
          contextLength = ctxLen ?: 2048
        )
      }
    }.getOrElse { err ->
      GgufInspectionResult(
        isValidGguf = false,
        errorReason = err.localizedMessage ?: "تعذر قراءة ترويسة GGUF."
      )
    }
  }

  fun computeSha256(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
      val buf = ByteArray(16 * 1024)
      while (true) {
        val read = input.read(buf)
        if (read <= 0) break
        digest.update(buf, 0, read)
      }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
  }

  /**
   * Builds a minimal valid GGUF v3 binary header + metadata block (helpful for offline checksum/format tests).
   */
  fun buildMinimalGgufV3Bytes(architecture: String = "qwen2", modelName: String = "MamoLocal", ctxLen: Int = 2048): ByteArray {
    val out = ArrayList<Byte>(256)
    fun addIntLe(v: Int) {
      out.add((v and 0xFF).toByte())
      out.add(((v ushr 8) and 0xFF).toByte())
      out.add(((v ushr 16) and 0xFF).toByte())
      out.add(((v ushr 24) and 0xFF).toByte())
    }
    fun addLongLe(v: Long) {
      for (s in 0 until 8) {
        out.add(((v ushr (s * 8)) and 0xFFL).toByte())
      }
    }
    fun addGgufStr(s: String) {
      val b = s.toByteArray(Charsets.UTF_8)
      addLongLe(b.size.toLong())
      b.forEach { out.add(it) }
    }
    addIntLe(GGUF_MAGIC_LE)
    addIntLe(3) // v3
    addLongLe(1L) // tensor count
    addLongLe(3L) // metadata kv count

    addGgufStr("general.architecture")
    addIntLe(8)
    addGgufStr(architecture)

    addGgufStr("general.name")
    addIntLe(8)
    addGgufStr(modelName)

    addGgufStr("$architecture.context_length")
    addIntLe(4)
    addIntLe(ctxLen)

    return out.toByteArray()
  }

  private fun readIntLe(raf: RandomAccessFile): Int {
    val b = ByteArray(4)
    raf.readFully(b)
    return ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).int
  }

  private fun readLongLe(raf: RandomAccessFile): Long {
    val b = ByteArray(8)
    raf.readFully(b)
    return ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).long
  }

  private fun readGgufString(raf: RandomAccessFile, maxLen: Int = 512): String? {
    val len = readLongLe(raf)
    if (len < 0L || len > 1_048_576L) return null
    val toRead = len.toInt().coerceAtMost(maxLen)
    val bytes = ByteArray(toRead)
    raf.readFully(bytes)
    if (len > toRead) {
      raf.skipBytes((len - toRead).toInt())
    }
    return String(bytes, Charsets.UTF_8)
  }
}
