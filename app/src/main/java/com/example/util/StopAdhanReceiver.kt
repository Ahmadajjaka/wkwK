package com.example.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat

/**
 * Stops playing Adhan audio, dismisses the prayer notification, and closes full-screen Adhan UI
 * when the user taps "إيقاف الأذان".
 */
class StopAdhanReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    AdhanAudioPlayer.stop()
    runCatching {
      context.stopService(Intent(context, AdhanForegroundService::class.java))
    }
    val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
    if (notifId != -1) {
      NotificationManagerCompat.from(context).cancel(notifId)
    }
    runCatching {
      context.sendBroadcast(
        Intent(AdhanForegroundService.ACTION_ADHAN_STOPPED_UI).setPackage(context.packageName)
      )
    }
  }

  companion object {
    const val ACTION_STOP_ADHAN = "com.example.action.STOP_ADHAN"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
  }
}
