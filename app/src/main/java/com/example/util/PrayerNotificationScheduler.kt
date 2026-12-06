package com.example.util

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes as PlatformAudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.app.AlarmManagerCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.AdhanAlertActivity
import com.example.MainActivity
import com.example.R
import com.example.audio.ManagedLoudnessController
import com.example.data.local.MamoDatabase
import com.example.data.local.UserPreferencesStore
import com.example.data.model.AdhanSoundOption
import com.example.data.model.PrayerTimesDay
import com.example.data.repository.PrayerRepository
import android.location.Geocoder
import android.location.Location
import androidx.work.WorkInfo
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.abs

class PrayerReminderWorker(
  appContext: Context,
  params: WorkerParameters
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val prayerKey = inputData.getString(KEY_PRAYER_KEY).orEmpty()
    val prayerName = inputData.getString(KEY_PRAYER_NAME) ?: return Result.success()
    val prayerTime = inputData.getString(KEY_PRAYER_TIME).orEmpty()
    val cityLabel = inputData.getString(KEY_CITY_LABEL).orEmpty()
    val isPreReminder = inputData.getBoolean(KEY_IS_PRE_REMINDER, false)
    val preMinutes = inputData.getInt(KEY_PRE_MINUTES, 0)
    val adhanSoundId = inputData.getString(KEY_ADHAN_SOUND_ID) ?: AdhanSoundOption.MAKKAH.id

    val sound = AdhanSoundOption.fromId(adhanSoundId)
    val dedupSlot = "${if (isPreReminder) "pre" else "adhan"}_${prayerKey}_${prayerTime}"
    if (!PrayerNotificationScheduler.shouldFirePrayerSlotOnce(applicationContext, dedupSlot)) {
      return Result.success()
    }

    if (isPreReminder) {
      PrayerNotificationScheduler.postPrayerNotification(
        context = applicationContext,
        prayerName = prayerName,
        timeStr = prayerTime,
        cityLabel = cityLabel,
        isPreReminder = true,
        preMinutes = preMinutes,
        adhanSound = sound
      )
    } else {
      val serviceIntent = Intent(applicationContext, AdhanForegroundService::class.java).apply {
        action = AdhanForegroundService.ACTION_START_ADHAN_SERVICE
        putExtra(AdhanForegroundService.EXTRA_PRAYER_KEY, prayerKey)
        putExtra(AdhanForegroundService.EXTRA_PRAYER_NAME, prayerName)
        putExtra(AdhanForegroundService.EXTRA_PRAYER_TIME, prayerTime)
        putExtra(AdhanForegroundService.EXTRA_CITY_LABEL, cityLabel)
        putExtra(AdhanForegroundService.EXTRA_ADHAN_SOUND_ID, adhanSoundId)
      }
      val startedService = runCatching {
        ContextCompat.startForegroundService(applicationContext, serviceIntent)
      }.isSuccess
      if (!startedService) {
        PrayerNotificationScheduler.postPrayerNotification(
          context = applicationContext,
          prayerName = prayerName,
          timeStr = prayerTime,
          cityLabel = cityLabel,
          isPreReminder = false,
          preMinutes = 0,
          adhanSound = sound
        )
        val prefs = runCatching { UserPreferencesStore(applicationContext).settingsFlow.first() }.getOrNull()
        val boostEnabled = prefs?.highVolumeBoostEnabled ?: true
        val boostGain = (prefs?.audioBoostGainMb ?: 1400).coerceAtLeast(1400)
        AdhanAudioPlayer.playAdhan(
          context = applicationContext,
          option = sound,
          isPreview = false,
          highVolumeBoost = boostEnabled,
          boostGainMb = boostGain
        )
      }
      // Queue next occurrence for this prayer cleanly via one-shot reschedule check
      if (prayerKey.isNotBlank()) {
        runCatching {
          val nextSync = OneTimeWorkRequestBuilder<DailyPrayerRescheduleWorker>()
            .setInitialDelay(2, TimeUnit.MINUTES)
            .addTag(PrayerNotificationScheduler.WORK_TAG_PRAYER_RESCHEDULE)
            .build()
          WorkManager.getInstance(applicationContext).enqueueUniqueWork(
            "mamo_post_prayer_reschedule_$prayerKey",
            ExistingWorkPolicy.REPLACE,
            nextSync
          )
        }
      }
    }
    return Result.success()
  }

  companion object {
    const val KEY_PRAYER_KEY = "prayer_key"
    const val KEY_PRAYER_NAME = "prayer_name"
    const val KEY_PRAYER_TIME = "prayer_time"
    const val KEY_CITY_LABEL = "city_label"
    const val KEY_LATITUDE = "latitude"
    const val KEY_LONGITUDE = "longitude"
    const val KEY_TIMEZONE_ID = "timezone_id"
    const val KEY_IS_PRE_REMINDER = "is_pre_reminder"
    const val KEY_PRE_MINUTES = "pre_minutes"
    const val KEY_ADHAN_SOUND_ID = "adhan_sound_id"
  }
}

/**
 * Background worker that keeps the 5 daily prayer WorkManager alerts synchronized with the user's
 * location (live GPS coordinates when permitted & enabled, or selected city coordinates + timezone).
 */
class DailyPrayerRescheduleWorker(
  appContext: Context,
  params: WorkerParameters
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val prefsStore = UserPreferencesStore(applicationContext)
    val prefs = runCatching { prefsStore.settingsFlow.first() }.getOrNull()
      ?: return Result.success()
    if (!prefs.adhanEnabled) {
      PrayerNotificationScheduler.cancelAllPrayerReminders(applicationContext)
      return Result.success()
    }

    var activeLat = prefs.latitude
    var activeLng = prefs.longitude
    var activeCity = prefs.cityName
    var activeTzId = prefs.cityTimeZoneId

    // Refresh location from GPS if user opted into GPS location tracking and permission is granted
    if (prefs.followDeviceGpsForAlerts && hasLocationPermission(applicationContext)) {
      val freshLoc = readLastKnownLocationSafely(applicationContext)
      if (freshLoc != null) {
        val movedSignificantly =
          abs(freshLoc.latitude - activeLat) >= 0.03 || abs(freshLoc.longitude - activeLng) >= 0.03
        activeLat = freshLoc.latitude
        activeLng = freshLoc.longitude
        activeTzId = TimeZone.getDefault().id
        if (movedSignificantly || activeCity.isBlank()) {
          val geocodedCity = withContext(Dispatchers.IO) {
            runCatching {
              @Suppress("DEPRECATION")
              Geocoder(applicationContext, Locale("ar"))
                .getFromLocation(activeLat, activeLng, 1)
                ?.firstOrNull()?.let { addr ->
                  addr.locality ?: addr.adminArea ?: addr.countryName
                }
            }.getOrNull()
          }
          if (!geocodedCity.isNullOrBlank()) {
            activeCity = geocodedCity
          }
          runCatching {
            prefsStore.updateLocation(
              city = activeCity,
              country = prefs.countryName,
              lat = activeLat,
              lng = activeLng,
              timeZoneId = activeTzId,
              followDeviceGps = true
            )
          }
        }
      }
    }

    val db = MamoDatabase.getInstance(applicationContext)
    val repo = PrayerRepository(db.prayerCacheDao())
    val todayDay = repo.getPrayerTimesForDayOffset(
      latitude = activeLat,
      longitude = activeLng,
      cityLabel = activeCity,
      method = prefs.prayerMethod,
      school = prefs.prayerSchool,
      timeZoneId = activeTzId,
      dayOffset = 0
    )
    val tomorrowDay = repo.getPrayerTimesForDayOffset(
      latitude = activeLat,
      longitude = activeLng,
      cityLabel = activeCity,
      method = prefs.prayerMethod,
      school = prefs.prayerSchool,
      timeZoneId = activeTzId,
      dayOffset = 1
    )
    val dayAfterTomorrowDay = repo.getPrayerTimesForDayOffset(
      latitude = activeLat,
      longitude = activeLng,
      cityLabel = activeCity,
      method = prefs.prayerMethod,
      school = prefs.prayerSchool,
      timeZoneId = activeTzId,
      dayOffset = 2
    )
    val resolvedTz = MamoTimeZoneHelper.resolveTimeZone(activeTzId)
    PrayerNotificationScheduler.scheduleDailyPrayerReminders(
      context = applicationContext,
      day = todayDay,
      tomorrowDay = tomorrowDay,
      dayAfterTomorrow = dayAfterTomorrowDay,
      enabled = prefs.adhanEnabled,
      enabledPrayerKeys = prefs.enabledPrayerKeys(),
      preReminderMinutes = prefs.prePrayerReminderMinutes,
      adhanSound = AdhanSoundOption.fromId(prefs.adhanReciterKey),
      timeZone = resolvedTz,
      latitude = activeLat,
      longitude = activeLng,
      schedulePeriodicRefresh = false,
      use12HourFormat = prefs.use12HourTime,
      isArabic = prefs.languageCode == "ar"
    )
    return Result.success()
  }

  private fun hasLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED
    return fine || coarse
  }

  @Suppress("MissingPermission")
  private suspend fun readLastKnownLocationSafely(context: Context): Location? =
    withTimeoutOrNull(3_000L) {
      suspendCancellableCoroutine { cont ->
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.lastLocation
          .addOnSuccessListener { loc ->
            if (loc != null) {
              if (cont.isActive) cont.resume(loc)
            } else {
              client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                .addOnSuccessListener { fresh -> if (cont.isActive) cont.resume(fresh) }
                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
            }
          }
          .addOnFailureListener {
            if (cont.isActive) cont.resume(null)
          }
      }
    }
}

class DailyQuranReminderWorker(
  appContext: Context,
  params: WorkerParameters
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    PrayerNotificationScheduler.postDailyReadingReminder(applicationContext)
    return Result.success()
  }
}

/**
 * Reliable Adhan audio manager with:
 * - Local cached MP3 playback (`filesDir/adhan_cache/<id>.mp3`) for 100% offline Adhan
 * - Proactive multi-Adhan background prefetching (Makkah, Madinah, Alafasy, Abdul Basit)
 * - Fast offline network detection so uncached offline triggers jump straight to local Adhan chime
 * - Multi-mirror HTTPS fallback streaming & automatic background caching
 * - Bundled offline WAV chime fallback (`R.raw.adhan_offline_chime`) + Alarm Ringtone fallback
 * - Hardware stream elevation + [ManagedLoudnessController] (`LoudnessEnhancer`) for high volume
 */
object AdhanAudioPlayer {
  private const val TAG = "AdhanAudioPlayer"
  @Volatile
  private var activePlayer: ExoPlayer? = null
  private val loudnessController = ManagedLoudnessController()
  private val mainHandler = Handler(Looper.getMainLooper())
  private val cacheScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val httpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(25, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(true)
      .build()
  }

  fun isNetworkAvailable(context: Context): Boolean = runCatching {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
      ?: return@runCatching true
    val network = cm.activeNetwork ?: return@runCatching false
    val caps = cm.getNetworkCapabilities(network) ?: return@runCatching false
    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
  }.getOrDefault(true)

  fun isAdhanCachedLocally(context: Context, optionId: String): Boolean {
    if (optionId == AdhanSoundOption.SYSTEM_GENTLE.id) return true
    val f = cachedAdhanFile(context.applicationContext, optionId)
    return f.exists() && f.length() > 16_384L
  }

  fun cachedRemoteAdhanCount(context: Context): Int =
    AdhanSoundOption.entries.count {
      it.fallbackAudioUrls.isNotEmpty() && isAdhanCachedLocally(context, it.id)
    }

  suspend fun prefetchAdhansForOffline(
    context: Context,
    priorityOption: AdhanSoundOption? = null
  ): Int = withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    if (!isNetworkAvailable(appCtx)) return@withContext cachedRemoteAdhanCount(appCtx)
    val ordered = buildList {
      if (priorityOption != null) add(priorityOption)
      addAll(AdhanSoundOption.entries.filter { it != priorityOption })
    }
    ordered.forEach { option ->
      if (option.fallbackAudioUrls.isEmpty()) return@forEach
      if (isAdhanCachedLocally(appCtx, option.id)) return@forEach
      for (url in option.fallbackAudioUrls) {
        if (downloadToCacheSync(appCtx, option.id, url)) {
          break
        }
      }
    }
    cachedRemoteAdhanCount(appCtx)
  }

  fun playAdhan(
    context: Context,
    option: AdhanSoundOption,
    isPreview: Boolean = true,
    highVolumeBoost: Boolean = true,
    boostGainMb: Int = 1500,
    onStatus: ((String) -> Unit)? = null,
    onStopped: (() -> Unit)? = null
  ) {
    val appCtx = context.applicationContext
    val effectiveGain = if (highVolumeBoost) boostGainMb.coerceAtLeast(1400) else 0

    // Elevate output stream volume so Adhan is clearly audible even if system slider was low
    if (highVolumeBoost) {
      val stream = if (isPreview) AudioManager.STREAM_MUSIC else AudioManager.STREAM_ALARM
      ManagedLoudnessController.ensureMinimumStreamVolume(appCtx, stream, 0.92f)
    }

    val cachedFile = cachedAdhanFile(appCtx, option.id)
    val hasLocalFile = cachedFile.exists() && cachedFile.length() > 16_384L
    val online = isNetworkAvailable(appCtx)

    val candidates = buildList {
      if (hasLocalFile) {
        add(Uri.fromFile(cachedFile))
      }
      if (online) {
        option.fallbackAudioUrls.forEach { add(Uri.parse(it)) }
      }
      add(localChimeUri(appCtx))
    }

    mainHandler.post {
      stopInternal()
      playCandidateAtIndex(
        context = appCtx,
        option = option,
        candidates = candidates,
        index = 0,
        isPreview = isPreview,
        highVolumeBoost = highVolumeBoost,
        boostGainMb = effectiveGain,
        onStatus = onStatus,
        onStopped = onStopped
      )
    }
  }

  private fun playCandidateAtIndex(
    context: Context,
    option: AdhanSoundOption,
    candidates: List<Uri>,
    index: Int,
    isPreview: Boolean,
    highVolumeBoost: Boolean,
    boostGainMb: Int,
    onStatus: ((String) -> Unit)?,
    onStopped: (() -> Unit)?
  ) {
    if (index >= candidates.size) {
      playSystemFallbackTone(context)
      onStatus?.invoke("تم تشغيل نغمة التنبيه المحلية من النظام بصوت عالٍ.")
      onStopped?.invoke()
      return
    }

    val uri = candidates[index]
    val isLocalChime = uri.scheme == ContentResolver.SCHEME_ANDROID_RESOURCE
    val isCachedMp3 = uri.scheme == "file"

    runCatching {
      val attrs = AudioAttributes.Builder()
        .setUsage(if (isPreview) C.USAGE_MEDIA else C.USAGE_ALARM)
        .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
        .build()

      val player = ExoPlayer.Builder(context)
        .setAudioAttributes(attrs, true)
        .build()
      player.volume = 1.0f

      player.addListener(object : Player.Listener {
        override fun onAudioSessionIdChanged(audioSessionId: Int) {
          loudnessController.update(audioSessionId, highVolumeBoost, boostGainMb)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
          if (playbackState == Player.STATE_READY) {
            loudnessController.update(player.audioSessionId, highVolumeBoost, boostGainMb)
            val statusText = when {
              isLocalChime && option.fallbackAudioUrls.isNotEmpty() ->
                "وضع عدم الاتصال — تم تشغيل منبه الأذان المحلي بصوت عالٍ"
              isCachedMp3 ->
                "جاري تشغيل ${option.labelAr} (محفوظ بدون إنترنت • صوت عالٍ)"
              else ->
                "جاري تشغيل ${option.labelAr} بصوت عالٍ..."
            }
            onStatus?.invoke(statusText)
            if (uri.scheme == "https" && !isAdhanCachedLocally(context, option.id)) {
              cacheAdhanInBackground(context, option.id, uri.toString())
            }
          } else if (playbackState == Player.STATE_ENDED) {
            stopInternal()
            onStopped?.invoke()
          }
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
          Log.w(TAG, "Adhan source failed ($uri): ${error.errorCodeName} ${error.message}")
          stopInternal()
          playCandidateAtIndex(
            context = context,
            option = option,
            candidates = candidates,
            index = index + 1,
            isPreview = isPreview,
            highVolumeBoost = highVolumeBoost,
            boostGainMb = boostGainMb,
            onStatus = onStatus,
            onStopped = onStopped
          )
        }
      })

      player.setMediaItem(MediaItem.fromUri(uri))
      player.prepare()
      player.play()
      activePlayer = player
    }.onFailure { err ->
      Log.w(TAG, "Adhan ExoPlayer setup failed for $uri: ${err.message}")
      stopInternal()
      playCandidateAtIndex(
        context = context,
        option = option,
        candidates = candidates,
        index = index + 1,
        isPreview = isPreview,
        highVolumeBoost = highVolumeBoost,
        boostGainMb = boostGainMb,
        onStatus = onStatus,
        onStopped = onStopped
      )
    }
  }

  private fun cacheAdhanInBackground(context: Context, optionId: String, remoteUrl: String) {
    cacheScope.launch {
      downloadToCacheSync(context, optionId, remoteUrl)
    }
  }

  private fun downloadToCacheSync(context: Context, optionId: String, remoteUrl: String): Boolean {
    return runCatching {
      val target = cachedAdhanFile(context, optionId)
      target.parentFile?.mkdirs()
      val temp = File(target.parentFile, "$optionId.tmp")
      val req = Request.Builder()
        .url(remoteUrl)
        .header("User-Agent", "MamoIslamAndroid/1.0")
        .build()
      httpClient.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return@use false
        val body = resp.body ?: return@use false
        temp.outputStream().use { out ->
          body.byteStream().copyTo(out)
        }
        if (temp.length() > 16_384L) {
          temp.renameTo(target)
          true
        } else {
          temp.delete()
          false
        }
      }
    }.getOrElse { err ->
      Log.w(TAG, "Adhan background cache skipped ($optionId): ${err.message}")
      false
    }
  }

  private fun cachedAdhanFile(context: Context, optionId: String): File =
    File(File(context.filesDir, "adhan_cache"), "$optionId.mp3")

  private fun localChimeUri(context: Context): Uri =
    Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${R.raw.adhan_offline_chime}")

  fun stop() {
    mainHandler.post {
      stopInternal()
    }
  }

  private fun stopInternal() {
    loudnessController.release()
    activePlayer?.run {
      runCatching {
        stop()
        release()
      }
    }
    activePlayer = null
  }

  private fun playSystemFallbackTone(context: Context) {
    runCatching {
      val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
      RingtoneManager.getRingtone(context.applicationContext, uri)?.play()
    }
  }
}

data class PrayerOccurrence(
  val delayMillis: Long,
  val triggerAtMillis: Long,
  val rawTime24: String,
  val displayTime: String
)

data class ScheduledPrayerWorkSummary(
  val activeAdhanCount: Int = 0,
  val scheduledPrayerKeys: Set<String> = emptySet(),
  val activePreReminderCount: Int = 0,
  val totalScheduledSlots48h: Int = 0,
  val horizonHours: Int = 48
)

object PrayerNotificationScheduler {
  const val CHANNEL_ID = "mamo_prayer_adhan_v2"
  const val PRE_PRAYER_CHANNEL_ID = "mamo_pre_prayer_reminder_v1"
  const val QURAN_REMINDER_CHANNEL_ID = "mamo_daily_quran_reminder"
  const val ADMIN_ANNOUNCEMENT_CHANNEL_ID = "mamo_admin_announcements_v1"
  const val WORK_TAG_PRAYER_SCHEDULED = "mamo_prayer_scheduled_work"
  const val WORK_TAG_PRAYER_ADHAN = "mamo_prayer_adhan_work"
  const val WORK_TAG_PRAYER_PRE = "mamo_prayer_pre_work"
  const val WORK_TAG_PRAYER_48H = "mamo_prayer_48h_horizon_work"
  const val WORK_TAG_PRAYER_48H_ADHAN = "mamo_prayer_48h_adhan_work"
  const val WORK_TAG_PRAYER_48H_PRE = "mamo_prayer_48h_pre_work"
  const val WORK_TAG_PRAYER_RESCHEDULE = "mamo_prayer_reschedule_work"
  private const val DAILY_QURAN_WORK_NAME = "mamo_daily_quran_reading_reminder"
  const val DAILY_PRAYER_RESCHEDULE_WORK = "mamo_daily_prayer_reschedule"
  private const val DEDUP_PREFS_NAME = "mamo_prayer_dedup_prefs"
  private const val DEDUP_WINDOW_MS = 300_000L

  val FIVE_DAILY_PRAYER_KEYS = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")

  fun prayerAlertTag(prayerKey: String): String = "prayer_alert_$prayerKey"

  fun alarmRequestCode(prayerKey: String, isPreReminder: Boolean): Int {
    val idx = FIVE_DAILY_PRAYER_KEYS.indexOf(prayerKey).coerceAtLeast(0)
    return 3100 + idx * 2 + if (isPreReminder) 1 else 0
  }

  fun alarmRequestCodeHorizon(prayerKey: String, isPreReminder: Boolean): Int {
    val idx = FIVE_DAILY_PRAYER_KEYS.indexOf(prayerKey).coerceAtLeast(0)
    return 3200 + idx * 2 + if (isPreReminder) 1 else 0
  }

  fun canScheduleExactAlarms(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
    return am.canScheduleExactAlarms()
  }

  fun canUseFullScreenIntent(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return true
    return nm.canUseFullScreenIntent()
  }

  @Synchronized
  fun shouldFirePrayerSlotOnce(
    context: Context,
    slotKey: String,
    nowMillis: Long = System.currentTimeMillis()
  ): Boolean {
    val prefs = context.applicationContext.getSharedPreferences(DEDUP_PREFS_NAME, Context.MODE_PRIVATE)
    val lastFired = prefs.getLong(slotKey, 0L)
    if (lastFired > 0L && (nowMillis - lastFired) in 0L..DEDUP_WINDOW_MS) {
      return false
    }
    prefs.edit().putLong(slotKey, nowMillis).commit()
    return true
  }

  fun ensureNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val alarmSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
      val notifSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
      val channelAudioAttrs = PlatformAudioAttributes.Builder()
        .setUsage(PlatformAudioAttributes.USAGE_ALARM)
        .setContentType(PlatformAudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
      val prayerChannel = NotificationChannel(
        CHANNEL_ID,
        "تنبيهات مواقيت الصلاة والأذان",
        NotificationManager.IMPORTANCE_HIGH
      ).apply {
        description = "إشعارات مواقيت الصلاة والأذان بصوت عالٍ وعلى شاشة القفل في تطبيق سَكِينَة"
        setSound(alarmSoundUri, channelAudioAttrs)
        enableVibration(true)
        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
      }
      val preChannel = NotificationChannel(
        PRE_PRAYER_CHANNEL_ID,
        "تذكير ما قبل الصلاة",
        NotificationManager.IMPORTANCE_HIGH
      ).apply {
        description = "تنبيه مسبق قبل دخول وقت الصلاة للاستعداد والوضوء"
        setSound(notifSoundUri, PlatformAudioAttributes.Builder().setUsage(PlatformAudioAttributes.USAGE_NOTIFICATION).build())
        enableVibration(true)
        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
      }
      val quranChannel = NotificationChannel(
        QURAN_REMINDER_CHANNEL_ID,
        "تذكير الورد اليومي للقرآن الكريم",
        NotificationManager.IMPORTANCE_DEFAULT
      ).apply {
        description = "تذكير يومي لقراءة الورد القرآني ومتابعة الختمة"
      }
      val adminChannel = NotificationChannel(
        ADMIN_ANNOUNCEMENT_CHANNEL_ID,
        "إشعارات وتنبيهات إدارة التطبيق",
        NotificationManager.IMPORTANCE_HIGH
      ).apply {
        description = "إعلانات وتحديثات وإشعارات تطبيق سَكِينَة للمستخدمين"
        setSound(notifSoundUri, PlatformAudioAttributes.Builder().setUsage(PlatformAudioAttributes.USAGE_NOTIFICATION).build())
        enableVibration(true)
        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
      }
      manager.createNotificationChannel(prayerChannel)
      manager.createNotificationChannel(preChannel)
      manager.createNotificationChannel(quranChannel)
      manager.createNotificationChannel(adminChannel)
    }
  }

  fun computeDelayMillis(
    timeStr: String,
    offsetMinutes: Int = 0,
    nowMillis: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault(),
    rollToNextDayIfPassed: Boolean = false
  ): Long? {
    val parts = timeStr.split(":")
    val hh = parts.getOrNull(0)?.toIntOrNull() ?: return null
    val mm = parts.getOrNull(1)?.toIntOrNull() ?: return null
    val cal = Calendar.getInstance(timeZone).apply {
      timeInMillis = nowMillis
      set(Calendar.HOUR_OF_DAY, hh)
      set(Calendar.MINUTE, mm)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
      add(Calendar.MINUTE, -offsetMinutes)
    }
    if (rollToNextDayIfPassed && cal.timeInMillis - nowMillis <= 10_000L) {
      cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    return cal.timeInMillis - nowMillis
  }

  /**
   * Computes the target delay & effective time string for today's prayer or, if it already passed,
   * for tomorrow's prayer time so all 5 daily prayers stay continuously queued in WorkManager.
   */
  fun computeNextOccurrence(
    todayTimeStr: String,
    tomorrowTimeStr: String? = null,
    offsetMinutes: Int = 0,
    nowMillis: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault()
  ): Pair<Long, String>? {
    val todayDelay = computeDelayMillis(
      timeStr = todayTimeStr,
      offsetMinutes = offsetMinutes,
      nowMillis = nowMillis,
      timeZone = timeZone,
      rollToNextDayIfPassed = false
    ) ?: return null
    if (todayDelay > 10_000L) {
      return todayDelay to todayTimeStr
    }
    val effectiveTomorrowTime = tomorrowTimeStr ?: todayTimeStr
    val parts = effectiveTomorrowTime.split(":")
    val hh = parts.getOrNull(0)?.toIntOrNull() ?: return null
    val mm = parts.getOrNull(1)?.toIntOrNull() ?: return null
    val tomorrowCal = Calendar.getInstance(timeZone).apply {
      timeInMillis = nowMillis
      add(Calendar.DAY_OF_YEAR, 1)
      set(Calendar.HOUR_OF_DAY, hh)
      set(Calendar.MINUTE, mm)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
      add(Calendar.MINUTE, -offsetMinutes)
    }
    val delay = tomorrowCal.timeInMillis - nowMillis
    return if (delay > 10_000L) delay to effectiveTomorrowTime else null
  }

  /**
   * Computes all future trigger occurrences within a rolling [horizonHours] window (default 48h)
   * strictly anchored to the city's resolved [timeZone] so times never drift across local TZ.
   */
  fun computeOccurrencesWithinHorizon(
    todayTimeStr: String,
    tomorrowTimeStr: String? = null,
    dayAfterTomorrowTimeStr: String? = null,
    offsetMinutes: Int = 0,
    nowMillis: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault(),
    horizonHours: Int = 48,
    use12HourFormat: Boolean = true,
    isArabic: Boolean = true
  ): List<PrayerOccurrence> {
    val horizonMs = horizonHours.coerceAtLeast(24) * 3_600_000L
    val timesByDayOffset = listOf(
      todayTimeStr,
      tomorrowTimeStr ?: todayTimeStr,
      dayAfterTomorrowTimeStr ?: tomorrowTimeStr ?: todayTimeStr
    )
    return buildList {
      timesByDayOffset.forEachIndexed { dayOffset, rawTime ->
        val parts = rawTime.split(":")
        val hh = parts.getOrNull(0)?.toIntOrNull() ?: return@forEachIndexed
        val mm = parts.getOrNull(1)?.toIntOrNull() ?: return@forEachIndexed
        val cal = Calendar.getInstance(timeZone).apply {
          timeInMillis = nowMillis
          add(Calendar.DAY_OF_YEAR, dayOffset)
          set(Calendar.HOUR_OF_DAY, hh)
          set(Calendar.MINUTE, mm)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
          add(Calendar.MINUTE, -offsetMinutes)
        }
        val delay = cal.timeInMillis - nowMillis
        if (delay in 10_001L..horizonMs) {
          add(
            PrayerOccurrence(
              delayMillis = delay,
              triggerAtMillis = cal.timeInMillis,
              rawTime24 = rawTime,
              displayTime = MamoTimeZoneHelper.formatDisplayTime(rawTime, use12Hour = use12HourFormat, isArabic = isArabic)
            )
          )
        }
      }
    }
  }

  fun cancelExactPrayerAlarms(context: Context) {
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    FIVE_DAILY_PRAYER_KEYS.forEach { key ->
      listOf(false, true).forEach { isPre ->
        val action = if (isPre) {
          PrayerAlarmReceiver.ACTION_PRE_PRAYER_ALARM
        } else {
          PrayerAlarmReceiver.ACTION_PRAYER_ADHAN_ALARM
        }
        listOf(alarmRequestCode(key, isPre), alarmRequestCodeHorizon(key, isPre)).forEach { reqCode ->
          val intent = Intent(context, PrayerAlarmReceiver::class.java).setAction(action)
          val pending = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
          )
          if (pending != null) {
            runCatching { am.cancel(pending) }
            pending.cancel()
          }
        }
      }
    }
  }

  private fun scheduleSingleExactAlarm(
    context: Context,
    requestCode: Int,
    triggerAtMillis: Long,
    prayerKey: String,
    prayerName: String,
    prayerTime: String,
    cityLabel: String,
    isPreReminder: Boolean,
    preMinutes: Int,
    adhanSoundId: String
  ) {
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val action = if (isPreReminder) {
      PrayerAlarmReceiver.ACTION_PRE_PRAYER_ALARM
    } else {
      PrayerAlarmReceiver.ACTION_PRAYER_ADHAN_ALARM
    }
    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      this.action = action
      putExtra(PrayerReminderWorker.KEY_PRAYER_KEY, prayerKey)
      putExtra(PrayerReminderWorker.KEY_PRAYER_NAME, prayerName)
      putExtra(PrayerReminderWorker.KEY_PRAYER_TIME, prayerTime)
      putExtra(PrayerReminderWorker.KEY_CITY_LABEL, cityLabel)
      putExtra(PrayerReminderWorker.KEY_IS_PRE_REMINDER, isPreReminder)
      putExtra(PrayerReminderWorker.KEY_PRE_MINUTES, preMinutes)
      putExtra(PrayerReminderWorker.KEY_ADHAN_SOUND_ID, adhanSoundId)
    }
    val pending = PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    if (!isPreReminder && canScheduleExactAlarms(context)) {
      val showIntent = PendingIntent.getActivity(
        context,
        requestCode + 500,
        Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
      runCatching {
        am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent), pending)
      }.onFailure {
        runCatching {
          AlarmManagerCompat.setExactAndAllowWhileIdle(am, AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }.onFailure {
          runCatching {
            AlarmManagerCompat.setAndAllowWhileIdle(am, AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
          }
        }
      }
    } else if (canScheduleExactAlarms(context)) {
      runCatching {
        AlarmManagerCompat.setExactAndAllowWhileIdle(am, AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
      }.onFailure {
        runCatching {
          AlarmManagerCompat.setAndAllowWhileIdle(am, AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }
      }
    } else {
      runCatching {
        AlarmManagerCompat.setAndAllowWhileIdle(am, AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
      }
    }
  }

  fun cancelAllPrayerReminders(context: Context) {
    val wm = WorkManager.getInstance(context)
    FIVE_DAILY_PRAYER_KEYS.forEach { key ->
      wm.cancelUniqueWork("prayer_$key")
      wm.cancelUniqueWork("prayer_pre_$key")
      wm.cancelUniqueWork("prayer_48h_$key")
      wm.cancelUniqueWork("prayer_pre_48h_$key")
    }
    wm.cancelAllWorkByTag(WORK_TAG_PRAYER_SCHEDULED)
    wm.cancelUniqueWork(DAILY_PRAYER_RESCHEDULE_WORK)
    cancelExactPrayerAlarms(context)
  }

  /**
   * Ensures Adhan reminders & background WorkManager tasks are active by default on startup or after
   * DB reset without requiring manual user action.
   */
  suspend fun ensureAlwaysOnDefaultSchedule(context: Context): ScheduledPrayerWorkSummary {
    val appCtx = context.applicationContext
    ensureNotificationChannel(appCtx)
    val prefs = runCatching { UserPreferencesStore(appCtx).settingsFlow.first() }.getOrNull()
      ?: return ScheduledPrayerWorkSummary()
    if (!prefs.adhanEnabled) {
      return ScheduledPrayerWorkSummary()
    }
    val db = MamoDatabase.getInstance(appCtx)
    val repo = PrayerRepository(db.prayerCacheDao())
    val today = repo.getPrayerTimesForDayOffset(
      latitude = prefs.latitude,
      longitude = prefs.longitude,
      cityLabel = prefs.cityName,
      method = prefs.prayerMethod,
      school = prefs.prayerSchool,
      timeZoneId = prefs.cityTimeZoneId,
      dayOffset = 0
    )
    val tomorrow = repo.getPrayerTimesForDayOffset(
      latitude = prefs.latitude,
      longitude = prefs.longitude,
      cityLabel = prefs.cityName,
      method = prefs.prayerMethod,
      school = prefs.prayerSchool,
      timeZoneId = prefs.cityTimeZoneId,
      dayOffset = 1
    )
    val dayAfterTomorrow = repo.getPrayerTimesForDayOffset(
      latitude = prefs.latitude,
      longitude = prefs.longitude,
      cityLabel = prefs.cityName,
      method = prefs.prayerMethod,
      school = prefs.prayerSchool,
      timeZoneId = prefs.cityTimeZoneId,
      dayOffset = 2
    )
    return scheduleDailyPrayerReminders(
      context = appCtx,
      day = today,
      tomorrowDay = tomorrow,
      dayAfterTomorrow = dayAfterTomorrow,
      enabled = true,
      enabledPrayerKeys = prefs.enabledPrayerKeys(),
      preReminderMinutes = prefs.prePrayerReminderMinutes,
      adhanSound = AdhanSoundOption.fromId(prefs.adhanReciterKey),
      timeZone = MamoTimeZoneHelper.resolveTimeZone(prefs.cityTimeZoneId),
      latitude = prefs.latitude,
      longitude = prefs.longitude,
      schedulePeriodicRefresh = true,
      use12HourFormat = prefs.use12HourTime,
      isArabic = prefs.languageCode == "ar"
    )
  }

  fun scheduleDailyPrayerReminders(
    context: Context,
    day: PrayerTimesDay,
    enabled: Boolean,
    enabledPrayerKeys: Set<String> = FIVE_DAILY_PRAYER_KEYS.toSet(),
    preReminderMinutes: Int = 10,
    adhanSound: AdhanSoundOption = AdhanSoundOption.MAKKAH,
    timeZone: TimeZone = TimeZone.getDefault(),
    schedulePeriodicRefresh: Boolean = true,
    tomorrowDay: PrayerTimesDay? = null,
    latitude: Double = 0.0,
    longitude: Double = 0.0,
    dayAfterTomorrow: PrayerTimesDay? = null,
    use12HourFormat: Boolean = true,
    isArabic: Boolean = true
  ): ScheduledPrayerWorkSummary {
    ensureNotificationChannel(context)
    val wm = WorkManager.getInstance(context)
    FIVE_DAILY_PRAYER_KEYS.forEach { key ->
      wm.cancelUniqueWork("prayer_$key")
      wm.cancelUniqueWork("prayer_pre_$key")
      wm.cancelUniqueWork("prayer_48h_$key")
      wm.cancelUniqueWork("prayer_pre_48h_$key")
    }
    cancelExactPrayerAlarms(context)
    if (!enabled) {
      wm.cancelAllWorkByTag(WORK_TAG_PRAYER_SCHEDULED)
      wm.cancelUniqueWork(DAILY_PRAYER_RESCHEDULE_WORK)
      return ScheduledPrayerWorkSummary()
    }

    val prayers = listOf(
      PrayerScheduleSlot("fajr", "الفجر", day.fajr, tomorrowDay?.fajr, dayAfterTomorrow?.fajr),
      PrayerScheduleSlot("dhuhr", "الظهر", day.dhuhr, tomorrowDay?.dhuhr, dayAfterTomorrow?.dhuhr),
      PrayerScheduleSlot("asr", "العصر", day.asr, tomorrowDay?.asr, dayAfterTomorrow?.asr),
      PrayerScheduleSlot("maghrib", "المغرب", day.maghrib, tomorrowDay?.maghrib, dayAfterTomorrow?.maghrib),
      PrayerScheduleSlot("isha", "العشاء", day.isha, tomorrowDay?.isha, dayAfterTomorrow?.isha)
    )

    val nowMillis = System.currentTimeMillis()
    val scheduledKeys = linkedSetOf<String>()
    var preCount = 0
    var slots48h = 0

    prayers.forEach { slot ->
      if (slot.key !in enabledPrayerKeys) return@forEach

      if (dayAfterTomorrow != null) {
        val occs = computeOccurrencesWithinHorizon(
          todayTimeStr = slot.todayTime,
          tomorrowTimeStr = slot.tomorrowTime,
          dayAfterTomorrowTimeStr = slot.dayAfterTomorrowTime,
          offsetMinutes = 0,
          nowMillis = nowMillis,
          timeZone = timeZone,
          horizonHours = 48,
          use12HourFormat = use12HourFormat,
          isArabic = isArabic
        )
        occs.take(2).forEachIndexed { waveIdx, occ ->
          val isHorizonWave = waveIdx > 0
          val workName = if (isHorizonWave) "prayer_48h_${slot.key}" else "prayer_${slot.key}"
          val workTag = if (isHorizonWave) WORK_TAG_PRAYER_48H_ADHAN else WORK_TAG_PRAYER_ADHAN
          val reqCode = if (isHorizonWave) alarmRequestCodeHorizon(slot.key, false) else alarmRequestCode(slot.key, false)
          val data = Data.Builder()
            .putString(PrayerReminderWorker.KEY_PRAYER_KEY, slot.key)
            .putString(PrayerReminderWorker.KEY_PRAYER_NAME, slot.nameAr)
            .putString(PrayerReminderWorker.KEY_PRAYER_TIME, occ.displayTime)
            .putString(PrayerReminderWorker.KEY_CITY_LABEL, day.cityLabel)
            .putDouble(PrayerReminderWorker.KEY_LATITUDE, latitude)
            .putDouble(PrayerReminderWorker.KEY_LONGITUDE, longitude)
            .putString(PrayerReminderWorker.KEY_TIMEZONE_ID, timeZone.id)
            .putBoolean(PrayerReminderWorker.KEY_IS_PRE_REMINDER, false)
            .putString(PrayerReminderWorker.KEY_ADHAN_SOUND_ID, adhanSound.id)
            .build()
          val req = OneTimeWorkRequestBuilder<PrayerReminderWorker>()
            .setInitialDelay(occ.delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .addTag(WORK_TAG_PRAYER_SCHEDULED)
            .addTag(workTag)
            .apply { if (isHorizonWave) addTag(WORK_TAG_PRAYER_48H) }
            .addTag(prayerAlertTag(slot.key))
            .build()
          wm.enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, req)
          scheduleSingleExactAlarm(
            context = context,
            requestCode = reqCode,
            triggerAtMillis = occ.triggerAtMillis,
            prayerKey = slot.key,
            prayerName = slot.nameAr,
            prayerTime = occ.displayTime,
            cityLabel = day.cityLabel,
            isPreReminder = false,
            preMinutes = 0,
            adhanSoundId = adhanSound.id
          )
          slots48h++
          if (!isHorizonWave) scheduledKeys.add(slot.key)
        }
      } else {
        val nextAdhan = computeNextOccurrence(
          todayTimeStr = slot.todayTime,
          tomorrowTimeStr = slot.tomorrowTime,
          offsetMinutes = 0,
          nowMillis = nowMillis,
          timeZone = timeZone
        )
        if (nextAdhan != null) {
          val (adhanDelay, effectiveTimeStr) = nextAdhan
          val displayTime = MamoTimeZoneHelper.formatDisplayTime(effectiveTimeStr, use12Hour = use12HourFormat, isArabic = isArabic)
          val data = Data.Builder()
            .putString(PrayerReminderWorker.KEY_PRAYER_KEY, slot.key)
            .putString(PrayerReminderWorker.KEY_PRAYER_NAME, slot.nameAr)
            .putString(PrayerReminderWorker.KEY_PRAYER_TIME, displayTime)
            .putString(PrayerReminderWorker.KEY_CITY_LABEL, day.cityLabel)
            .putDouble(PrayerReminderWorker.KEY_LATITUDE, latitude)
            .putDouble(PrayerReminderWorker.KEY_LONGITUDE, longitude)
            .putString(PrayerReminderWorker.KEY_TIMEZONE_ID, timeZone.id)
            .putBoolean(PrayerReminderWorker.KEY_IS_PRE_REMINDER, false)
            .putString(PrayerReminderWorker.KEY_ADHAN_SOUND_ID, adhanSound.id)
            .build()
          val req = OneTimeWorkRequestBuilder<PrayerReminderWorker>()
            .setInitialDelay(adhanDelay, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .addTag(WORK_TAG_PRAYER_SCHEDULED)
            .addTag(WORK_TAG_PRAYER_ADHAN)
            .addTag(prayerAlertTag(slot.key))
            .build()
          wm.enqueueUniqueWork("prayer_${slot.key}", ExistingWorkPolicy.REPLACE, req)
          scheduleSingleExactAlarm(
            context = context,
            requestCode = alarmRequestCode(slot.key, false),
            triggerAtMillis = nowMillis + adhanDelay,
            prayerKey = slot.key,
            prayerName = slot.nameAr,
            prayerTime = displayTime,
            cityLabel = day.cityLabel,
            isPreReminder = false,
            preMinutes = 0,
            adhanSoundId = adhanSound.id
          )
          scheduledKeys.add(slot.key)
          slots48h++
        }
      }

      if (preReminderMinutes > 0) {
        if (dayAfterTomorrow != null) {
          val preOccs = computeOccurrencesWithinHorizon(
            todayTimeStr = slot.todayTime,
            tomorrowTimeStr = slot.tomorrowTime,
            dayAfterTomorrowTimeStr = slot.dayAfterTomorrowTime,
            offsetMinutes = preReminderMinutes,
            nowMillis = nowMillis,
            timeZone = timeZone,
            horizonHours = 48,
            use12HourFormat = use12HourFormat,
            isArabic = isArabic
          )
          preOccs.take(2).forEachIndexed { waveIdx, occ ->
            val isHorizonWave = waveIdx > 0
            val workName = if (isHorizonWave) "prayer_pre_48h_${slot.key}" else "prayer_pre_${slot.key}"
            val workTag = if (isHorizonWave) WORK_TAG_PRAYER_48H_PRE else WORK_TAG_PRAYER_PRE
            val reqCode = if (isHorizonWave) alarmRequestCodeHorizon(slot.key, true) else alarmRequestCode(slot.key, true)
            val preData = Data.Builder()
              .putString(PrayerReminderWorker.KEY_PRAYER_KEY, slot.key)
              .putString(PrayerReminderWorker.KEY_PRAYER_NAME, slot.nameAr)
              .putString(PrayerReminderWorker.KEY_PRAYER_TIME, occ.displayTime)
              .putString(PrayerReminderWorker.KEY_CITY_LABEL, day.cityLabel)
              .putDouble(PrayerReminderWorker.KEY_LATITUDE, latitude)
              .putDouble(PrayerReminderWorker.KEY_LONGITUDE, longitude)
              .putString(PrayerReminderWorker.KEY_TIMEZONE_ID, timeZone.id)
              .putBoolean(PrayerReminderWorker.KEY_IS_PRE_REMINDER, true)
              .putInt(PrayerReminderWorker.KEY_PRE_MINUTES, preReminderMinutes)
              .build()
            val preReq = OneTimeWorkRequestBuilder<PrayerReminderWorker>()
              .setInitialDelay(occ.delayMillis, TimeUnit.MILLISECONDS)
              .setInputData(preData)
              .addTag(WORK_TAG_PRAYER_SCHEDULED)
              .addTag(workTag)
              .apply { if (isHorizonWave) addTag(WORK_TAG_PRAYER_48H) }
              .addTag(prayerAlertTag(slot.key))
              .build()
            wm.enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, preReq)
            scheduleSingleExactAlarm(
              context = context,
              requestCode = reqCode,
              triggerAtMillis = occ.triggerAtMillis,
              prayerKey = slot.key,
              prayerName = slot.nameAr,
              prayerTime = occ.displayTime,
              cityLabel = day.cityLabel,
              isPreReminder = true,
              preMinutes = preReminderMinutes,
              adhanSoundId = adhanSound.id
            )
            if (!isHorizonWave) preCount++
          }
        } else {
          val nextPre = computeNextOccurrence(
            todayTimeStr = slot.todayTime,
            tomorrowTimeStr = slot.tomorrowTime,
            offsetMinutes = preReminderMinutes,
            nowMillis = nowMillis,
            timeZone = timeZone
          )
          if (nextPre != null) {
            val (preDelay, effectivePreTimeStr) = nextPre
            val displayPreTime = MamoTimeZoneHelper.formatDisplayTime(effectivePreTimeStr, use12Hour = use12HourFormat, isArabic = isArabic)
            val preData = Data.Builder()
              .putString(PrayerReminderWorker.KEY_PRAYER_KEY, slot.key)
              .putString(PrayerReminderWorker.KEY_PRAYER_NAME, slot.nameAr)
              .putString(PrayerReminderWorker.KEY_PRAYER_TIME, displayPreTime)
              .putString(PrayerReminderWorker.KEY_CITY_LABEL, day.cityLabel)
              .putDouble(PrayerReminderWorker.KEY_LATITUDE, latitude)
              .putDouble(PrayerReminderWorker.KEY_LONGITUDE, longitude)
              .putString(PrayerReminderWorker.KEY_TIMEZONE_ID, timeZone.id)
              .putBoolean(PrayerReminderWorker.KEY_IS_PRE_REMINDER, true)
              .putInt(PrayerReminderWorker.KEY_PRE_MINUTES, preReminderMinutes)
              .build()
            val preReq = OneTimeWorkRequestBuilder<PrayerReminderWorker>()
              .setInitialDelay(preDelay, TimeUnit.MILLISECONDS)
              .setInputData(preData)
              .addTag(WORK_TAG_PRAYER_SCHEDULED)
              .addTag(WORK_TAG_PRAYER_PRE)
              .addTag(prayerAlertTag(slot.key))
              .build()
            wm.enqueueUniqueWork("prayer_pre_${slot.key}", ExistingWorkPolicy.REPLACE, preReq)
            scheduleSingleExactAlarm(
              context = context,
              requestCode = alarmRequestCode(slot.key, true),
              triggerAtMillis = nowMillis + preDelay,
              prayerKey = slot.key,
              prayerName = slot.nameAr,
              prayerTime = displayPreTime,
              cityLabel = day.cityLabel,
              isPreReminder = true,
              preMinutes = preReminderMinutes,
              adhanSoundId = adhanSound.id
            )
            preCount++
          }
        }
      }
    }

    if (schedulePeriodicRefresh) {
      val periodicReq = PeriodicWorkRequestBuilder<DailyPrayerRescheduleWorker>(6, TimeUnit.HOURS)
        .setInitialDelay(6, TimeUnit.HOURS)
        .addTag(WORK_TAG_PRAYER_RESCHEDULE)
        .build()
      wm.enqueueUniquePeriodicWork(DAILY_PRAYER_RESCHEDULE_WORK, ExistingPeriodicWorkPolicy.UPDATE, periodicReq)
    }

    return ScheduledPrayerWorkSummary(
      activeAdhanCount = scheduledKeys.size,
      scheduledPrayerKeys = scheduledKeys,
      activePreReminderCount = preCount,
      totalScheduledSlots48h = slots48h,
      horizonHours = 48
    )
  }

  fun observeScheduledPrayerSummary(context: Context): Flow<ScheduledPrayerWorkSummary> =
    WorkManager.getInstance(context)
      .getWorkInfosByTagFlow(WORK_TAG_PRAYER_SCHEDULED)
      .map { infos -> summarizeWorkInfos(infos) }
      .catch { emit(ScheduledPrayerWorkSummary()) }

  fun readScheduledPrayerSummary(context: Context): ScheduledPrayerWorkSummary =
    runCatching {
      val infos = WorkManager.getInstance(context)
        .getWorkInfosByTag(WORK_TAG_PRAYER_SCHEDULED)
        .get()
      summarizeWorkInfos(infos)
    }.getOrDefault(ScheduledPrayerWorkSummary())

  private fun summarizeWorkInfos(infos: List<WorkInfo>): ScheduledPrayerWorkSummary {
    val active = infos.filter { it.state == WorkInfo.State.ENQUEUED || it.state == WorkInfo.State.RUNNING }
    val keys = linkedSetOf<String>()
    var adhanCount = 0
    var preCount = 0
    var horizonAdhanCount = 0
    active.forEach { info ->
      val keyFromTag = FIVE_DAILY_PRAYER_KEYS.firstOrNull { prayerAlertTag(it) in info.tags }
      if (WORK_TAG_PRAYER_ADHAN in info.tags) {
        adhanCount++
        horizonAdhanCount++
        if (keyFromTag != null) keys.add(keyFromTag)
      } else if (WORK_TAG_PRAYER_PRE in info.tags) {
        preCount++
      } else if (WORK_TAG_PRAYER_48H_ADHAN in info.tags) {
        horizonAdhanCount++
      }
    }
    return ScheduledPrayerWorkSummary(
      activeAdhanCount = adhanCount,
      scheduledPrayerKeys = keys,
      activePreReminderCount = preCount,
      totalScheduledSlots48h = horizonAdhanCount.coerceAtLeast(adhanCount),
      horizonHours = 48
    )
  }

  private data class PrayerScheduleSlot(
    val key: String,
    val nameAr: String,
    val todayTime: String,
    val tomorrowTime: String?,
    val dayAfterTomorrowTime: String? = null
  )

  fun scheduleDailyQuranReminder(
    context: Context,
    enabled: Boolean,
    hour: Int = 20,
    minute: Int = 0
  ) {
    ensureNotificationChannel(context)
    val wm = WorkManager.getInstance(context)
    if (!enabled) {
      wm.cancelUniqueWork(DAILY_QURAN_WORK_NAME)
      return
    }
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
      set(Calendar.MINUTE, minute.coerceIn(0, 59))
      set(Calendar.SECOND, 0)
      if (timeInMillis <= now.timeInMillis) {
        add(Calendar.DAY_OF_YEAR, 1)
      }
    }
    val initialDelayMs = (target.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
    val req = PeriodicWorkRequestBuilder<DailyQuranReminderWorker>(24, TimeUnit.HOURS)
      .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
      .build()
    wm.enqueueUniquePeriodicWork(DAILY_QURAN_WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
  }

  fun buildPrayerNotification(
    context: Context,
    prayerName: String,
    timeStr: String,
    cityLabel: String = "",
    isPreReminder: Boolean = false,
    preMinutes: Int = 0,
    adhanSound: AdhanSoundOption = AdhanSoundOption.MAKKAH,
    ongoingAdhan: Boolean = false
  ): Pair<Int, Notification> {
    ensureNotificationChannel(context)
    val soundUri = if (isPreReminder) {
      RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    } else {
      RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    }
    val citySuffix = if (cityLabel.isNotBlank()) " • $cityLabel" else ""
    val title = if (isPreReminder) {
      "اقترب موعد صلاة $prayerName بعد $preMinutes دقائق"
    } else {
      "الأذان الآن • حان وقت صلاة $prayerName$citySuffix"
    }
    val body = if (isPreReminder) {
      "الموعد: $timeStr$citySuffix • استعد للصلاة والوضوء"
    } else {
      "حي على الصلاة، حي على الفلاح • $timeStr • ${adhanSound.labelAr}"
    }
    val notifId = if (isPreReminder) "pre_$prayerName".hashCode() else prayerName.hashCode()
    val openIntent = PendingIntent.getActivity(
      context,
      notifId,
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val fullScreenPendingIntent = PendingIntent.getActivity(
      context,
      notifId + 202,
      Intent(context, AdhanAlertActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(AdhanAlertActivity.EXTRA_PRAYER_NAME, prayerName)
        putExtra(AdhanAlertActivity.EXTRA_PRAYER_TIME, timeStr)
        putExtra(AdhanAlertActivity.EXTRA_CITY_LABEL, cityLabel)
        putExtra(AdhanAlertActivity.EXTRA_ADHAN_SOUND_ID, adhanSound.id)
        putExtra(AdhanAlertActivity.EXTRA_NOTIFICATION_ID, notifId)
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val builder = NotificationCompat.Builder(
      context,
      if (isPreReminder) PRE_PRAYER_CHANNEL_ID else CHANNEL_ID
    )
      .setSmallIcon(R.drawable.ic_mamo_notification)
      .setColor(0xFF0B4635.toInt())
      .setSubText(if (ongoingAdhan || !isPreReminder) "سَكِينَة • الأذان يعمل" else "سَكِينَة • تنبيه الصلاة")
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setCategory(if (isPreReminder) NotificationCompat.CATEGORY_REMINDER else NotificationCompat.CATEGORY_ALARM)
      .setPriority(if (isPreReminder) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_MAX)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setContentIntent(if (isPreReminder) openIntent else fullScreenPendingIntent)
      .setAutoCancel(!ongoingAdhan)
      .setOngoing(ongoingAdhan)

    if (!isPreReminder) {
      builder.setFullScreenIntent(fullScreenPendingIntent, true)
    }

    if (!ongoingAdhan) {
      builder.setSound(soundUri)
    }

    if (!isPreReminder) {
      val stopIntent = PendingIntent.getBroadcast(
        context,
        notifId + 101,
        Intent(context, StopAdhanReceiver::class.java).apply {
          action = StopAdhanReceiver.ACTION_STOP_ADHAN
          putExtra(StopAdhanReceiver.EXTRA_NOTIFICATION_ID, notifId)
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
      builder.addAction(
        android.R.drawable.ic_media_pause,
        "إيقاف الأذان",
        stopIntent
      )
      builder.addAction(
        R.drawable.ic_mamo_notification,
        "فتح التطبيق",
        openIntent
      )
    }

    return notifId to builder.build()
  }

  fun postPrayerNotification(
    context: Context,
    prayerName: String,
    timeStr: String,
    cityLabel: String = "",
    isPreReminder: Boolean = false,
    preMinutes: Int = 0,
    adhanSound: AdhanSoundOption = AdhanSoundOption.MAKKAH
  ): Boolean {
    ensureNotificationChannel(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) return false
    }
    val (notifId, notification) = buildPrayerNotification(
      context = context,
      prayerName = prayerName,
      timeStr = timeStr,
      cityLabel = cityLabel,
      isPreReminder = isPreReminder,
      preMinutes = preMinutes,
      adhanSound = adhanSound,
      ongoingAdhan = false
    )
    NotificationManagerCompat.from(context).notify(notifId, notification)
    return true
  }

  fun postAdminAnnouncementNotification(
    context: Context,
    announcementId: String,
    titleAr: String,
    bodyAr: String
  ): Boolean {
    ensureNotificationChannel(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) return false
    }
    val notifId = ("admin_ann_$announcementId").hashCode()
    val openIntent = PendingIntent.getActivity(
      context,
      notifId,
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val notification = NotificationCompat.Builder(context, ADMIN_ANNOUNCEMENT_CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_mamo_notification)
      .setColor(0xFF0B4635.toInt())
      .setContentTitle(titleAr.ifBlank { "تنبيه من إدارة سَكِينَة" })
      .setContentText(bodyAr)
      .setStyle(NotificationCompat.BigTextStyle().bigText(bodyAr))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setCategory(NotificationCompat.CATEGORY_MESSAGE)
      .setContentIntent(openIntent)
      .setAutoCancel(true)
      .build()
    NotificationManagerCompat.from(context).notify(notifId, notification)
    return true
  }

  fun postDailyReadingReminder(context: Context) {
    ensureNotificationChannel(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) return
    }
    val notification = NotificationCompat.Builder(context, QURAN_REMINDER_CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_mamo_notification)
      .setColor(0xFF0B4635.toInt())
      .setContentTitle("حان موعد وردك اليومي من القرآن الكريم")
      .setContentText("افتح المصحف الآن وأكمل ختمتك المباركة في سَكِينَة")
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setAutoCancel(true)
      .build()
    NotificationManagerCompat.from(context).notify(4099, notification)
  }
}
