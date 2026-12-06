package com.example.voice

import android.app.ActivityManager
import android.content.Context
import android.os.StatFs
import com.example.data.local.VoiceAssistantDao
import com.example.data.local.VoiceModelRegistryEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

/**
 * Manages internal storage (`filesDir/voice_models`), RAM tier classification,
 * one-time on-demand weight downloads (strictly acoustic/LLM weights only — zero dynamic code loading),
 * safe ZIP extraction for Vosk Arabic offline models, and Room registry persistence.
 */
class ModelStorageManager(
  private val appContext: Context,
  private val dao: VoiceAssistantDao
) {
  private val modelsDir: File by lazy {
    File(appContext.filesDir, "voice_models").apply { mkdirs() }
  }

  private val client: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(25, TimeUnit.SECONDS)
      .readTimeout(120, TimeUnit.SECONDS)
      .build()
  }

  private val _downloadProgress = MutableStateFlow<VoiceDownloadProgress?>(null)
  val downloadProgress: StateFlow<VoiceDownloadProgress?> = _downloadProgress.asStateFlow()

  private var activeDownloadJob: Job? = null

  fun observeModels(): Flow<List<VoiceModelRegistryEntity>> = dao.observeModels()

  fun inspectDeviceResources(): DeviceResourceProfile {
    val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    am?.getMemoryInfo(memInfo)

    val totalRamMb = if (memInfo.totalMem > 0L) memInfo.totalMem / (1024L * 1024L) else 4096L
    val availRamMb = if (memInfo.availMem > 0L) memInfo.availMem / (1024L * 1024L) else 2048L

    val stat = runCatching { StatFs(modelsDir.absolutePath) }.getOrNull()
    val freeStorageMb = stat?.availableBytes?.div(1024L * 1024L) ?: 2048L

    val tier = when {
      totalRamMb <= 3400L -> DeviceRamTier.LOW
      totalRamMb <= 6800L -> DeviceRamTier.MEDIUM
      else -> DeviceRamTier.HIGH
    }

    val recAsr = when (tier) {
      DeviceRamTier.LOW -> "vosk_ar_tn_small"
      DeviceRamTier.MEDIUM, DeviceRamTier.HIGH -> "vosk_ar_mgb2"
    }
    val recLlm = when (tier) {
      DeviceRamTier.LOW -> "qwen25_0_5b_q4_gguf"
      DeviceRamTier.MEDIUM -> "qwen25_1_5b_q4_gguf"
      DeviceRamTier.HIGH -> "llama32_3b_q4_gguf"
    }

    return DeviceResourceProfile(
      totalRamMb = totalRamMb,
      availableRamMb = availRamMb,
      freeStorageMb = freeStorageMb,
      ramTier = tier,
      recommendedAsrModelId = recAsr,
      recommendedLlmModelId = recLlm
    )
  }

  suspend fun ensureCatalogSeeded() = withContext(Dispatchers.IO) {
    val existing = dao.getAllModels().associateBy { it.modelId }
    val now = System.currentTimeMillis()
    val catalog = buildDefaultCatalog(now).map { seed ->
      val prev = existing[seed.modelId]
      if (prev != null) {
        val stillOnDisk = if (prev.localPath.isBlank()) {
          false
        } else if (seed.downloadUrl.endsWith(".zip", ignoreCase = true)) {
          resolveVoskModelDir(File(prev.localPath)) != null
        } else {
          File(prev.localPath).exists()
        }
        seed.copy(
          localPath = if (stillOnDisk) prev.localPath else seed.localPath,
          sha256 = if (stillOnDisk) prev.sha256 else seed.sha256,
          isDownloaded = if (seed.sizeBytes == 0L) true else stillOnDisk,
          isActive = if (seed.sizeBytes == 0L || stillOnDisk) prev.isActive else false,
          updatedAtMillis = prev.updatedAtMillis
        )
      } else {
        seed
      }
    }
    dao.upsertModels(catalog)

    // Ensure at least one ASR and one LLM entry is marked active
    val refreshed = dao.getAllModels()
    val hasActiveAsr = refreshed.any { it.kind == "ASR" && it.isActive && (it.isDownloaded || it.sizeBytes == 0L) }
    if (!hasActiveAsr) {
      val downloadedVosk = refreshed.firstOrNull {
        it.kind == "ASR" && it.sizeBytes > 0L && it.isDownloaded && resolveVoskModelDir(File(it.localPath)) != null
      }
      dao.setActiveModelForKind("ASR", downloadedVosk?.modelId ?: "builtin_arabic_asr")
    }
    val hasActiveLlm = refreshed.any { it.kind == "LLM" && it.isActive && (it.isDownloaded || it.sizeBytes == 0L) }
    if (!hasActiveLlm) {
      dao.setActiveModelForKind("LLM", "builtin_rule_hybrid")
    }
  }

  private fun buildDefaultCatalog(now: Long): List<VoiceModelRegistryEntity> = listOf(
    VoiceModelRegistryEntity(
      modelId = "builtin_arabic_asr",
      kind = "ASR",
      displayNameAr = "محرك النظام المدمج (يتطلب حزمة عربي على الجهاز)",
      displayNameEn = "Android On-Device Arabic Recognizer",
      versionTag = "System",
      downloadUrl = "",
      sizeBytes = 0L,
      requiredRamMb = 128,
      localPath = "",
      sha256 = "",
      isDownloaded = true,
      isActive = true,
      updatedAtMillis = now
    ),
    VoiceModelRegistryEntity(
      modelId = "vosk_ar_tn_small",
      kind = "ASR",
      displayNameAr = "محرك Vosk العربي الخفيف (يعمل بلا إنترنت 100%)",
      displayNameEn = "Vosk Offline Arabic Small (Zero-Internet)",
      versionTag = "vosk-0.1-small",
      downloadUrl = "https://alphacephei.com/vosk/models/vosk-model-small-ar-tn-0.1-linto.zip",
      sizeBytes = 158L * 1024L * 1024L,
      requiredRamMb = 1024,
      localPath = "",
      sha256 = "",
      isDownloaded = false,
      isActive = false,
      updatedAtMillis = now
    ),
    VoiceModelRegistryEntity(
      modelId = "vosk_ar_mgb2",
      kind = "ASR",
      displayNameAr = "محرك Vosk العربي الفصيح الكامل (دقة عالية بلا إنترنت)",
      displayNameEn = "Vosk Offline Arabic MGB2 (High Accuracy)",
      versionTag = "vosk-mgb2-0.4",
      downloadUrl = "https://alphacephei.com/vosk/models/vosk-model-ar-mgb2-0.4.zip",
      sizeBytes = 318L * 1024L * 1024L,
      requiredRamMb = 1500,
      localPath = "",
      sha256 = "",
      isDownloaded = false,
      isActive = false,
      updatedAtMillis = now
    ),
    VoiceModelRegistryEntity(
      modelId = "builtin_rule_hybrid",
      kind = "LLM",
      displayNameAr = "محرك الفهم الدلالي العربي + قاعدة المعرفة المحلية",
      displayNameEn = "Arabic Domain NLU + Offline Knowledge",
      versionTag = "v1.0",
      downloadUrl = "",
      sizeBytes = 0L,
      requiredRamMb = 96,
      localPath = "",
      sha256 = "",
      isDownloaded = true,
      isActive = true,
      updatedAtMillis = now
    ),
    VoiceModelRegistryEntity(
      modelId = "qwen25_0_5b_q4_gguf",
      kind = "LLM",
      displayNameAr = "Qwen 2.5 (0.5B Q4 GGUF) — للأجهزة الاقتصادية",
      displayNameEn = "Qwen 2.5 0.5B Q4_K_M GGUF",
      versionTag = "Q4_K_M",
      downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf",
      sizeBytes = 390L * 1024L * 1024L,
      requiredRamMb = 2048,
      localPath = "",
      sha256 = "",
      isDownloaded = false,
      isActive = false,
      updatedAtMillis = now
    ),
    VoiceModelRegistryEntity(
      modelId = "qwen25_1_5b_q4_gguf",
      kind = "LLM",
      displayNameAr = "Qwen 2.5 (1.5B Q4 GGUF) — للأجهزة المتوسطة",
      displayNameEn = "Qwen 2.5 1.5B Q4_K_M GGUF",
      versionTag = "Q4_K_M",
      downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf",
      sizeBytes = 980L * 1024L * 1024L,
      requiredRamMb = 3800,
      localPath = "",
      sha256 = "",
      isDownloaded = false,
      isActive = false,
      updatedAtMillis = now
    ),
    VoiceModelRegistryEntity(
      modelId = "llama32_3b_q4_gguf",
      kind = "LLM",
      displayNameAr = "Llama 3.2 (3B Arabic Q4 GGUF) — للأجهزة القوية",
      displayNameEn = "Llama 3.2 3B Q4_K_M GGUF",
      versionTag = "Q4_K_M",
      downloadUrl = "https://huggingface.co/bartowski/Llama-3.2-3B-Instruct-GGUF/resolve/main/Llama-3.2-3B-Instruct-Q4_K_M.gguf",
      sizeBytes = 1920L * 1024L * 1024L,
      requiredRamMb = 6500,
      localPath = "",
      sha256 = "",
      isDownloaded = false,
      isActive = false,
      updatedAtMillis = now
    )
  )

  suspend fun downloadModel(modelId: String): Result<VoiceModelRegistryEntity> = withContext(Dispatchers.IO) {
    activeDownloadJob = currentCoroutineContext().job
    runCatching {
      val entry = dao.getModelById(modelId)
        ?: error("النموذج غير مسجل: $modelId")
      if (entry.downloadUrl.isBlank()) {
        dao.setActiveModelForKind(entry.kind, entry.modelId)
        return@runCatching entry.copy(isDownloaded = true, isActive = true)
      }

      val isZipArchive = entry.downloadUrl.endsWith(".zip", ignoreCase = true)
      val resources = inspectDeviceResources()
      val multiplier = if (isZipArchive) 2L else 1L
      val neededMb = ((entry.sizeBytes * multiplier) / (1024L * 1024L)) + 150L
      require(resources.freeStorageMb >= neededMb) {
        "المساحة الحرة (${resources.freeStorageMb} MB) غير كافية لتنزيل وفك ضغط ${entry.displayNameAr} ($neededMb MB)."
      }

      val safeExt = when {
        isZipArchive -> ".zip"
        entry.kind == "LLM" -> ".gguf"
        else -> ".onnx"
      }
      val partFile = File(modelsDir, "${entry.modelId}$safeExt.part")

      _downloadProgress.value = VoiceDownloadProgress(modelId, 0L, entry.sizeBytes.coerceAtLeast(1L), 0f)

      val req = Request.Builder().url(entry.downloadUrl).build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) {
          error("تعذر تنزيل النموذج (HTTP ${resp.code}). تحقق من الاتصال بالإنترنت للتنزيل لمرة واحدة فقط.")
        }
        val body = resp.body ?: error("استجابة فارغة من خادم النماذج.")
        val total = body.contentLength().takeIf { it > 0L } ?: entry.sizeBytes.coerceAtLeast(1L)
        var downloaded = 0L
        body.byteStream().use { input ->
          FileOutputStream(partFile).use { output ->
            val buf = ByteArray(32 * 1024)
            while (true) {
              val read = input.read(buf)
              if (read <= 0) break
              output.write(buf, 0, read)
              downloaded += read
              val fraction = if (isZipArchive) {
                (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 0.9f)
              } else {
                (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
              }
              _downloadProgress.value = VoiceDownloadProgress(
                modelId = modelId,
                downloadedBytes = downloaded,
                totalBytes = total,
                fraction = fraction
              )
            }
          }
        }
      }

      val sha = GgufModelInspector.computeSha256(partFile)
      val finalLocalPath: String
      val finalSizeBytes: Long

      if (isZipArchive) {
        _downloadProgress.value = VoiceDownloadProgress(
          modelId = modelId,
          downloadedBytes = partFile.length(),
          totalBytes = partFile.length().coerceAtLeast(1L),
          fraction = 0.94f
        )
        val extractRoot = File(modelsDir, entry.modelId)
        if (extractRoot.exists()) extractRoot.deleteRecursively()
        extractRoot.mkdirs()

        extractZipSafely(partFile, extractRoot)
        partFile.delete()

        val resolvedModelDir = resolveVoskModelDir(extractRoot)
        if (resolvedModelDir == null) {
          extractRoot.deleteRecursively()
          error("تعذر التحقق من ملفات نموذج Vosk الصوتي بعد فك الضغط.")
        }
        finalLocalPath = resolvedModelDir.absolutePath
        finalSizeBytes = computeDirSize(extractRoot)
      } else {
        if (entry.kind == "LLM") {
          val inspection = GgufModelInspector.inspectGguf(partFile)
          if (!inspection.isValidGguf) {
            partFile.delete()
            error(inspection.errorReason ?: "ملف GGUF التنزيلي غير صالح.")
          }
        }
        val destFile = File(modelsDir, "${entry.modelId}$safeExt")
        if (destFile.exists()) destFile.delete()
        if (!partFile.renameTo(destFile)) {
          partFile.copyTo(destFile, overwrite = true)
          partFile.delete()
        }
        finalLocalPath = destFile.absolutePath
        finalSizeBytes = destFile.length()
      }

      val updated = entry.copy(
        localPath = finalLocalPath,
        sizeBytes = finalSizeBytes,
        sha256 = sha,
        isDownloaded = true,
        isActive = true,
        updatedAtMillis = System.currentTimeMillis()
      )
      dao.upsertModel(updated)
      dao.setActiveModelForKind(entry.kind, entry.modelId)
      _downloadProgress.value = null
      activeDownloadJob = null
      updated
    }.onFailure { err ->
      activeDownloadJob = null
      if (err is CancellationException) {
        _downloadProgress.value = null
        throw err
      }
      _downloadProgress.value = null
    }
  }

  suspend fun activateModel(modelId: String): Result<VoiceModelRegistryEntity> = withContext(Dispatchers.IO) {
    runCatching {
      val entry = dao.getModelById(modelId) ?: error("النموذج غير موجود.")
      require(entry.isDownloaded || entry.sizeBytes == 0L) {
        "يرجى تنزيل النموذج محلياً أولاً قبل تفعيله."
      }
      if (entry.kind == "LLM" && entry.localPath.isNotBlank()) {
        val file = File(entry.localPath)
        val inspection = GgufModelInspector.inspectGguf(file)
        require(inspection.isValidGguf) { inspection.errorReason ?: "ملف GGUF تالف." }
      } else if (entry.kind == "ASR" && entry.sizeBytes > 0L) {
        require(resolveVoskModelDir(File(entry.localPath)) != null) {
          "مجلد نموذج Vosk غير مكتمل؛ أعد تنزيله ليعمل بدون إنترنت."
        }
      }
      dao.setActiveModelForKind(entry.kind, entry.modelId)
      entry.copy(isActive = true, updatedAtMillis = System.currentTimeMillis())
    }
  }

  suspend fun deleteModel(modelId: String): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
      val entry = dao.getModelById(modelId) ?: return@runCatching
      if (entry.sizeBytes == 0L) return@runCatching
      if (entry.localPath.isNotBlank()) {
        runCatching {
          val f = File(entry.localPath)
          if (f.isDirectory) f.deleteRecursively() else f.delete()
        }
      }
      runCatching {
        val parentBucket = File(modelsDir, entry.modelId)
        if (parentBucket.exists()) parentBucket.deleteRecursively()
      }
      val fallbackId = if (entry.kind == "ASR") "builtin_arabic_asr" else "builtin_rule_hybrid"
      dao.upsertModel(
        entry.copy(
          localPath = "",
          sha256 = "",
          isDownloaded = false,
          isActive = false,
          updatedAtMillis = System.currentTimeMillis()
        )
      )
      dao.setActiveModelForKind(entry.kind, fallbackId)
    }
  }

  fun cancelActiveDownload() {
    activeDownloadJob?.cancel()
    activeDownloadJob = null
    _downloadProgress.value = null
  }

  companion object {
    private const val MAX_ZIP_ENTRIES = 10_000
    private const val MAX_UNCOMPRESSED_BYTES = 3L * 1024L * 1024L * 1024L

    fun resolveVoskModelDir(root: File?): File? {
      if (root == null || !root.exists() || !root.isDirectory) return null
      if (hasVoskSignature(root)) return root
      val children = root.listFiles()?.filter { it.isDirectory }.orEmpty()
      return children.firstOrNull { hasVoskSignature(it) }
    }

    private fun hasVoskSignature(dir: File): Boolean {
      val amModel = File(dir, "am/final.mdl")
      val confModel = File(dir, "conf/model.conf")
      val mfccConf = File(dir, "conf/mfcc.conf")
      return (amModel.isFile && amModel.length() > 1024L) ||
        (confModel.isFile && mfccConf.isFile)
    }

    fun extractZipSafely(zipFile: File, destDir: File) {
      val canonicalRoot = destDir.canonicalFile
      val canonicalPrefix = canonicalRoot.path + File.separator
      var entryCount = 0
      var totalBytes = 0L
      val buf = ByteArray(32 * 1024)

      ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
        while (true) {
          val entry = zis.nextEntry ?: break
          entryCount++
          require(entryCount <= MAX_ZIP_ENTRIES) { "تجاوز الأرشيف الحد المسموح به من الملفات." }

          val outFile = File(canonicalRoot, entry.name)
          val canonicalTarget = outFile.canonicalFile
          require(
            canonicalTarget.path == canonicalRoot.path || canonicalTarget.path.startsWith(canonicalPrefix)
          ) {
            "مسار غير آمن داخل الأرشيف: ${entry.name}"
          }

          if (entry.isDirectory) {
            canonicalTarget.mkdirs()
          } else {
            canonicalTarget.parentFile?.mkdirs()
            FileOutputStream(canonicalTarget).use { fos ->
              while (true) {
                val read = zis.read(buf)
                if (read <= 0) break
                totalBytes += read
                require(totalBytes <= MAX_UNCOMPRESSED_BYTES) {
                  "حجم الملفات المفكوكة يتجاوز الحد الأقصى المسموح به."
                }
                fos.write(buf, 0, read)
              }
            }
          }
          zis.closeEntry()
        }
      }
    }

    private fun computeDirSize(dir: File): Long {
      if (!dir.exists()) return 0L
      if (dir.isFile) return dir.length()
      return dir.listFiles()?.sumOf { computeDirSize(it) } ?: 0L
    }
  }
}
