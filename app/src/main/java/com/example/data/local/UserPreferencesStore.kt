package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AdhkarProgressItem
import com.example.data.model.BookmarkItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.mamoDataStore: DataStore<Preferences> by preferencesDataStore(name = "mamo_prefs")

data class LocalAppSettings(
  val isGuestMode: Boolean = true,
  val explicitSignOutRequested: Boolean = false,
  val autoAdhanConsentAccepted: Boolean = false,
  val lastWelcomeDayKey: String = "",
  val adminBootstrappedLocally: Boolean = false,
  val requireApprovalAfterAdminLocally: Boolean = false,
  val showLoginFingerprintsLocally: Boolean = true,
  val languageCode: String = "ar",
  val darkTheme: Boolean = false,
  val appThemeId: String = "EMERALD_GOLD_LIGHT",
  val adhanEnabled: Boolean = true,
  val adhanReciterKey: String = "makkah",
  val perPrayerEnabledCsv: String = "fajr,dhuhr,asr,maghrib,isha",
  val prePrayerReminderMinutes: Int = 10,
  val prayerMethod: Int = 4,
  val prayerSchool: Int = 0,
  val cityName: String = "مكة المكرمة",
  val countryName: String = "Saudi Arabia",
  val latitude: Double = 21.4225,
  val longitude: Double = 39.8262,
  val cityTimeZoneId: String = "Asia/Riyadh",
  val followDeviceGpsForAlerts: Boolean = false,
  val use12HourTime: Boolean = true,
  val hasCompletedCinematicIntro: Boolean = false,
  val splashSoundEnabled: Boolean = true,
  val lastAppExitTimestampMs: Long = 0L,
  val autoPreloadOfflineDatabases: Boolean = true,
  val preloadWithAdhanAudio: Boolean = true,
  val offlinePreloadVersion: Int = 0,
  val lastSurah: Int = 1,
  val lastAyah: Int = 1,
  val lastPage: Int = 1,
  val quranFontSizeSp: Float = 24f,
  val mushafPageMode: Boolean = true,
  val preferredTafsirKey: String = "MUYASSAR",
  val preferredTranslationKey: String = "EN",
  val lastAudioReciterId: String = "rec_afasy",
  val lastAudioSurah: Int = 1,
  val lastAudioPositionMs: Long = 0L,
  val audioQuality: String = "HIGH",
  val tasbeehTotal: Long = 0L,
  val khatmahTargetDays: Int = 30,
  val khatmahCurrentPage: Int = 1,
  val khatmahCompletedCount: Int = 0,
  val dailyReadingDateKey: String = "",
  val dailyPagesRead: Int = 0,
  val dailyAyahsRead: Int = 0,
  val totalPagesRead: Int = 0,
  val readingStreakDays: Int = 0,
  val dailyReminderEnabled: Boolean = false,
  val dailyReminderHour: Int = 20,
  val dailyReminderMinute: Int = 0,
  val quranCounterCount: Int = 0,
  val quranCounterTarget: Int = 7,
  val highVolumeBoostEnabled: Boolean = true,
  val audioBoostGainMb: Int = 1500,
  val mushafFontStyleId: String = "KFGQPC_UTHMANIC_HAFS",
  val mushafPaperThemeId: String = "FOLLOW_APP_THEME",
  val mushafInkColorId: String = "AUTO",
  val mushafLineSpacingId: String = "BALANCED",
  val autoPlayMujawwadOnTap: Boolean = true,
  val counterVibrateEnabled: Boolean = true,
  val counterVibrateIntensityId: String = "REAL",
  val counterGoal: Int = 33,
  val counterBodyColorId: String = "EMERALD",
  val counterLedColorId: String = "NEON_GREEN",
  val wifiOnlyAudioDownloads: Boolean = false,
  val localBookmarksJson: String = "[]",
  val localAdhkarJson: String = "[]",
  val lastNotifiedAnnouncementId: String = "",
  val dailySunnahDateKey: String = "",
  val dailySunnahCompletedCsv: String = "",
  val voiceAutoSpeakEnabled: Boolean = true,
  val voiceTtsSpeechRate: Float = 1.0f,
  val voiceAsrQualityPreset: String = "BALANCED",
  val voiceSaveAudioRecordings: Boolean = false,
  val voiceStrictOfflineOnly: Boolean = true,
  val activeAsrModelId: String = "builtin_arabic_asr",
  val activeLlmModelId: String = "builtin_rule_hybrid",
  val verifiedAdminUid: String = "",
  val verifiedAdminEmail: String = "",
  val verifiedAdminRole: String = "",
  val verifiedAdminAtMs: Long = 0L,
  val autoAdhanPromptShownOnce: Boolean = false,
  val prophetStoryProgressJson: String = "{}",
  val morningAdhkarReminderEnabled: Boolean = true,
  val eveningAndMulkReminderEnabled: Boolean = true,
  val fridayKahfReminderEnabled: Boolean = true,
  val dailyAyahKursiReminderEnabled: Boolean = true,
  val salawatPeriodicReminderEnabled: Boolean = true,
  val blessedDaysReminderEnabled: Boolean = true,
  val worshipLogJson: String = "{}"
) {
  fun enabledPrayerKeys(): Set<String> =
    perPrayerEnabledCsv.split(",").map { it.trim().lowercase(Locale.US) }.filter { it.isNotEmpty() }.toSet()

  fun completedSunnahIdsForDate(dateKey: String): Set<String> {
    if (dailySunnahDateKey != dateKey || dailySunnahCompletedCsv.isBlank()) return emptySet()
    return dailySunnahCompletedCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
  }

  fun parsedProphetProgress(): Map<String, Int> = runCatching {
    val obj = JSONObject(prophetStoryProgressJson.ifBlank { "{}" })
    buildMap {
      obj.keys().forEach { key ->
        put(key, obj.optInt(key, 0).coerceAtLeast(0))
      }
    }
  }.getOrDefault(emptyMap())

  fun isOfflineAdminAttestedFor(uid: String?, email: String?, isEmailVerified: Boolean): Boolean {
    if (uid.isNullOrBlank() || email.isNullOrBlank() || !isEmailVerified) return false
    if (verifiedAdminUid.isBlank() || verifiedAdminEmail.isBlank()) return false
    return verifiedAdminUid == uid && verifiedAdminEmail.trim().equals(email.trim(), ignoreCase = true)
  }
}

class UserPreferencesStore(private val context: Context) {
  val settingsFlow: Flow<LocalAppSettings> = context.mamoDataStore.data.map { prefs ->
    LocalAppSettings(
      isGuestMode = prefs[KEY_IS_GUEST_MODE] ?: true,
      explicitSignOutRequested = prefs[KEY_EXPLICIT_SIGN_OUT] ?: false,
      autoAdhanConsentAccepted = prefs[KEY_AUTO_ADHAN_CONSENT_ACCEPTED] ?: false,
      lastWelcomeDayKey = prefs[KEY_LAST_WELCOME_DAY_KEY] ?: "",
      adminBootstrappedLocally = prefs[KEY_ADMIN_BOOTSTRAPPED] ?: false,
      requireApprovalAfterAdminLocally = prefs[KEY_REQUIRE_APPROVAL_AFTER_ADMIN] ?: false,
      showLoginFingerprintsLocally = prefs[KEY_SHOW_LOGIN_FINGERPRINTS] ?: true,
      languageCode = prefs[KEY_LANGUAGE] ?: "ar",
      darkTheme = prefs[KEY_DARK_THEME] ?: false,
      appThemeId = prefs[KEY_APP_THEME] ?: if (prefs[KEY_DARK_THEME] == true) "EMERALD_GOLD_DARK" else "EMERALD_GOLD_LIGHT",
      adhanEnabled = prefs[KEY_ADHAN_ENABLED] ?: true,
      adhanReciterKey = prefs[KEY_ADHAN_RECITER] ?: "makkah",
      perPrayerEnabledCsv = prefs[KEY_PER_PRAYER_ENABLED] ?: "fajr,dhuhr,asr,maghrib,isha",
      prePrayerReminderMinutes = prefs[KEY_PRE_PRAYER_MINUTES] ?: 10,
      prayerMethod = prefs[KEY_PRAYER_METHOD] ?: 4,
      prayerSchool = prefs[KEY_PRAYER_SCHOOL] ?: 0,
      cityName = prefs[KEY_CITY] ?: "مكة المكرمة",
      countryName = prefs[KEY_COUNTRY] ?: "Saudi Arabia",
      latitude = (prefs[KEY_LAT] ?: "21.4225").toDoubleOrNull() ?: 21.4225,
      longitude = (prefs[KEY_LNG] ?: "39.8262").toDoubleOrNull() ?: 39.8262,
      cityTimeZoneId = prefs[KEY_CITY_TIMEZONE] ?: "Asia/Riyadh",
      followDeviceGpsForAlerts = prefs[KEY_FOLLOW_GPS_ALERTS] ?: false,
      use12HourTime = prefs[KEY_USE_12H_TIME] ?: true,
      hasCompletedCinematicIntro = prefs[KEY_HAS_COMPLETED_CINEMATIC_INTRO] ?: false,
      splashSoundEnabled = prefs[KEY_SPLASH_SOUND_ENABLED] ?: true,
      lastAppExitTimestampMs = prefs[KEY_LAST_APP_EXIT_MS] ?: 0L,
      autoPreloadOfflineDatabases = prefs[KEY_AUTO_PRELOAD_DB] ?: true,
      preloadWithAdhanAudio = prefs[KEY_PRELOAD_ADHAN_AUDIO] ?: true,
      offlinePreloadVersion = prefs[KEY_OFFLINE_PRELOAD_VER] ?: 0,
      lastSurah = prefs[KEY_LAST_SURAH] ?: 1,
      lastAyah = prefs[KEY_LAST_AYAH] ?: 1,
      lastPage = prefs[KEY_LAST_PAGE] ?: 1,
      quranFontSizeSp = (prefs[KEY_QURAN_FONT_SIZE] ?: 24f).coerceIn(18f, 36f),
      mushafPageMode = prefs[KEY_MUSHAF_PAGE_MODE] ?: true,
      preferredTafsirKey = prefs[KEY_PREFERRED_TAFSIR] ?: "MUYASSAR",
      preferredTranslationKey = prefs[KEY_PREFERRED_TRANSLATION] ?: "EN",
      lastAudioReciterId = prefs[KEY_LAST_RECITER] ?: "rec_afasy",
      lastAudioSurah = prefs[KEY_LAST_AUDIO_SURAH] ?: 1,
      lastAudioPositionMs = prefs[KEY_LAST_AUDIO_POS] ?: 0L,
      audioQuality = prefs[KEY_AUDIO_QUALITY] ?: "HIGH",
      tasbeehTotal = prefs[KEY_TASBEEH_TOTAL] ?: 0L,
      khatmahTargetDays = prefs[KEY_KHATMAH_TARGET_DAYS] ?: 30,
      khatmahCurrentPage = (prefs[KEY_KHATMAH_PAGE] ?: 1).coerceIn(1, 604),
      khatmahCompletedCount = prefs[KEY_KHATMAH_COMPLETED] ?: 0,
      dailyReadingDateKey = prefs[KEY_DAILY_READ_DATE] ?: "",
      dailyPagesRead = prefs[KEY_DAILY_PAGES] ?: 0,
      dailyAyahsRead = prefs[KEY_DAILY_AYAHS] ?: 0,
      totalPagesRead = prefs[KEY_TOTAL_PAGES] ?: 0,
      readingStreakDays = prefs[KEY_READING_STREAK] ?: 0,
      dailyReminderEnabled = prefs[KEY_DAILY_REMINDER_ENABLED] ?: false,
      dailyReminderHour = prefs[KEY_DAILY_REMINDER_HOUR] ?: 20,
      dailyReminderMinute = prefs[KEY_DAILY_REMINDER_MINUTE] ?: 0,
      quranCounterCount = prefs[KEY_QURAN_COUNTER_COUNT] ?: 0,
      quranCounterTarget = prefs[KEY_QURAN_COUNTER_TARGET] ?: 7,
      highVolumeBoostEnabled = if (prefs[KEY_AUDIO_BOOST_USER_SET] == true) {
        prefs[KEY_HIGH_VOLUME_BOOST] ?: true
      } else {
        true
      },
      audioBoostGainMb = if (prefs[KEY_AUDIO_BOOST_USER_SET] == true) {
        (prefs[KEY_AUDIO_BOOST_GAIN_MB] ?: 1500).coerceIn(0, 2000)
      } else {
        1500
      },
      mushafFontStyleId = prefs[KEY_MUSHAF_FONT_STYLE] ?: "AMIRI_QURAN",
      mushafPaperThemeId = prefs[KEY_MUSHAF_PAPER_THEME] ?: "FOLLOW_APP_THEME",
      mushafInkColorId = prefs[KEY_MUSHAF_INK_COLOR] ?: "AUTO",
      mushafLineSpacingId = prefs[KEY_MUSHAF_LINE_SPACING] ?: "BALANCED",
      autoPlayMujawwadOnTap = prefs[KEY_AUTO_PLAY_MUJAWWAD_TAP] ?: true,
      counterVibrateEnabled = prefs[KEY_COUNTER_VIBRATE] ?: true,
      counterVibrateIntensityId = prefs[KEY_COUNTER_VIBE_INTENSITY] ?: "REAL",
      counterGoal = prefs[KEY_COUNTER_GOAL] ?: 33,
      counterBodyColorId = prefs[KEY_COUNTER_BODY_COLOR] ?: "EMERALD",
      counterLedColorId = prefs[KEY_COUNTER_LED_COLOR] ?: "NEON_GREEN",
      wifiOnlyAudioDownloads = prefs[KEY_WIFI_ONLY_DOWNLOADS] ?: false,
      localBookmarksJson = prefs[KEY_LOCAL_BOOKMARKS] ?: "[]",
      localAdhkarJson = prefs[KEY_LOCAL_ADHKAR] ?: "[]",
      lastNotifiedAnnouncementId = prefs[KEY_LAST_NOTIFIED_ANNOUNCEMENT_ID] ?: "",
      dailySunnahDateKey = prefs[KEY_DAILY_SUNNAH_DATE] ?: "",
      dailySunnahCompletedCsv = prefs[KEY_DAILY_SUNNAH_COMPLETED_CSV] ?: "",
      voiceAutoSpeakEnabled = prefs[KEY_VOICE_AUTO_SPEAK] ?: true,
      voiceTtsSpeechRate = (prefs[KEY_VOICE_TTS_RATE] ?: 1.0f).coerceIn(0.6f, 1.8f),
      voiceAsrQualityPreset = prefs[KEY_VOICE_ASR_PRESET] ?: "BALANCED",
      voiceSaveAudioRecordings = prefs[KEY_VOICE_SAVE_AUDIO] ?: false,
      voiceStrictOfflineOnly = prefs[KEY_VOICE_STRICT_OFFLINE] ?: true,
      activeAsrModelId = prefs[KEY_ACTIVE_ASR_MODEL_ID] ?: "builtin_arabic_asr",
      activeLlmModelId = prefs[KEY_ACTIVE_LLM_MODEL_ID] ?: "builtin_rule_hybrid",
      verifiedAdminUid = prefs[KEY_VERIFIED_ADMIN_UID] ?: "",
      verifiedAdminEmail = prefs[KEY_VERIFIED_ADMIN_EMAIL] ?: "",
      verifiedAdminRole = prefs[KEY_VERIFIED_ADMIN_ROLE] ?: "",
      verifiedAdminAtMs = prefs[KEY_VERIFIED_ADMIN_AT_MS] ?: 0L,
      autoAdhanPromptShownOnce = prefs[KEY_AUTO_ADHAN_PROMPT_SHOWN_ONCE]
        ?: (prefs[KEY_AUTO_ADHAN_CONSENT_ACCEPTED] ?: false),
      prophetStoryProgressJson = prefs[KEY_PROPHET_STORY_PROGRESS_JSON] ?: "{}",
      morningAdhkarReminderEnabled = prefs[KEY_MORNING_ADHKAR_REMINDER] ?: true,
      eveningAndMulkReminderEnabled = prefs[KEY_EVENING_MULK_REMINDER] ?: true,
      fridayKahfReminderEnabled = prefs[KEY_FRIDAY_KAHF_REMINDER] ?: true,
      dailyAyahKursiReminderEnabled = prefs[KEY_DAILY_AYAH_KURSI_REMINDER] ?: true,
      salawatPeriodicReminderEnabled = prefs[KEY_SALAWAT_PERIODIC_REMINDER] ?: true,
      blessedDaysReminderEnabled = prefs[KEY_BLESSED_DAYS_REMINDER] ?: true,
      worshipLogJson = prefs[KEY_WORSHIP_LOG_JSON] ?: "{}"
    )
  }

  suspend fun setGuestMode(enabled: Boolean, explicitSignOut: Boolean = false) {
    context.mamoDataStore.edit {
      it[KEY_IS_GUEST_MODE] = enabled
      it[KEY_EXPLICIT_SIGN_OUT] = explicitSignOut
    }
  }

  suspend fun updateAutoAdhanConsentAccepted(accepted: Boolean) {
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_AUTO_ADHAN_CONSENT_ACCEPTED] = accepted
      prefs[KEY_AUTO_ADHAN_PROMPT_SHOWN_ONCE] = true
      if (accepted) {
        prefs[KEY_ADHAN_ENABLED] = true
      }
    }
  }

  suspend fun markAutoAdhanPromptShownOnce() {
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_AUTO_ADHAN_PROMPT_SHOWN_ONCE] = true
    }
  }

  suspend fun updateProphetStoryPage(storyId: String, pageIndex: Int) {
    val cleanId = storyId.trim()
    if (cleanId.isBlank()) return
    context.mamoDataStore.edit { prefs ->
      val obj = runCatching {
        JSONObject((prefs[KEY_PROPHET_STORY_PROGRESS_JSON] ?: "{}").ifBlank { "{}" })
      }.getOrElse { JSONObject() }
      obj.put(cleanId, pageIndex.coerceIn(0, 9))
      prefs[KEY_PROPHET_STORY_PROGRESS_JSON] = obj.toString()
    }
  }

  suspend fun updateOfflineSpiritualReminders(
    morningAdhkar: Boolean? = null,
    eveningAndMulk: Boolean? = null,
    fridayKahf: Boolean? = null,
    dailyAyahKursi: Boolean? = null,
    salawatPeriodic: Boolean? = null,
    blessedDays: Boolean? = null
  ) {
    context.mamoDataStore.edit { prefs ->
      if (morningAdhkar != null) prefs[KEY_MORNING_ADHKAR_REMINDER] = morningAdhkar
      if (eveningAndMulk != null) prefs[KEY_EVENING_MULK_REMINDER] = eveningAndMulk
      if (fridayKahf != null) prefs[KEY_FRIDAY_KAHF_REMINDER] = fridayKahf
      if (dailyAyahKursi != null) prefs[KEY_DAILY_AYAH_KURSI_REMINDER] = dailyAyahKursi
      if (salawatPeriodic != null) prefs[KEY_SALAWAT_PERIODIC_REMINDER] = salawatPeriodic
      if (blessedDays != null) prefs[KEY_BLESSED_DAYS_REMINDER] = blessedDays
    }
  }

  suspend fun recordWorshipActivity(
    dateKey: String,
    prayersCompletedSet: Int? = null,
    markFieldTrue: String? = null,
    toggleField: String? = null,
    incrementField: Pair<String, Int>? = null
  ) {
    val cleanDate = dateKey.trim()
    if (cleanDate.isBlank()) return
    context.mamoDataStore.edit { prefs ->
      val root = runCatching {
        JSONObject((prefs[KEY_WORSHIP_LOG_JSON] ?: "{}").ifBlank { "{}" })
      }.getOrElse { JSONObject() }
      val dayObj = root.optJSONObject(cleanDate) ?: JSONObject()

      if (prayersCompletedSet != null) {
        dayObj.put("prayers", prayersCompletedSet.coerceIn(0, 5))
      }
      if (!markFieldTrue.isNullOrBlank()) {
        dayObj.put(markFieldTrue, true)
      }
      if (!toggleField.isNullOrBlank()) {
        val current = dayObj.optBoolean(toggleField, false)
        dayObj.put(toggleField, !current)
      }
      if (incrementField != null && incrementField.first.isNotBlank()) {
        val prev = dayObj.optInt(incrementField.first, 0)
        dayObj.put(incrementField.first, (prev + incrementField.second).coerceAtLeast(0))
      }

      root.put(cleanDate, dayObj)
      // Prune entries older than the most recent 30 sorted date keys
      val sortedKeys = buildList {
        root.keys().forEach { add(it) }
      }.sortedDescending()
      if (sortedKeys.size > 30) {
        sortedKeys.drop(30).forEach { root.remove(it) }
      }
      prefs[KEY_WORSHIP_LOG_JSON] = root.toString()
    }
  }

  suspend fun updateLastWelcomeDayKey(dayKey: String) {
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_LAST_WELCOME_DAY_KEY] = dayKey
    }
  }

  suspend fun updateAdminBootstrapPrefs(
    adminBootstrapped: Boolean,
    requireApprovalAfterAdmin: Boolean,
    showLoginFingerprints: Boolean
  ) {
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_ADMIN_BOOTSTRAPPED] = adminBootstrapped
      prefs[KEY_REQUIRE_APPROVAL_AFTER_ADMIN] = requireApprovalAfterAdmin
      prefs[KEY_SHOW_LOGIN_FINGERPRINTS] = showLoginFingerprints
    }
  }

  suspend fun setVerifiedAdminAttestation(
    uid: String,
    email: String,
    role: String,
    verifiedAtMs: Long = System.currentTimeMillis()
  ) {
    val cleanUid = uid.trim()
    val cleanEmail = email.trim().lowercase(Locale.US)
    if (cleanUid.isBlank() || cleanEmail.isBlank()) return
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_VERIFIED_ADMIN_UID] = cleanUid
      prefs[KEY_VERIFIED_ADMIN_EMAIL] = cleanEmail
      prefs[KEY_VERIFIED_ADMIN_ROLE] = role
      prefs[KEY_VERIFIED_ADMIN_AT_MS] = verifiedAtMs
    }
  }

  suspend fun clearVerifiedAdminAttestation() {
    context.mamoDataStore.edit { prefs ->
      prefs.remove(KEY_VERIFIED_ADMIN_UID)
      prefs.remove(KEY_VERIFIED_ADMIN_EMAIL)
      prefs.remove(KEY_VERIFIED_ADMIN_ROLE)
      prefs.remove(KEY_VERIFIED_ADMIN_AT_MS)
    }
  }

  suspend fun updateLanguage(code: String) {
    context.mamoDataStore.edit { it[KEY_LANGUAGE] = code }
  }

  suspend fun updateDarkTheme(enabled: Boolean) {
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_DARK_THEME] = enabled
      val currentTheme = prefs[KEY_APP_THEME] ?: "EMERALD_GOLD_LIGHT"
      if (enabled && (currentTheme == "EMERALD_GOLD_LIGHT" || currentTheme == "MADINAH_PARCHMENT" || currentTheme == "DAMASCUS_ROSE_GOLD" || currentTheme == "TEAL_PEARL_LIGHT")) {
        prefs[KEY_APP_THEME] = "EMERALD_GOLD_DARK"
      } else if (!enabled && (currentTheme == "EMERALD_GOLD_DARK" || currentTheme == "SAPPHIRE_3D_NIGHT" || currentTheme == "OBSIDIAN_AMETHYST_3D")) {
        prefs[KEY_APP_THEME] = "EMERALD_GOLD_LIGHT"
      }
    }
  }

  suspend fun updateAppTheme(themeId: String, isDark: Boolean) {
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_APP_THEME] = themeId
      prefs[KEY_DARK_THEME] = isDark
    }
  }

  suspend fun updateAdhan(enabled: Boolean, reciterKey: String? = null) {
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_ADHAN_ENABLED] = enabled
      if (reciterKey != null) prefs[KEY_ADHAN_RECITER] = reciterKey
    }
  }

  suspend fun updateAudioBoost(enabled: Boolean, gainMb: Int) {
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_AUDIO_BOOST_USER_SET] = true
      prefs[KEY_HIGH_VOLUME_BOOST] = enabled
      prefs[KEY_AUDIO_BOOST_GAIN_MB] = gainMb.coerceIn(0, 2000)
    }
  }

  suspend fun updatePerPrayerSettings(enabledKeys: Set<String>, preReminderMinutes: Int) {
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_PER_PRAYER_ENABLED] = enabledKeys.joinToString(",")
      prefs[KEY_PRE_PRAYER_MINUTES] = preReminderMinutes.coerceIn(0, 60)
    }
  }

  suspend fun updateLocation(
    city: String,
    country: String,
    lat: Double,
    lng: Double,
    timeZoneId: String? = null,
    followDeviceGps: Boolean? = null
  ) {
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_CITY] = city
      prefs[KEY_COUNTRY] = country
      prefs[KEY_LAT] = lat.toString()
      prefs[KEY_LNG] = lng.toString()
      if (!timeZoneId.isNullOrBlank()) {
        prefs[KEY_CITY_TIMEZONE] = timeZoneId
      }
      if (followDeviceGps != null) {
        prefs[KEY_FOLLOW_GPS_ALERTS] = followDeviceGps
      }
    }
  }

  suspend fun updateFollowDeviceGpsForAlerts(enabled: Boolean) {
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_FOLLOW_GPS_ALERTS] = enabled
    }
  }

  suspend fun updateTimeFormat(use12Hour: Boolean) {
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_USE_12H_TIME] = use12Hour
    }
  }

  /**
   * Resets all user-configurable app preferences, prayer/location settings, reading progress,
   * theme, bookmarks, adhkar progress, and offline preload flags back to clean defaults while
   * keeping authentication & admin bootstrap metadata intact so the active user isn't unexpectedly locked out.
   */
  suspend fun resetPreferencesForDatabaseDelete() {
    context.mamoDataStore.edit { prefs ->
      val keepGuest = prefs[KEY_IS_GUEST_MODE]
      val keepSignOut = prefs[KEY_EXPLICIT_SIGN_OUT]
      val keepAdminBoot = prefs[KEY_ADMIN_BOOTSTRAPPED]
      val keepReqApproval = prefs[KEY_REQUIRE_APPROVAL_AFTER_ADMIN]
      val keepShowFp = prefs[KEY_SHOW_LOGIN_FINGERPRINTS]
      val keepAdminUid = prefs[KEY_VERIFIED_ADMIN_UID]
      val keepAdminEmail = prefs[KEY_VERIFIED_ADMIN_EMAIL]
      val keepAdminRole = prefs[KEY_VERIFIED_ADMIN_ROLE]
      val keepAdminAt = prefs[KEY_VERIFIED_ADMIN_AT_MS]

      prefs.clear()

      if (keepGuest != null) prefs[KEY_IS_GUEST_MODE] = keepGuest
      if (keepSignOut != null) prefs[KEY_EXPLICIT_SIGN_OUT] = keepSignOut
      if (keepAdminBoot != null) prefs[KEY_ADMIN_BOOTSTRAPPED] = keepAdminBoot
      if (keepReqApproval != null) prefs[KEY_REQUIRE_APPROVAL_AFTER_ADMIN] = keepReqApproval
      if (keepShowFp != null) prefs[KEY_SHOW_LOGIN_FINGERPRINTS] = keepShowFp
      if (!keepAdminUid.isNullOrBlank()) prefs[KEY_VERIFIED_ADMIN_UID] = keepAdminUid
      if (!keepAdminEmail.isNullOrBlank()) prefs[KEY_VERIFIED_ADMIN_EMAIL] = keepAdminEmail
      if (!keepAdminRole.isNullOrBlank()) prefs[KEY_VERIFIED_ADMIN_ROLE] = keepAdminRole
      if (keepAdminAt != null) prefs[KEY_VERIFIED_ADMIN_AT_MS] = keepAdminAt

      prefs[KEY_HAS_COMPLETED_CINEMATIC_INTRO] = true
      prefs[KEY_ADHAN_ENABLED] = true
      prefs[KEY_USE_12H_TIME] = true
      prefs[KEY_HIGH_VOLUME_BOOST] = true
      prefs[KEY_AUDIO_BOOST_GAIN_MB] = 1500
      prefs[KEY_AUTO_PRELOAD_DB] = false
      prefs[KEY_OFFLINE_PRELOAD_VER] = 0
    }
  }

  suspend fun updateOfflinePreloadPrefs(
    autoPreload: Boolean? = null,
    preloadAdhanAudio: Boolean? = null,
    completedVersion: Int? = null
  ) {
    context.mamoDataStore.edit { prefs ->
      if (autoPreload != null) prefs[KEY_AUTO_PRELOAD_DB] = autoPreload
      if (preloadAdhanAudio != null) prefs[KEY_PRELOAD_ADHAN_AUDIO] = preloadAdhanAudio
      if (completedVersion != null) prefs[KEY_OFFLINE_PRELOAD_VER] = completedVersion
    }
  }

  suspend fun updateCinematicIntroCompleted(completed: Boolean) {
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_HAS_COMPLETED_CINEMATIC_INTRO] = completed
    }
  }

  suspend fun updateSplashSoundEnabled(enabled: Boolean) {
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_SPLASH_SOUND_ENABLED] = enabled
    }
  }

  suspend fun updateLastAppExitTimestampMs(timestampMs: Long) {
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_LAST_APP_EXIT_MS] = timestampMs
    }
  }

  suspend fun updatePrayerMethod(method: Int, school: Int) {
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_PRAYER_METHOD] = method
      prefs[KEY_PRAYER_SCHOOL] = school
    }
  }

  suspend fun updateLastReadingPosition(surah: Int, ayah: Int, page: Int? = null) {
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_LAST_SURAH] = surah
      prefs[KEY_LAST_AYAH] = ayah
      if (page != null) prefs[KEY_LAST_PAGE] = page.coerceIn(1, 604)
    }
  }

  suspend fun updateReaderPreferences(fontSizeSp: Float, mushafPageMode: Boolean) {
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_QURAN_FONT_SIZE] = fontSizeSp.coerceIn(18f, 38f)
      prefs[KEY_MUSHAF_PAGE_MODE] = mushafPageMode
    }
  }

  suspend fun updateMushafAppearance(
    fontStyleId: String? = null,
    paperThemeId: String? = null,
    inkColorId: String? = null,
    lineSpacingId: String? = null,
    autoPlayMujawwadOnTap: Boolean? = null
  ) {
    context.mamoDataStore.edit { prefs ->
      if (fontStyleId != null) prefs[KEY_MUSHAF_FONT_STYLE] = fontStyleId
      if (paperThemeId != null) prefs[KEY_MUSHAF_PAPER_THEME] = paperThemeId
      if (inkColorId != null) prefs[KEY_MUSHAF_INK_COLOR] = inkColorId
      if (lineSpacingId != null) prefs[KEY_MUSHAF_LINE_SPACING] = lineSpacingId
      if (autoPlayMujawwadOnTap != null) prefs[KEY_AUTO_PLAY_MUJAWWAD_TAP] = autoPlayMujawwadOnTap
    }
  }

  suspend fun updateCounterSettings(
    vibrateEnabled: Boolean? = null,
    vibrateIntensityId: String? = null,
    goal: Int? = null,
    bodyColorId: String? = null,
    ledColorId: String? = null
  ) {
    context.mamoDataStore.edit { prefs ->
      if (vibrateEnabled != null) prefs[KEY_COUNTER_VIBRATE] = vibrateEnabled
      if (vibrateIntensityId != null) prefs[KEY_COUNTER_VIBE_INTENSITY] = vibrateIntensityId
      if (goal != null) prefs[KEY_COUNTER_GOAL] = goal.coerceAtLeast(0)
      if (bodyColorId != null) prefs[KEY_COUNTER_BODY_COLOR] = bodyColorId
      if (ledColorId != null) prefs[KEY_COUNTER_LED_COLOR] = ledColorId
    }
  }

  suspend fun updatePreferredTafsir(key: String) {
    context.mamoDataStore.edit { it[KEY_PREFERRED_TAFSIR] = key }
  }

  suspend fun updatePreferredTranslation(key: String) {
    context.mamoDataStore.edit { it[KEY_PREFERRED_TRANSLATION] = key }
  }

  suspend fun recordPageRead(pageNumber: Int, ayahCountIncrement: Int = 1) {
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    context.mamoDataStore.edit { prefs ->
      val prevDate = prefs[KEY_DAILY_READ_DATE] ?: ""
      val prevDailyPages = if (prevDate == today) (prefs[KEY_DAILY_PAGES] ?: 0) else 0
      val prevDailyAyahs = if (prevDate == today) (prefs[KEY_DAILY_AYAHS] ?: 0) else 0
      val prevStreak = prefs[KEY_READING_STREAK] ?: 0
      val newStreak = if (prevDate == today) prevStreak.coerceAtLeast(1) else prevStreak + 1

      prefs[KEY_DAILY_READ_DATE] = today
      prefs[KEY_DAILY_PAGES] = prevDailyPages + 1
      prefs[KEY_DAILY_AYAHS] = prevDailyAyahs + ayahCountIncrement.coerceAtLeast(1)
      prefs[KEY_TOTAL_PAGES] = (prefs[KEY_TOTAL_PAGES] ?: 0) + 1
      prefs[KEY_READING_STREAK] = newStreak
      prefs[KEY_LAST_PAGE] = pageNumber.coerceIn(1, 604)
      prefs[KEY_KHATMAH_PAGE] = pageNumber.coerceIn(1, 604)
    }
  }

  suspend fun updateKhatmahPlan(targetDays: Int, currentPage: Int, markCompleted: Boolean = false) {
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_KHATMAH_TARGET_DAYS] = targetDays.coerceIn(7, 365)
      if (markCompleted) {
        prefs[KEY_KHATMAH_COMPLETED] = (prefs[KEY_KHATMAH_COMPLETED] ?: 0) + 1
        prefs[KEY_KHATMAH_PAGE] = 1
      } else {
        prefs[KEY_KHATMAH_PAGE] = currentPage.coerceIn(1, 604)
      }
    }
  }

  suspend fun updateDailyReadingReminder(enabled: Boolean, hour: Int = 20, minute: Int = 0) {
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_DAILY_REMINDER_ENABLED] = enabled
      prefs[KEY_DAILY_REMINDER_HOUR] = hour.coerceIn(0, 23)
      prefs[KEY_DAILY_REMINDER_MINUTE] = minute.coerceIn(0, 59)
    }
  }

  suspend fun updateQuranCounter(count: Int, target: Int? = null) {
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_QURAN_COUNTER_COUNT] = count.coerceAtLeast(0)
      if (target != null) {
        prefs[KEY_QURAN_COUNTER_TARGET] = target.coerceAtLeast(0)
      }
    }
  }

  suspend fun updateLastAudioPosition(reciterId: String, surah: Int, positionMs: Long) {
    context.mamoDataStore.edit { prefs ->
      prefs[KEY_LAST_RECITER] = reciterId
      prefs[KEY_LAST_AUDIO_SURAH] = surah
      prefs[KEY_LAST_AUDIO_POS] = positionMs
    }
  }

  suspend fun updateAudioQuality(quality: String) {
    context.mamoDataStore.edit { it[KEY_AUDIO_QUALITY] = quality }
  }

  suspend fun updateWifiOnlyDownloads(wifiOnly: Boolean) {
    context.mamoDataStore.edit { it[KEY_WIFI_ONLY_DOWNLOADS] = wifiOnly }
  }

  suspend fun updateTasbeehTotal(total: Long) {
    context.mamoDataStore.edit { it[KEY_TASBEEH_TOTAL] = total }
  }

  suspend fun updateLastNotifiedAnnouncementId(announcementId: String) {
    context.mamoDataStore.edit { it[KEY_LAST_NOTIFIED_ANNOUNCEMENT_ID] = announcementId }
  }

  suspend fun toggleDailySunnahItem(itemId: String, dateKey: String) {
    val cleanId = itemId.trim()
    if (cleanId.isBlank()) return
    context.mamoDataStore.edit { prefs ->
      val currentSet = if (prefs[KEY_DAILY_SUNNAH_DATE] == dateKey) {
        (prefs[KEY_DAILY_SUNNAH_COMPLETED_CSV] ?: "")
          .split(",")
          .map { it.trim() }
          .filter { it.isNotEmpty() }
          .toMutableSet()
      } else {
        mutableSetOf()
      }
      if (!currentSet.add(cleanId)) {
        currentSet.remove(cleanId)
      }
      prefs[KEY_DAILY_SUNNAH_DATE] = dateKey
      prefs[KEY_DAILY_SUNNAH_COMPLETED_CSV] = currentSet.joinToString(",")
    }
  }


  suspend fun updateVoicePreferences(
    autoSpeakEnabled: Boolean? = null,
    ttsSpeechRate: Float? = null,
    asrQualityPreset: String? = null,
    saveAudioRecordings: Boolean? = null,
    strictOfflineOnly: Boolean? = null,
    activeAsrModelId: String? = null,
    activeLlmModelId: String? = null
  ) {
    context.mamoDataStore.edit { prefs ->
      if (autoSpeakEnabled != null) prefs[KEY_VOICE_AUTO_SPEAK] = autoSpeakEnabled
      if (ttsSpeechRate != null) prefs[KEY_VOICE_TTS_RATE] = ttsSpeechRate.coerceIn(0.6f, 1.8f)
      if (asrQualityPreset != null) prefs[KEY_VOICE_ASR_PRESET] = asrQualityPreset
      if (saveAudioRecordings != null) prefs[KEY_VOICE_SAVE_AUDIO] = saveAudioRecordings
      if (strictOfflineOnly != null) prefs[KEY_VOICE_STRICT_OFFLINE] = strictOfflineOnly
      if (activeAsrModelId != null) prefs[KEY_ACTIVE_ASR_MODEL_ID] = activeAsrModelId
      if (activeLlmModelId != null) prefs[KEY_ACTIVE_LLM_MODEL_ID] = activeLlmModelId
    }
  }

  suspend fun saveLocalBookmarks(items: List<BookmarkItem>) {
    val arr = JSONArray()
    items.forEach { b ->
      arr.put(
        JSONObject().apply {
          put("id", b.id)
          put("itemType", b.itemType)
          put("refKey", b.refKey)
          put("title", b.title)
          put("subtitle", b.subtitle.orEmpty())
          put("surahNumber", b.surahNumber)
          put("ayahNumber", b.ayahNumber)
        }
      )
    }
    context.mamoDataStore.edit { it[KEY_LOCAL_BOOKMARKS] = arr.toString() }
  }

  fun parseLocalBookmarks(json: String): List<BookmarkItem> {
    return runCatching {
      val arr = JSONArray(json)
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.optJSONObject(i) ?: continue
          add(
            BookmarkItem(
              id = o.optString("id"),
              userId = "guest",
              itemType = o.optString("itemType", "quran"),
              refKey = o.optString("refKey"),
              title = o.optString("title"),
              subtitle = o.optString("subtitle").takeIf { it.isNotBlank() },
              surahNumber = o.optInt("surahNumber", 0),
              ayahNumber = o.optInt("ayahNumber", 0)
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  suspend fun saveLocalAdhkarProgress(items: List<AdhkarProgressItem>) {
    val arr = JSONArray()
    items.forEach { a ->
      arr.put(
        JSONObject().apply {
          put("id", a.id)
          put("categoryId", a.categoryId)
          put("completedCount", a.completedCount)
          put("targetCount", a.targetCount)
          put("dateKey", a.dateKey)
        }
      )
    }
    context.mamoDataStore.edit { it[KEY_LOCAL_ADHKAR] = arr.toString() }
  }

  fun parseLocalAdhkarProgress(json: String): List<AdhkarProgressItem> {
    return runCatching {
      val arr = JSONArray(json)
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.optJSONObject(i) ?: continue
          add(
            AdhkarProgressItem(
              id = o.optString("id"),
              userId = "guest",
              categoryId = o.optString("categoryId"),
              completedCount = o.optInt("completedCount", 0),
              targetCount = o.optInt("targetCount", 1),
              dateKey = o.optString("dateKey")
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  private companion object {
    val KEY_IS_GUEST_MODE = booleanPreferencesKey("is_guest_mode")
    val KEY_EXPLICIT_SIGN_OUT = booleanPreferencesKey("explicit_sign_out")
    val KEY_AUTO_ADHAN_CONSENT_ACCEPTED = booleanPreferencesKey("auto_adhan_consent_accepted")
    val KEY_LAST_WELCOME_DAY_KEY = stringPreferencesKey("last_welcome_day_key")
    val KEY_ADMIN_BOOTSTRAPPED = booleanPreferencesKey("admin_bootstrapped")
    val KEY_REQUIRE_APPROVAL_AFTER_ADMIN = booleanPreferencesKey("require_approval_after_admin")
    val KEY_SHOW_LOGIN_FINGERPRINTS = booleanPreferencesKey("show_login_fingerprints")
    val KEY_LANGUAGE = stringPreferencesKey("language_code")
    val KEY_DARK_THEME = booleanPreferencesKey("dark_theme")
    val KEY_APP_THEME = stringPreferencesKey("app_theme_id")
    val KEY_ADHAN_ENABLED = booleanPreferencesKey("adhan_enabled")
    val KEY_ADHAN_RECITER = stringPreferencesKey("adhan_reciter")
    val KEY_PER_PRAYER_ENABLED = stringPreferencesKey("per_prayer_enabled")
    val KEY_PRE_PRAYER_MINUTES = intPreferencesKey("pre_prayer_minutes")
    val KEY_PRAYER_METHOD = intPreferencesKey("prayer_method")
    val KEY_PRAYER_SCHOOL = intPreferencesKey("prayer_school")
    val KEY_CITY = stringPreferencesKey("city_name")
    val KEY_COUNTRY = stringPreferencesKey("country_name")
    val KEY_LAT = stringPreferencesKey("latitude")
    val KEY_LNG = stringPreferencesKey("longitude")
    val KEY_CITY_TIMEZONE = stringPreferencesKey("city_timezone_id")
    val KEY_FOLLOW_GPS_ALERTS = booleanPreferencesKey("follow_device_gps_alerts")
    val KEY_USE_12H_TIME = booleanPreferencesKey("use_12h_prayer_time")
    val KEY_HAS_COMPLETED_CINEMATIC_INTRO = booleanPreferencesKey("has_completed_cinematic_intro")
    val KEY_SPLASH_SOUND_ENABLED = booleanPreferencesKey("splash_sound_enabled")
    val KEY_LAST_APP_EXIT_MS = longPreferencesKey("last_app_exit_ms")
    val KEY_AUTO_PRELOAD_DB = booleanPreferencesKey("auto_preload_offline_db")
    val KEY_PRELOAD_ADHAN_AUDIO = booleanPreferencesKey("preload_adhan_audio")
    val KEY_OFFLINE_PRELOAD_VER = intPreferencesKey("offline_preload_version")
    val KEY_LAST_SURAH = intPreferencesKey("last_surah")
    val KEY_LAST_AYAH = intPreferencesKey("last_ayah")
    val KEY_LAST_PAGE = intPreferencesKey("last_page")
    val KEY_QURAN_FONT_SIZE = floatPreferencesKey("quran_font_size_sp")
    val KEY_MUSHAF_PAGE_MODE = booleanPreferencesKey("mushaf_page_mode")
    val KEY_PREFERRED_TAFSIR = stringPreferencesKey("preferred_tafsir")
    val KEY_PREFERRED_TRANSLATION = stringPreferencesKey("preferred_translation")
    val KEY_LAST_RECITER = stringPreferencesKey("last_reciter")
    val KEY_LAST_AUDIO_SURAH = intPreferencesKey("last_audio_surah")
    val KEY_LAST_AUDIO_POS = longPreferencesKey("last_audio_pos")
    val KEY_AUDIO_QUALITY = stringPreferencesKey("audio_quality")
    val KEY_TASBEEH_TOTAL = longPreferencesKey("tasbeeh_total")
    val KEY_KHATMAH_TARGET_DAYS = intPreferencesKey("khatmah_target_days")
    val KEY_KHATMAH_PAGE = intPreferencesKey("khatmah_page")
    val KEY_KHATMAH_COMPLETED = intPreferencesKey("khatmah_completed")
    val KEY_DAILY_READ_DATE = stringPreferencesKey("daily_read_date")
    val KEY_DAILY_PAGES = intPreferencesKey("daily_pages_read")
    val KEY_DAILY_AYAHS = intPreferencesKey("daily_ayahs_read")
    val KEY_TOTAL_PAGES = intPreferencesKey("total_pages_read")
    val KEY_READING_STREAK = intPreferencesKey("reading_streak_days")
    val KEY_DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
    val KEY_DAILY_REMINDER_HOUR = intPreferencesKey("daily_reminder_hour")
    val KEY_DAILY_REMINDER_MINUTE = intPreferencesKey("daily_reminder_minute")
    val KEY_QURAN_COUNTER_COUNT = intPreferencesKey("quran_counter_count")
    val KEY_QURAN_COUNTER_TARGET = intPreferencesKey("quran_counter_target")
    val KEY_HIGH_VOLUME_BOOST = booleanPreferencesKey("high_volume_boost")
    val KEY_AUDIO_BOOST_GAIN_MB = intPreferencesKey("audio_boost_gain_mb")
    val KEY_AUDIO_BOOST_USER_SET = booleanPreferencesKey("audio_boost_user_set")
    val KEY_MUSHAF_FONT_STYLE = stringPreferencesKey("mushaf_font_style_id")
    val KEY_MUSHAF_PAPER_THEME = stringPreferencesKey("mushaf_paper_theme_id")
    val KEY_MUSHAF_INK_COLOR = stringPreferencesKey("mushaf_ink_color_id")
    val KEY_MUSHAF_LINE_SPACING = stringPreferencesKey("mushaf_line_spacing_id")
    val KEY_AUTO_PLAY_MUJAWWAD_TAP = booleanPreferencesKey("auto_play_mujawwad_on_tap")
    val KEY_COUNTER_VIBRATE = booleanPreferencesKey("counter_vibrate_enabled")
    val KEY_COUNTER_VIBE_INTENSITY = stringPreferencesKey("counter_vibe_intensity_id")
    val KEY_COUNTER_GOAL = intPreferencesKey("counter_goal")
    val KEY_COUNTER_BODY_COLOR = stringPreferencesKey("counter_body_color_id")
    val KEY_COUNTER_LED_COLOR = stringPreferencesKey("counter_led_color_id")
    val KEY_WIFI_ONLY_DOWNLOADS = booleanPreferencesKey("wifi_only_audio_downloads")
    val KEY_LOCAL_BOOKMARKS = stringPreferencesKey("local_bookmarks_json")
    val KEY_LOCAL_ADHKAR = stringPreferencesKey("local_adhkar_json")
    val KEY_LAST_NOTIFIED_ANNOUNCEMENT_ID = stringPreferencesKey("last_notified_announcement_id")
    val KEY_DAILY_SUNNAH_DATE = stringPreferencesKey("daily_sunnah_date_key")
    val KEY_DAILY_SUNNAH_COMPLETED_CSV = stringPreferencesKey("daily_sunnah_completed_csv")
    val KEY_VOICE_AUTO_SPEAK = booleanPreferencesKey("voice_auto_speak_enabled")
    val KEY_VOICE_TTS_RATE = floatPreferencesKey("voice_tts_speech_rate")
    val KEY_VOICE_ASR_PRESET = stringPreferencesKey("voice_asr_quality_preset")
    val KEY_VOICE_SAVE_AUDIO = booleanPreferencesKey("voice_save_audio_recordings")
    val KEY_VOICE_STRICT_OFFLINE = booleanPreferencesKey("voice_strict_offline_only")
    val KEY_ACTIVE_ASR_MODEL_ID = stringPreferencesKey("voice_active_asr_model_id")
    val KEY_ACTIVE_LLM_MODEL_ID = stringPreferencesKey("voice_active_llm_model_id")
    val KEY_VERIFIED_ADMIN_UID = stringPreferencesKey("verified_admin_uid")
    val KEY_VERIFIED_ADMIN_EMAIL = stringPreferencesKey("verified_admin_email")
    val KEY_VERIFIED_ADMIN_ROLE = stringPreferencesKey("verified_admin_role")
    val KEY_VERIFIED_ADMIN_AT_MS = longPreferencesKey("verified_admin_at_ms")
    val KEY_AUTO_ADHAN_PROMPT_SHOWN_ONCE = booleanPreferencesKey("auto_adhan_prompt_shown_once")
    val KEY_PROPHET_STORY_PROGRESS_JSON = stringPreferencesKey("prophet_story_progress_json")
    val KEY_MORNING_ADHKAR_REMINDER = booleanPreferencesKey("morning_adhkar_reminder_enabled")
    val KEY_EVENING_MULK_REMINDER = booleanPreferencesKey("evening_mulk_reminder_enabled")
    val KEY_FRIDAY_KAHF_REMINDER = booleanPreferencesKey("friday_kahf_reminder_enabled")
    val KEY_DAILY_AYAH_KURSI_REMINDER = booleanPreferencesKey("daily_ayah_kursi_reminder_enabled")
    val KEY_SALAWAT_PERIODIC_REMINDER = booleanPreferencesKey("salawat_periodic_reminder_enabled")
    val KEY_BLESSED_DAYS_REMINDER = booleanPreferencesKey("blessed_days_reminder_enabled")
    val KEY_WORSHIP_LOG_JSON = stringPreferencesKey("worship_log_json")
  }
}
