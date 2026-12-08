package com.example.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes as PlatformAudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.AlarmManagerCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.local.LocalAppSettings
import com.example.data.local.UserPreferencesStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

enum class SakinaReminderKind(val id: String) {
  MORNING_SALAWAT("morning_salawat"),
  PERIODIC_SALAWAT("periodic_salawat"),
  DAILY_AYAH_KURSI("daily_ayah_kursi"),
  EVENING_ADHKAR_QURAN("evening_adhkar_quran"),
  NIGHTLY_SURAH_MULK("nightly_surah_mulk"),
  FRIDAY_SURAH_KAHF("friday_surah_kahf"),
  BLESSED_HIJRI_DAY("blessed_hijri_day");

  companion object {
    fun fromId(raw: String?): SakinaReminderKind? =
      entries.firstOrNull { it.id == raw }
  }
}

data class BlessedDayAlert(
  val daysAway: Int, // 0 = today, 1 = tomorrow, 2..3 = upcoming soon
  val hijriDateLabelAr: String,
  val titleAr: String,
  val bodyAr: String,
  val targetRoute: String,
  val targetSurah: Int = 0,
  val targetPage: Int = 0,
  val targetAdhkarCategory: String = ""
)

data class OfflineReminderPayload(
  val kind: SakinaReminderKind,
  val notificationId: Int,
  val titleAr: String,
  val bodyAr: String,
  val targetRoute: String,
  val targetSurah: Int = 0,
  val targetPage: Int = 0,
  val targetAdhkarCategory: String = "",
  val worshipFieldTag: String = ""
)

/**
 * 100% Offline Spiritual Reminders, Blessed Hijri Days Detector, and "موافق" Deep-Link Notifier
 * credited to designer Ahmed Nawar Al-Mamo ("أحمد نوار المامو").
 * Runs reliably outside the app without internet via AlarmManager + WorkManager + BootRescheduleReceiver.
 */
object SakinaOfflineSpiritualReminders {

  const val CHANNEL_SPIRITUAL_REMINDERS = "sakina_spiritual_reminders_v1"
  const val ACTION_TRIGGER_OFFLINE_REMINDER = "com.example.action.TRIGGER_OFFLINE_SPIRITUAL_REMINDER"

  const val EXTRA_REMINDER_KIND = "sakina_reminder_kind"
  const val EXTRA_TARGET_ROUTE = "sakina_target_route"
  const val EXTRA_TARGET_SURAH = "sakina_target_surah"
  const val EXTRA_TARGET_PAGE = "sakina_target_page"
  const val EXTRA_TARGET_ADHKAR = "sakina_target_adhkar"
  const val EXTRA_WORSHIP_FIELD = "sakina_worship_field"

  const val ROUTE_SURAH = "surah"
  const val ROUTE_ADHKAR = "adhkar"
  const val ROUTE_COUNTER = "counter"
  const val ROUTE_QURAN = "quran"

  private const val WORK_NAME_SALAWAT_PERIODIC = "sakina_salawat_periodic_work"
  private const val WORK_NAME_BLESSED_DAYS_PERIODIC = "sakina_blessed_days_daily_work"

  private const val AUTHOR_ATTRIBUTION = "صدقة جارية عن الحجة نفّوس يوسف شيخو النبهان"

  fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
      val channel = NotificationChannel(
        CHANNEL_SPIRITUAL_REMINDERS,
        "تذكيرات سَكِينَة اليومية والمناسبات المباركة",
        NotificationManager.IMPORTANCE_HIGH
      ).apply {
        description = "أذكار الصباح والمساء، الصلاة على النبي ﷺ، آية الكرسي، سورة الملك والكهف والأيام المباركة — صدقة جارية عن روح الحجة نفّوس يوسف شيخو النبهان"
        setSound(soundUri, PlatformAudioAttributes.Builder().setUsage(PlatformAudioAttributes.USAGE_NOTIFICATION).build())
        enableVibration(true)
        lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
      }
      nm.createNotificationChannel(channel)
    }
  }

  /**
   * Detects active (today) and upcoming (1..3 days ahead) blessed Hijri & Islamic occasions offline.
   */
  fun findActiveOrUpcomingBlessedDay(
    nowMillis: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault()
  ): BlessedDayAlert? {
    val baseCal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
    data class RankedAlert(val priority: Int, val alert: BlessedDayAlert)
    val candidates = buildList {
      for (offset in 0..3) {
        val c = (baseCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
        val gYear = c.get(Calendar.YEAR)
        val gMonth = c.get(Calendar.MONTH) + 1
        val gDay = c.get(Calendar.DAY_OF_MONTH)
        val dow = c.get(Calendar.DAY_OF_WEEK)
        val hijri = AstronomicalPrayerCalculator.gregorianToHijri(gYear, gMonth, gDay)
        val hLabel = hijri.formatAr()

        val prefix = when (offset) {
          0 -> "اليوم"
          1 -> "غداً"
          2 -> "بعد يومين"
          else -> "خلال 3 أيام"
        }

        // Priority 1: Flagship Islamic Occasions (Arafah, Laylat al-Qadr, Ramadan start, Ashura, Eid)
        // Priority 2: Sacred Month / Major Seasons (First 10 Dhul-Hijjah, Rajab, Isra/Mi'raj, Mid-Sha'ban)
        // Priority 3..4: White Days & Weekly Mon/Thu
        when {
          hijri.month == 12 && hijri.day == 9 -> add(
            RankedAlert(
              1,
              BlessedDayAlert(
                daysAway = offset,
                hijriDateLabelAr = hLabel,
                titleAr = "$prefix يوم عرفة المبارك ($hLabel)",
                bodyAr = "خير الدعاء دعاء يوم عرفة وصيامه يكفّر سنتين • اضغط «موافق» للذكر والدعاء • $AUTHOR_ATTRIBUTION",
                targetRoute = ROUTE_ADHKAR,
                targetAdhkarCategory = "morning"
              )
            )
          )
          hijri.month == 9 && hijri.day in 20..29 && hijri.day % 2 == 1 -> add(
            RankedAlert(
              1,
              BlessedDayAlert(
                daysAway = offset,
                hijriDateLabelAr = hLabel,
                titleAr = "$prefix ليلة وترية يُتحرى فيها ليلة القدر ($hLabel)",
                bodyAr = "أكثر من «اللهم إنك عفو تحب العفو فاعف عني» واقرأ سورة القدر • اضغط «موافق» • $AUTHOR_ATTRIBUTION",
                targetRoute = ROUTE_SURAH,
                targetSurah = 97,
                targetPage = 598
              )
            )
          )
          hijri.month == 9 && hijri.day == 1 -> add(
            RankedAlert(
              1,
              BlessedDayAlert(
                daysAway = offset,
                hijriDateLabelAr = hLabel,
                titleAr = "$prefix غرة شهر رمضان المبارك ($hLabel)",
                bodyAr = "شهر القرآن والرحمة والمغفرة • اضغط «موافق» لبدء ختمتك القرآنية • $AUTHOR_ATTRIBUTION",
                targetRoute = ROUTE_SURAH,
                targetSurah = 2,
                targetPage = 2
              )
            )
          )
          hijri.month == 12 && hijri.day in 1..8 -> add(
            RankedAlert(
              2,
              BlessedDayAlert(
                daysAway = offset,
                hijriDateLabelAr = hLabel,
                titleAr = "$prefix من العشر الأوائل من ذي الحجة ($hLabel)",
                bodyAr = "ما من أيام العمل الصالح فيها أحب إلى الله من هذه الأيام • اضغط «موافق» للتكبير والذكر • $AUTHOR_ATTRIBUTION",
                targetRoute = ROUTE_ADHKAR,
                targetAdhkarCategory = "morning"
              )
            )
          )
          hijri.month == 7 && hijri.day == 1 -> add(
            RankedAlert(
              2,
              BlessedDayAlert(
                daysAway = offset,
                hijriDateLabelAr = hLabel,
                titleAr = "$prefix دخول شهر رجب الحرام ($hLabel)",
                bodyAr = "من الأشهر الحرم التي يُعظَّم فيها الطاعة والذكر والقرآن • اضغط «موافق» • $AUTHOR_ATTRIBUTION",
                targetRoute = ROUTE_SURAH,
                targetSurah = 18,
                targetPage = 293
              )
            )
          )
          hijri.month == 7 && hijri.day == 27 -> add(
            RankedAlert(
              2,
              BlessedDayAlert(
                daysAway = offset,
                hijriDateLabelAr = hLabel,
                titleAr = "$prefix ذكرى الإسراء والمعراج في رجب ($hLabel)",
                bodyAr = "جدد صلتك بسورة الإسراء وحافظ على الصلوات الخمس • اضغط «موافق» لفتح سورة الإسراء • $AUTHOR_ATTRIBUTION",
                targetRoute = ROUTE_SURAH,
                targetSurah = 17,
                targetPage = 282
              )
            )
          )
          hijri.month == 8 && hijri.day == 15 -> add(
            RankedAlert(
              2,
              BlessedDayAlert(
                daysAway = offset,
                hijriDateLabelAr = hLabel,
                titleAr = "$prefix النصف من شعبان ($hLabel)",
                bodyAr = "استقبل رمضان بالاستغفار وصلة الرحم وتلاوة القرآن • اضغط «موافق» • $AUTHOR_ATTRIBUTION",
                targetRoute = ROUTE_ADHKAR,
                targetAdhkarCategory = "evening"
              )
            )
          )
          hijri.month == 1 && (hijri.day == 9 || hijri.day == 10) -> add(
            RankedAlert(
              1,
              BlessedDayAlert(
                daysAway = offset,
                hijriDateLabelAr = hLabel,
                titleAr = if (hijri.day == 10) "$prefix يوم عاشوراء المبارك ($hLabel)" else "$prefix تاسوعاء وعاشوراء ($hLabel)",
                bodyAr = "صيام عاشوراء يكفّر السنة الماضية • اضغط «موافق» لقراءة الأذكار • $AUTHOR_ATTRIBUTION",
                targetRoute = ROUTE_ADHKAR,
                targetAdhkarCategory = "morning"
              )
            )
          )
          hijri.month == 10 && hijri.day == 1 -> add(
            RankedAlert(
              1,
              BlessedDayAlert(
                daysAway = offset,
                hijriDateLabelAr = hLabel,
                titleAr = "$prefix عيد الفطر المبارك ($hLabel)",
                bodyAr = "تقبل الله طاعتكم، أكثروا من التكبير وصلة الأرحام • $AUTHOR_ATTRIBUTION",
                targetRoute = ROUTE_ADHKAR,
                targetAdhkarCategory = "morning"
              )
            )
          )
          hijri.day in 13..15 -> add(
            RankedAlert(
              3,
              BlessedDayAlert(
                daysAway = offset,
                hijriDateLabelAr = hLabel,
                titleAr = "$prefix الأيام البيض ($hLabel)",
                bodyAr = "يُستحب صيام الأيام البيض من كل شهر هجري والإكثار من الذكر • اضغط «موافق» • $AUTHOR_ATTRIBUTION",
                targetRoute = ROUTE_ADHKAR,
                targetAdhkarCategory = "morning"
              )
            )
          )
          dow == Calendar.MONDAY || dow == Calendar.THURSDAY -> {
            val dayName = if (dow == Calendar.MONDAY) "الإثنين" else "الخميس"
            add(
              RankedAlert(
                4,
                BlessedDayAlert(
                  daysAway = offset,
                  hijriDateLabelAr = hLabel,
                  titleAr = "$prefix يوم $dayName المبارك ($hLabel)",
                  bodyAr = "تُعرض فيه الأعمال على الله ويُستحب صيامه والإكثار من الصلاة على النبي ﷺ • $AUTHOR_ATTRIBUTION",
                  targetRoute = ROUTE_SURAH,
                  targetSurah = 36,
                  targetPage = 440
                )
              )
            )
          }
        }
      }
    }
    return candidates
      .minWithOrNull(compareBy<RankedAlert>({ it.priority }, { it.alert.daysAway }))
      ?.alert
  }

  fun buildPayloadForKind(
    kind: SakinaReminderKind,
    nowMillis: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault()
  ): OfflineReminderPayload? {
    return when (kind) {
      SakinaReminderKind.MORNING_SALAWAT -> OfflineReminderPayload(
        kind = kind,
        notificationId = 5101,
        titleAr = "أصبحنا وأصبح الملك لله ☀️",
        bodyAr = "عطر فمك بالصلاة على النبي محمد ﷺ • وابدأ يومك بأذكار الصباح • تذكير من $AUTHOR_ATTRIBUTION",
        targetRoute = ROUTE_ADHKAR,
        targetAdhkarCategory = "morning",
        worshipFieldTag = "morning"
      )
      SakinaReminderKind.PERIODIC_SALAWAT -> OfflineReminderPayload(
        kind = kind,
        notificationId = 5102,
        titleAr = "عطر فمك بالصلاة على النبي محمد ﷺ",
        bodyAr = "اللهم صلِّ وسلم وبارك على نبينا محمد ﷺ • تنبيه من $AUTHOR_ATTRIBUTION",
        targetRoute = ROUTE_COUNTER,
        worshipFieldTag = "salawat"
      )
      SakinaReminderKind.DAILY_AYAH_KURSI -> OfflineReminderPayload(
        kind = kind,
        notificationId = 5103,
        titleAr = "هل قرأت آية الكرسي اليوم؟",
        bodyAr = "أعظم آية في كتاب الله وحرز للمؤمن • اضغط «موافق» لفتح آية الكرسي مباشرة • $AUTHOR_ATTRIBUTION",
        targetRoute = ROUTE_SURAH,
        targetSurah = 2,
        targetPage = 42,
        worshipFieldTag = "kursi"
      )
      SakinaReminderKind.EVENING_ADHKAR_QURAN -> OfflineReminderPayload(
        kind = kind,
        notificationId = 5104,
        titleAr = "أذكار المساء والورد القرآني اليومي",
        bodyAr = "حافظ على أذكار المساء وتلاوة وردك من القرآن الكريم بدون إنترنت • $AUTHOR_ATTRIBUTION",
        targetRoute = ROUTE_ADHKAR,
        targetAdhkarCategory = "evening",
        worshipFieldTag = "evening"
      )
      SakinaReminderKind.NIGHTLY_SURAH_MULK -> OfflineReminderPayload(
        kind = kind,
        notificationId = 5105,
        titleAr = "سورة الملك المنجية قبل النوم 🌙",
        bodyAr = "تبارك الذي بيده الملك تشفع لقارئها • اضغط «موافق» للقراءة الآن • تذكير من $AUTHOR_ATTRIBUTION",
        targetRoute = ROUTE_SURAH,
        targetSurah = 67,
        targetPage = 562,
        worshipFieldTag = "mulk"
      )
      SakinaReminderKind.FRIDAY_SURAH_KAHF -> OfflineReminderPayload(
        kind = kind,
        notificationId = 5106,
        titleAr = "جمعة مباركة • نور ما بين الجمعتين بسورة الكهف",
        bodyAr = "أكثر من الصلاة على النبي ﷺ واضغط «موافق» لفتح سورة الكهف الآن • $AUTHOR_ATTRIBUTION",
        targetRoute = ROUTE_SURAH,
        targetSurah = 18,
        targetPage = 293,
        worshipFieldTag = "kahf"
      )
      SakinaReminderKind.BLESSED_HIJRI_DAY -> {
        val alert = findActiveOrUpcomingBlessedDay(nowMillis, timeZone) ?: return null
        OfflineReminderPayload(
          kind = kind,
          notificationId = 5107,
          titleAr = alert.titleAr,
          bodyAr = alert.bodyAr,
          targetRoute = alert.targetRoute,
          targetSurah = alert.targetSurah,
          targetPage = alert.targetPage,
          targetAdhkarCategory = alert.targetAdhkarCategory
        )
      }
    }
  }

  fun createApproveDeepLinkIntent(context: Context, payload: OfflineReminderPayload): Intent =
    Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      action = "com.example.action.OPEN_REMINDER_TARGET_${payload.kind.id}"
      putExtra(EXTRA_REMINDER_KIND, payload.kind.id)
      putExtra(EXTRA_TARGET_ROUTE, payload.targetRoute)
      putExtra(EXTRA_TARGET_SURAH, payload.targetSurah)
      putExtra(EXTRA_TARGET_PAGE, payload.targetPage)
      putExtra(EXTRA_TARGET_ADHKAR, payload.targetAdhkarCategory)
      putExtra(EXTRA_WORSHIP_FIELD, payload.worshipFieldTag)
    }

  fun buildNotification(context: Context, payload: OfflineReminderPayload): android.app.Notification {
    ensureChannels(context)
    val deepLinkIntent = createApproveDeepLinkIntent(context, payload)
    val approvePendingIntent = PendingIntent.getActivity(
      context,
      payload.notificationId + 1000,
      deepLinkIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    return NotificationCompat.Builder(context, CHANNEL_SPIRITUAL_REMINDERS)
      .setSmallIcon(R.drawable.ic_mamo_notification)
      .setColor(0xFF0B4635.toInt())
      .setSubText("سَكِينَة • تنبيه من $AUTHOR_ATTRIBUTION")
      .setContentTitle(payload.titleAr)
      .setContentText(payload.bodyAr)
      .setStyle(NotificationCompat.BigTextStyle().bigText(payload.bodyAr))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setCategory(NotificationCompat.CATEGORY_REMINDER)
      .setContentIntent(approvePendingIntent)
      .addAction(R.drawable.ic_mamo_notification, "موافق", approvePendingIntent)
      .setAutoCancel(true)
      .build()
  }

  fun postReminderNow(context: Context, kind: SakinaReminderKind): Boolean {
    ensureChannels(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) return false
    }
    val payload = buildPayloadForKind(kind) ?: return false
    val notification = buildNotification(context, payload)
    NotificationManagerCompat.from(context).notify(payload.notificationId, notification)
    return true
  }

  /**
   * Schedules all offline daily/nightly/Friday/blessed-day reminders using AlarmManager + WorkManager
   * so they execute reliably outside the app with zero internet requirement.
   */
  suspend fun syncAllSchedules(context: Context, prefsOverride: LocalAppSettings? = null) {
    val appCtx = context.applicationContext
    ensureChannels(appCtx)
    val prefs = prefsOverride
      ?: runCatching { UserPreferencesStore(appCtx).settingsFlow.first() }.getOrDefault(LocalAppSettings())
    val tz = MamoTimeZoneHelper.resolveTimeZone(prefs.cityTimeZoneId)
    val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    val wm = WorkManager.getInstance(appCtx)

    // 1. Morning Adhkar & Salawat ("أصبحنا وأصبح الملك لله • عطر فمك بالصلاة على النبي") - 06:30 AM
    scheduleDailyAlarmOrCancel(
      context = appCtx,
      am = am,
      kind = SakinaReminderKind.MORNING_SALAWAT,
      reqCode = 6101,
      enabled = prefs.morningAdhkarReminderEnabled,
      hour = 6,
      minute = 30,
      timeZone = tz
    )

    // 2. Daily Ayah Al-Kursi Reminder ("هل قرأت آية الكرسي اليوم؟") - 13:30
    scheduleDailyAlarmOrCancel(
      context = appCtx,
      am = am,
      kind = SakinaReminderKind.DAILY_AYAH_KURSI,
      reqCode = 6102,
      enabled = prefs.dailyAyahKursiReminderEnabled,
      hour = 13,
      minute = 30,
      timeZone = tz
    )

    // 3. Evening Adhkar & Quran Werd - 17:30
    scheduleDailyAlarmOrCancel(
      context = appCtx,
      am = am,
      kind = SakinaReminderKind.EVENING_ADHKAR_QURAN,
      reqCode = 6103,
      enabled = prefs.eveningAndMulkReminderEnabled,
      hour = 17,
      minute = 30,
      timeZone = tz
    )

    // 4. Nightly Surah Al-Mulk Before Sleep - 21:30
    scheduleDailyAlarmOrCancel(
      context = appCtx,
      am = am,
      kind = SakinaReminderKind.NIGHTLY_SURAH_MULK,
      reqCode = 6104,
      enabled = prefs.eveningAndMulkReminderEnabled,
      hour = 21,
      minute = 30,
      timeZone = tz
    )

    // 5. Weekly Friday Surah Al-Kahf - Friday 09:00 AM
    scheduleFridayAlarmOrCancel(
      context = appCtx,
      am = am,
      enabled = prefs.fridayKahfReminderEnabled,
      hour = 9,
      minute = 0,
      timeZone = tz
    )

    // 6. Upcoming / Active Blessed Hijri Days Check - Daily 08:15 AM + WorkManager backup
    scheduleDailyAlarmOrCancel(
      context = appCtx,
      am = am,
      kind = SakinaReminderKind.BLESSED_HIJRI_DAY,
      reqCode = 6106,
      enabled = prefs.blessedDaysReminderEnabled,
      hour = 8,
      minute = 15,
      timeZone = tz
    )

    if (prefs.blessedDaysReminderEnabled) {
      val blessedWork = PeriodicWorkRequestBuilder<BlessedDaysCheckWorker>(12, TimeUnit.HOURS)
        .setInitialDelay(12, TimeUnit.HOURS)
        .build()
      wm.enqueueUniquePeriodicWork(WORK_NAME_BLESSED_DAYS_PERIODIC, ExistingPeriodicWorkPolicy.UPDATE, blessedWork)
    } else {
      wm.cancelUniqueWork(WORK_NAME_BLESSED_DAYS_PERIODIC)
    }

    // 7. Periodic Salawat ("عطر فمك بالصلاة على النبي محمد ﷺ") every 4 hours
    if (prefs.salawatPeriodicReminderEnabled) {
      val salawatWork = PeriodicWorkRequestBuilder<SalawatReminderWorker>(4, TimeUnit.HOURS)
        .setInitialDelay(4, TimeUnit.HOURS)
        .build()
      wm.enqueueUniquePeriodicWork(WORK_NAME_SALAWAT_PERIODIC, ExistingPeriodicWorkPolicy.UPDATE, salawatWork)
    } else {
      wm.cancelUniqueWork(WORK_NAME_SALAWAT_PERIODIC)
    }
  }

  private fun scheduleDailyAlarmOrCancel(
    context: Context,
    am: AlarmManager?,
    kind: SakinaReminderKind,
    reqCode: Int,
    enabled: Boolean,
    hour: Int,
    minute: Int,
    timeZone: TimeZone
  ) {
    if (am == null) return
    val intent = Intent(context, OfflineSpiritualReminderReceiver::class.java).apply {
      action = ACTION_TRIGGER_OFFLINE_REMINDER
      putExtra(EXTRA_REMINDER_KIND, kind.id)
    }
    if (!enabled) {
      PendingIntent.getBroadcast(
        context,
        reqCode,
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
      )?.let {
        runCatching { am.cancel(it) }
        it.cancel()
      }
      return
    }
    val now = Calendar.getInstance(timeZone)
    val target = Calendar.getInstance(timeZone).apply {
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, minute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
      if (timeInMillis <= now.timeInMillis + 15_000L) {
        add(Calendar.DAY_OF_YEAR, 1)
      }
    }
    val pending = PendingIntent.getBroadcast(
      context,
      reqCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    if (PrayerNotificationScheduler.canScheduleExactAlarms(context)) {
      runCatching {
        AlarmManagerCompat.setExactAndAllowWhileIdle(am, AlarmManager.RTC_WAKEUP, target.timeInMillis, pending)
      }.onFailure {
        runCatching { AlarmManagerCompat.setAndAllowWhileIdle(am, AlarmManager.RTC_WAKEUP, target.timeInMillis, pending) }
      }
    } else {
      runCatching { AlarmManagerCompat.setAndAllowWhileIdle(am, AlarmManager.RTC_WAKEUP, target.timeInMillis, pending) }
    }
  }

  private fun scheduleFridayAlarmOrCancel(
    context: Context,
    am: AlarmManager?,
    enabled: Boolean,
    hour: Int,
    minute: Int,
    timeZone: TimeZone
  ) {
    if (am == null) return
    val reqCode = 6105
    val intent = Intent(context, OfflineSpiritualReminderReceiver::class.java).apply {
      action = ACTION_TRIGGER_OFFLINE_REMINDER
      putExtra(EXTRA_REMINDER_KIND, SakinaReminderKind.FRIDAY_SURAH_KAHF.id)
    }
    if (!enabled) {
      PendingIntent.getBroadcast(
        context,
        reqCode,
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
      )?.let {
        runCatching { am.cancel(it) }
        it.cancel()
      }
      return
    }
    val now = Calendar.getInstance(timeZone)
    val target = Calendar.getInstance(timeZone).apply {
      set(Calendar.DAY_OF_WEEK, Calendar.FRIDAY)
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, minute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
      if (timeInMillis <= now.timeInMillis + 15_000L) {
        add(Calendar.WEEK_OF_YEAR, 1)
      }
    }
    val pending = PendingIntent.getBroadcast(
      context,
      reqCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    if (PrayerNotificationScheduler.canScheduleExactAlarms(context)) {
      runCatching {
        AlarmManagerCompat.setExactAndAllowWhileIdle(am, AlarmManager.RTC_WAKEUP, target.timeInMillis, pending)
      }.onFailure {
        runCatching { AlarmManagerCompat.setAndAllowWhileIdle(am, AlarmManager.RTC_WAKEUP, target.timeInMillis, pending) }
      }
    } else {
      runCatching { AlarmManagerCompat.setAndAllowWhileIdle(am, AlarmManager.RTC_WAKEUP, target.timeInMillis, pending) }
    }
  }
}

class OfflineSpiritualReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != SakinaOfflineSpiritualReminders.ACTION_TRIGGER_OFFLINE_REMINDER) return
    val kind = SakinaReminderKind.fromId(
      intent.getStringExtra(SakinaOfflineSpiritualReminders.EXTRA_REMINDER_KIND)
    ) ?: return
    SakinaOfflineSpiritualReminders.postReminderNow(context.applicationContext, kind)
    val pendingResult = goAsync()
    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
      try {
        SakinaOfflineSpiritualReminders.syncAllSchedules(context.applicationContext)
      } finally {
        pendingResult.finish()
      }
    }
  }
}

class SalawatReminderWorker(
  appContext: Context,
  params: WorkerParameters
) : CoroutineWorker(appContext, params) {
  override suspend fun doWork(): Result {
    val prefs = runCatching { UserPreferencesStore(applicationContext).settingsFlow.first() }.getOrNull()
    if (prefs?.salawatPeriodicReminderEnabled != false) {
      val cal = Calendar.getInstance()
      val hour = cal.get(Calendar.HOUR_OF_DAY)
      if (hour in 7..22) {
        SakinaOfflineSpiritualReminders.postReminderNow(
          applicationContext,
          SakinaReminderKind.PERIODIC_SALAWAT
        )
      }
    }
    return Result.success()
  }
}

class BlessedDaysCheckWorker(
  appContext: Context,
  params: WorkerParameters
) : CoroutineWorker(appContext, params) {
  override suspend fun doWork(): Result {
    val prefs = runCatching { UserPreferencesStore(applicationContext).settingsFlow.first() }.getOrNull()
    if (prefs?.blessedDaysReminderEnabled != false) {
      SakinaOfflineSpiritualReminders.postReminderNow(
        applicationContext,
        SakinaReminderKind.BLESSED_HIJRI_DAY
      )
    }
    return Result.success()
  }
}
