package com.example.voice

import com.example.data.local.VoiceActivityLogEntity
import com.example.data.local.VoiceModelRegistryEntity
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class VoiceScreenContext(
  val routeKey: String,
  val titleAr: String,
  val titleEn: String,
  val quickSuggestionsAr: List<String>
) {
  HOME(
    routeKey = "home",
    titleAr = "الرئيسية",
    titleEn = "Home",
    quickSuggestionsAr = listOf(
      "افتح سورة الكهف",
      "ما هي مواقيت الصلاة اليوم",
      "اقرأ حديث اليوم",
      "فعل الوضع الليلي"
    )
  ),
  QURAN(
    routeKey = "quran",
    titleAr = "المصحف والفهرس",
    titleEn = "Quran Index",
    quickSuggestionsAr = listOf(
      "ابحث عن آية الكرسي",
      "افتح صفحة ٢٩٣",
      "افتح سورة الملك",
      "شغل تلاوة سورة الفاتحة"
    )
  ),
  SURAH_READER(
    routeKey = "surah_reader",
    titleAr = "قارئ المصحف",
    titleEn = "Mushaf Reader",
    quickSuggestionsAr = listOf(
      "تفسير الآية الأولى",
      "احفظ علامة مرجعية",
      "الصفحة التالية",
      "أوقف التلاوة"
    )
  ),
  AUDIO(
    routeKey = "audio",
    titleAr = "مكتبة التلاوات",
    titleEn = "Audio Library",
    quickSuggestionsAr = listOf(
      "شغل تلاوة العفاسي لسورة يوسف",
      "غيّر القارئ إلى المنشاوي",
      "أوقف التلاوة",
      "نزّل سورة البقرة"
    )
  ),
  PRAYERS(
    routeKey = "prayers",
    titleAr = "مواقيت الصلاة والقبلة",
    titleEn = "Prayers & Qibla",
    quickSuggestionsAr = listOf(
      "كم تبقى للصلاة القادمة",
      "غيّر المدينة إلى دمشق",
      "فعّل تنبيه الفجر",
      "أين اتجاه القبلة"
    )
  ),
  MORE(
    routeKey = "more",
    titleAr = "المزيد والخدمات",
    titleEn = "More Hub",
    quickSuggestionsAr = listOf(
      "افتح العدادة الإلكترونية",
      "افتح مكتبة الحديث",
      "افتح الأذكار",
      "افتح لوحة الإدارة"
    )
  ),
  ADHKAR(
    routeKey = "adhkar",
    titleAr = "الأذكار والتسبيح",
    titleEn = "Adhkar & Tasbeeh",
    quickSuggestionsAr = listOf(
      "أذكار الصباح",
      "أذكار المساء",
      "سبح ١٠ مرات",
      "صفر العداد"
    )
  ),
  HADITH(
    routeKey = "hadith",
    titleAr = "مكتبة الحديث الشريف",
    titleEn = "Hadith Library",
    quickSuggestionsAr = listOf(
      "ابحث عن النية",
      "افتح صحيح مسلم",
      "افتح صحيح البخاري"
    )
  ),
  ISLAMIC_CONTENT(
    routeKey = "islamic_content",
    titleAr = "المحتوى الإسلامي",
    titleEn = "Islamic Content",
    quickSuggestionsAr = listOf(
      "قصص الأنبياء",
      "أسماء الله الحسنى",
      "الرقية الشرعية",
      "السيرة النبوية"
    )
  ),
  MAMO_AI(
    routeKey = "mamo_ai",
    titleAr = "MAMO AI",
    titleEn = "MAMO AI",
    quickSuggestionsAr = listOf(
      "ما فضل آية الكرسي",
      "اكتب سؤالاً عن آداب الدعاء"
    )
  ),
  PRO(
    routeKey = "pro",
    titleAr = "اشتراك MAMO PRO",
    titleEn = "MAMO PRO",
    quickSuggestionsAr = listOf(
      "أدخل كود التفعيل MAMO2026",
      "استعد اشتراكي"
    )
  ),
  ADMIN(
    routeKey = "admin",
    titleAr = "لوحة تحكم الأدمن",
    titleEn = "Admin Dashboard",
    quickSuggestionsAr = listOf(
      "حدّث بيانات الإدارة",
      "أرسل إشعاراً للمستخدمين",
      "أدرج إيميل مشرف جديد"
    )
  ),
  COUNTER(
    routeKey = "counter",
    titleAr = "العدادة الإلكترونية",
    titleEn = "3D Counter",
    quickSuggestionsAr = listOf(
      "سبح ٣٣ مرة",
      "اضبط الهدف على ١٠٠",
      "أنقص التسبيح ١",
      "صفر العداد"
    )
  )
}

enum class VoiceIntentSensitivity {
  READ_ONLY,
  NAVIGATE,
  LOW_RISK_PLAY,
  STATE_MUTATION,
  ADMIN_PRIVILEGED
}

enum class VoiceIntentType {
  NAVIGATE_SCREEN,
  OPEN_QURAN_SURAH,
  OPEN_QURAN_PAGE,
  SEARCH_QURAN,
  READ_TAFSIR,
  TOGGLE_QURAN_BOOKMARK,
  TURN_MUSHAF_PAGE,
  PLAY_QURAN_RECITATION,
  CONTROL_AUDIO_PLAYBACK,
  SWITCH_RECITER,
  DOWNLOAD_SURAH_AUDIO,
  READ_PRAYER_TIMES,
  READ_QIBLA_DIRECTION,
  CHANGE_PRAYER_CITY,
  TOGGLE_ADHAN_ALERTS,
  OPEN_ADHKAR_CATEGORY,
  INCREMENT_TASBEEH,
  DECREMENT_TASBEEH,
  RESET_TASBEEH,
  SET_COUNTER_GOAL,
  SEARCH_HADITH,
  SELECT_HADITH_COLLECTION,
  OPEN_ISLAMIC_SECTION,
  FILL_ACTIVE_SCREEN_FIELD,
  TOGGLE_THEME,
  TOGGLE_LANGUAGE,
  REDEEM_PRO_CODE,
  RESTORE_PRO,
  READ_DAILY_INSPIRATION,
  ADMIN_REFRESH_DASHBOARD,
  ADMIN_PREPARE_INVITE_EMAIL,
  ADMIN_SEND_ANNOUNCEMENT,
  LOCAL_QA,
  HELP_CAPABILITIES,
  CLARIFY_REQUEST
}

data class VoiceIntentEnvelope(
  val intentType: VoiceIntentType,
  val rawTranscript: String,
  val normalizedText: String,
  val confidence: Float,
  val sensitivity: VoiceIntentSensitivity,
  val targetScreen: VoiceScreenContext? = null,
  val slots: Map<String, String> = emptyMap(),
  val steps: List<VoiceIntentEnvelope> = emptyList()
) {
  fun requiresUserConfirmation(): Boolean {
    if (sensitivity == VoiceIntentSensitivity.STATE_MUTATION ||
      sensitivity == VoiceIntentSensitivity.ADMIN_PRIVILEGED
    ) {
      return true
    }
    return steps.any { it.requiresUserConfirmation() }
  }

  fun toJsonString(): String {
    val root = JSONObject().apply {
      put("intentType", intentType.name)
      put("rawTranscript", rawTranscript)
      put("normalizedText", normalizedText)
      put("confidence", confidence.toDouble())
      put("sensitivity", sensitivity.name)
      if (targetScreen != null) put("targetScreen", targetScreen.name)
      val slotObj = JSONObject()
      slots.forEach { (k, v) -> slotObj.put(k, v) }
      put("slots", slotObj)
      if (steps.isNotEmpty()) {
        val arr = JSONArray()
        steps.forEach { step ->
          arr.put(
            JSONObject().apply {
              put("intentType", step.intentType.name)
              put("sensitivity", step.sensitivity.name)
              if (step.targetScreen != null) put("targetScreen", step.targetScreen.name)
              val sObj = JSONObject()
              step.slots.forEach { (k, v) -> sObj.put(k, v) }
              put("slots", sObj)
            }
          )
        }
        put("steps", arr)
      }
    }
    return root.toString()
  }
}

enum class VoiceAssistantPhase(val labelAr: String, val labelEn: String) {
  IDLE("جاهز للأمر الصوتي", "Ready"),
  LISTENING("جاري الاستماع...", "Listening..."),
  PROCESSING("جاري الفهم والمعالجة...", "Thinking & Processing..."),
  SPEAKING("جاري الرد الصوتي...", "Speaking reply..."),
  AWAITING_CONFIRMATION("بانتظار تأكيدك", "Awaiting Confirmation"),
  ERROR("تعذر الفهم أو التشغيل", "Attention Needed")
}

enum class VoiceAsrQualityPreset(val id: String, val labelAr: String, val labelEn: String) {
  FAST("FAST", "سريع (اقتصادي)", "Fast"),
  BALANCED("BALANCED", "متوازن (موصى به)", "Balanced"),
  ACCURATE("ACCURATE", "دقة عالية", "High Accuracy");

  companion object {
    fun fromId(id: String?): VoiceAsrQualityPreset = entries.firstOrNull { it.id == id } ?: BALANCED
  }
}

enum class DeviceRamTier(val labelAr: String, val labelEn: String) {
  LOW("ذاكرة اقتصادية (<= 3 GB)", "Low RAM (<= 3 GB)"),
  MEDIUM("ذاكرة متوسطة (4–6 GB)", "Medium RAM (4–6 GB)"),
  HIGH("ذاكرة عالية (>= 8 GB)", "High RAM (>= 8 GB)")
}

data class DeviceResourceProfile(
  val totalRamMb: Long = 4096L,
  val availableRamMb: Long = 2048L,
  val freeStorageMb: Long = 4096L,
  val ramTier: DeviceRamTier = DeviceRamTier.MEDIUM,
  val recommendedAsrModelId: String = "vosk_ar_mgb2",
  val recommendedLlmModelId: String = "qwen25_1_5b_q4_gguf"
)

enum class OfflineAsrEngineMode(val labelAr: String, val labelEn: String) {
  VOSK_OFFLINE_MODEL("محرك Vosk المحلي بدون إنترنت ✓", "Local Vosk Offline ✓"),
  ANDROID_ON_DEVICE("محرك الجهاز بدون إنترنت ✓", "On-Device Offline ASR ✓"),
  SYSTEM_OFFLINE_FALLBACK("التعرف المحلي على الجهاز", "System Offline Speech"),
  OFFLINE_PACK_NEEDED("يلزم تنزيل حزمة نطق عربي أوفلاين", "Offline Arabic Pack Needed")
}

data class VoiceConversationUiItem(
  val id: String = UUID.randomUUID().toString(),
  val isFromUser: Boolean,
  val text: String,
  val screenContext: VoiceScreenContext = VoiceScreenContext.HOME,
  val actionBadgeAr: String? = null,
  val executionStatus: String = "OK",
  val createdAtMillis: Long = System.currentTimeMillis()
)

data class PendingVoiceConfirmation(
  val id: String = UUID.randomUUID().toString(),
  val envelope: VoiceIntentEnvelope,
  val summaryAr: String,
  val summaryEn: String,
  val screenContext: VoiceScreenContext
)

sealed interface ScreenFieldUpdateEvent {
  val targetScreen: VoiceScreenContext
  val fieldKey: String
  val value: String

  data class SetText(
    override val targetScreen: VoiceScreenContext,
    override val fieldKey: String,
    override val value: String
  ) : ScreenFieldUpdateEvent
}

data class VoiceSessionContextMemory(
  val activeScreen: VoiceScreenContext = VoiceScreenContext.HOME,
  val lastSurahNumber: Int = 1,
  val lastAyahNumber: Int = 1,
  val lastPageNumber: Int = 1,
  val lastReciterId: String? = null,
  val lastCityName: String? = null,
  val lastHadithCollectionId: String = "bukhari"
)

data class VoiceDownloadProgress(
  val modelId: String,
  val downloadedBytes: Long,
  val totalBytes: Long,
  val fraction: Float
)

data class VoiceUiState(
  val phase: VoiceAssistantPhase = VoiceAssistantPhase.IDLE,
  val isSheetVisible: Boolean = false,
  val activeScreen: VoiceScreenContext = VoiceScreenContext.HOME,
  val hasMicPermission: Boolean = false,
  val partialTranscript: String = "",
  val liveRmsNormalized: Float = 0f,
  val recordingDurationSec: Int = 0,
  val latestReplyText: String = "",
  val statusHintAr: String = "اضغط على الميكروفون وتحدث بالعربية دون إنترنت",
  val errorMessage: String? = null,
  val pendingConfirmation: PendingVoiceConfirmation? = null,
  val messages: List<VoiceConversationUiItem> = emptyList(),
  val activityLogs: List<VoiceActivityLogEntity> = emptyList(),
  val registeredModels: List<VoiceModelRegistryEntity> = emptyList(),
  val activeDownload: VoiceDownloadProgress? = null,
  val resourceProfile: DeviceResourceProfile = DeviceResourceProfile(),
  val autoSpeakEnabled: Boolean = true,
  val ttsSpeechRate: Float = 1.0f,
  val asrQualityPreset: VoiceAsrQualityPreset = VoiceAsrQualityPreset.BALANCED,
  val saveAudioRecordings: Boolean = false,
  val isOfflineSystemAsrAvailable: Boolean = true,
  val suggestSystemVoiceDialog: Boolean = false,
  val loadedLlmModelName: String? = null,
  val loadedLlmContextLength: Int = 0,
  val activeAsrEngineMode: OfflineAsrEngineMode = OfflineAsrEngineMode.SYSTEM_OFFLINE_FALLBACK,
  val hasLocalVoskModel: Boolean = false,
  val activeVoskModelName: String? = null,
  val isSystemArabicOfflineInstalled: Boolean? = null,
  val installedSystemArabicLocale: String? = null,
  val canDownloadSystemArabicPack: Boolean = false,
  val strictOfflineOnly: Boolean = true,
  val systemPackStatusMessageAr: String? = null
)
