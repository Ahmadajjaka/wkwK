package com.example.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

/**
 * On-device Arabic TextToSpeech manager for speaking confirmations, search readouts,
 * numbers/amounts clearly, and clarification prompts without internet access at balanced volume.
 */
class ArabicTtsManager(
  private val appContext: Context
) {
  private var tts: TextToSpeech? = null
  private var isInitialized = false
  private var speechRate: Float = 1.0f
  private var pendingSpeakText: String? = null
  private var pendingOnDone: (() -> Unit)? = null
  private var ttsFocusRequest: AudioFocusRequest? = null
  @Suppress("DEPRECATION")
  private val legacyFocusListener = AudioManager.OnAudioFocusChangeListener { }

  private val _isSpeaking = MutableStateFlow(false)
  val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

  fun initializeIfNeeded() {
    if (tts != null) return
    runCatching {
      tts = TextToSpeech(appContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
          isInitialized = true
          configureArabicLocale()
          tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
              _isSpeaking.value = true
            }

            override fun onDone(utteranceId: String?) {
              _isSpeaking.value = false
              abandonTtsAudioFocus()
              pendingOnDone?.invoke()
              pendingOnDone = null
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
              _isSpeaking.value = false
              abandonTtsAudioFocus()
              pendingOnDone = null
            }
          })
          pendingSpeakText?.let { queued ->
            pendingSpeakText = null
            speak(queued, speechRate, pendingOnDone)
          }
        }
      }
    }
  }

  private fun configureArabicLocale() {
    val engine = tts ?: return
    engine.setAudioAttributes(
      AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANT)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    )
    val ar = Locale.forLanguageTag("ar-SA")
    val res = engine.setLanguage(ar)
    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
      engine.setLanguage(Locale.forLanguageTag("ar"))
    }
    engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.6f))
  }

  fun setSpeechRate(rate: Float) {
    speechRate = rate.coerceIn(0.6f, 1.6f)
    if (isInitialized) {
      runCatching { tts?.setSpeechRate(speechRate) }
    }
  }

  fun speak(text: String, rate: Float = speechRate, onDone: (() -> Unit)? = null) {
    val clean = prepareArabicSpeechText(text)
    if (clean.isBlank()) {
      onDone?.invoke()
      return
    }
    setSpeechRate(rate)
    if (!isInitialized) {
      pendingSpeakText = clean
      pendingOnDone = onDone
      initializeIfNeeded()
      return
    }
    pendingOnDone = onDone
    val id = UUID.randomUUID().toString()
    val params = Bundle().apply {
      putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, DEFAULT_TTS_RELATIVE_VOLUME)
    }
    requestTtsAudioFocus()
    _isSpeaking.value = true
    runCatching {
      tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, params, id)
    }.onFailure {
      _isSpeaking.value = false
      abandonTtsAudioFocus()
      onDone?.invoke()
    }
  }

  fun stop() {
    pendingSpeakText = null
    pendingOnDone = null
    _isSpeaking.value = false
    abandonTtsAudioFocus()
    runCatching { tts?.stop() }
  }

  fun shutdown() {
    stop()
    isInitialized = false
    runCatching { tts?.shutdown() }
    tts = null
  }

  private fun requestTtsAudioFocus() {
    runCatching {
      val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val req = ttsFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_ASSISTANT)
              .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
              .build()
          )
          .build()
          .also { ttsFocusRequest = it }
        am.requestAudioFocus(req)
      } else {
        @Suppress("DEPRECATION")
        am.requestAudioFocus(
          legacyFocusListener,
          AudioManager.STREAM_MUSIC,
          AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
        )
      }
    }
  }

  private fun abandonTtsAudioFocus() {
    runCatching {
      val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        ttsFocusRequest?.let { am.abandonAudioFocusRequest(it) }
      } else {
        @Suppress("DEPRECATION")
        am.abandonAudioFocus(legacyFocusListener)
      }
    }
  }

  private fun prepareArabicSpeechText(raw: String): String {
    return raw
      .replace("✓", "")
      .replace("•", "، ")
      .replace("|", "، ")
      .replace(Regex("\\s+"), " ")
      .trim()
  }

  companion object {
    const val DEFAULT_TTS_RELATIVE_VOLUME = 0.72f
  }
}
