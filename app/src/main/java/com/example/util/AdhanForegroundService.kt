package com.example.util

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import com.example.AdhanAlertActivity
import com.example.data.local.UserPreferencesStore
import com.example.data.model.AdhanSoundOption
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Dedicated Foreground Service (mediaPlayback) so full Adhan audio plays reliably
 * when triggered by exact prayer alarms or WorkManager even while the app is closed
 * or the screen is off, paired with full-screen AdhanAlertActivity launch support.
 */
class AdhanForegroundService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var serviceWakeLock: PowerManager.WakeLock? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP_ADHAN_SERVICE) {
      AdhanAudioPlayer.stop()
      notifyAdhanStoppedUi()
      releaseWakeLock()
      ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
      stopSelf()
      return START_NOT_STICKY
    }

    acquirePlaybackWakeLock()

    val prayerName = intent?.getStringExtra(EXTRA_PRAYER_NAME)?.takeIf { it.isNotBlank() } ?: "الصلاة"
    val prayerTime = intent?.getStringExtra(EXTRA_PRAYER_TIME).orEmpty()
    val cityLabel = intent?.getStringExtra(EXTRA_CITY_LABEL).orEmpty()
    val soundId = intent?.getStringExtra(EXTRA_ADHAN_SOUND_ID) ?: AdhanSoundOption.MAKKAH.id
    val soundOption = AdhanSoundOption.fromId(soundId)

    val (notifId, notification) = PrayerNotificationScheduler.buildPrayerNotification(
      context = applicationContext,
      prayerName = prayerName,
      timeStr = prayerTime,
      cityLabel = cityLabel,
      isPreReminder = false,
      preMinutes = 0,
      adhanSound = soundOption,
      ongoingAdhan = true
    )

    val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
    } else {
      0
    }
    ServiceCompat.startForeground(this, notifId, notification, fgType)

    // Launch full-screen Adhan alert activity directly when background start privilege permits
    runCatching {
      val alertIntent = Intent(applicationContext, AdhanAlertActivity::class.java).apply {
        addFlags(
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
        putExtra(AdhanAlertActivity.EXTRA_PRAYER_NAME, prayerName)
        putExtra(AdhanAlertActivity.EXTRA_PRAYER_TIME, prayerTime)
        putExtra(AdhanAlertActivity.EXTRA_CITY_LABEL, cityLabel)
        putExtra(AdhanAlertActivity.EXTRA_ADHAN_SOUND_ID, soundId)
        putExtra(AdhanAlertActivity.EXTRA_NOTIFICATION_ID, notifId)
      }
      startActivity(alertIntent)
    }

    serviceScope.launch {
      val prefs = withTimeoutOrNull(350L) {
        runCatching { UserPreferencesStore(applicationContext).settingsFlow.first() }.getOrNull()
      }
      val boostEnabled = prefs?.highVolumeBoostEnabled ?: true
      val boostGain = (prefs?.audioBoostGainMb ?: 1400).coerceAtLeast(1400)
      AdhanAudioPlayer.playAdhan(
        context = applicationContext,
        option = soundOption,
        isPreview = false,
        highVolumeBoost = boostEnabled,
        boostGainMb = boostGain,
        onStopped = {
          notifyAdhanStoppedUi()
          releaseWakeLock()
          ServiceCompat.stopForeground(this@AdhanForegroundService, ServiceCompat.STOP_FOREGROUND_REMOVE)
          stopSelf(startId)
        }
      )
    }

    return START_NOT_STICKY
  }

  override fun onDestroy() {
    releaseWakeLock()
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun acquirePlaybackWakeLock() {
    runCatching {
      if (serviceWakeLock?.isHeld == true) return
      val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
      serviceWakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Sakina:AdhanPlaybackWakeLock").apply {
        acquire(5 * 60_000L)
      }
    }
  }

  private fun releaseWakeLock() {
    runCatching {
      if (serviceWakeLock?.isHeld == true) {
        serviceWakeLock?.release()
      }
      serviceWakeLock = null
    }
  }

  private fun notifyAdhanStoppedUi() {
    runCatching {
      sendBroadcast(
        Intent(ACTION_ADHAN_STOPPED_UI).setPackage(packageName)
      )
    }
  }

  companion object {
    const val ACTION_START_ADHAN_SERVICE = "com.example.action.START_ADHAN_SERVICE"
    const val ACTION_STOP_ADHAN_SERVICE = "com.example.action.STOP_ADHAN_SERVICE"
    const val ACTION_ADHAN_STOPPED_UI = "com.example.action.ADHAN_STOPPED_UI"
    const val EXTRA_PRAYER_KEY = "extra_prayer_key"
    const val EXTRA_PRAYER_NAME = "extra_prayer_name"
    const val EXTRA_PRAYER_TIME = "extra_prayer_time"
    const val EXTRA_CITY_LABEL = "extra_city_label"
    const val EXTRA_ADHAN_SOUND_ID = "extra_adhan_sound_id"
  }
}
