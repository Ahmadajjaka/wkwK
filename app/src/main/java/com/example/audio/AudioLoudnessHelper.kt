package com.example.audio

import android.content.Context
import android.media.AudioManager
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import android.util.Log

/**
 * Manages Android [LoudnessEnhancer] and API 28+ [DynamicsProcessing] limiter/pre-gain attachment
 * across ExoPlayer audio session changes and provides safe stream-volume elevation so both Adhan
 * and Quran recitation play louder and cleaner without harsh clipping.
 */
class ManagedLoudnessController {
  private var enhancer: LoudnessEnhancer? = null
  private var dynamicsProcessing: DynamicsProcessing? = null
  private var boundSessionId: Int = 0

  @Synchronized
  fun update(audioSessionId: Int, enabled: Boolean, gainMb: Int) {
    if (audioSessionId <= 0) return
    val clampedGain = gainMb.coerceIn(0, 2000)

    if (boundSessionId != audioSessionId) {
      release()
      runCatching {
        enhancer = LoudnessEnhancer(audioSessionId).apply {
          setTargetGain(if (enabled) clampedGain else 0)
          this.enabled = enabled && clampedGain > 0
        }
        boundSessionId = audioSessionId
      }.onFailure { err ->
        Log.w(TAG, "LoudnessEnhancer init failed for session $audioSessionId: ${err.message}")
        enhancer = null
        boundSessionId = 0
      }

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && boundSessionId == audioSessionId) {
        initOrUpdateDynamicsProcessing(audioSessionId, enabled, clampedGain)
      }
      return
    }

    runCatching {
      enhancer?.setTargetGain(if (enabled) clampedGain else 0)
      enhancer?.enabled = enabled && clampedGain > 0
    }.onFailure { err ->
      Log.w(TAG, "LoudnessEnhancer update failed: ${err.message}")
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      initOrUpdateDynamicsProcessing(audioSessionId, enabled, clampedGain)
    }
  }

  private fun initOrUpdateDynamicsProcessing(audioSessionId: Int, enabled: Boolean, gainMb: Int) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
    runCatching {
      val dp = dynamicsProcessing ?: run {
        val cfg = DynamicsProcessing.Config.Builder(
          DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
          2,
          false, 0,
          false, 0,
          false, 0,
          true
        ).build()
        DynamicsProcessing(0, audioSessionId, cfg).also { dynamicsProcessing = it }
      }
      // Convert mB (0..2000) to a smooth pre-gain in dB (0..+6 dB) paired with a -1.0 dBFS limiter
      val extraDb = if (enabled && gainMb > 0) ((gainMb / 2000f) * 6.0f).coerceIn(0f, 6.0f) else 0f
      val postDb = if (enabled && gainMb > 0) 2.0f else 0f
      dp.setInputGainAllChannelsTo(extraDb)
      val limiter = DynamicsProcessing.Limiter(
        true,
        enabled && gainMb > 0,
        0,
        1.0f,
        60.0f,
        4.0f,
        -1.0f,
        postDb
      )
      dp.setLimiterAllChannelsTo(limiter)
      dp.enabled = enabled && gainMb > 0
    }.onFailure { err ->
      Log.w(TAG, "DynamicsProcessing limiter unavailable on session $audioSessionId: ${err.message}")
      runCatching { dynamicsProcessing?.release() }
      dynamicsProcessing = null
    }
  }

  @Synchronized
  fun release() {
    runCatching {
      enhancer?.enabled = false
      enhancer?.release()
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      runCatching {
        dynamicsProcessing?.enabled = false
        dynamicsProcessing?.release()
      }
    }
    enhancer = null
    dynamicsProcessing = null
    boundSessionId = 0
  }

  companion object {
    private const val TAG = "AudioLoudnessHelper"

    fun ensureMinimumStreamVolume(
      context: Context,
      streamType: Int,
      minFraction: Float
    ) {
      runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val maxVol = am.getStreamMaxVolume(streamType)
        if (maxVol <= 0) return
        val curVol = am.getStreamVolume(streamType)
        val targetVol = (maxVol * minFraction.coerceIn(0.1f, 1.0f)).toInt().coerceIn(1, maxVol)
        if (curVol < targetVol) {
          am.setStreamVolume(streamType, targetVol, 0)
        }
      }.onFailure { err ->
        Log.w(TAG, "Could not adjust stream $streamType volume: ${err.message}")
      }
    }
  }
}
