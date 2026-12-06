package com.example.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

/**
 * Re-schedules all prayer exact alarms & WorkManager tasks automatically after device reboot,
 * clock adjustment, or time-zone change.
 */
class BootRescheduleReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    val valid = action == Intent.ACTION_BOOT_COMPLETED ||
      action == Intent.ACTION_TIME_CHANGED ||
      action == Intent.ACTION_TIMEZONE_CHANGED ||
      action == "android.intent.action.QUICKBOOT_POWERON"
    if (!valid) return

    PrayerNotificationScheduler.ensureNotificationChannel(context)
    runCatching {
      val req = OneTimeWorkRequestBuilder<DailyPrayerRescheduleWorker>()
        .addTag(PrayerNotificationScheduler.WORK_TAG_PRAYER_RESCHEDULE)
        .build()
      WorkManager.getInstance(context).enqueueUniqueWork(
        "mamo_boot_reschedule",
        ExistingWorkPolicy.REPLACE,
        req
      )
    }
  }
}
