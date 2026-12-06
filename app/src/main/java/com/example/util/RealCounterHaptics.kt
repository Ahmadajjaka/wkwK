package com.example.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Hardware vibrator utility giving the dedicated 3D Electronic Counter realistic physical click
 * and goal-completion feedback across Android devices and safely no-oping under unit tests.
 */
object RealCounterHaptics {
  enum class Intensity(val id: String, val labelAr: String, val labelEn: String, val durationMs: Long, val amplitude: Int) {
    SOFT("SOFT", "خفيف", "Soft", 16L, 120),
    REAL("REAL", "حقيقي", "Real Click", 28L, 210),
    STRONG("STRONG", "قوي", "Strong", 42L, 255);

    companion object {
      fun fromId(id: String?): Intensity = entries.firstOrNull { it.id == id } ?: REAL
    }
  }

  @Suppress("DEPRECATION")
  fun triggerTick(
    context: Context,
    enabled: Boolean = true,
    intensity: Intensity = Intensity.REAL,
    isGoalHit: Boolean = false
  ) {
    if (!enabled) return
    runCatching {
      val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
      } else {
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      }
      if (vibrator == null || !vibrator.hasVibrator()) return

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        if (isGoalHit) {
          vibrator.vibrate(
            VibrationEffect.createWaveform(
              longArrayOf(0L, 48L, 55L, 80L),
              intArrayOf(0, 220, 0, 255),
              -1
            )
          )
        } else {
          vibrator.vibrate(VibrationEffect.createOneShot(intensity.durationMs, intensity.amplitude))
        }
      } else {
        vibrator.vibrate(if (isGoalHit) 90L else intensity.durationMs)
      }
    }
  }
}
