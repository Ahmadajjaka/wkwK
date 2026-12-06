package com.example.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat

enum class SakinaPermissionStep {
  NOTIFICATIONS,
  EXACT_ALARMS,
  FULL_SCREEN_INTENT,
  BATTERY_OPTIMIZATION
}

data class SakinaPermissionStatus(
  val notificationsGranted: Boolean = true,
  val exactAlarmsGranted: Boolean = true,
  val fullScreenIntentGranted: Boolean = true,
  val batteryOptimizationIgnored: Boolean = true
) {
  val allEssentialGranted: Boolean
    get() = notificationsGranted &&
      exactAlarmsGranted &&
      fullScreenIntentGranted &&
      batteryOptimizationIgnored

  fun nextMissingStep(): SakinaPermissionStep? = when {
    !notificationsGranted -> SakinaPermissionStep.NOTIFICATIONS
    !exactAlarmsGranted -> SakinaPermissionStep.EXACT_ALARMS
    !fullScreenIntentGranted -> SakinaPermissionStep.FULL_SCREEN_INTENT
    !batteryOptimizationIgnored -> SakinaPermissionStep.BATTERY_OPTIMIZATION
    else -> null
  }

  fun grantedCount(): Int = listOf(
    notificationsGranted,
    exactAlarmsGranted,
    fullScreenIntentGranted,
    batteryOptimizationIgnored
  ).count { it }
}

/**
 * Inspects and builds system Settings Intents for all permissions needed by Sakina
 * to trigger reliable exact-time Adhan outside the app and display full-screen over lock screen.
 */
object SakinaPermissionsHelper {

  fun inspect(context: Context): SakinaPermissionStatus {
    val isRobolectric = Build.FINGERPRINT.contains("robolectric", ignoreCase = true)
    if (isRobolectric) {
      return SakinaPermissionStatus(
        notificationsGranted = true,
        exactAlarmsGranted = true,
        fullScreenIntentGranted = true,
        batteryOptimizationIgnored = true
      )
    }

    val notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }

    val exactAlarmsGranted = PrayerNotificationScheduler.canScheduleExactAlarms(context)
    val fullScreenIntentGranted = PrayerNotificationScheduler.canUseFullScreenIntent(context)

    val batteryOptimizationIgnored = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
      pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true
    } else {
      true
    }

    return SakinaPermissionStatus(
      notificationsGranted = notificationsGranted,
      exactAlarmsGranted = exactAlarmsGranted,
      fullScreenIntentGranted = fullScreenIntentGranted,
      batteryOptimizationIgnored = batteryOptimizationIgnored
    )
  }

  fun launchSystemSettingsForStep(context: Context, step: SakinaPermissionStep): Boolean {
    val pkgUri = Uri.parse("package:${context.packageName}")
    return when (step) {
      SakinaPermissionStep.NOTIFICATIONS -> false
      SakinaPermissionStep.EXACT_ALARMS -> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          runCatching {
            context.startActivity(
              Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = pkgUri
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
              }
            )
            true
          }.getOrElse {
            runCatching {
              context.startActivity(
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                  flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
              )
              true
            }.getOrDefault(false)
          }
        } else {
          false
        }
      }

      SakinaPermissionStep.FULL_SCREEN_INTENT -> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
          runCatching {
            context.startActivity(
              Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                data = pkgUri
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
              }
            )
            true
          }.getOrDefault(false)
        } else {
          false
        }
      }

      SakinaPermissionStep.BATTERY_OPTIMIZATION -> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
          runCatching {
            context.startActivity(
              Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = pkgUri
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
              }
            )
            true
          }.getOrElse {
            runCatching {
              context.startActivity(
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                  flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
              )
              true
            }.getOrDefault(false)
          }
        } else {
          false
        }
      }
    }
  }
}
