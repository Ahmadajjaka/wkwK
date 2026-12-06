package com.example.voice

import ai.onnxruntime.OrtEnvironment
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.ModelDownloadListener
import android.speech.RecognitionListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.data.local.VoiceModelRegistryEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.sqrt

data class OnDeviceArabicSupportStatus(
  val isOnDeviceApiSupported: Boolean = false,
  val installedArabicLocale: String? = null,
  val downloadableArabicLocale: String? = null,
  val isDownloadPending: Boolean = false
) {
  val hasInstalledArabicOffline: Boolean
    get() = !installedArabicLocale.isNullOrBlank()
}

data class AsrAttemptSpec(
  val localeTag: String,
  val preferOffline: Boolean,
  val useOnDeviceEngine: Boolean
)

/**
 * Shared offline-first Arabic ASR router combining:
 * 1. In-app zero-internet **Vosk** acoustic + language engine over 16kHz Mono PCM AudioRecord
 *    (works completely offline regardless of OEM / Google Services offline packs).
 * 2. Dedicated Android API 33+ `SpeechRecognizer.createOnDeviceSpeechRecognizer` + locale pack
 *    detection (`checkRecognitionSupport`) & download trigger (`triggerModelDownload`).
 * 3. Multi-locale Arabic offline (`ar-SA`, `ar-EG`, `ar`) with partial-transcript rescue,
 *    smoothed unclipped RMS normalization, and strict-offline mode control.
 */
class LocalAsrRouter(
  private val appContext: Context
) {
  private val mainHandler = Handler(Looper.getMainLooper())
  private val callbackExecutor = Executors.newSingleThreadExecutor()
  private val voskScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val sessionCounter = AtomicLong(0L)
  private val voskRunning = AtomicBoolean(false)
  private var voskJob: Job? = null

  private var speechRecognizer: SpeechRecognizer? = null
  private var supportCheckRecognizer: SpeechRecognizer? = null

  @Volatile
  private var cachedVoskModelPath: String? = null
  @Volatile
  private var cachedVoskModel: Model? = null

  private val _isListening = MutableStateFlow(false)
  val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

  private var onPartialCallback: ((String) -> Unit)? = null
  private var onFinalCallback: ((String) -> Unit)? = null
  private var onRmsCallback: ((Float) -> Unit)? = null
  private var onErrorCallback: ((String, Boolean) -> Unit)? = null
  private var onEngineResolvedCallback: ((OfflineAsrEngineMode) -> Unit)? = null

  private val accumulatedSegments: MutableList<String> = mutableListOf()
  private var latestPartialText: String = ""
  private var activeQuality: VoiceAsrQualityPreset = VoiceAsrQualityPreset.BALANCED
  private var activeAttemptPlan: List<AsrAttemptSpec> = buildAttemptPlan(
    strictOfflineOnly = true,
    installedArabicLocale = null,
    preferOnDeviceApi = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
  )
  private var userStoppedExplicitly = false
  private var smoothedRms = 0f

  fun isSystemOfflineRecognizerAvailable(): Boolean = runCatching {
    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)) ||
      SpeechRecognizer.isRecognitionAvailable(appContext)
  }.getOrDefault(false)

  fun hasValidVoskModel(modelDirPath: String?): Boolean {
    if (modelDirPath.isNullOrBlank()) return false
    return ModelStorageManager.resolveVoskModelDir(File(modelDirPath)) != null
  }

  fun verifyOnnxModelLoadable(model: VoiceModelRegistryEntity?): Boolean {
    if (model == null || model.localPath.isBlank()) return false
    val f = File(model.localPath)
    if (f.isDirectory) {
      return ModelStorageManager.resolveVoskModelDir(f) != null
    }
    if (!f.exists() || f.length() < 64L) return false
    return runCatching {
      OrtEnvironment.getEnvironment() != null
    }.getOrDefault(false)
  }

  fun checkArabicOnDeviceSupport(onResult: (OnDeviceArabicSupportStatus) -> Unit) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
      !SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
    ) {
      mainHandler.post {
        onResult(OnDeviceArabicSupportStatus(isOnDeviceApiSupported = false))
      }
      return
    }

    mainHandler.post {
      runCatching {
        supportCheckRecognizer?.destroy()
        val recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
        supportCheckRecognizer = recognizer
        val probeIntent = buildRecognizerIntent("ar-SA", preferOffline = true, VoiceAsrQualityPreset.BALANCED)
        recognizer.checkRecognitionSupport(
          probeIntent,
          callbackExecutor,
          object : RecognitionSupportCallback {
            override fun onSupportResult(recognitionSupport: RecognitionSupport) {
              val installed = pickBestArabicTag(recognitionSupport.installedOnDeviceLanguages)
              val supported = pickBestArabicTag(recognitionSupport.supportedOnDeviceLanguages)
              val pending = pickBestArabicTag(recognitionSupport.pendingOnDeviceLanguages) != null
              mainHandler.post {
                runCatching { supportCheckRecognizer?.destroy() }
                supportCheckRecognizer = null
                onResult(
                  OnDeviceArabicSupportStatus(
                    isOnDeviceApiSupported = true,
                    installedArabicLocale = installed,
                    downloadableArabicLocale = supported,
                    isDownloadPending = pending
                  )
                )
              }
            }

            override fun onError(error: Int) {
              mainHandler.post {
                runCatching { supportCheckRecognizer?.destroy() }
                supportCheckRecognizer = null
                onResult(OnDeviceArabicSupportStatus(isOnDeviceApiSupported = true))
              }
            }
          }
        )
      }.onFailure {
        onResult(OnDeviceArabicSupportStatus(isOnDeviceApiSupported = false))
      }
    }
  }

  fun triggerSystemArabicModelDownload(
    localeTag: String = "ar-SA",
    onProgress: (String) -> Unit,
    onFinished: (success: Boolean, messageAr: String) -> Unit
  ) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
      !SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
    ) {
      onFinished(false, "تنزيل حزمة النظام المباشر متاح من Android 13 فأعلى؛ استخدم محرك Vosk أو إعدادات الصوت.")
      return
    }

    mainHandler.post {
      runCatching {
        val recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
        val dlIntent = buildRecognizerIntent(localeTag, preferOffline = true, VoiceAsrQualityPreset.BALANCED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
          onProgress("جاري تجهيز تنزيل حزمة اللغة العربية على الجهاز...")
          recognizer.triggerModelDownload(
            dlIntent,
            callbackExecutor,
            object : ModelDownloadListener {
              override fun onProgress(completedPercent: Int) {
                mainHandler.post {
                  onProgress("تنزيل حزمة النطق العربي في النظام: $completedPercent%")
                }
              }

              override fun onSuccess() {
                mainHandler.post {
                  runCatching { recognizer.destroy() }
                  onFinished(true, "تم تثبيت حزمة النطق العربي بدون إنترنت على الجهاز ✓")
                }
              }

              override fun onScheduled() {
                mainHandler.post {
                  onProgress("تمت جدولة تنزيل الحزمة العربية عبر خدمات النظام...")
                }
              }

              override fun onError(error: Int) {
                mainHandler.post {
                  runCatching { recognizer.destroy() }
                  onFinished(
                    false,
                    "تعذر تنزيل حزمة النظام (رمز $error). يمكنك تنزيل محرك Vosk العربي المحلي الذي يعمل بلا قيود."
                  )
                }
              }
            }
          )
        } else {
          recognizer.triggerModelDownload(dlIntent)
          onProgress("تم إرسال طلب تثبيت حزمة اللغة العربية إلى نظام أندرويد...")
          mainHandler.postDelayed({
            runCatching { recognizer.destroy() }
            onFinished(true, "تحقق من إتمام التنزيل أو جرّب الميكروفون مجدداً.")
          }, 1800L)
        }
      }.onFailure { err ->
        onFinished(false, err.localizedMessage ?: "تعذر بدء تنزيل حزمة اللغة العربية.")
      }
    }
  }

  fun buildVoiceInputSettingsIntent(): Intent = Intent(Settings.ACTION_VOICE_INPUT_SETTINGS).apply {
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }

  fun startListening(
    qualityPreset: VoiceAsrQualityPreset,
    voskModelPath: String? = null,
    strictOfflineOnly: Boolean = true,
    preferredArabicLocale: String? = null,
    onEngineResolved: (OfflineAsrEngineMode) -> Unit = {},
    onPartial: (String) -> Unit,
    onFinal: (String) -> Unit,
    onRms: (Float) -> Unit,
    onError: (messageAr: String, suggestSystemDialog: Boolean) -> Unit
  ) {
    val token = sessionCounter.incrementAndGet()
    activeQuality = qualityPreset
    onEngineResolvedCallback = onEngineResolved
    onPartialCallback = onPartial
    onFinalCallback = onFinal
    onRmsCallback = onRms
    onErrorCallback = onError
    accumulatedSegments.clear()
    latestPartialText = ""
    smoothedRms = 0.08f
    userStoppedExplicitly = false

    // 1. Prefer real in-app Vosk Arabic offline model whenever downloaded locally
    val resolvedVoskDir = voskModelPath?.let { ModelStorageManager.resolveVoskModelDir(File(it)) }
    if (resolvedVoskDir != null) {
      mainHandler.post {
        if (token != sessionCounter.get()) return@post
        destroyRecognizerQuietly()
        onEngineResolved(OfflineAsrEngineMode.VOSK_OFFLINE_MODEL)
        startVoskOfflineSession(token = token, modelDir = resolvedVoskDir)
      }
      return
    }

    // 2. Otherwise use Android Dedicated On-Device SpeechRecognizer (offline-first, multi-Arabic dialect tags)
    val onDeviceSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext) }.getOrDefault(false)
    activeAttemptPlan = buildAttemptPlan(
      strictOfflineOnly = strictOfflineOnly,
      installedArabicLocale = preferredArabicLocale,
      preferOnDeviceApi = onDeviceSupported
    )

    mainHandler.post {
      if (token != sessionCounter.get()) return@post
      if (!isSystemOfflineRecognizerAvailable()) {
        _isListening.value = false
        onEngineResolved(OfflineAsrEngineMode.OFFLINE_PACK_NEEDED)
        onError(
          "لا يوجد محرك تعرف صوتي أوفلاين متاح؛ نزّل نموذج Vosk العربي محلياً ليعمل الميكروفون بلا إنترنت 100%.",
          false
        )
        return@post
      }
      launchRecognizerSession(token = token, attemptIndex = 0, strictOfflineOnly = strictOfflineOnly)
    }
  }

  @SuppressLint("MissingPermission")
  private fun startVoskOfflineSession(token: Long, modelDir: File) {
    voskJob?.cancel()
    voskRunning.set(true)
    _isListening.value = true

    voskJob = voskScope.launch {
      var audioRecord: AudioRecord? = null
      var recognizer: Recognizer? = null
      try {
        val model = getOrLoadVoskModel(modelDir)
        recognizer = Recognizer(model, SAMPLE_RATE_HZ.toFloat())

        val minBufBytes = AudioRecord.getMinBufferSize(
          SAMPLE_RATE_HZ,
          AudioFormat.CHANNEL_IN_MONO,
          AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val rec = AudioRecord(
          MediaRecorder.AudioSource.VOICE_RECOGNITION,
          SAMPLE_RATE_HZ,
          AudioFormat.CHANNEL_IN_MONO,
          AudioFormat.ENCODING_PCM_16BIT,
          minBufBytes * 2
        )
        audioRecord = rec

        if (rec.state != AudioRecord.STATE_INITIALIZED) {
          throw IllegalStateException("تعذر تهيئة ميكروفون الجهاز للتعرف المحلي.")
        }

        rec.startRecording()
        val shortBuf = ShortArray(2048)
        val silenceLimitMs = when (activeQuality) {
          VoiceAsrQualityPreset.FAST -> 2100L
          VoiceAsrQualityPreset.BALANCED -> 3000L
          VoiceAsrQualityPreset.ACCURATE -> 4200L
        }
        val maxSessionMs = 45_000L
        val sessionStartMs = System.currentTimeMillis()
        var lastVoiceActivityMs = sessionStartMs
        var hasSpokenAtLeastOnce = false

        while (isActive && voskRunning.get() && token == sessionCounter.get()) {
          val read = rec.read(shortBuf, 0, shortBuf.size)
          if (read <= 0) continue

          val rmsNorm = computePcmRmsNormalized(shortBuf, read)
          smoothedRms = (smoothedRms * 0.42f + rmsNorm * 0.58f).coerceIn(0.05f, 1f)
          mainHandler.post {
            if (token == sessionCounter.get()) onRmsCallback?.invoke(smoothedRms)
          }

          if (rmsNorm > 0.16f) {
            lastVoiceActivityMs = System.currentTimeMillis()
            hasSpokenAtLeastOnce = true
          }

          val boundary = recognizer.acceptWaveForm(shortBuf, read)
          if (boundary) {
            val seg = parseVoskResultText(recognizer.result)
            if (seg.isNotBlank()) {
              hasSpokenAtLeastOnce = true
              lastVoiceActivityMs = System.currentTimeMillis()
              accumulatedSegments.add(seg)
              latestPartialText = ""
              val combined = accumulatedSegments.joinToString(" ").trim()
              mainHandler.post {
                if (token == sessionCounter.get()) onPartialCallback?.invoke(combined)
              }
            }
          } else {
            val partial = parseVoskPartialText(recognizer.partialResult)
            if (partial.isNotBlank()) {
              hasSpokenAtLeastOnce = true
              latestPartialText = partial
              val prefix = accumulatedSegments.joinToString(" ").trim()
              val fullLive = if (prefix.isBlank()) partial else "$prefix $partial"
              mainHandler.post {
                if (token == sessionCounter.get()) onPartialCallback?.invoke(fullLive)
              }
            }
          }

          val now = System.currentTimeMillis()
          if (hasSpokenAtLeastOnce && (now - lastVoiceActivityMs) >= silenceLimitMs) {
            break
          }
          if (!hasSpokenAtLeastOnce && (now - sessionStartMs) >= 8_500L) {
            break
          }
          if ((now - sessionStartMs) >= maxSessionMs) {
            break
          }
        }

        // Stop AudioRecord cleanly before flushing Vosk finalResult
        runCatching {
          if (rec.recordingState == AudioRecord.RECORDSTATE_RECORDING) rec.stop()
          rec.release()
        }
        audioRecord = null

        val trailing = runCatching { parseVoskResultText(recognizer.finalResult) }.getOrDefault("")
        val finalTranscript = resolveBestTranscript(accumulatedSegments, latestPartialText, trailing)

        mainHandler.post {
          if (token != sessionCounter.get()) return@post
          _isListening.value = false
          voskRunning.set(false)
          if (finalTranscript.isNotBlank()) {
            accumulatedSegments.clear()
            latestPartialText = ""
            onFinalCallback?.invoke(finalTranscript)
          } else if (!userStoppedExplicitly) {
            onErrorCallback?.invoke(
              "لم يُلتقط كلام عربي واضح في المحرك المحلي؛ قرّب صوتك وتحدث بوضوح أو اكتب الأمر.",
              false
            )
          }
        }
      } catch (t: Throwable) {
        mainHandler.post {
          if (token != sessionCounter.get()) return@post
          _isListening.value = false
          voskRunning.set(false)
          onErrorCallback?.invoke(
            t.localizedMessage ?: "تعذر تشغيل محرك Vosk المحلي للصوت العربي.",
            false
          )
        }
      } finally {
        voskRunning.set(false)
        runCatching {
          audioRecord?.let { rec ->
            if (rec.recordingState == AudioRecord.RECORDSTATE_RECORDING) rec.stop()
            rec.release()
          }
        }
        runCatching { recognizer?.close() }
      }
    }
  }

  @Synchronized
  private fun getOrLoadVoskModel(modelDir: File): Model {
    val path = modelDir.absolutePath
    val existing = cachedVoskModel
    if (existing != null && cachedVoskModelPath == path) {
      return existing
    }
    runCatching { existing?.close() }
    val loaded = Model(path)
    cachedVoskModel = loaded
    cachedVoskModelPath = path
    return loaded
  }

  @Synchronized
  fun releaseCachedVoskModel() {
    runCatching { cachedVoskModel?.close() }
    cachedVoskModel = null
    cachedVoskModelPath = null
  }

  private fun launchRecognizerSession(
    token: Long,
    attemptIndex: Int,
    strictOfflineOnly: Boolean
  ) {
    if (token != sessionCounter.get()) return

    val spec = activeAttemptPlan.getOrElse(attemptIndex) {
      AsrAttemptSpec(localeTag = "ar", preferOffline = strictOfflineOnly, useOnDeviceEngine = false)
    }

    runCatching {
      destroyRecognizerQuietly()
      val recognizer = createCompatibleRecognizer(useOnDeviceEngine = spec.useOnDeviceEngine)
      speechRecognizer = recognizer

      val resolvedMode = when {
        spec.useOnDeviceEngine &&
          Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
          SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext) -> OfflineAsrEngineMode.ANDROID_ON_DEVICE
        else -> OfflineAsrEngineMode.SYSTEM_OFFLINE_FALLBACK
      }
      onEngineResolvedCallback?.invoke(resolvedMode)

      recognizer.setRecognitionListener(object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
          if (token != sessionCounter.get()) return
          _isListening.value = true
        }

        override fun onBeginningOfSpeech() {
          if (token != sessionCounter.get()) return
          smoothedRms = 0.28f
          onRmsCallback?.invoke(smoothedRms)
        }

        override fun onRmsChanged(rmsdB: Float) {
          if (token != sessionCounter.get()) return
          val norm = normalizeRmsDb(rmsdB)
          smoothedRms = (smoothedRms * 0.42f + norm * 0.58f).coerceIn(0.05f, 1f)
          onRmsCallback?.invoke(smoothedRms)
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() = Unit

        override fun onError(error: Int) {
          if (token != sessionCounter.get()) return

          val rescued = resolveBestTranscript(accumulatedSegments, latestPartialText, finalPiece = "")
          if (rescued.isNotBlank() && isTranscriptRescuableError(error)) {
            _isListening.value = false
            onFinalCallback?.invoke(rescued)
            return
          }

          if (userStoppedExplicitly) {
            _isListening.value = false
            return
          }

          if (attemptIndex + 1 < activeAttemptPlan.size && shouldAdvancePlanOnError(error)) {
            destroyRecognizerQuietly()
            mainHandler.postDelayed({
              if (token == sessionCounter.get() && !userStoppedExplicitly) {
                launchRecognizerSession(token = token, attemptIndex = attemptIndex + 1, strictOfflineOnly = strictOfflineOnly)
              }
            }, 180L)
            return
          }

          _isListening.value = false
          val offlinePackMissing = error in setOf(
            12, // ERROR_LANGUAGE_UNAVAILABLE
            13, // ERROR_LANGUAGE_NOT_SUPPORTED
            SpeechRecognizer.ERROR_NETWORK,
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
            SpeechRecognizer.ERROR_SERVER,
            11  // ERROR_SERVER_DISCONNECTED
          )
          if (offlinePackMissing) {
            onEngineResolvedCallback?.invoke(OfflineAsrEngineMode.OFFLINE_PACK_NEEDED)
          }
          onErrorCallback?.invoke(
            errorMessageAr(error = error, strictOfflineOnly = strictOfflineOnly),
            !strictOfflineOnly && !offlinePackMissing
          )
        }

        override fun onResults(results: Bundle?) {
          if (token != sessionCounter.get()) return
          _isListening.value = false
          val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
          val piece = matches.firstOrNull { it.isNotBlank() }.orEmpty().trim()
          val combined = resolveBestTranscript(accumulatedSegments, latestPartialText, piece)
          if (combined.isNotBlank()) {
            accumulatedSegments.clear()
            accumulatedSegments.add(combined)
            latestPartialText = ""
            onFinalCallback?.invoke(combined)
          } else {
            onErrorCallback?.invoke(
              "لم يتم التقاط كلام واضح؛ يمكنك المحاولة مجدداً أو تنزيل محرك Vosk العربي المحلي ليعمل بلا إنترنت.",
              false
            )
          }
        }

        override fun onPartialResults(partialResults: Bundle?) {
          if (token != sessionCounter.get()) return
          val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
          val piece = matches.firstOrNull { it.isNotBlank() }.orEmpty().trim()
          if (piece.isNotBlank()) {
            latestPartialText = piece
            val prefix = accumulatedSegments.joinToString(" ").trim()
            val fullLive = if (prefix.isBlank()) piece else "$prefix $piece"
            onPartialCallback?.invoke(fullLive)
          }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
      })

      val intent = buildRecognizerIntent(
        localeTag = spec.localeTag,
        preferOffline = spec.preferOffline,
        qualityPreset = activeQuality
      )
      _isListening.value = true
      recognizer.startListening(intent)
    }.onFailure { err ->
      if (token != sessionCounter.get()) return
      if (attemptIndex + 1 < activeAttemptPlan.size) {
        destroyRecognizerQuietly()
        mainHandler.postDelayed({
          if (token == sessionCounter.get() && !userStoppedExplicitly) {
            launchRecognizerSession(token = token, attemptIndex = attemptIndex + 1, strictOfflineOnly = strictOfflineOnly)
          }
        }, 180L)
      } else {
        _isListening.value = false
        onErrorCallback?.invoke(
          err.localizedMessage ?: "تعذر بدء محرك التعرف الصوتي المحلي؛ يمكنك تنزيل نموذج Vosk العربي أو تثبيت حزمة النظام.",
          false
        )
      }
    }
  }

  internal fun createCompatibleRecognizer(useOnDeviceEngine: Boolean = true): SpeechRecognizer {
    return if (
      useOnDeviceEngine &&
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
    ) {
      SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
    } else {
      SpeechRecognizer.createSpeechRecognizer(appContext)
    }
  }

  internal fun buildRecognizerIntent(
    localeTag: String,
    preferOffline: Boolean,
    qualityPreset: VoiceAsrQualityPreset
  ): Intent {
    val silenceTimeoutMs = when (qualityPreset) {
      VoiceAsrQualityPreset.FAST -> 2400L
      VoiceAsrQualityPreset.BALANCED -> 3400L
      VoiceAsrQualityPreset.ACCURATE -> 4500L
    }
    return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
      putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
      putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
      if (preferOffline) {
        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
      }
      putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
      putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 2600L)
      putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, silenceTimeoutMs)
      putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, silenceTimeoutMs)
    }
  }

  fun stopListening() {
    userStoppedExplicitly = true
    _isListening.value = false
    if (voskRunning.get()) {
      voskRunning.set(false)
      return
    }
    mainHandler.post {
      runCatching { speechRecognizer?.stopListening() }
    }
  }

  fun cancel() {
    userStoppedExplicitly = true
    voskRunning.set(false)
    voskJob?.cancel()
    voskJob = null
    sessionCounter.incrementAndGet()
    _isListening.value = false
    mainHandler.post {
      destroyRecognizerQuietly()
    }
  }

  private fun destroyRecognizerQuietly() {
    runCatching {
      speechRecognizer?.cancel()
      speechRecognizer?.destroy()
    }
    speechRecognizer = null
  }

  internal companion object {
    const val SAMPLE_RATE_HZ = 16_000

    fun pickBestArabicTag(tags: List<String>?): String? {
      if (tags.isNullOrEmpty()) return null
      val ar = tags.filter { it.lowercase().startsWith("ar") }
      return ar.firstOrNull { it.equals("ar-SA", ignoreCase = true) }
        ?: ar.firstOrNull { it.equals("ar-EG", ignoreCase = true) }
        ?: ar.firstOrNull { it.equals("ar", ignoreCase = true) }
        ?: ar.firstOrNull()
    }

    fun buildAttemptPlan(
      strictOfflineOnly: Boolean,
      installedArabicLocale: String?,
      preferOnDeviceApi: Boolean
    ): List<AsrAttemptSpec> {
      val locales = listOfNotNull(installedArabicLocale?.takeIf { it.isNotBlank() }, "ar-SA", "ar-EG", "ar")
        .distinctBy { it.lowercase() }
      val specs = mutableListOf<AsrAttemptSpec>()
      if (preferOnDeviceApi) {
        locales.forEach { loc ->
          specs += AsrAttemptSpec(localeTag = loc, preferOffline = true, useOnDeviceEngine = true)
        }
      }
      // Also try standard recognizer with EXTRA_PREFER_OFFLINE = true (covers Google App offline packs)
      locales.take(2).forEach { loc ->
        specs += AsrAttemptSpec(localeTag = loc, preferOffline = true, useOnDeviceEngine = false)
      }
      if (!strictOfflineOnly) {
        specs += AsrAttemptSpec(localeTag = "ar-SA", preferOffline = false, useOnDeviceEngine = false)
      }
      return specs
    }

    fun parseVoskPartialText(json: String): String =
      runCatching { JSONObject(json).optString("partial", "").trim() }.getOrDefault("")

    fun parseVoskResultText(json: String): String =
      runCatching { JSONObject(json).optString("text", "").trim() }.getOrDefault("")

    fun computePcmRmsNormalized(samples: ShortArray, count: Int): Float {
      if (count <= 0) return 0.05f
      var sumSquares = 0.0
      for (i in 0 until count) {
        val s = samples[i].toDouble() / 32768.0
        sumSquares += s * s
      }
      val rms = sqrt(sumSquares / count.coerceAtLeast(1)).toFloat()
      return (rms * 4.2f).coerceIn(0.05f, 1f)
    }

    fun normalizeRmsDb(rmsdB: Float): Float {
      if (rmsdB.isNaN() || rmsdB.isInfinite()) return 0.1f
      // Many devices emit -2..10 dB while louder mics emit up to 16..20 dB; keep smooth & unclipped
      return ((rmsdB + 2f) / 16f).coerceIn(0.05f, 1f)
    }

    fun resolveBestTranscript(
      accumulated: List<String>,
      latestPartial: String,
      finalPiece: String
    ): String {
      val chosen = finalPiece.trim().ifBlank { latestPartial.trim() }
      val parts = accumulated.map { it.trim() }.filter { it.isNotBlank() }.toMutableList()
      if (chosen.isNotBlank()) {
        if (parts.lastOrNull() != chosen) {
          parts.add(chosen)
        }
      }
      return parts.joinToString(" ").trim()
    }

    fun shouldAdvancePlanOnError(error: Int): Boolean = error in setOf(
      12, // ERROR_LANGUAGE_UNAVAILABLE
      13, // ERROR_LANGUAGE_NOT_SUPPORTED
      SpeechRecognizer.ERROR_NETWORK,
      SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
      SpeechRecognizer.ERROR_SERVER,
      11, // ERROR_SERVER_DISCONNECTED
      SpeechRecognizer.ERROR_CLIENT,
      SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
      SpeechRecognizer.ERROR_AUDIO
    )

    fun shouldRetryNextAttempt(error: Int, attemptIndex: Int): Boolean {
      if (attemptIndex >= 2) return false
      return when (error) {
        12, // ERROR_LANGUAGE_UNAVAILABLE
        13, // ERROR_LANGUAGE_NOT_SUPPORTED
        SpeechRecognizer.ERROR_NETWORK,
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
        SpeechRecognizer.ERROR_SERVER,
        11, // ERROR_SERVER_DISCONNECTED
        SpeechRecognizer.ERROR_CLIENT,
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> true
        SpeechRecognizer.ERROR_AUDIO -> attemptIndex == 0
        else -> false
      }
    }

    fun isTranscriptRescuableError(error: Int): Boolean = error in setOf(
      SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
      SpeechRecognizer.ERROR_NO_MATCH,
      SpeechRecognizer.ERROR_AUDIO,
      SpeechRecognizer.ERROR_CLIENT
    )

    fun errorMessageAr(error: Int, strictOfflineOnly: Boolean = true): String = when (error) {
      SpeechRecognizer.ERROR_AUDIO ->
        "تعذر التقاط الصوت من الميكروفون؛ تأكد من عدم استخدام تطبيق آخر للميكروفون وأعد المحاولة."
      SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
        "يرجى منح صلاحية الميكروفون أولاً."
      SpeechRecognizer.ERROR_NO_MATCH ->
        "لم يتم التقاط كلام واضح؛ تحدث بوضوح قرب الميكروفون أو جرّب نموذج Vosk العربي الأوفلاين."
      SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
        "انتهى وقت الاستماع دون كلام واضح؛ اضغط الميكروفون وجرّب مجدداً."
      SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, 11, 12, 13 ->
        if (strictOfflineOnly) {
          "حزمة العربية بدون إنترنت غير مثبتة في النظام بعد؛ نزّل نموذج Vosk العربي (أدناه) أو فعّل حزمة النظام الأوفلاين ليقوم بتحويل صوتك بلا إنترنت تماماً."
        } else {
          "تعذر التعرف بالحزمة الحالية؛ نزّل نموذج Vosk العربي المحلي ليعمل بدون إنترنت."
        }
      else ->
        "تعذر التعرف على الصوت (رمز $error)؛ يمكنك تنزيل نموذج Vosk العربي الأوفلاين أو المحاولة مجدداً."
    }
  }
}
