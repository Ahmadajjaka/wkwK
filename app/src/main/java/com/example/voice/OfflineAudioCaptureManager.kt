package com.example.voice

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.sqrt

/**
 * Low-latency 16kHz Mono PCM AudioRecord manager with RMS waveform calculation and
 * Voice Activity Detection (VAD) chunk segmentation for long offline utterances.
 * Audio stays ephemeral in memory and is discarded unless user explicitly enables local saving.
 */
class OfflineAudioCaptureManager(
  private val appContext: Context
) {
  companion object {
    const val SAMPLE_RATE_HZ = 16_000
    private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
    private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    private const val SILENCE_THRESHOLD_RMS = 0.035f
    private const val MAX_CHUNK_DURATION_MS = 14_000L
  }

  private val _liveRmsNormalized = MutableStateFlow(0f)
  val liveRmsNormalized: StateFlow<Float> = _liveRmsNormalized.asStateFlow()

  private var audioRecord: AudioRecord? = null
  private var captureJob: Job? = null
  private val recordedPcmChunks = mutableListOf<ByteArray>()

  @SuppressLint("MissingPermission")
  fun startEnergyMonitor(
    scope: CoroutineScope,
    saveToFileIfEnabled: Boolean,
    onChunkReady: (ByteArray) -> Unit = {}
  ) {
    stopCapture(saveFile = false)

    val minBuf = AudioRecord.getMinBufferSize(SAMPLE_RATE_HZ, CHANNEL_CONFIG, AUDIO_FORMAT)
      .coerceAtLeast(SAMPLE_RATE_HZ / 2)

    val recorder = runCatching {
      AudioRecord(
        MediaRecorder.AudioSource.VOICE_RECOGNITION,
        SAMPLE_RATE_HZ,
        CHANNEL_CONFIG,
        AUDIO_FORMAT,
        minBuf * 2
      )
    }.getOrNull() ?: return

    if (recorder.state != AudioRecord.STATE_INITIALIZED) {
      runCatching { recorder.release() }
      return
    }

    audioRecord = recorder
    recordedPcmChunks.clear()

    captureJob = scope.launch(Dispatchers.IO) {
      val readBuf = ShortArray(1024)
      val chunkOut = ByteArrayOutputStream()
      var chunkStartMs = System.currentTimeMillis()
      var silenceFrames = 0

      runCatching { recorder.startRecording() }.onFailure {
        runCatching { recorder.release() }
        audioRecord = null
        return@launch
      }

      while (isActive) {
        val readCount = runCatching { recorder.read(readBuf, 0, readBuf.size) }.getOrDefault(-1)
        if (readCount <= 0) break

        var sumSquares = 0.0
        for (i in 0 until readCount) {
          val s = readBuf[i].toDouble() / 32768.0
          sumSquares += s * s
          if (saveToFileIfEnabled) {
            chunkOut.write(readBuf[i].toInt() and 0xFF)
            chunkOut.write((readBuf[i].toInt() ushr 8) and 0xFF)
          }
        }
        val rms = sqrt(sumSquares / readCount.coerceAtLeast(1)).toFloat()
        val normalized = (rms * 4.5f).coerceIn(0f, 1f)
        _liveRmsNormalized.value = normalized

        if (rms < SILENCE_THRESHOLD_RMS) {
          silenceFrames++
        } else {
          silenceFrames = 0
        }

        val elapsed = System.currentTimeMillis() - chunkStartMs
        if (elapsed >= MAX_CHUNK_DURATION_MS || (silenceFrames >= 20 && chunkOut.size() > SAMPLE_RATE_HZ)) {
          val bytes = chunkOut.toByteArray()
          chunkOut.reset()
          chunkStartMs = System.currentTimeMillis()
          silenceFrames = 0
          if (bytes.isNotEmpty()) {
            if (saveToFileIfEnabled) recordedPcmChunks.add(bytes)
            onChunkReady(bytes)
          }
        }
      }

      if (saveToFileIfEnabled && chunkOut.size() > 0) {
        recordedPcmChunks.add(chunkOut.toByteArray())
      }
      _liveRmsNormalized.value = 0f
    }
  }

  fun stopCapture(saveFile: Boolean): File? {
    captureJob?.cancel()
    captureJob = null
    runCatching {
      audioRecord?.let { rec ->
        if (rec.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
          rec.stop()
        }
        rec.release()
      }
    }
    audioRecord = null
    _liveRmsNormalized.value = 0f

    if (!saveFile || recordedPcmChunks.isEmpty()) {
      recordedPcmChunks.clear()
      return null
    }

    val dir = File(appContext.filesDir, "voice_recordings").apply { mkdirs() }
    val outFile = File(dir, "voice_${System.currentTimeMillis()}.pcm")
    runCatching {
      FileOutputStream(outFile).use { fos ->
        recordedPcmChunks.forEach { fos.write(it) }
      }
    }
    recordedPcmChunks.clear()
    return outFile.takeIf { it.exists() }
  }
}
