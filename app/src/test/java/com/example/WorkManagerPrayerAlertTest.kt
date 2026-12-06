package com.example

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.data.local.MamoDatabase
import com.example.data.model.AdhanSoundOption
import com.example.data.model.PrayerTimesDay
import com.example.data.repository.PrayerRepository
import com.example.util.MamoTimeZoneHelper
import com.example.util.PrayerNotificationScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.Executors

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WorkManagerPrayerAlertTest {

  private lateinit var context: Context
  private lateinit var db: MamoDatabase
  private lateinit var workManager: WorkManager

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(context, MamoDatabase::class.java)
      .allowMainThreadQueries()
      .build()

    runCatching {
      WorkManager.initialize(
        context,
        Configuration.Builder()
          .setExecutor(Executors.newSingleThreadExecutor())
          .build()
      )
    }
    workManager = WorkManager.getInstance(context)
    workManager.cancelAllWork()
  }

  @After
  fun tearDown() {
    workManager.cancelAllWork()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    db.close()
  }

  @Test
  fun `workmanager schedules all five daily prayer alerts and rolls passed prayers to tomorrow`() {
    val damascusTz = MamoTimeZoneHelper.resolveTimeZone(MamoTimeZoneHelper.SYRIA_TIMEZONE_ID)
    val todayDay = PrayerTimesDay(
      dateKey = "23-11-2026_damascus",
      cityLabel = "دمشق - سوريا",
      fajr = "04:55",
      sunrise = "06:18",
      dhuhr = "12:15",
      asr = "15:10",
      maghrib = "17:32",
      isha = "18:55",
      hijriDateAr = "13 جمادى الأولى 1448 هـ",
      hijriDateEn = "13 Jumada al-Ula 1448 AH",
      methodName = "توقيت سوريا"
    )
    val tomorrowDay = todayDay.copy(
      dateKey = "24-11-2026_damascus",
      fajr = "04:56",
      dhuhr = "12:16",
      asr = "15:11",
      maghrib = "17:31",
      isha = "18:54"
    )

    val summary = PrayerNotificationScheduler.scheduleDailyPrayerReminders(
      context = context,
      day = todayDay,
      tomorrowDay = tomorrowDay,
      enabled = true,
      enabledPrayerKeys = setOf("fajr", "dhuhr", "asr", "maghrib", "isha"),
      preReminderMinutes = 10,
      adhanSound = AdhanSoundOption.ABDUL_BASIT,
      timeZone = damascusTz,
      latitude = 33.5138,
      longitude = 36.2765
    )

    assertEquals(5, summary.activeAdhanCount)
    assertEquals(5, summary.activePreReminderCount)
    assertEquals(setOf("fajr", "dhuhr", "asr", "maghrib", "isha"), summary.scheduledPrayerKeys)

    val readSummary = PrayerNotificationScheduler.readScheduledPrayerSummary(context)
    assertEquals(5, readSummary.activeAdhanCount)
    assertEquals(5, readSummary.activePreReminderCount)

    PrayerNotificationScheduler.FIVE_DAILY_PRAYER_KEYS.forEach { key ->
      val infos = workManager.getWorkInfosForUniqueWork("prayer_$key").get()
      assertTrue("prayer_$key should be enqueued", infos.any { it.state == WorkInfo.State.ENQUEUED })
      val preInfos = workManager.getWorkInfosForUniqueWork("prayer_pre_$key").get()
      assertTrue("prayer_pre_$key should be enqueued", preInfos.any { it.state == WorkInfo.State.ENQUEUED })
    }

    val periodicInfos = workManager.getWorkInfosForUniqueWork(PrayerNotificationScheduler.DAILY_PRAYER_RESCHEDULE_WORK).get()
    assertTrue(periodicInfos.any { it.state == WorkInfo.State.ENQUEUED })
  }

  @Test
  fun `disabling alerts or unchecking single prayer cancels workmanager jobs cleanly`() {
    val todayDay = PrayerTimesDay(
      dateKey = "23-11-2026",
      cityLabel = "مكة المكرمة",
      fajr = "05:10",
      sunrise = "06:30",
      dhuhr = "12:20",
      asr = "15:40",
      maghrib = "17:45",
      isha = "19:15",
      hijriDateAr = "",
      hijriDateEn = "",
      methodName = "أم القرى"
    )

    PrayerNotificationScheduler.scheduleDailyPrayerReminders(
      context = context,
      day = todayDay,
      enabled = true,
      enabledPrayerKeys = setOf("fajr", "dhuhr", "maghrib"),
      preReminderMinutes = 0,
      timeZone = TimeZone.getTimeZone("Asia/Riyadh"),
      latitude = 21.4225,
      longitude = 39.8262
    )
    var summary = PrayerNotificationScheduler.readScheduledPrayerSummary(context)
    assertEquals(3, summary.activeAdhanCount)
    assertEquals(setOf("fajr", "dhuhr", "maghrib"), summary.scheduledPrayerKeys)
    assertFalse("asr" in summary.scheduledPrayerKeys)

    PrayerNotificationScheduler.scheduleDailyPrayerReminders(
      context = context,
      day = todayDay,
      enabled = false
    )
    summary = PrayerNotificationScheduler.readScheduledPrayerSummary(context)
    assertEquals(0, summary.activeAdhanCount)
    assertTrue(summary.scheduledPrayerKeys.isEmpty())
  }

  @Test
  fun `computeNextOccurrence shifts passed prayer to tomorrow exact schedule time`() {
    val syriaTz = MamoTimeZoneHelper.resolveTimeZone(MamoTimeZoneHelper.SYRIA_TIMEZONE_ID)
    val eveningCal = Calendar.getInstance(syriaTz).apply {
      set(2026, Calendar.NOVEMBER, 23, 21, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }

    val nextDhuhr = PrayerNotificationScheduler.computeNextOccurrence(
      todayTimeStr = "12:15",
      tomorrowTimeStr = "12:16",
      offsetMinutes = 0,
      nowMillis = eveningCal.timeInMillis,
      timeZone = syriaTz
    )
    assertNotNull(nextDhuhr)
    // From 21:00 today to 12:16 tomorrow = 15 hours 16 minutes
    assertEquals((15 * 60L + 16L) * 60_000L, nextDhuhr!!.first)
    assertEquals("12:16", nextDhuhr.second)
  }

  @Test
  fun `location-based prayer repository computes distinct today and tomorrow times for different cities`() = runBlocking {
    val repo = PrayerRepository(db.prayerCacheDao())
    val makkahTomorrow = repo.getPrayerTimesForDayOffset(
      latitude = 21.4225,
      longitude = 39.8262,
      cityLabel = "مكة المكرمة",
      method = 4,
      school = 0,
      timeZoneId = "Asia/Riyadh",
      dayOffset = 1
    )
    val londonTomorrow = repo.getPrayerTimesForDayOffset(
      latitude = 51.5072,
      longitude = -0.1276,
      cityLabel = "London",
      method = 3,
      school = 0,
      timeZoneId = "Europe/London",
      dayOffset = 1
    )
    assertTrue(makkahTomorrow.maghrib != londonTomorrow.maghrib || makkahTomorrow.fajr != londonTomorrow.fajr)
  }

  @Test
  fun `exact alarm manager schedules 5 adhan alarms and 5 pre-prayer alarms and cancels cleanly`() {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val shadowAlarm = Shadows.shadowOf(alarmManager)
    val todayDay = PrayerTimesDay(
      dateKey = "26-11-2026_makkah",
      cityLabel = "مكة المكرمة",
      fajr = "05:05",
      sunrise = "06:25",
      dhuhr = "12:12",
      asr = "15:25",
      maghrib = "17:42",
      isha = "19:12",
      hijriDateAr = "",
      hijriDateEn = "",
      methodName = "أم القرى"
    )
    PrayerNotificationScheduler.scheduleDailyPrayerReminders(
      context = context,
      day = todayDay,
      enabled = true,
      enabledPrayerKeys = setOf("fajr", "dhuhr", "asr", "maghrib", "isha"),
      preReminderMinutes = 15,
      adhanSound = AdhanSoundOption.MAKKAH,
      timeZone = TimeZone.getTimeZone("Asia/Riyadh"),
      latitude = 21.4225,
      longitude = 39.8262
    )
    assertEquals(10, shadowAlarm.scheduledAlarms.size)

    PrayerNotificationScheduler.cancelAllPrayerReminders(context)
    assertEquals(0, shadowAlarm.scheduledAlarms.size)
  }

  @Test
  fun `prayer slot deduplication prevents duplicate triggers within 5 minute window`() {
    val baseTime = 1_764_000_000_000L
    val slot = "adhan_fajr_05:05"
    assertTrue(PrayerNotificationScheduler.shouldFirePrayerSlotOnce(context, slot, baseTime))
    assertFalse(PrayerNotificationScheduler.shouldFirePrayerSlotOnce(context, slot, baseTime + 60_000L))
    assertTrue(PrayerNotificationScheduler.shouldFirePrayerSlotOnce(context, slot, baseTime + 360_000L))
  }

  @Test
  fun `postAdminAnnouncementNotification posts Android notification on admin channel`() {
    Shadows.shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    val posted = PrayerNotificationScheduler.postAdminAnnouncementNotification(
      context = context,
      announcementId = "ann_release_1",
      titleAr = "تحديث هام في MAMO ISLAM",
      bodyAr = "تم تفعيل مزايا البرو ومصحف التركيز الكامل"
    )
    assertTrue(posted)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val notifications = Shadows.shadowOf(nm).allNotifications
    assertTrue(notifications.any { it.channelId == PrayerNotificationScheduler.ADMIN_ANNOUNCEMENT_CHANNEL_ID })
  }

  @Test
  fun `workmanager and exact alarms schedule 48 hour rolling horizon of 10 adhan triggers for Aleppo Syria`() {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val shadowAlarm = Shadows.shadowOf(alarmManager)
    val syriaTz = MamoTimeZoneHelper.resolveTimeZone(MamoTimeZoneHelper.SYRIA_TIMEZONE_ID)
    val day0 = PrayerTimesDay(
      dateKey = "23-11-2026_aleppo",
      cityLabel = "حلب - سوريا",
      fajr = "04:52",
      sunrise = "06:16",
      dhuhr = "12:12",
      asr = "15:05",
      maghrib = "17:27",
      isha = "18:50",
      hijriDateAr = "",
      hijriDateEn = "",
      methodName = "حلب - سوريا"
    )
    val day1 = day0.copy(dateKey = "24-11-2026_aleppo")
    val day2 = day0.copy(dateKey = "25-11-2026_aleppo")

    val summary = PrayerNotificationScheduler.scheduleDailyPrayerReminders(
      context = context,
      day = day0,
      tomorrowDay = day1,
      dayAfterTomorrow = day2,
      enabled = true,
      enabledPrayerKeys = setOf("fajr", "dhuhr", "asr", "maghrib", "isha"),
      preReminderMinutes = 10,
      adhanSound = AdhanSoundOption.MAKKAH,
      timeZone = syriaTz,
      latitude = 36.2021,
      longitude = 37.1343,
      use12HourFormat = true,
      isArabic = true
    )

    assertEquals(48, summary.horizonHours)
    assertEquals(10, summary.totalScheduledSlots48h)
    assertEquals(5, summary.activeAdhanCount)
    assertEquals(5, summary.activePreReminderCount)
    assertTrue(shadowAlarm.scheduledAlarms.size >= 10)
  }

  @Test
  fun `ensureAlwaysOnDefaultSchedule automatically schedules Aleppo defaults without user interaction`() = runBlocking {
    val prefs = com.example.data.local.UserPreferencesStore(context)
    assertTrue(prefs.settingsFlow.first().adhanEnabled)
    PrayerNotificationScheduler.ensureAlwaysOnDefaultSchedule(context)
    val summary = PrayerNotificationScheduler.readScheduledPrayerSummary(context)
    assertEquals(5, summary.activeAdhanCount)
    assertEquals(48, summary.horizonHours)
    assertTrue(summary.totalScheduledSlots48h >= 5)
  }
}
