package com.example.util

import com.example.data.local.LocalAppSettings
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class DailyWorshipEntry(
  val dateKey: String,
  val prayersCompleted: Int = 0,
  val ayahAlKursiRead: Boolean = false,
  val surahAlMulkRead: Boolean = false,
  val surahAlKahfRead: Boolean = false,
  val morningAdhkarDone: Boolean = false,
  val eveningAdhkarDone: Boolean = false,
  val salawatCount: Int = 0,
  val quranPagesRead: Int = 0,
  val sunnahCount: Int = 0
)

data class WorshipCategoryScore(
  val id: String,
  val labelAr: String,
  val labelEn: String,
  val scorePercent: Int,
  val detailAr: String
)

data class IslamicBadge(
  val id: String,
  val titleAr: String,
  val subtitleAr: String,
  val unlocked: Boolean,
  val progressLabelAr: String
)

data class AiWorshipRecommendation(
  val id: String,
  val titleAr: String,
  val reasonAr: String,
  val actionLabelAr: String,
  val targetAction: String
)

data class WeeklyAiEvaluation(
  val weeklyScore: Int,
  val tierTitleAr: String,
  val tierTitleEn: String,
  val categoryScores: List<WorshipCategoryScore>,
  val weeklySummaryAr: String,
  val strengthsAr: List<String>,
  val recommendations: List<AiWorshipRecommendation>,
  val badges: List<IslamicBadge>,
  val todayEntry: DailyWorshipEntry,
  val activeDaysInWeek: Int,
  val weeklyPrayersTotal: Int,
  val weeklyQuranPagesTotal: Int,
  val weeklySalawatTotal: Int
)

/**
 * 100% On-Device Local AI Islamic Commitment Evaluator ("الذكاء الاصطناعي المحلي لتقييم الالتزام الديني").
 * Analyzes the user's rolling 7-day worship metrics locally without external API calls,
 * computes a weighted score (0..100), unlocks Islamic commitment badges, and crafts personalized
 * actionable worship suggestions.
 */
object LocalWorshipAiCoach {

  fun parseWorshipLog(json: String): Map<String, DailyWorshipEntry> = runCatching {
    val root = JSONObject(json.ifBlank { "{}" })
    buildMap {
      root.keys().forEach { dateKey ->
        val obj = root.optJSONObject(dateKey) ?: return@forEach
        put(
          dateKey,
          DailyWorshipEntry(
            dateKey = dateKey,
            prayersCompleted = obj.optInt("prayers", 0).coerceIn(0, 5),
            ayahAlKursiRead = obj.optBoolean("kursi", false),
            surahAlMulkRead = obj.optBoolean("mulk", false),
            surahAlKahfRead = obj.optBoolean("kahf", false),
            morningAdhkarDone = obj.optBoolean("morning", false),
            eveningAdhkarDone = obj.optBoolean("evening", false),
            salawatCount = obj.optInt("salawat", 0).coerceAtLeast(0),
            quranPagesRead = obj.optInt("quranPages", 0).coerceAtLeast(0),
            sunnahCount = obj.optInt("sunnah", 0).coerceAtLeast(0)
          )
        )
      }
    }
  }.getOrDefault(emptyMap())

  fun evaluateWeeklyCommitment(
    settings: LocalAppSettings,
    nowMillis: Long = System.currentTimeMillis(),
    timeZone: TimeZone = MamoTimeZoneHelper.resolveTimeZone(settings.cityTimeZoneId)
  ): WeeklyAiEvaluation {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { this.timeZone = timeZone }
    val dateKeysLast7 = buildList {
      val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
      repeat(7) { offset ->
        val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
        add(fmt.format(Date(c.timeInMillis)))
      }
    }
    val todayKey = dateKeysLast7.first()
    val parsedMap = parseWorshipLog(settings.worshipLogJson)
    val weekEntries = dateKeysLast7.map { k -> parsedMap[k] ?: DailyWorshipEntry(dateKey = k) }
    val rawToday = weekEntries.first()

    // Merge real-time DailySunnah / DailyPages from settings into today's live view
    val liveSunnahToday = settings.completedSunnahIdsForDate(todayKey).size
    val livePagesToday = if (settings.dailyReadingDateKey == todayKey) settings.dailyPagesRead else 0
    val effectiveToday = rawToday.copy(
      sunnahCount = maxOf(rawToday.sunnahCount, liveSunnahToday),
      quranPagesRead = maxOf(rawToday.quranPagesRead, livePagesToday)
    )
    val effectiveWeek = listOf(effectiveToday) + weekEntries.drop(1)

    val weeklyPrayers = effectiveWeek.sumOf { it.prayersCompleted }
    val weeklyQuranPages = effectiveWeek.sumOf { it.quranPagesRead }
    val weeklyKursiDays = effectiveWeek.count { it.ayahAlKursiRead }
    val weeklyMulkDays = effectiveWeek.count { it.surahAlMulkRead }
    val weeklyMorningDays = effectiveWeek.count { it.morningAdhkarDone }
    val weeklyEveningDays = effectiveWeek.count { it.eveningAdhkarDone }
    val weeklyKahf = effectiveWeek.any { it.surahAlKahfRead }
    val weeklySalawat = effectiveWeek.sumOf { it.salawatCount }
    val weeklySunnahTotal = effectiveWeek.sumOf { it.sunnahCount }

    val activeDays = effectiveWeek.count { d ->
      d.prayersCompleted > 0 || d.ayahAlKursiRead || d.surahAlMulkRead || d.surahAlKahfRead ||
        d.morningAdhkarDone || d.eveningAdhkarDone || d.quranPagesRead > 0 || d.salawatCount > 0 || d.sunnahCount > 0
    }

    // Weighted category scoring (0..100 each)
    val prayerPercent = ((weeklyPrayers / 35f) * 100f).toInt().coerceIn(0, 100)
    // Target: 14+ pages/week (~2 pages daily) for full weekly Quran score
    val quranPercent = ((weeklyQuranPages / 14f) * 100f).toInt().coerceIn(0, 100)
    // Target: Morning + Evening + Ayah Al-Kursi = 21 possible shields/week (full at ~14)
    val adhkarSlots = weeklyMorningDays + weeklyEveningDays + weeklyKursiDays
    val adhkarPercent = ((adhkarSlots / 15f) * 100f).toInt().coerceIn(0, 100)
    // Sunan & Protectors: Nightly Mulk (7) + Friday Kahf (bonus 3) + Salawat/Sunan
    val mulkPts = (weeklyMulkDays / 7f) * 45f
    val kahfPts = if (weeklyKahf) 20f else 0f
    val salawatSunnahPts = (((weeklySalawat / 70f) + (weeklySunnahTotal / 14f)) * 0.5f * 35f).coerceIn(0f, 35f)
    val protectorsPercent = (mulkPts + kahfPts + salawatSunnahPts).toInt().coerceIn(0, 100)

    val overallScore = (
      prayerPercent * 0.35f +
        quranPercent * 0.25f +
        adhkarPercent * 0.20f +
        protectorsPercent * 0.20f
      ).toInt().coerceIn(0, 100)

    val (tierAr, tierEn) = when {
      overallScore >= 85 -> "ثبات رباني متميز ✦ قدوة في الطاعة" to "Steadfast & Exemplary"
      overallScore >= 65 -> "التزام قوي ومبشّر بالخير" to "Strong Weekly Commitment"
      overallScore >= 40 -> "بداية طيبة في تصاعد مستمر" to "Growing Steadily"
      else -> "بوابة الانطلاقة الجديدة مع الله" to "Fresh Spiritual Start"
    }

    val categoryScores = listOf(
      WorshipCategoryScore(
        id = "prayers",
        labelAr = "الصلوات المفروضة",
        labelEn = "Daily Prayers",
        scorePercent = prayerPercent,
        detailAr = "$weeklyPrayers / 35 صلاة هذا الأسبوع"
      ),
      WorshipCategoryScore(
        id = "quran",
        labelAr = "تلاوة القرآن والورد",
        labelEn = "Quran Reading",
        scorePercent = quranPercent,
        detailAr = "$weeklyQuranPages صفحة مقروءة هذا الأسبوع"
      ),
      WorshipCategoryScore(
        id = "adhkar",
        labelAr = "التحصين والأذكار",
        labelEn = "Adhkar & Kursi",
        scorePercent = adhkarPercent,
        detailAr = "آية الكرسي ($weeklyKursiDays/7) • الصباح ($weeklyMorningDays) • المساء ($weeklyEveningDays)"
      ),
      WorshipCategoryScore(
        id = "protectors",
        labelAr = "المنجيات والسنن والصلاة على النبي ﷺ",
        labelEn = "Al-Mulk, Al-Kahf & Salawat",
        scorePercent = protectorsPercent,
        detailAr = "سورة الملك ($weeklyMulkDays/7) • الكهف (${if (weeklyKahf) "✓" else "—"}) • صلوات ($weeklySalawat)"
      )
    )

    val strengths = buildList {
      if (prayerPercent >= 70) add("محافظتك على الصلوات الخمس في أوقاتها هي عماد التزامك ($weeklyPrayers/35).")
      if (weeklyKursiDays >= 4) add("مداومتك على آية الكرسي ($weeklyKursiDays أيام) حصن عظيم لا غنى عنه.")
      if (weeklyMulkDays >= 4) add("حرصك على سورة الملك ليلاً ($weeklyMulkDays ليالٍ) من أعظم أسباب النجاة.")
      if (weeklyKahf) add("نورت جمعتك بقراءة سورة الكهف المباركة هذا الأسبوع.")
      if (weeklyQuranPages >= 7) add("وردك القرآني الأسبوعي نشط ($weeklyQuranPages صفحات) واستمر عليه.")
      if (settings.tasbeehTotal >= 100) add("رصيد تسبيحك الإجمالي تجاوز ${settings.tasbeehTotal} تسبيحة.")
      if (isEmpty()) {
        add("تسجيل خطوتك الأولى في لوحة الإنجازات يفتح لك باب الثبات والمراقبة الذاتية.")
      }
    }

    val recommendations = buildList {
      val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
      val isFriday = cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY

      if (effectiveToday.prayersCompleted < 5) {
        add(
          AiWorshipRecommendation(
            id = "rec_prayers",
            titleAr = "أكمل صلواتك الخمس اليوم (${effectiveToday.prayersCompleted}/5)",
            reasonAr = "تؤثر الصلوات على 35% من درجتك الأسبوعية وهي أحب الأعمال إلى الله على وقتها.",
            actionLabelAr = "جدول الصلوات",
            targetAction = "prayers"
          )
        )
      }
      if (isFriday && !effectiveToday.surahAlKahfRead) {
        add(
          AiWorshipRecommendation(
            id = "rec_kahf",
            titleAr = "اقرأ سورة الكهف اليوم (الجمعة المباركة)",
            reasonAr = "من قرأ سورة الكهف في يوم الجمعة أضاء له من النور ما بين الجمعتين.",
            actionLabelAr = "افتح سورة الكهف",
            targetAction = "surah_18"
          )
        )
      }
      if (!effectiveToday.ayahAlKursiRead) {
        add(
          AiWorshipRecommendation(
            id = "rec_kursi",
            titleAr = "اقرأ آية الكرسي الآن",
            reasonAr = "قراءتها دبر الصلوات وفي الصباح والمساء وعند النوم حرزٌ من الله حتى تصبح.",
            actionLabelAr = "افتح آية الكرسي",
            targetAction = "ayah_kursi"
          )
        )
      }
      if (!effectiveToday.surahAlMulkRead) {
        add(
          AiWorshipRecommendation(
            id = "rec_mulk",
            titleAr = "سورة الملك المنجية قبل النوم",
            reasonAr = "تبارك الذي بيده الملك ثلاثون آية تشفع لصاحبها حتى يُغفر له وتنجي من عذاب القبر.",
            actionLabelAr = "افتح سورة الملك",
            targetAction = "surah_67"
          )
        )
      }
      if (weeklyQuranPages < 14) {
        add(
          AiWorshipRecommendation(
            id = "rec_quran",
            titleAr = "زِد وردك اليومي إلى صفحتين على الأقل",
            reasonAr = "قراءة صفحتين يومياً تمنحك ختمة مباركة منتظمة وترفع تقييمك في القرآن إلى 100%.",
            actionLabelAr = "تابع المصحف",
            targetAction = "quran"
          )
        )
      }
      if (!effectiveToday.morningAdhkarDone || !effectiveToday.eveningAdhkarDone) {
        add(
          AiWorshipRecommendation(
            id = "rec_adhkar",
            titleAr = "أكمل أذكار الصباح والمساء",
            reasonAr = "الأذكار اليومية هي الحصن الحصين ومفتاح السكينة وطمأنينة القلب.",
            actionLabelAr = "افتح الأذكار",
            targetAction = if (!effectiveToday.morningAdhkarDone) "adhkar_morning" else "adhkar_evening"
          )
        )
      }
      if (effectiveToday.salawatCount < 10) {
        add(
          AiWorshipRecommendation(
            id = "rec_salawat",
            titleAr = "عطر فمك بـ 10 صلوات على النبي ﷺ الآن",
            reasonAr = "من صلى على النبي ﷺ صلاة صلى الله عليه بها عشراً وفرّج الله همه.",
            actionLabelAr = "سبّح وصلِّ عليه",
            targetAction = "tasbeeh"
          )
        )
      }
    }.take(4)

    val prophetProgress = settings.parsedProphetProgress()
    val prophetsStarted = prophetProgress.count { it.value >= 1 }
    val prophetsCompleted = prophetProgress.count { it.value >= 9 }

    val badges = listOf(
      IslamicBadge(
        id = "badge_prayer_guardian",
        titleAr = "حافظ عماد الدين",
        subtitleAr = "أتم 25 صلاة في الأسبوع",
        unlocked = weeklyPrayers >= 25,
        progressLabelAr = "$weeklyPrayers / 25 صلاة"
      ),
      IslamicBadge(
        id = "badge_kursi_shield",
        titleAr = "حصن آية الكرسي",
        subtitleAr = "قرأ آية الكرسي 5 أيام هذا الأسبوع",
        unlocked = weeklyKursiDays >= 5,
        progressLabelAr = "$weeklyKursiDays / 5 أيام"
      ),
      IslamicBadge(
        id = "badge_mulk_protector",
        titleAr = "رفيق سورة الملك",
        subtitleAr = "داوم على سورة الملك 5 ليالٍ أسبوعياً",
        unlocked = weeklyMulkDays >= 5,
        progressLabelAr = "$weeklyMulkDays / 5 ليالٍ"
      ),
      IslamicBadge(
        id = "badge_kahf_light",
        titleAr = "نور بين الجمعتين",
        subtitleAr = "قرأ سورة الكهف هذا الأسبوع",
        unlocked = weeklyKahf,
        progressLabelAr = if (weeklyKahf) "مكتمل ✓" else "بانتظار الجمعة"
      ),
      IslamicBadge(
        id = "badge_quran_companion",
        titleAr = "صاحب القرآن",
        subtitleAr = "قرأ 20 صفحة في المصحف إجمالاً أو 14 أسبوعياً",
        unlocked = settings.totalPagesRead >= 20 || weeklyQuranPages >= 14,
        progressLabelAr = "${maxOf(settings.totalPagesRead, weeklyQuranPages)} صفحة"
      ),
      IslamicBadge(
        id = "badge_salawat_lover",
        titleAr = "المكثر من الصلاة على النبي ﷺ",
        subtitleAr = "100+ تسبيحة وصلوات مسجلة",
        unlocked = settings.tasbeehTotal >= 100 || weeklySalawat >= 50,
        progressLabelAr = "${settings.tasbeehTotal + weeklySalawat}"
      ),
      IslamicBadge(
        id = "badge_prophets_scholar",
        titleAr = "دارس قصص الأنبياء",
        subtitleAr = "تصفّح قصص الأنبياء بعمق (10 صفحات)",
        unlocked = prophetsCompleted >= 1 || prophetsStarted >= 3,
        progressLabelAr = "بدأت $prophetsStarted • أتممت $prophetsCompleted"
      )
    )

    val summaryAr = when {
      overallScore >= 85 ->
        "ما شاء الله! تقييمك الأسبوعي $overallScore/100 ($activeDays أيام نشطة). التزامك متوازن بين الفرائض والقرآن والمنجيات، حافظ على هذا الثبات وزِد من قيام الليل."
      overallScore >= 65 ->
        "أداء طيب جداً بدرجة $overallScore/100 خلال $activeDays أيام نشطة. لديك أساس قوي، ومع تعزيز الأوراد اليومية الناقصة ستصل لقمة التميز بإذن الله."
      overallScore >= 35 ->
        "درجتك الأسبوعية $overallScore/100. لديك نواة صالحة قابلة للنمو السريع بالمداومة على آية الكرسي وسورة الملك وورد صفحتين يومياً."
      else ->
        "درجتك الحالية $overallScore/100 — ابدأ اليوم بخطوة يسيرة: سجل صلواتك الخمس واقرأ آية الكرسي الآن وستلاحظ ارتفاع مستواك فوراً."
    }

    return WeeklyAiEvaluation(
      weeklyScore = overallScore,
      tierTitleAr = tierAr,
      tierTitleEn = tierEn,
      categoryScores = categoryScores,
      weeklySummaryAr = summaryAr,
      strengthsAr = strengths,
      recommendations = recommendations,
      badges = badges,
      todayEntry = effectiveToday,
      activeDaysInWeek = activeDays,
      weeklyPrayersTotal = weeklyPrayers,
      weeklyQuranPagesTotal = weeklyQuranPages,
      weeklySalawatTotal = weeklySalawat
    )
  }
}
