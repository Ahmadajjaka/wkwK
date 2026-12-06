package com.example.voice

import com.example.data.local.MamoDatabase
import com.example.data.local.VoiceActivityLogEntity
import com.example.data.repository.DailyInspirationSnapshot
import com.example.ui.viewmodel.PrayerQiblaUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class VoiceExecutionStatus {
  EXECUTED,
  CONFIRM_REQUIRED,
  DENIED,
  CLARIFY
}

data class VoiceExecutionOutcome(
  val status: VoiceExecutionStatus,
  val replyAr: String,
  val replyEn: String,
  val pendingConfirmation: PendingVoiceConfirmation? = null,
  val updatedSession: VoiceSessionContextMemory,
  val actionBadgeAr: String? = null
)

interface VoiceActionBridge {
  fun navigateToScreen(screen: VoiceScreenContext)
  fun openSurah(surahNumber: Int)
  fun openQuranPage(pageNumber: Int)
  fun searchQuran(query: String)
  fun toggleQuranBookmark(surahNumber: Int, ayahNumber: Int)
  fun turnMushafPage(direction: String): Int?
  fun playQuranRecitation(surahNumber: Int, reciterNameHint: String?)
  fun controlAudioPlayback(action: String): String
  fun switchReciter(reciterNameHint: String): String
  fun downloadSurahAudio(surahNumber: Int, reciterNameHint: String?): String
  fun currentPrayerState(): PrayerQiblaUiState
  fun changePrayerCity(cityName: String): Boolean
  fun toggleAdhanAlerts(enabled: Boolean, prayerKey: String?)
  fun openAdhkarCategory(categoryId: String)
  fun incrementTasbeeh(delta: Int): Long
  fun decrementTasbeeh(delta: Int): Long
  fun resetTasbeeh()
  fun setCounterGoal(goal: Int)
  fun selectHadithCollection(collectionId: String)
  fun searchHadith(query: String)
  fun openIslamicSection(section: String)
  fun toggleTheme(mode: String)
  fun toggleLanguage(lang: String)
  fun redeemProCode(code: String)
  fun restoreProEntitlement()
  fun currentDailyInspiration(): DailyInspirationSnapshot
  fun isVerifiedAdmin(): Boolean
  fun refreshAdminDashboard()
  fun publishAdminAnnouncement(title: String, body: String)
  suspend fun emitFieldUpdate(event: ScreenFieldUpdateEvent)
}

/**
 * Safe internal application service gateway that maps validated typed [VoiceIntentEnvelope]
 * intents to real app ViewModels, Room DAOs, and Navigation routes.
 * Never executes raw SQL or system commands; enforces Admin authorization & confirmation gates.
 */
class VoiceCommandExecutor(
  private val db: MamoDatabase,
  private val knowledgeEngine: LocalLlmAndKnowledgeEngine,
  private val nluParser: ArabicVoiceNluParser = ArabicVoiceNluParser
) {

  suspend fun execute(
    envelope: VoiceIntentEnvelope,
    session: VoiceSessionContextMemory,
    bridge: VoiceActionBridge,
    confirmedByUser: Boolean = false
  ): VoiceExecutionOutcome = withContext(Dispatchers.IO) {
    val activeSteps = envelope.steps.ifEmpty { listOf(envelope) }

    // 1. Strict RBAC enforcement before even asking for confirmation
    val hasAdminStep = envelope.sensitivity == VoiceIntentSensitivity.ADMIN_PRIVILEGED ||
      activeSteps.any { it.sensitivity == VoiceIntentSensitivity.ADMIN_PRIVILEGED }
    if (hasAdminStep && !bridge.isVerifiedAdmin()) {
      val deniedMsg = "غير مصرح: هذه العملية تتطلب صلاحيات مشرف موثق ومفعل بمفتاح API في لوحة الإدارة."
      logActivity(
        screen = session.activeScreen,
        actionType = envelope.intentType.name,
        summaryAr = deniedMsg,
        status = VoiceExecutionStatus.DENIED,
        confirmed = false
      )
      return@withContext VoiceExecutionOutcome(
        status = VoiceExecutionStatus.DENIED,
        replyAr = deniedMsg,
        replyEn = "Unauthorized: Verified Admin privileges required.",
        updatedSession = session,
        actionBadgeAr = "مرفوض أمنياً"
      )
    }

    // 2. Interactive Confirmation Gate for state-mutating or admin actions
    if (envelope.requiresUserConfirmation() && !confirmedByUser) {
      val confirmSummary = buildConfirmationSummaryAr(activeSteps)
      val pending = PendingVoiceConfirmation(
        envelope = envelope,
        summaryAr = confirmSummary,
        summaryEn = "Confirm executing: ${envelope.intentType.name}",
        screenContext = envelope.targetScreen ?: session.activeScreen
      )
      val prompt = "للتأكيد: $confirmSummary. هل تريد تنفيذ هذا الإجراء الآن؟"
      logActivity(
        screen = session.activeScreen,
        actionType = envelope.intentType.name,
        summaryAr = "بانتظار تأكيد المستخدم: $confirmSummary",
        status = VoiceExecutionStatus.CONFIRM_REQUIRED,
        confirmed = false
      )
      return@withContext VoiceExecutionOutcome(
        status = VoiceExecutionStatus.CONFIRM_REQUIRED,
        replyAr = prompt,
        replyEn = pending.summaryEn,
        pendingConfirmation = pending,
        updatedSession = session,
        actionBadgeAr = "بانتظار التأكيد"
      )
    }

    // 3. Execute steps sequentially and maintain conversation/session memory
    var currentSession = session
    val stepMessages = mutableListOf<String>()
    var finalStatus = VoiceExecutionStatus.EXECUTED
    var badgeAr: String? = null

    for (step in activeSteps) {
      val stepResult = executeSingleStep(step, currentSession, bridge)
      currentSession = stepResult.updatedSession
      stepMessages.add(stepResult.replyAr)
      if (stepResult.status == VoiceExecutionStatus.CLARIFY && activeSteps.size == 1) {
        finalStatus = VoiceExecutionStatus.CLARIFY
      } else if (stepResult.status == VoiceExecutionStatus.DENIED) {
        finalStatus = VoiceExecutionStatus.DENIED
      }
      if (stepResult.badgeAr != null) {
        badgeAr = stepResult.badgeAr
      }
    }

    val combinedReply = stepMessages.distinct().joinToString(" • ")
    logActivity(
      screen = currentSession.activeScreen,
      actionType = envelope.intentType.name,
      summaryAr = combinedReply.take(220),
      status = finalStatus,
      confirmed = confirmedByUser || !envelope.requiresUserConfirmation()
    )

    VoiceExecutionOutcome(
      status = finalStatus,
      replyAr = combinedReply,
      replyEn = combinedReply,
      updatedSession = currentSession,
      actionBadgeAr = badgeAr ?: intentBadgeAr(envelope.intentType)
    )
  }

  private data class SingleStepResult(
    val status: VoiceExecutionStatus,
    val replyAr: String,
    val updatedSession: VoiceSessionContextMemory,
    val badgeAr: String? = null
  )

  private suspend fun executeSingleStep(
    step: VoiceIntentEnvelope,
    session: VoiceSessionContextMemory,
    bridge: VoiceActionBridge
  ): SingleStepResult {
    return when (step.intentType) {
      VoiceIntentType.NAVIGATE_SCREEN -> {
        val target = step.targetScreen ?: VoiceScreenContext.HOME
        withContext(Dispatchers.Main) { bridge.navigateToScreen(target) }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "تم فتح شاشة ${target.titleAr}.",
          updatedSession = session.copy(activeScreen = target),
          badgeAr = target.titleAr
        )
      }

      VoiceIntentType.OPEN_QURAN_SURAH -> {
        val surahNum = step.slots["surahNumber"]?.toIntOrNull()?.coerceIn(1, 114) ?: session.lastSurahNumber
        val surahName = step.slots["surahNameAr"] ?: "سورة رقم $surahNum"
        withContext(Dispatchers.Main) { bridge.openSurah(surahNum) }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "تم فتح سورة $surahName في قارئ المصحف.",
          updatedSession = session.copy(
            activeScreen = VoiceScreenContext.SURAH_READER,
            lastSurahNumber = surahNum,
            lastAyahNumber = 1
          ),
          badgeAr = "سورة $surahName"
        )
      }

      VoiceIntentType.OPEN_QURAN_PAGE -> {
        val pageNum = step.slots["pageNumber"]?.toIntOrNull()?.coerceIn(1, 604) ?: session.lastPageNumber
        val optSurah = step.slots["surahNumber"]?.toIntOrNull()
        withContext(Dispatchers.Main) { bridge.openQuranPage(pageNum) }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "تم الانتقال إلى الصفحة $pageNum من المصحف الشريف.",
          updatedSession = session.copy(
            activeScreen = VoiceScreenContext.SURAH_READER,
            lastPageNumber = pageNum,
            lastSurahNumber = optSurah ?: session.lastSurahNumber
          ),
          badgeAr = "صفحة $pageNum"
        )
      }

      VoiceIntentType.SEARCH_QURAN -> {
        val query = step.slots["query"].orEmpty().trim()
        val normQ = ArabicVoiceNormalizer.normalizeArabic(query)
        val hits = if (query.length >= 2) {
          db.quranCacheDao().searchAyahs(query, normQ)
        } else emptyList()
        bridge.emitFieldUpdate(
          ScreenFieldUpdateEvent.SetText(
            targetScreen = VoiceScreenContext.QURAN,
            fieldKey = "quran_search_field",
            value = query
          )
        )
        withContext(Dispatchers.Main) {
          bridge.searchQuran(query)
          if (session.activeScreen != VoiceScreenContext.QURAN) {
            bridge.navigateToScreen(VoiceScreenContext.QURAN)
          }
        }
        val summary = if (hits.isNotEmpty()) {
          val first = hits.first()
          "تم العثور على ${hits.size} نتيجة للبحث «$query»، منها سورة ${first.surahNumber} آية ${first.numberInSurah}: ${first.textUthmani.take(110)}."
        } else {
          "تم إدخال عبارة البحث «$query» في فهرس المصحف الشريف."
        }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = summary,
          updatedSession = session.copy(activeScreen = VoiceScreenContext.QURAN),
          badgeAr = "بحث قرآني"
        )
      }

      VoiceIntentType.READ_TAFSIR -> {
        val surahNum = step.slots["surahNumber"]?.toIntOrNull()?.coerceIn(1, 114) ?: session.lastSurahNumber
        val ayahNum = step.slots["ayahNumber"]?.toIntOrNull()?.coerceAtLeast(1) ?: session.lastAyahNumber
        val ayah = db.quranCacheDao().getAyahsForSurah(surahNum).firstOrNull { it.numberInSurah == ayahNum }
        val extraTafsir = db.quranCacheDao().getTafsir("ar.muyassar", surahNum, ayahNum)
        val tafsirBody = extraTafsir?.textAr?.takeIf { it.isNotBlank() }
          ?: ayah?.tafsirText?.takeIf { it.isNotBlank() }
          ?: "يرجى إتمام تحميل قاعدة المصحف المحلية من قسم المزيد لقراءة التفسير التفصيلي."
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "تفسير سورة $surahNum آية $ayahNum: ${tafsirBody.take(260)}",
          updatedSession = session.copy(lastSurahNumber = surahNum, lastAyahNumber = ayahNum),
          badgeAr = "التفسير الميسر"
        )
      }

      VoiceIntentType.TOGGLE_QURAN_BOOKMARK -> {
        val surahNum = step.slots["surahNumber"]?.toIntOrNull()?.coerceIn(1, 114) ?: session.lastSurahNumber
        val ayahNum = step.slots["ayahNumber"]?.toIntOrNull()?.coerceAtLeast(1) ?: session.lastAyahNumber
        withContext(Dispatchers.Main) { bridge.toggleQuranBookmark(surahNum, ayahNum) }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "تم تحديث العلامة المرجعية للآية $ayahNum من سورة $surahNum.",
          updatedSession = session.copy(lastSurahNumber = surahNum, lastAyahNumber = ayahNum),
          badgeAr = "علامة مرجعية"
        )
      }

      VoiceIntentType.TURN_MUSHAF_PAGE -> {
        val dir = step.slots["direction"] ?: "next"
        val newPage = withContext(Dispatchers.Main) { bridge.turnMushafPage(dir) }
        val pageLabel = if (newPage != null) "صفحة $newPage" else ""
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = if (dir == "next") "تم الانتقال إلى الصفحة التالية $pageLabel." else "تم الرجوع إلى الصفحة السابقة $pageLabel.",
          updatedSession = session.copy(lastPageNumber = newPage ?: session.lastPageNumber),
          badgeAr = "تقليب المصحف"
        )
      }

      VoiceIntentType.PLAY_QURAN_RECITATION -> {
        val surahNum = step.slots["surahNumber"]?.toIntOrNull()?.coerceIn(1, 114) ?: session.lastSurahNumber
        val surahName = step.slots["surahNameAr"] ?: "سورة $surahNum"
        val reciterHint = step.slots["reciterName"]
        withContext(Dispatchers.Main) { bridge.playQuranRecitation(surahNum, reciterHint) }
        val recLabel = if (!reciterHint.isNullOrBlank()) " بصوت $reciterHint" else ""
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "جاري تشغيل تلاوة $surahName$recLabel.",
          updatedSession = session.copy(lastSurahNumber = surahNum, lastReciterId = reciterHint ?: session.lastReciterId),
          badgeAr = "تلاوة القرآن"
        )
      }

      VoiceIntentType.CONTROL_AUDIO_PLAYBACK -> {
        val act = step.slots["action"] ?: "toggle_pause"
        val resultMsg = withContext(Dispatchers.Main) { bridge.controlAudioPlayback(act) }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = resultMsg,
          updatedSession = session,
          badgeAr = "التحكم بالصوت"
        )
      }

      VoiceIntentType.SWITCH_RECITER -> {
        val hint = step.slots["reciterName"].orEmpty()
        val chosen = withContext(Dispatchers.Main) { bridge.switchReciter(hint) }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "تم اختيار القارئ $chosen.",
          updatedSession = session.copy(lastReciterId = chosen),
          badgeAr = "تبديل القارئ"
        )
      }

      VoiceIntentType.DOWNLOAD_SURAH_AUDIO -> {
        val surahNum = step.slots["surahNumber"]?.toIntOrNull()?.coerceIn(1, 114) ?: session.lastSurahNumber
        val recHint = step.slots["reciterName"]
        val msg = withContext(Dispatchers.Main) { bridge.downloadSurahAudio(surahNum, recHint) }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = msg,
          updatedSession = session.copy(lastSurahNumber = surahNum),
          badgeAr = "تنزيل سورة"
        )
      }

      VoiceIntentType.READ_PRAYER_TIMES -> {
        val pState = bridge.currentPrayerState()
        val times = pState.prayerTimes
        val key = step.slots["prayerKey"]
        val reply = if (times == null) {
          "مواقيت الصلاة لمدينة ${pState.cityLabel} قيد التجهيز. يمكنك فتح شاشة المواقيت."
        } else if (key != null) {
          val (label, clock) = when (key) {
            "fajr" -> "الفجر" to times.fajr
            "dhuhr" -> "الظهر" to times.dhuhr
            "asr" -> "العصر" to times.asr
            "maghrib" -> "المغرب" to times.maghrib
            "isha" -> "العشاء" to times.isha
            else -> pState.nextPrayerNameAr to times.fajr
          }
          "موعد صلاة $label في ${pState.cityLabel} الساعة $clock."
        } else {
          "مواقيت الصلاة في ${pState.cityLabel}: الفجر ${times.fajr}، الظهر ${times.dhuhr}، العصر ${times.asr}، المغرب ${times.maghrib}، العشاء ${times.isha}. الصلاة القادمة هي ${pState.nextPrayerNameAr} بعد ${pState.countdownText}."
        }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = reply,
          updatedSession = session,
          badgeAr = "مواقيت الصلاة"
        )
      }

      VoiceIntentType.READ_QIBLA_DIRECTION -> {
        val pState = bridge.currentPrayerState()
        val deg = pState.qiblaBearingDegrees.toInt()
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "اتجاه القبلة الشريفة في ${pState.cityLabel} هو $deg درجة من الشمال الجغرافي.",
          updatedSession = session,
          badgeAr = "اتجاه القبلة"
        )
      }

      VoiceIntentType.CHANGE_PRAYER_CITY -> {
        val city = step.slots["cityName"].orEmpty()
        val ok = withContext(Dispatchers.Main) { bridge.changePrayerCity(city) }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = if (ok) "تم تغيير المدينة إلى $city وتحديث مواقيت الصلاة وتنبيهات الأذان." else "تعذر العثور على مدينة $city في القائمة.",
          updatedSession = session.copy(lastCityName = city.takeIf { ok } ?: session.lastCityName),
          badgeAr = "تغيير المدينة"
        )
      }

      VoiceIntentType.TOGGLE_ADHAN_ALERTS -> {
        val enabled = step.slots["enabled"]?.toBooleanStrictOrNull() ?: true
        val prayerKey = step.slots["prayerKey"]
        withContext(Dispatchers.Main) { bridge.toggleAdhanAlerts(enabled, prayerKey) }
        val targetLabel = when (prayerKey) {
          "fajr" -> "صلاة الفجر"
          "dhuhr" -> "صلاة الظهر"
          "asr" -> "صلاة العصر"
          "maghrib" -> "صلاة المغرب"
          "isha" -> "صلاة العشاء"
          else -> "الصلوات الخمس"
        }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = if (enabled) "تم تفعيل تنبيه الأذان لـ $targetLabel." else "تم إيقاف تنبيه الأذان لـ $targetLabel.",
          updatedSession = session,
          badgeAr = "تنبيهات الأذان"
        )
      }

      VoiceIntentType.OPEN_ADHKAR_CATEGORY -> {
        val catId = step.slots["categoryId"] ?: "morning"
        withContext(Dispatchers.Main) { bridge.openAdhkarCategory(catId) }
        val catLabel = when (catId) {
          "morning" -> "أذكار الصباح"
          "evening" -> "أذكار المساء"
          "sleep" -> "أذكار النوم"
          "after_prayer" -> "أذكار بعد الصلاة"
          "mosque" -> "أذكار المسجد"
          else -> "الأذكار اليومية"
        }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "تم فتح قسم $catLabel.",
          updatedSession = session.copy(activeScreen = VoiceScreenContext.ADHKAR),
          badgeAr = catLabel
        )
      }

      VoiceIntentType.INCREMENT_TASBEEH -> {
        val delta = step.slots["delta"]?.toIntOrNull()?.coerceIn(1, 1000) ?: 1
        val newTotal = withContext(Dispatchers.Main) { bridge.incrementTasbeeh(delta) }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "تمت إضافة $delta إلى عداد التسبيح. الإجمالي الآن $newTotal.",
          updatedSession = session,
          badgeAr = "+$delta تسبيح"
        )
      }

      VoiceIntentType.DECREMENT_TASBEEH -> {
        val delta = step.slots["delta"]?.toIntOrNull()?.coerceIn(1, 1000) ?: 1
        val newTotal = withContext(Dispatchers.Main) { bridge.decrementTasbeeh(delta) }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "تم إنقاص $delta من عداد التسبيح. الإجمالي الآن $newTotal.",
          updatedSession = session,
          badgeAr = "-$delta تسبيح"
        )
      }

      VoiceIntentType.RESET_TASBEEH -> {
        withContext(Dispatchers.Main) { bridge.resetTasbeeh() }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "تم تصفير عداد التسبيح بنجاح.",
          updatedSession = session,
          badgeAr = "تصفير العداد"
        )
      }

      VoiceIntentType.SET_COUNTER_GOAL -> {
        val goal = step.slots["goal"]?.toIntOrNull()?.coerceIn(1, 100000) ?: 33
        withContext(Dispatchers.Main) {
          bridge.setCounterGoal(goal)
          bridge.navigateToScreen(VoiceScreenContext.COUNTER)
        }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "تم ضبط هدف العدادة الإلكترونية على $goal.",
          updatedSession = session.copy(activeScreen = VoiceScreenContext.COUNTER),
          badgeAr = "هدف $goal"
        )
      }

      VoiceIntentType.SELECT_HADITH_COLLECTION -> {
        val colId = step.slots["collectionId"] ?: "bukhari"
        withContext(Dispatchers.Main) {
          bridge.selectHadithCollection(colId)
          bridge.navigateToScreen(VoiceScreenContext.HADITH)
        }
        val colName = when (colId) {
          "bukhari" -> "صحيح البخاري"
          "muslim" -> "صحيح مسلم"
          "abudawud" -> "سنن أبي داود"
          "tirmidhi" -> "جامع الترمذي"
          "nasai" -> "سنن النسائي"
          "ibnmajah" -> "سنن ابن ماجه"
          else -> "مكتبة الحديث"
        }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "تم فتح كتاب $colName.",
          updatedSession = session.copy(
            activeScreen = VoiceScreenContext.HADITH,
            lastHadithCollectionId = colId
          ),
          badgeAr = colName
        )
      }

      VoiceIntentType.SEARCH_HADITH -> {
        val query = step.slots["query"].orEmpty().trim()
        val colId = session.lastHadithCollectionId
        var hits = db.hadithCacheDao().searchHadiths(colId, query)
        if (hits.isEmpty()) {
          hits = db.hadithCacheDao().searchHadiths("bukhari", query)
        }
        bridge.emitFieldUpdate(
          ScreenFieldUpdateEvent.SetText(
            targetScreen = VoiceScreenContext.HADITH,
            fieldKey = "hadith_search_field",
            value = query
          )
        )
        withContext(Dispatchers.Main) {
          bridge.searchHadith(query)
          if (session.activeScreen != VoiceScreenContext.HADITH) {
            bridge.navigateToScreen(VoiceScreenContext.HADITH)
          }
        }
        val summary = if (hits.isNotEmpty()) {
          val h = hits.first()
          "وجدت ${hits.size} حديثاً عن «$query»، أولها (${h.referenceAr}): ${h.textAr.take(125)}."
        } else {
          "تم إدخال البحث عن «$query» في مكتبة الحديث الشريف."
        }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = summary,
          updatedSession = session.copy(activeScreen = VoiceScreenContext.HADITH),
          badgeAr = "بحث الحديث"
        )
      }

      VoiceIntentType.OPEN_ISLAMIC_SECTION -> {
        val sec = step.slots["section"] ?: "prophets"
        withContext(Dispatchers.Main) {
          bridge.openIslamicSection(sec)
          bridge.navigateToScreen(VoiceScreenContext.ISLAMIC_CONTENT)
        }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "تم فتح قسم المحتوى الإسلامي المطلوب.",
          updatedSession = session.copy(activeScreen = VoiceScreenContext.ISLAMIC_CONTENT),
          badgeAr = "المحتوى الإسلامي"
        )
      }

      VoiceIntentType.FILL_ACTIVE_SCREEN_FIELD -> {
        val target = step.targetScreen ?: session.activeScreen
        val key = step.slots["fieldKey"] ?: defaultFieldKeyForScreen(target)
        val valText = step.slots["value"].orEmpty()
        bridge.emitFieldUpdate(
          ScreenFieldUpdateEvent.SetText(
            targetScreen = target,
            fieldKey = key,
            value = valText
          )
        )
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "تمت تعبئة الحقل في شاشة ${target.titleAr} بالنص: $valText.",
          updatedSession = session,
          badgeAr = "تعبئة حقل"
        )
      }

      VoiceIntentType.TOGGLE_THEME -> {
        val mode = step.slots["mode"] ?: "toggle"
        withContext(Dispatchers.Main) { bridge.toggleTheme(mode) }
        val desc = when (mode) {
          "dark" -> "تم تفعيل الوضع الليلي."
          "light" -> "تم تفعيل الوضع النهاري."
          else -> "تم تبديل مظهر التطبيق."
        }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = desc,
          updatedSession = session,
          badgeAr = "المظهر"
        )
      }

      VoiceIntentType.TOGGLE_LANGUAGE -> {
        val lang = step.slots["language"] ?: "toggle"
        withContext(Dispatchers.Main) { bridge.toggleLanguage(lang) }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "تم تحديث لغة التطبيق بنجاح.",
          updatedSession = session,
          badgeAr = "اللغة"
        )
      }

      VoiceIntentType.REDEEM_PRO_CODE -> {
        val code = step.slots["code"].orEmpty().trim()
        if (code.length < 4) {
          SingleStepResult(
            status = VoiceExecutionStatus.CLARIFY,
            replyAr = "لم ألتقط رمز التفعيل بوضوح. يرجى ذكر الرمز مثل MAMO2026.",
            updatedSession = session,
            badgeAr = "توضيح مطلوب"
          )
        } else {
          bridge.emitFieldUpdate(
            ScreenFieldUpdateEvent.SetText(
              targetScreen = VoiceScreenContext.PRO,
              fieldKey = "pro_code_input",
              value = code
            )
          )
          withContext(Dispatchers.Main) {
            bridge.navigateToScreen(VoiceScreenContext.PRO)
            bridge.redeemProCode(code)
          }
          SingleStepResult(
            status = VoiceExecutionStatus.EXECUTED,
            replyAr = "تم إرسال رمز التفعيل $code للتحقق في شاشة MAMO PRO.",
            updatedSession = session.copy(activeScreen = VoiceScreenContext.PRO),
            badgeAr = "تفعيل برو"
          )
        }
      }

      VoiceIntentType.RESTORE_PRO -> {
        withContext(Dispatchers.Main) {
          bridge.navigateToScreen(VoiceScreenContext.PRO)
          bridge.restoreProEntitlement()
        }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "تم التحقق من استعادة اشتراك MAMO PRO في شاشة البرو.",
          updatedSession = session.copy(activeScreen = VoiceScreenContext.PRO),
          badgeAr = "استعادة الاشتراك"
        )
      }

      VoiceIntentType.READ_DAILY_INSPIRATION -> {
        val snap = bridge.currentDailyInspiration()
        val hadithText = snap.dailyHadith?.textAr ?: "إنما الأعمال بالنيات وإنما لكل امرئ ما نوى."
        val adviceTitle = snap.dailyAdvice?.titleAr ?: "المداومة على الذكر"
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "حديث اليوم: $hadithText. ونصيحة اليوم: $adviceTitle.",
          updatedSession = session,
          badgeAr = "حديث ونصيحة اليوم"
        )
      }

      VoiceIntentType.ADMIN_REFRESH_DASHBOARD -> {
        withContext(Dispatchers.Main) {
          bridge.navigateToScreen(VoiceScreenContext.ADMIN)
          bridge.refreshAdminDashboard()
        }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "تم فتح لوحة تحكم الأدمن وتحديث الإحصائيات والبيانات.",
          updatedSession = session.copy(activeScreen = VoiceScreenContext.ADMIN),
          badgeAr = "تحديث الإدارة"
        )
      }

      VoiceIntentType.ADMIN_PREPARE_INVITE_EMAIL -> {
        val email = step.slots["email"].orEmpty().trim()
        bridge.emitFieldUpdate(
          ScreenFieldUpdateEvent.SetText(
            targetScreen = VoiceScreenContext.ADMIN,
            fieldKey = "admin_invite_email_input",
            value = email
          )
        )
        withContext(Dispatchers.Main) { bridge.navigateToScreen(VoiceScreenContext.ADMIN) }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "تم تجهيز البريد الإلكتروني ($email) في تبويب الأدمن ومفتاح API داخل لوحة التحكم.",
          updatedSession = session.copy(activeScreen = VoiceScreenContext.ADMIN),
          badgeAr = "دعوة مشرف"
        )
      }

      VoiceIntentType.ADMIN_SEND_ANNOUNCEMENT -> {
        val title = step.slots["title"] ?: "تنبيه من الإدارة"
        val body = step.slots["body"].orEmpty().trim()
        bridge.emitFieldUpdate(
          ScreenFieldUpdateEvent.SetText(
            targetScreen = VoiceScreenContext.ADMIN,
            fieldKey = "admin_announcement_body_input",
            value = body
          )
        )
        withContext(Dispatchers.Main) { bridge.publishAdminAnnouncement(title, body) }
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "تم إرسال الإعلان للمستخدمين بنجاح: $body.",
          updatedSession = session.copy(activeScreen = VoiceScreenContext.ADMIN),
          badgeAr = "إرسال إشعار"
        )
      }

      VoiceIntentType.LOCAL_QA -> {
        val q = step.slots["question"] ?: step.rawTranscript
        val answer = knowledgeEngine.answerNaturalQuestionOffline(q, isArabic = true)
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = answer,
          updatedSession = session,
          badgeAr = "إجابة محلية"
        )
      }

      VoiceIntentType.HELP_CAPABILITIES -> {
        SingleStepResult(
          status = VoiceExecutionStatus.EXECUTED,
          replyAr = "أعمل بالكامل دون إنترنت. يمكنك طلب فتح أي سورة أو صفحة من المصحف، البحث في القرآن والأحاديث، تشغيل أو إيقاف التلاوة، معرفة مواقيت الصلاة والقبلة، التسبيح وتحديد هدف العدادة، أو التحكم بالإعدادات.",
          updatedSession = session,
          badgeAr = "مساعدة"
        )
      }

      VoiceIntentType.CLARIFY_REQUEST -> {
        SingleStepResult(
          status = VoiceExecutionStatus.CLARIFY,
          replyAr = "لم أفهم طلبك بدقة؛ يمكنك القول مثلاً: «افتح سورة الكهف»، «ابحث عن النية في الحديث»، «كم تبقى للصلاة القادمة»، أو «سبح ٣٣ مرة».",
          updatedSession = session,
          badgeAr = "يرجى التوضيح"
        )
      }
    }
  }

  private fun buildConfirmationSummaryAr(steps: List<VoiceIntentEnvelope>): String {
    return steps.joinToString(" ثم ") { s ->
      when (s.intentType) {
        VoiceIntentType.RESET_TASBEEH -> "تصفير عداد التسبيح"
        VoiceIntentType.INCREMENT_TASBEEH -> "إضافة ${s.slots["delta"] ?: "1"} إلى عداد التسبيح"
        VoiceIntentType.DECREMENT_TASBEEH -> "إنقاص ${s.slots["delta"] ?: "1"} من عداد التسبيح"
        VoiceIntentType.SET_COUNTER_GOAL -> "ضبط هدف العدادة إلى ${s.slots["goal"] ?: "33"}"
        VoiceIntentType.CHANGE_PRAYER_CITY -> "تغيير مدينة الصلاة إلى ${s.slots["cityName"]}"
        VoiceIntentType.TOGGLE_ADHAN_ALERTS -> {
          val en = s.slots["enabled"]?.toBooleanStrictOrNull() ?: true
          if (en) "تفعيل تنبيهات الأذان" else "إيقاف تنبيهات الأذان"
        }
        VoiceIntentType.TOGGLE_THEME -> "تغيير مظهر التطبيق"
        VoiceIntentType.TOGGLE_LANGUAGE -> "تبديل لغة التطبيق"
        VoiceIntentType.TOGGLE_QURAN_BOOKMARK -> "تحديث العلامة المرجعية للآية"
        VoiceIntentType.DOWNLOAD_SURAH_AUDIO -> "تنزيل سورة ${s.slots["surahNameAr"] ?: s.slots["surahNumber"]} محلياً"
        VoiceIntentType.REDEEM_PRO_CODE -> "تفعيل رمز البرو ${s.slots["code"]}"
        VoiceIntentType.ADMIN_REFRESH_DASHBOARD -> "تحديث بيانات لوحة تحكم الأدمن"
        VoiceIntentType.ADMIN_PREPARE_INVITE_EMAIL -> "إدراج إيميل المشرف ${s.slots["email"]}"
        VoiceIntentType.ADMIN_SEND_ANNOUNCEMENT -> "إرسال إشعار للمستخدمين: ${s.slots["body"]}"
        else -> s.rawTranscript
      }
    }
  }

  private fun defaultFieldKeyForScreen(screen: VoiceScreenContext): String = when (screen) {
    VoiceScreenContext.QURAN -> "quran_search_field"
    VoiceScreenContext.HADITH -> "hadith_search_field"
    VoiceScreenContext.MAMO_AI -> "mamo_ai_input"
    VoiceScreenContext.PRO -> "pro_code_input"
    VoiceScreenContext.ADMIN -> "admin_invite_email_input"
    else -> "voice_command_text_input"
  }

  private fun intentBadgeAr(type: VoiceIntentType): String = when (type) {
    VoiceIntentType.NAVIGATE_SCREEN -> "تنقل"
    VoiceIntentType.OPEN_QURAN_SURAH, VoiceIntentType.OPEN_QURAN_PAGE -> "المصحف"
    VoiceIntentType.SEARCH_QURAN -> "بحث قرآني"
    VoiceIntentType.READ_TAFSIR -> "تفسير"
    VoiceIntentType.PLAY_QURAN_RECITATION, VoiceIntentType.CONTROL_AUDIO_PLAYBACK -> "تلاوة"
    VoiceIntentType.READ_PRAYER_TIMES, VoiceIntentType.CHANGE_PRAYER_CITY, VoiceIntentType.TOGGLE_ADHAN_ALERTS -> "الصلاة"
    VoiceIntentType.READ_QIBLA_DIRECTION -> "القبلة"
    VoiceIntentType.INCREMENT_TASBEEH, VoiceIntentType.DECREMENT_TASBEEH, VoiceIntentType.RESET_TASBEEH, VoiceIntentType.SET_COUNTER_GOAL -> "التسبيح"
    VoiceIntentType.SEARCH_HADITH, VoiceIntentType.SELECT_HADITH_COLLECTION -> "الحديث"
    VoiceIntentType.ADMIN_SEND_ANNOUNCEMENT, VoiceIntentType.ADMIN_PREPARE_INVITE_EMAIL, VoiceIntentType.ADMIN_REFRESH_DASHBOARD -> "الإدارة"
    else -> "المساعد المحلي"
  }

  private suspend fun logActivity(
    screen: VoiceScreenContext,
    actionType: String,
    summaryAr: String,
    status: VoiceExecutionStatus,
    confirmed: Boolean
  ) {
    runCatching {
      db.voiceAssistantDao().insertActivityLog(
        VoiceActivityLogEntity(
          timestampMillis = System.currentTimeMillis(),
          screenContext = screen.name,
          actionType = actionType,
          summaryAr = summaryAr,
          executionStatus = status.name,
          confirmedByUser = confirmed
        )
      )
    }
  }
}
