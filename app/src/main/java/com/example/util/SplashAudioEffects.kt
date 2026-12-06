package com.example.util

import android.app.ActivityManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SplashAudioEffects {
  private const val SAMPLE_RATE = 44_100
  private val audioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  fun isLowPowerDevice(context: Context): Boolean {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val lowRam = am?.isLowRamDevice == true
    val lowCores = Runtime.getRuntime().availableProcessors() <= 4
    val animScaleZero = runCatching {
      Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }.getOrDefault(false)
    return lowRam || lowCores || animScaleZero
  }

  fun triggerTactileBulbHaptic(context: Context) {
    runCatching {
      val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
      } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      } ?: return

      if (!vibrator.hasVibrator()) return

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(VibrationEffect.createOneShot(26L, 185))
      } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(24L)
      }
    }
  }

  /**
   * Subtle luxury electric switch micro-click layered with a warm champagne crystal hum.
   */
  fun playBulbIgniteSound(enabled: Boolean) {
    if (!enabled) return
    playSynthesizedPcm(durationMs = 340) { t, _ ->
      val switchClick = if (t < 0.018f) {
        val clickEnv = exp(-t * 280f)
        0.55f * clickEnv * (sin(2f * PI.toFloat() * 1450f * t) + 0.5f * sin(2f * PI.toFloat() * 2900f * t))
      } else {
        0f
      }
      val bloomEnv = (1f - exp(-t * 32f)) * exp(-t * 6.5f)
      val warmChord =
        0.34f * sin(2f * PI.toFloat() * 392.00f * t) +
          0.26f * sin(2f * PI.toFloat() * 587.33f * t) +
          0.18f * sin(2f * PI.toFloat() * 783.99f * t) +
          0.10f * sin(2f * PI.toFloat() * 1174.66f * t)
      (switchClick * 0.42f + warmChord * bloomEnv * 0.48f)
    }
  }

  /**
   * Delicate golden specular beam shimmer chime when the calligraphy finishes forming.
   */
  fun playCalligraphySweepSound(enabled: Boolean) {
    if (!enabled) return
    playSynthesizedPcm(durationMs = 300) { t, _ ->
      val env = (1f - exp(-t * 28f)) * exp(-t * 8.2f)
      val shimmer =
        0.35f * sin(2f * PI.toFloat() * 659.25f * t) +
          0.28f * sin(2f * PI.toFloat() * 987.77f * t) +
          0.20f * sin(2f * PI.toFloat() * 1318.51f * t)
      shimmer * env * 0.34f
    }
  }

  /**
   * Subtle celestial harmonic sweep during the time-travel warp toward Makkah Al-Mukarramah.
   */
  fun playTimeWarpWhooshSound(enabled: Boolean) {
    if (!enabled) return
    playSynthesizedPcm(durationMs = 460) { t, progress ->
      val env = sin(PI.toFloat() * progress) * 0.34f
      val risingFreq = 196f + progress * 240f
      val harmonic =
        0.42f * sin(2f * PI.toFloat() * risingFreq * t) +
          0.25f * sin(2f * PI.toFloat() * (risingFreq * 1.5f) * t)
      harmonic * env
    }
  }

  /**
   * Smooth cinematic light-reveal chord swell as the app emerges from the golden light.
   */
  fun playRevealWaveSound(enabled: Boolean) {
    if (!enabled) return
    playSynthesizedPcm(durationMs = 420) { t, _ ->
      val env = (1f - exp(-t * 16f)) * exp(-t * 5.2f)
      val swell =
        0.30f * sin(2f * PI.toFloat() * 261.63f * t) +
          0.26f * sin(2f * PI.toFloat() * 392.00f * t) +
          0.24f * sin(2f * PI.toFloat() * 523.25f * t) +
          0.16f * sin(2f * PI.toFloat() * 659.25f * t)
      swell * env * 0.36f
    }
  }

  private fun playSynthesizedPcm(
    durationMs: Int,
    sampleGenerator: (timeSec: Float, progress: Float) -> Float
  ) {
    audioScope.launch {
      runCatching {
        val sampleCount = (SAMPLE_RATE * durationMs) / 1000
        if (sampleCount <= 0) return@runCatching
        val pcm = ShortArray(sampleCount)
        for (i in 0 until sampleCount) {
          val t = i.toFloat() / SAMPLE_RATE.toFloat()
          val progress = i.toFloat() / sampleCount.toFloat()
          val raw = sampleGenerator(t, progress).coerceIn(-0.95f, 0.95f)
          pcm[i] = (raw * Short.MAX_VALUE).toInt().toShort()
        }

        val track = AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build()
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(SAMPLE_RATE)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build()
          )
          .setBufferSizeInBytes(pcm.size * 2)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()

        track.write(pcm, 0, pcm.size)
        track.play()
        delay(durationMs.toLong() + 120L)
        runCatching {
          track.stop()
          track.release()
        }
      }
    }
  }
}
