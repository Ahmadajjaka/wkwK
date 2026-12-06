package com.example.voice

import kotlin.math.min

/**
 * Deterministic Arabic MSA + Colloquial NLU Parser with full-app scope:
 * handles all 114 Surahs, spoken numbers, compound multi-step commands,
 * context-aware field filling across all 13 screens, and local Q&A detection.
 */
object ArabicVoiceNluParser {

  private data class SurahNameEntry(val number: Int, val canonicalAr: String, val aliases: List<String>)

  private val surahEntries: List<SurahNameEntry> = listOf(
    1 to "الفاتحة", 2 to "البقرة", 3 to "ال عمران", 4 to "النساء", 5 to "المائدة", 6 to "الانعام",
    7 to "الاعراف", 8 to "الانفال", 9 to "التوبة", 10 to "يونس", 11 to "هود", 12 to "يوسف",
    13 to "الرعد", 14 to "ابراهيم", 15 to "الحجر", 16 to "النحل", 17 to "الاسراء", 18 to "الكهف",
    19 to "مريم", 20 to "طه", 21 to "الانبياء", 22 to "الحج", 23 to "المؤمنون", 24 to "النور",
    25 to "الفرقان", 26 to "الشعراء", 27 to "النمل", 28 to "القصص", 29 to "العنكبوت", 30 to "الروم",
    31 to "لقمان", 32 to "السجدة", 33 to "الاحزاب", 34 to "سبا", 35 to "فاطر", 36 to "يس",
    37 to "الصافات", 38 to "ص", 39 to "الزمر", 40 to "غافر", 41 to "فصلت", 42 to "الشورى",
    43 to "الزخرف", 44 to "الدخان", 45 to "الجاثية", 46 to "الاحقاف", 47 to "محمد", 48 to "الفتح",
    49 to "الحجرات", 50 to "ق", 51 to "الذاريات", 52 to "الطور", 53 to "النجم", 54 to "القمر",
    55 to "الرحمن", 56 to "الواقعة", 57 to "الحديد", 58 to "المجادلة", 59 to "الحشر", 60 to "الممتحنة",
    61 to "الصف", 62 to "الجمعة", 63 to "المنافقون", 64 to "التغابن", 65 to "الطلاق", 66 to "التحريم",
    67 to "الملك", 68 to "القلم", 69 to "الحاقة", 70 to "المعارج", 71 to "نوح", 72 to "الجن",
    73 to "المزمل", 74 to "المدثر", 75 to "القيامة", 76 to "الانسان", 77 to "المرسلات", 78 to "النبا",
    79 to "النازعات", 80 to "عبس", 81 to "التكوير", 82 to "الانفطار", 83 to "المطففين", 84 to "الانشقاق",
    85 to "البروج", 86 to "الطارق", 87 to "الاعلى", 88 to "الغاشية", 89 to "الفجر", 90 to "البلد",
    91 to "الشمس", 92 to "الليل", 93 to "الضحى", 94 to "الشرح", 95 to "التين", 96 to "العلق",
    97 to "القدر", 98 to "البينة", 99 to "الزلزلة", 100 to "العاديات", 101 to "القارعة", 102 to "التكاثر",
    103 to "العصر", 104 to "الهمزة", 105 to "الفيل", 106 to "قريش", 107 to "الماعون", 108 to "الكوثر",
    109 to "الكافرون", 110 to "النصر", 111 to "المسد", 112 to "الاخلاص", 113 to "الفلق", 114 to "الناس"
  ).map { (num, name) ->
    val norm = ArabicVoiceNormalizer.normalizeArabic(name)
    val noAl = if (norm.startsWith("ال") && norm.length > 3) norm.removePrefix("ال") else norm
    val extra = when (num) {
      36 -> listOf("ياسين", "يسين")
      18 -> listOf("كهف")
      2 -> listOf("بقره", "البقرة")
      112 -> listOf("قل هو الله احد", "التوحيد")
      94 -> listOf("الم نشرح", "الانشراح")
      111 -> listOf("تبت")
      67 -> listOf("تبارك")
      78 -> listOf("عم")
      else -> emptyList()
    }
    SurahNameEntry(num, name, (listOf(norm, noAl) + extra).distinct())
  }

  private val cityKeywords = listOf(
    "دمشق" to "دمشق - سوريا",
    "حلب" to "حلب - سوريا",
    "حمص" to "حمص - سوريا",
    "اللاذقيه" to "اللاذقية - سوريا",
    "حماه" to "حماة - سوريا",
    "مكه" to "مكة المكرمة",
    "المدينه" to "المدينة المنورة",
    "الرياض" to "الرياض",
    "القاهره" to "القاهرة",
    "عمان" to "عمّان",
    "دبي" to "دبي",
    "اسطنبول" to "إسطنبول",
    "لندن" to "لندن"
  )

  private val reciterKeywords = listOf(
    "العفاسي" to "مشاري راشد العفاسي",
    "مشاري" to "مشاري راشد العفاسي",
    "المنشاوي" to "محمد صديق المنشاوي",
    "عبد الباسط" to "عبد الباسط عبد الصمد",
    "عبدالباسط" to "عبد الباسط عبد الصمد",
    "الحصري" to "محمود خليل الحصري",
    "المعيقلي" to "ماهر المعيقلي",
    "السديس" to "عبد الرحمن السديس",
    "الشريم" to "سعود الشريم",
    "الحذيفي" to "علي الحذيفي",
    "الغامدي" to "سعد الغامدي",
    "الدوسري" to "ياسر الدوسري",
    "القطامي" to "ناصر القطامي",
    "بليله" to "بندر بليلة"
  )

  fun parse(
    rawInput: String,
    session: VoiceSessionContextMemory = VoiceSessionContextMemory()
  ): VoiceIntentEnvelope {
    val trimmed = rawInput.trim()
    val norm = ArabicVoiceNormalizer.normalizeArabic(trimmed)
    if (norm.length < 2) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.CLARIFY_REQUEST,
        rawTranscript = trimmed,
        normalizedText = norm,
        confidence = 0.2f,
        sensitivity = VoiceIntentSensitivity.READ_ONLY
      )
    }

    // Check compound multi-clause commands split on " ثم " / " وبعدين " / " و" when clear multiple verbs appear
    val clauses = splitCompoundClauses(norm)
    if (clauses.size > 1) {
      val stepEnvelopes = clauses.mapNotNull { clause ->
        val sub = parseSingleClause(clause, clause, session)
        if (sub.intentType == VoiceIntentType.CLARIFY_REQUEST || sub.confidence < 0.45f) null else sub
      }
      if (stepEnvelopes.size >= 2) {
        val maxSensitivity = if (stepEnvelopes.any { it.sensitivity == VoiceIntentSensitivity.ADMIN_PRIVILEGED }) {
          VoiceIntentSensitivity.ADMIN_PRIVILEGED
        } else if (stepEnvelopes.any { it.sensitivity == VoiceIntentSensitivity.STATE_MUTATION }) {
          VoiceIntentSensitivity.STATE_MUTATION
        } else {
          stepEnvelopes.first().sensitivity
        }
        return VoiceIntentEnvelope(
          intentType = stepEnvelopes.first().intentType,
          rawTranscript = trimmed,
          normalizedText = norm,
          confidence = stepEnvelopes.minOf { it.confidence },
          sensitivity = maxSensitivity,
          targetScreen = stepEnvelopes.lastOrNull { it.targetScreen != null }?.targetScreen,
          slots = stepEnvelopes.first().slots,
          steps = stepEnvelopes
        )
      }
    }

    return parseSingleClause(trimmed, norm, session)
  }

  private fun splitCompoundClauses(norm: String): List<String> {
    val splitPattern = Regex("\\s+(?:ثم|وبعدين|وبعدها|و)\\s+")
    val verbTriggers = listOf(
      "افتح", "شغل", "غير", "فعل", "عطل", "اوقف", "اقرا", "ابحث", "سبح", "صفر", "زد", "زود",
      "احفظ", "انتقل", "وديني", "روح", "نزل", "اعرض", "ارسل", "اضف", "ادرج", "اسال"
    )
    // Split either explicit connectors (" ثم ", " وبعدين ") or " و<verb>"
    var prepared = norm
      .replace(" ثم ", " | ")
      .replace(" وبعدين ", " | ")
      .replace(" وبعدها ", " | ")
    for (v in verbTriggers) {
      prepared = prepared.replace(Regex("\\s+و${Regex.escape(v)}(?=\\s|$)"), " | $v")
    }
    return prepared.split("|").map { it.trim() }.filter { it.length >= 3 }
  }

  private fun parseSingleClause(
    raw: String,
    norm: String,
    session: VoiceSessionContextMemory
  ): VoiceIntentEnvelope {
    val activeScreen = session.activeScreen
    val numbers = ArabicVoiceNormalizer.extractSpokenNumbers(norm)

    // 1. Admin privileged commands
    if (containsAny(norm, "ارسل اشعار", "ابعث اشعار", "انشر اعلان", "نشر اعلان", "ارسل اعلان", "اشعار للمستخدمين")) {
      val msgBody = extractAfterKeywords(
        raw,
        listOf("ارسل اشعار للمستخدمين", "انشر اعلان", "ارسل اشعار", "اشعار للمستخدمين", "اعلان", "بشأن", "عن", "نص")
      ).ifBlank { raw }
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.ADMIN_SEND_ANNOUNCEMENT,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.90f,
        sensitivity = VoiceIntentSensitivity.ADMIN_PRIVILEGED,
        targetScreen = VoiceScreenContext.ADMIN,
        slots = mapOf("title" to "تنبيه من الإدارة", "body" to msgBody)
      )
    }

    if (containsAny(norm, "اضف مشرف", "ادرج ايميل", "ادع ادمن", "مشرف جديد", "اضافه ادمن", "دعوه ادمن")) {
      val emailCandidate = Regex("[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}").find(raw)?.value.orEmpty()
      val fieldValue = emailCandidate.ifBlank {
        extractAfterKeywords(raw, listOf("ايميله", "ايميل", "بريد", "البريد")).trim()
      }
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.ADMIN_PREPARE_INVITE_EMAIL,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.88f,
        sensitivity = VoiceIntentSensitivity.ADMIN_PRIVILEGED,
        targetScreen = VoiceScreenContext.ADMIN,
        slots = mapOf("email" to fieldValue)
      )
    }

    if (containsAny(norm, "حدث الاداره", "حدث لوحه التحكم", "تحديث لوحه التحكم", "افتح لوحه الادمن", "لوحه الاداره", "لوحه التحكم")) {
      val isRefresh = containsAny(norm, "حدث", "تحديث")
      return VoiceIntentEnvelope(
        intentType = if (isRefresh) VoiceIntentType.ADMIN_REFRESH_DASHBOARD else VoiceIntentType.NAVIGATE_SCREEN,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.90f,
        sensitivity = if (isRefresh) VoiceIntentSensitivity.ADMIN_PRIVILEGED else VoiceIntentSensitivity.NAVIGATE,
        targetScreen = VoiceScreenContext.ADMIN
      )
    }

    // 2. Pro activation / restore
    if (containsAny(norm, "استعد اشتراكي", "استعاده الاشتراك", "تحقق من البرو", "حاله البرو")) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.RESTORE_PRO,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.91f,
        sensitivity = VoiceIntentSensitivity.NAVIGATE,
        targetScreen = VoiceScreenContext.PRO
      )
    }

    if (containsAny(norm, "كود التفعيل", "رمز التفعيل", "فعل كود", "فعل رمز", "ادخل كود", "حط الكود")) {
      val codeCandidate = extractActivationCode(raw)
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.REDEEM_PRO_CODE,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.89f,
        sensitivity = VoiceIntentSensitivity.STATE_MUTATION,
        targetScreen = VoiceScreenContext.PRO,
        slots = mapOf("code" to codeCandidate)
      )
    }

    // 3. Theme / Language toggles
    if (containsAny(norm, "الوضع الليلي", "الوضع الداكن", "الثيم الداكن", "الوضع النهاري", "الوضع الفاتح", "غير الثيم")) {
      val enableDark = containsAny(norm, "ليلي", "داكن") && !containsAny(norm, "نهاري", "فاتح", "اوقف", "الغي")
      val toggleWordOnly = !containsAny(norm, "ليلي", "داكن", "نهاري", "فاتح")
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.TOGGLE_THEME,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.92f,
        sensitivity = VoiceIntentSensitivity.STATE_MUTATION,
        slots = mapOf("mode" to if (toggleWordOnly) "toggle" else if (enableDark) "dark" else "light")
      )
    }

    if (containsAny(norm, "اللغه الانجليزيه", "اللغه العربيه", "غير اللغه", "switch to english", "arabic language")) {
      val lang = when {
        containsAny(norm, "انجليز", "english") -> "en"
        containsAny(norm, "عرب", "arabic") -> "ar"
        else -> "toggle"
      }
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.TOGGLE_LANGUAGE,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.90f,
        sensitivity = VoiceIntentSensitivity.STATE_MUTATION,
        slots = mapOf("language" to lang)
      )
    }

    // 4. Audio controls & Reciters
    if (containsAny(norm, "اوقف التلاوه", "توقيف التلاوه", "توقيف التسجيل", "وقف الصوت", "ايقاف التلاوه", "اسكت")) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.CONTROL_AUDIO_PLAYBACK,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.95f,
        sensitivity = VoiceIntentSensitivity.LOW_RISK_PLAY,
        slots = mapOf("action" to "stop")
      )
    }
    if (containsAny(norm, "ايقاف مؤقت", "وقف مؤقت", "استئناف التلاوه", "تابع التلاوه", "كمل التلاوه")) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.CONTROL_AUDIO_PLAYBACK,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.92f,
        sensitivity = VoiceIntentSensitivity.LOW_RISK_PLAY,
        slots = mapOf("action" to "toggle_pause")
      )
    }
    if (containsAny(norm, "السوره التاليه", "التلاوه التاليه")) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.CONTROL_AUDIO_PLAYBACK,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.90f,
        sensitivity = VoiceIntentSensitivity.LOW_RISK_PLAY,
        slots = mapOf("action" to "next")
      )
    }
    if (containsAny(norm, "السوره السابقه", "التلاوه السابقه")) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.CONTROL_AUDIO_PLAYBACK,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.90f,
        sensitivity = VoiceIntentSensitivity.LOW_RISK_PLAY,
        slots = mapOf("action" to "previous")
      )
    }

    val matchedSurah = findMatchedSurah(norm)
    val matchedReciter = findMatchedReciter(norm)

    if (containsAny(norm, "نزل", "تحميل", "حمل") && matchedSurah != null) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.DOWNLOAD_SURAH_AUDIO,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.89f,
        sensitivity = VoiceIntentSensitivity.STATE_MUTATION,
        targetScreen = VoiceScreenContext.AUDIO,
        slots = buildMap {
          put("surahNumber", matchedSurah.number.toString())
          put("surahNameAr", matchedSurah.canonicalAr)
          if (matchedReciter != null) put("reciterName", matchedReciter)
        }
      )
    }

    if (matchedReciter != null && containsAny(norm, "غير القارئ", "اختر القارئ", "بدل القارئ", "بصوت القارئ") && matchedSurah == null) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.SWITCH_RECITER,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.91f,
        sensitivity = VoiceIntentSensitivity.LOW_RISK_PLAY,
        targetScreen = VoiceScreenContext.AUDIO,
        slots = mapOf("reciterName" to matchedReciter)
      )
    }

    if (containsAny(norm, "شغل", "اسمع", "سمعني", "تلاوه", "رتل", "اتلو") && (matchedSurah != null || matchedReciter != null)) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.PLAY_QURAN_RECITATION,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.94f,
        sensitivity = VoiceIntentSensitivity.LOW_RISK_PLAY,
        targetScreen = VoiceScreenContext.AUDIO,
        slots = buildMap {
          put("surahNumber", (matchedSurah?.number ?: session.lastSurahNumber).toString())
          put("surahNameAr", matchedSurah?.canonicalAr ?: "السورة الحالية")
          if (matchedReciter != null) put("reciterName", matchedReciter)
        }
      )
    }

    // 5. Tasbeeh & Electronic Counter commands
    if (containsAny(norm, "صفر العداد", "تصفير العداد", "صفر التسبيح", "اعد العداد", "امسح العداد", "اعاده ضبط العداد")) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.RESET_TASBEEH,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.94f,
        sensitivity = VoiceIntentSensitivity.STATE_MUTATION,
        targetScreen = if (activeScreen == VoiceScreenContext.ADHKAR) VoiceScreenContext.ADHKAR else VoiceScreenContext.COUNTER
      )
    }

    if (containsAny(norm, "اضبط الهدف", "هدف العداده", "هدف التسبيح", "اجعل الهدف", "حدد الهدف")) {
      val goalNum = numbers.firstOrNull()?.coerceIn(1, 100000) ?: 33
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.SET_COUNTER_GOAL,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.90f,
        sensitivity = VoiceIntentSensitivity.STATE_MUTATION,
        targetScreen = VoiceScreenContext.COUNTER,
        slots = mapOf("goal" to goalNum.toString())
      )
    }

    if (containsAny(norm, "انقص", "نقص", "قلل") && (containsAny(norm, "تسبيح", "العداد") || activeScreen == VoiceScreenContext.COUNTER)) {
      val delta = numbers.firstOrNull()?.coerceIn(1, 1000) ?: 1
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.DECREMENT_TASBEEH,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.89f,
        sensitivity = VoiceIntentSensitivity.STATE_MUTATION,
        slots = mapOf("delta" to delta.toString())
      )
    }

    if (containsAny(norm, "سبح", "سجل تسبيح", "زد التسبيح", "زود التسبيح", "عد التسبيح", "استغفر", "كبر", "احسب")) {
      val delta = numbers.firstOrNull()?.coerceIn(1, 1000) ?: 1
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.INCREMENT_TASBEEH,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.92f,
        sensitivity = VoiceIntentSensitivity.STATE_MUTATION,
        slots = mapOf("delta" to delta.toString())
      )
    }

    // 6. Prayer & Qibla commands
    val matchedCity = findMatchedCity(norm)
    if (matchedCity != null && containsAny(norm, "غير المدينه", "اختر مدينه", "حول ل", "اضبط مدينه", "المدينه الي", "توقيت")) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.CHANGE_PRAYER_CITY,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.93f,
        sensitivity = VoiceIntentSensitivity.STATE_MUTATION,
        targetScreen = VoiceScreenContext.PRAYERS,
        slots = mapOf("cityName" to matchedCity)
      )
    }

    if (containsAny(norm, "تنبيه", "الاذان", "اذان", "اشعارات الصلاه") &&
      containsAny(norm, "فعل", "شغل", "عطل", "اوقف", "الغي")
    ) {
      val enable = containsAny(norm, "فعل", "شغل") && !containsAny(norm, "عطل", "اوقف", "الغي")
      val prayerKey = detectSinglePrayerKey(norm)
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.TOGGLE_ADHAN_ALERTS,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.90f,
        sensitivity = VoiceIntentSensitivity.STATE_MUTATION,
        targetScreen = VoiceScreenContext.PRAYERS,
        slots = buildMap {
          put("enabled", enable.toString())
          if (prayerKey != null) put("prayerKey", prayerKey)
        }
      )
    }

    if (containsAny(norm, "القبله", "اتجاه القبله", "وين القبله")) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.READ_QIBLA_DIRECTION,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.93f,
        sensitivity = VoiceIntentSensitivity.READ_ONLY,
        targetScreen = VoiceScreenContext.PRAYERS
      )
    }

    if (containsAny(norm, "مواقيت الصلاه", "اوقات الصلاه", "متي الصلاه", "الصلاه القادمه", "كم تبقي للصلاه", "موعد الفجر", "موعد الظهر", "موعد العصر", "موعد المغرب", "موعد العشاء")) {
      val prayerFocus = detectSinglePrayerKey(norm)
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.READ_PRAYER_TIMES,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.94f,
        sensitivity = VoiceIntentSensitivity.READ_ONLY,
        targetScreen = VoiceScreenContext.PRAYERS,
        slots = buildMap { if (prayerFocus != null) put("prayerKey", prayerFocus) }
      )
    }

    // 7. Quran reading, Tafsir, Bookmarks, Page navigation, Search
    if (containsAny(norm, "تفسير", "معني الايه", "شرح الايه")) {
      val ayahNum = numbers.firstOrNull()?.coerceIn(1, 286) ?: session.lastAyahNumber
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.READ_TAFSIR,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.91f,
        sensitivity = VoiceIntentSensitivity.READ_ONLY,
        slots = buildMap {
          put("surahNumber", (matchedSurah?.number ?: session.lastSurahNumber).toString())
          put("ayahNumber", ayahNum.toString())
        }
      )
    }

    if (containsAny(norm, "احفظ علامه", "علامه مرجعيه", "احفظ الايه", "مفضله")) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.TOGGLE_QURAN_BOOKMARK,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.89f,
        sensitivity = VoiceIntentSensitivity.STATE_MUTATION,
        slots = mapOf(
          "surahNumber" to (matchedSurah?.number ?: session.lastSurahNumber).toString(),
          "ayahNumber" to (numbers.firstOrNull() ?: session.lastAyahNumber).toString()
        )
      )
    }

    if (activeScreen == VoiceScreenContext.SURAH_READER && containsAny(norm, "الصفحه التاليه", "اقلب الصفحه", "التالي")) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.TURN_MUSHAF_PAGE,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.90f,
        sensitivity = VoiceIntentSensitivity.NAVIGATE,
        slots = mapOf("direction" to "next")
      )
    }
    if (activeScreen == VoiceScreenContext.SURAH_READER && containsAny(norm, "الصفحه السابقه", "ارجع صفحه", "السابق")) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.TURN_MUSHAF_PAGE,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.90f,
        sensitivity = VoiceIntentSensitivity.NAVIGATE,
        slots = mapOf("direction" to "previous")
      )
    }

    // Hadith collections & search
    val hadithCollection = detectHadithCollection(norm)
    if (hadithCollection != null && !containsAny(norm, "ابحث", "دور")) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.SELECT_HADITH_COLLECTION,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.91f,
        sensitivity = VoiceIntentSensitivity.NAVIGATE,
        targetScreen = VoiceScreenContext.HADITH,
        slots = mapOf("collectionId" to hadithCollection)
      )
    }

    // Generic Search or Context-Aware Field Fill
    if (containsAny(norm, "ابحث", "دور", "فتش", "بحث عن", "جد")) {
      val query = extractSearchQuery(raw)
      if (query.isNotBlank()) {
        val searchInHadith = containsAny(norm, "حديث", "احاديث", "البخاري", "مسلم") ||
          (activeScreen == VoiceScreenContext.HADITH && !containsAny(norm, "قران", "ايه", "سوره"))
        val searchInAi = activeScreen == VoiceScreenContext.MAMO_AI && !containsAny(norm, "قران", "حديث")
        return when {
          searchInHadith -> VoiceIntentEnvelope(
            intentType = VoiceIntentType.SEARCH_HADITH,
            rawTranscript = raw,
            normalizedText = norm,
            confidence = 0.91f,
            sensitivity = VoiceIntentSensitivity.NAVIGATE,
            targetScreen = VoiceScreenContext.HADITH,
            slots = mapOf("query" to query)
          )
          searchInAi -> VoiceIntentEnvelope(
            intentType = VoiceIntentType.FILL_ACTIVE_SCREEN_FIELD,
            rawTranscript = raw,
            normalizedText = norm,
            confidence = 0.87f,
            sensitivity = VoiceIntentSensitivity.NAVIGATE,
            targetScreen = VoiceScreenContext.MAMO_AI,
            slots = mapOf("fieldKey" to "mamo_ai_input", "value" to query)
          )
          else -> VoiceIntentEnvelope(
            intentType = VoiceIntentType.SEARCH_QURAN,
            rawTranscript = raw,
            normalizedText = norm,
            confidence = 0.92f,
            sensitivity = VoiceIntentSensitivity.READ_ONLY,
            targetScreen = VoiceScreenContext.QURAN,
            slots = mapOf("query" to query)
          )
        }
      }
    }

    // Page jump (even paired with Surah, e.g. "افتح سورة الكهف صفحة ٢٩٣")
    val explicitPageMatch = containsAny(norm, "صفحه", "ص ") && numbers.isNotEmpty()
    if (explicitPageMatch) {
      val pageVal = numbers.last().coerceIn(1, 604)
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.OPEN_QURAN_PAGE,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.94f,
        sensitivity = VoiceIntentSensitivity.NAVIGATE,
        targetScreen = VoiceScreenContext.SURAH_READER,
        slots = buildMap {
          put("pageNumber", pageVal.toString())
          if (matchedSurah != null) put("surahNumber", matchedSurah.number.toString())
        }
      )
    }

    // Open specific Surah
    if (matchedSurah != null && containsAny(norm, "افتح", "اقرا", "سوره", "وديني", "روح", "اعرض")) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.OPEN_QURAN_SURAH,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.94f,
        sensitivity = VoiceIntentSensitivity.NAVIGATE,
        targetScreen = VoiceScreenContext.SURAH_READER,
        slots = mapOf(
          "surahNumber" to matchedSurah.number.toString(),
          "surahNameAr" to matchedSurah.canonicalAr
        )
      )
    }

    // 8. Adhkar & Islamic Content categories
    val adhkarCat = detectAdhkarCategory(norm)
    if (adhkarCat != null) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.OPEN_ADHKAR_CATEGORY,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.91f,
        sensitivity = VoiceIntentSensitivity.NAVIGATE,
        targetScreen = VoiceScreenContext.ADHKAR,
        slots = mapOf("categoryId" to adhkarCat)
      )
    }

    val islamicSection = detectIslamicSection(norm)
    if (islamicSection != null) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.OPEN_ISLAMIC_SECTION,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.90f,
        sensitivity = VoiceIntentSensitivity.NAVIGATE,
        targetScreen = VoiceScreenContext.ISLAMIC_CONTENT,
        slots = mapOf("section" to islamicSection)
      )
    }

    // 9. Daily inspiration readout
    if (containsAny(norm, "حديث اليوم", "نصيحه اليوم", "ذكر اليوم")) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.READ_DAILY_INSPIRATION,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.90f,
        sensitivity = VoiceIntentSensitivity.READ_ONLY
      )
    }

    // 10. Help / Capabilities
    if (containsAny(norm, "ماذا تستطيع", "كيف تساعدني", "ما هي الاوامر", "المساعده", "ساعدني")) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.HELP_CAPABILITIES,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.90f,
        sensitivity = VoiceIntentSensitivity.READ_ONLY
      )
    }

    // 11. Screen navigation ("افتح المصحف", "وديني على الصوتيات", etc.)
    val navScreen = detectScreenNavigation(norm)
    if (navScreen != null) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.NAVIGATE_SCREEN,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.90f,
        sensitivity = VoiceIntentSensitivity.NAVIGATE,
        targetScreen = navScreen
      )
    }

    // 12. Context-aware direct input on MAMO_AI or PRO when user dictates text directly
    if (activeScreen == VoiceScreenContext.MAMO_AI && norm.split(" ").size >= 2) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.FILL_ACTIVE_SCREEN_FIELD,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.80f,
        sensitivity = VoiceIntentSensitivity.NAVIGATE,
        targetScreen = VoiceScreenContext.MAMO_AI,
        slots = mapOf("fieldKey" to "mamo_ai_input", "value" to raw)
      )
    }

    // 13. Natural Islamic question or Conversational Q&A
    if (isNaturalQuestionOrGreeting(norm)) {
      return VoiceIntentEnvelope(
        intentType = VoiceIntentType.LOCAL_QA,
        rawTranscript = raw,
        normalizedText = norm,
        confidence = 0.82f,
        sensitivity = VoiceIntentSensitivity.READ_ONLY,
        slots = mapOf("question" to raw)
      )
    }

    // Fallback: ask for clarification clearly
    return VoiceIntentEnvelope(
      intentType = VoiceIntentType.CLARIFY_REQUEST,
      rawTranscript = raw,
      normalizedText = norm,
      confidence = 0.35f,
      sensitivity = VoiceIntentSensitivity.READ_ONLY
    )
  }

  private fun findMatchedSurah(norm: String): SurahNameEntry? {
    // Explicit "سورة <name>" match first
    val surahIdx = norm.indexOf("سوره ")
    val searchSlice = if (surahIdx >= 0) norm.substring(surahIdx + 5).trim() else norm

    // Longest alias match wins so "ال عمران" beats "عمران" or "الرحمن" beats short tokens
    var best: SurahNameEntry? = null
    var bestLen = 0
    for (entry in surahEntries) {
      for (alias in entry.aliases) {
        if (alias.length < 2) continue
        val boundaryMatch = Regex("(?:^|\\s)${Regex.escape(alias)}(?:\\s|$)").containsMatchIn(searchSlice) ||
          Regex("(?:^|\\s)${Regex.escape(alias)}(?:\\s|$)").containsMatchIn(norm)
        if (boundaryMatch && alias.length > bestLen) {
          best = entry
          bestLen = alias.length
        }
      }
    }
    if (best != null) return best

    // Fuzzy tolerance for minor ASR typos when "سورة" was explicitly spoken
    if (surahIdx >= 0) {
      val firstWord = searchSlice.split(" ").firstOrNull().orEmpty()
      if (firstWord.length >= 3) {
        var minDist = 2
        var fuzzyHit: SurahNameEntry? = null
        for (entry in surahEntries) {
          for (alias in entry.aliases) {
            if (alias.length >= 3) {
              val d = ArabicVoiceNormalizer.levenshtein(firstWord, alias)
              if (d <= 1 && d < minDist) {
                minDist = d
                fuzzyHit = entry
              }
            }
          }
        }
        if (fuzzyHit != null) return fuzzyHit
      }
    }
    return null
  }

  private fun findMatchedCity(norm: String): String? {
    return cityKeywords.firstOrNull { (key, _) -> norm.contains(key) }?.second
  }

  private fun findMatchedReciter(norm: String): String? {
    return reciterKeywords.firstOrNull { (key, _) -> norm.contains(key) }?.second
  }

  private fun detectSinglePrayerKey(norm: String): String? = when {
    norm.contains("فجر") -> "fajr"
    norm.contains("ظهر") -> "dhuhr"
    norm.contains("عصر") -> "asr"
    norm.contains("مغرب") -> "maghrib"
    norm.contains("عشاء") -> "isha"
    else -> null
  }

  private fun detectHadithCollection(norm: String): String? = when {
    norm.contains("البخاري") || norm.contains("بخاري") -> "bukhari"
    norm.contains("مسلم") -> "muslim"
    norm.contains("ابو داود") || norm.contains("ابي داود") -> "abudawud"
    norm.contains("الترمذي") || norm.contains("ترمذي") -> "tirmidhi"
    norm.contains("النسائي") || norm.contains("نسائي") -> "nasai"
    norm.contains("ابن ماجه") || norm.contains("ماجه") -> "ibnmajah"
    else -> null
  }

  private fun detectAdhkarCategory(norm: String): String? = when {
    norm.contains("اذكار الصباح") || (norm.contains("اذكار") && norm.contains("صباح")) -> "morning"
    norm.contains("اذكار المساء") || (norm.contains("اذكار") && norm.contains("مساء")) -> "evening"
    norm.contains("اذكار النوم") -> "sleep"
    norm.contains("بعد الصلاه") || norm.contains("اذكار الصلاه") -> "after_prayer"
    norm.contains("اذكار المسجد") -> "mosque"
    else -> null
  }

  private fun detectIslamicSection(norm: String): String? = when {
    norm.contains("قصص الانبياء") || norm.contains("الانبياء") -> "prophets"
    norm.contains("السيره") -> "seerah"
    norm.contains("السنه") || norm.contains("الرواتب") || norm.contains("الاخلاق النبويه") -> "sunnah"
    norm.contains("اسماء الله") -> "names"
    norm.contains("الرقيه") -> "ruqyah"
    norm.contains("التقويم الهجري") || norm.contains("الهجري") -> "hijri"
    norm.contains("رمضان") -> "ramadan"
    else -> null
  }

  private fun detectScreenNavigation(norm: String): VoiceScreenContext? = when {
    containsAny(norm, "الرئيسيه", "الصفحه الرئيسيه", "البيت") -> VoiceScreenContext.HOME
    containsAny(norm, "المصحف", "القران", "قائمه السور") -> VoiceScreenContext.QURAN
    containsAny(norm, "التلاوات", "الصوتيات", "القراء", "مكتبه الصوت") -> VoiceScreenContext.AUDIO
    containsAny(norm, "مواقيت", "الصلاه", "القبله") -> VoiceScreenContext.PRAYERS
    containsAny(norm, "العداده", "المسبحه الالكترونيه") -> VoiceScreenContext.COUNTER
    containsAny(norm, "الاذكار", "التسبيح") -> VoiceScreenContext.ADHKAR
    containsAny(norm, "الحديث", "الاحاديث") -> VoiceScreenContext.HADITH
    containsAny(norm, "المحتوي الاسلامي", "القصص الاسلاميه") -> VoiceScreenContext.ISLAMIC_CONTENT
    containsAny(norm, "مامو الذكي", "mamo ai", "الذكاء السحابي") -> VoiceScreenContext.MAMO_AI
    containsAny(norm, "البرو", "الاشتراك", "mamo pro") -> VoiceScreenContext.PRO
    containsAny(norm, "الادمن", "الاداره") -> VoiceScreenContext.ADMIN
    containsAny(norm, "المزيد", "الخدمات", "الاعدادات") -> VoiceScreenContext.MORE
    else -> null
  }

  private fun extractSearchQuery(raw: String): String {
    val prefixes = listOf(
      "ابحث في القران عن", "ابحث في المصحف عن", "ابحث في الاحاديث عن", "ابحث في الحديث عن",
      "دورلي على", "دور على", "ابحث عن", "ابحث على", "فتش عن", "جد لي", "بحث عن"
    )
    var out = raw.trim()
    for (p in prefixes) {
      val normPrefix = ArabicVoiceNormalizer.normalizeArabic(p)
      val normOut = ArabicVoiceNormalizer.normalizeArabic(out)
      if (normOut.startsWith(normPrefix)) {
        val dropWords = p.split(" ").size
        out = out.split(Regex("\\s+")).drop(dropWords).joinToString(" ").trim()
        break
      }
    }
    return out
  }

  private fun extractAfterKeywords(raw: String, keywords: List<String>): String {
    val normRaw = ArabicVoiceNormalizer.normalizeArabic(raw)
    for (k in keywords) {
      val normK = ArabicVoiceNormalizer.normalizeArabic(k)
      val idx = normRaw.indexOf(normK)
      if (idx >= 0) {
        val after = normRaw.substring(idx + normK.length).trim()
        if (after.isNotBlank()) return after
      }
    }
    return ""
  }

  private fun extractActivationCode(raw: String): String {
    val token = Regex("\\b[A-Za-z0-9\\-_]{4,24}\\b").findAll(raw)
      .map { it.value }
      .firstOrNull { it.any(Char::isDigit) || it.uppercase() == it && it.length >= 4 }
    return token?.uppercase() ?: raw.replace(Regex(".*?(?:كود|رمز)\\s*(?:التفعيل)?"), "").trim().uppercase()
  }

  private fun isNaturalQuestionOrGreeting(norm: String): Boolean {
    return containsAny(
      norm,
      "السلام عليكم", "مرحبا", "اهلا", "صباح الخير", "مساء الخير", "شكرا", "جزاك الله",
      "ما هو", "ما هي", "ما فضل", "كيف", "لماذا", "كم عدد", "اذكر لي", "حدثني عن", "من هو"
    )
  }

  private fun containsAny(norm: String, vararg terms: String): Boolean =
    terms.any { norm.contains(ArabicVoiceNormalizer.normalizeArabic(it)) }
}
