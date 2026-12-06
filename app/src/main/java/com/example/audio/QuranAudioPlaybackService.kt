package com.example.audio

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.R
import com.example.data.local.MamoDatabase
import com.example.data.local.UserPreferencesStore
import com.example.data.model.DownloadStatus
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * Core Media3 ExoPlayer background playback service for MAMO ISLAM.
 * Handles multi-reciter streaming & offline playback, audio focus, wake locks,
 * media notification controls, lock-screen metadata, and playback resumption.
 */
class QuranAudioPlaybackService : MediaSessionService() {

  private var mediaSession: MediaSession? = null
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val loudnessController = ManagedLoudnessController()
  @Volatile private var highVolumeBoostEnabled: Boolean = true
  @Volatile private var audioBoostGainMb: Int = 1500

  @OptIn(UnstableApi::class)
  override fun onCreate() {
    super.onCreate()

    ensurePlaybackNotificationChannel()

    val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
      .setChannelId(MEDIA_CHANNEL_ID)
      .setChannelName(R.string.media_playback_channel_name)
      .setNotificationId(MEDIA_NOTIFICATION_ID)
      .build()
      .apply {
        setSmallIcon(R.drawable.ic_mamo_notification)
      }
    setMediaNotificationProvider(notificationProvider)

    val audioAttributes = AudioAttributes.Builder()
      .setUsage(C.USAGE_MEDIA)
      .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
      .build()

    val player = ExoPlayer.Builder(this)
      .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
      .setHandleAudioBecomingNoisy(true)
      .setWakeMode(C.WAKE_MODE_NETWORK)
      .build()
    player.volume = 1.0f

    serviceScope.launch {
      UserPreferencesStore(applicationContext).settingsFlow.collect { prefs ->
        highVolumeBoostEnabled = prefs.highVolumeBoostEnabled
        audioBoostGainMb = prefs.audioBoostGainMb
        withContext(Dispatchers.Main) {
          val sessionId = player.audioSessionId
          if (sessionId > 0) {
            loudnessController.update(sessionId, highVolumeBoostEnabled, audioBoostGainMb)
          }
        }
      }
    }

    player.addListener(object : Player.Listener {
      override fun onAudioSessionIdChanged(audioSessionId: Int) {
        loudnessController.update(audioSessionId, highVolumeBoostEnabled, audioBoostGainMb)
      }

      override fun onIsPlayingChanged(isPlaying: Boolean) {
        if (isPlaying) {
          player.volume = 1.0f
          loudnessController.update(player.audioSessionId, highVolumeBoostEnabled, audioBoostGainMb)
        } else {
          persistCurrentPosition(player)
        }
      }

      override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        persistCurrentPosition(player)
      }

      override fun onPlaybackStateChanged(playbackState: Int) {
        if (playbackState == Player.STATE_READY) {
          loudnessController.update(player.audioSessionId, highVolumeBoostEnabled, audioBoostGainMb)
        }
        if (playbackState == Player.STATE_ENDED) {
          persistCurrentPosition(player)
        }
      }

      override fun onPlayerError(error: PlaybackException) {
        Log.e(TAG, "ExoPlayer playback error (${error.errorCodeName}): ${error.message}", error)
        persistCurrentPosition(player)
      }
    })

    val launchIntent = PendingIntent.getActivity(
      this,
      0,
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      },
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    mediaSession = MediaSession.Builder(this, player)
      .setSessionActivity(launchIntent)
      .setCallback(object : MediaSession.Callback {
        override fun onPlaybackResumption(
          mediaSession: MediaSession,
          controller: MediaSession.ControllerInfo,
          isForPlayback: Boolean
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
          val future = SettableFuture.create<MediaSession.MediaItemsWithStartPosition>()
          serviceScope.launch {
            try {
              val prefs = UserPreferencesStore(applicationContext).settingsFlow.first()
              val db = MamoDatabase.getInstance(applicationContext)
              val localEntity = db.audioDownloadDao().getDownload(prefs.lastAudioReciterId, prefs.lastAudioSurah)
              val localFile = localEntity?.takeIf { it.status == DownloadStatus.COMPLETED.name }
                ?.let { File(it.localPath) }
                ?.takeIf { it.exists() && it.length() > 1024L }

              val reciter = db.quranCacheDao().getCachedReciters()
                .firstOrNull { it.id == prefs.lastAudioReciterId }
              val surah = db.quranCacheDao().getSurahs()
                .firstOrNull { it.number == prefs.lastAudioSurah }

              val resolvedUri = when {
                localFile != null -> Uri.fromFile(localFile)
                reciter != null && reciter.serverBaseUrl.startsWith("https://") -> {
                  val base = if (reciter.serverBaseUrl.endsWith("/")) reciter.serverBaseUrl else "${reciter.serverBaseUrl}/"
                  val padded = String.format(Locale.US, "%03d", prefs.lastAudioSurah.coerceIn(1, 114))
                  Uri.parse("${base}${padded}.mp3")
                }
                else -> null
              }

              if (resolvedUri != null) {
                val item = MediaItem.Builder()
                  .setMediaId("${prefs.lastAudioReciterId}:${prefs.lastAudioSurah}")
                  .setUri(resolvedUri)
                  .setMediaMetadata(
                    MediaMetadata.Builder()
                      .setTitle(surah?.nameAr ?: "سورة رقم ${prefs.lastAudioSurah}")
                      .setArtist(reciter?.nameAr ?: "MAMO ISLAM")
                      .setAlbumTitle(reciter?.riwayah ?: "القرآن الكريم")
                      .build()
                  )
                  .build()
                future.set(
                  MediaSession.MediaItemsWithStartPosition(
                    listOf(item),
                    0,
                    prefs.lastAudioPositionMs
                  )
                )
              } else {
                future.setException(IllegalStateException("No resumable Quran audio source cached yet."))
              }
            } catch (e: Exception) {
              future.setException(e)
            }
          }
          return future
        }
      })
      .build()
  }

  private fun persistCurrentPosition(player: Player) {
    val currentId = player.currentMediaItem?.mediaId ?: return
    val parts = currentId.split(":")
    if (parts.size < 2) return
    val reciterId = parts[0]
    val surah = parts[1].toIntOrNull() ?: return
    val pos = player.currentPosition.coerceAtLeast(0L)
    serviceScope.launch {
      UserPreferencesStore(applicationContext).updateLastAudioPosition(reciterId, surah, pos)
    }
  }

  override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

  override fun onTaskRemoved(rootIntent: Intent?) {
    val player = mediaSession?.player
    if (player != null) {
      persistCurrentPosition(player)
      if (!player.playWhenReady || player.mediaItemCount == 0 || player.playbackState == Player.STATE_ENDED) {
        stopSelf()
      }
    }
    super.onTaskRemoved(rootIntent)
  }

  private fun ensurePlaybackNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      if (mgr.getNotificationChannel(MEDIA_CHANNEL_ID) == null) {
        val channel = NotificationChannel(
          MEDIA_CHANNEL_ID,
          getString(R.string.media_playback_channel_name),
          NotificationManager.IMPORTANCE_LOW
        ).apply {
          description = getString(R.string.media_playback_channel_desc)
          setShowBadge(false)
        }
        mgr.createNotificationChannel(channel)
      }
    }
  }

  override fun onDestroy() {
    loudnessController.release()
    mediaSession?.run {
      persistCurrentPosition(player)
      player.release()
      release()
      mediaSession = null
    }
    serviceScope.cancel()
    super.onDestroy()
  }

  companion object {
    private const val TAG = "QuranAudioService"
    private const val MEDIA_CHANNEL_ID = "mamo_quran_playback_channel"
    private const val MEDIA_NOTIFICATION_ID = 1001
  }
}
