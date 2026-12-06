package com.example.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.model.AdhanSoundOption
import java.util.concurrent.TimeUnit

/**
 * Exact-alarm BroadcastReceiver for pre-prayer reminders and automatic Adhan playback
 * outside the app even under Doze / screen-off conditions.
 */
class PrayerAlarmReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    if (action != ACTION_PRE_PRAYER_ALARM && action != ACTION_PRAYER_ADHAN_ALARM) return

    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val wakeLock = runCatching {
      pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MamoIslam:PrayerAlarmWakeLock")?.apply {
        acquire(15_000L)
      }
    }.getOrNull()

    try {
      val prayerKey = intent.getStringExtra(PrayerReminderWorker.KEY_PRAYER_KEY).orEmpty()
      val prayerName = intent.getStringExtra(PrayerReminderWorker.KEY_PRAYER_NAME) ?: return
      val prayerTime = intent.getStringExtra(PrayerReminderWorker.KEY_PRAYER_TIME).orEmpty()
      val cityLabel = intent.getStringExtra(PrayerReminderWorker.KEY_CITY_LABEL).orEmpty()
      val isPreReminder = action == ACTION_PRE_PRAYER_ALARM ||
        intent.getBooleanExtra(PrayerReminderWorker.KEY_IS_PRE_REMINDER, false)
      val preMinutes = intent.getIntExtra(PrayerReminderWorker.KEY_PRE_MINUTES, 10)
      val adhanSoundId = intent.getStringExtra(PrayerReminderWorker.KEY_ADHAN_SOUND_ID)
        ?: AdhanSoundOption.MAKKAH.id
      val soundOption = AdhanSoundOption.fromId(adhanSoundId)

      val dedupSlot = "${if (isPreReminder) "pre" else "adhan"}_${prayerKey}_${prayerTime}"
      if (!PrayerNotificationScheduler.shouldFirePrayerSlotOnce(context, dedupSlot)) {
        return
      }

      if (isPreReminder) {
        PrayerNotificationScheduler.postPrayerNotification(
          context = context,
          prayerName = prayerName,
          timeStr = prayerTime,
          cityLabel = cityLabel,
          isPreReminder = true,
          preMinutes = preMinutes,
          adhanSound = soundOption
        )
      } else {
        val serviceIntent = Intent(context, AdhanForegroundService::class.java).apply {
          this.action = AdhanForegroundService.ACTION_START_ADHAN_SERVICE
          putExtra(AdhanForegroundService.EXTRA_PRAYER_KEY, prayerKey)
          putExtra(AdhanForegroundService.EXTRA_PRAYER_NAME, prayerName)
          putExtra(AdhanForegroundService.EXTRA_PRAYER_TIME, prayerTime)
          putExtra(AdhanForegroundService.EXTRA_CITY_LABEL, cityLabel)
          putExtra(AdhanForegroundService.EXTRA_ADHAN_SOUND_ID, adhanSoundId)
        }
        val started = runCatching {
          ContextCompat.startForegroundService(context, serviceIntent)
        }.isSuccess
        if (!started) {
          PrayerNotificationScheduler.postPrayerNotification(
            context = context,
            prayerName = prayerName,
            timeStr = prayerTime,
            cityLabel = cityLabel,
            isPreReminder = false,
            preMinutes = 0,
            adhanSound = soundOption
          )
          AdhanAudioPlayer.playAdhan(
            context = context,
            option = soundOption,
            isPreview = false,
            highVolumeBoost = true,
            boostGainMb = 1400
          )
        }

        if (prayerKey.isNotBlank()) {
          runCatching {
            val nextSync = OneTimeWorkRequestBuilder<DailyPrayerRescheduleWorker>()
              .setInitialDelay(2, TimeUnit.MINUTES)
              .addTag(PrayerNotificationScheduler.WORK_TAG_PRAYER_RESCHEDULE)
              .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
              "mamo_post_prayer_reschedule_$prayerKey",
              ExistingWorkPolicy.REPLACE,
              nextSync
            )
          }
        }
      }
    } finally {
      runCatching {
        if (wakeLock?.isHeld == true) wakeLock.release()
      }
    }
  }

  companion object {
    const val ACTION_PRE_PRAYER_ALARM = "com.example.action.PRE_PRAYER_ALARM"
    const val ACTION_PRAYER_ADHAN_ALARM = "com.example.action.PRAYER_ADHAN_ALARM"
  }
}
