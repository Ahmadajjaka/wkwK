package com.example.ui.viewmodel

import android.content.Context
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalAppSettings
import com.example.data.local.MamoDatabase
import com.example.data.local.OfflineDatabasePreloader
import com.example.data.local.OfflinePreloadState
import com.example.data.local.UserPreferencesStore
import com.example.data.model.AdhkarProgressItem
import com.example.data.model.AdminInviteItem
import com.example.data.model.AnnouncementItem
import com.example.data.model.AppBootstrapStatus
import com.example.data.model.AppConfigItem
import com.example.data.model.BookmarkItem
import com.example.data.model.DhikrEntry
import com.example.data.model.IslamicContentItem
import com.example.data.model.UserProfile
import com.example.ui.theme.MamoAppThemeStyle
import com.example.data.repository.AdhkarRepository
import com.example.data.repository.DailyInspirationRepository
import com.example.data.repository.DailyInspirationSnapshot
import com.example.data.repository.FirestoreRepository
import com.example.data.repository.HadithRepository
import com.example.util.AdhkarCategoryInfo
import com.example.util.AuthenticSeedData
import com.example.util.HaramImageCacheManager
import com.example.util.HaramImageState
import com.example.util.LocalWorshipAiCoach
import com.example.util.PrayerNotificationScheduler
import com.example.util.SakinaDailyDesignerMessages
import com.example.util.SakinaDesignerMessage
import com.example.util.SakinaOfflineSpiritualReminders
import com.example.util.SakinaReminderKind
import com.example.util.WeeklyAiEvaluation
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class IntroSplashGateState {
  LOADING,
  SHOW_INTRO,
  APP_READY
}

class IntroSplashGateController(
  private val prefsStore: UserPreferencesStore,
  private val scope: kotlinx.coroutines.CoroutineScope,
  private val nowMillisProvider: () -> Long = { System.currentTimeMillis() }
) {
  private val _state = MutableStateFlow(IntroSplashGateState.LOADING)
  val state: StateFlow<IntroSplashGateState> = _state.asStateFlow()

  suspend fun evaluateInitialGateNow() {
    val prefs = runCatching { prefsStore.settingsFlow.first() }.getOrDefault(LocalAppSettings())
    val nowMs = nowMillisProvider()
    val expiredAway = prefs.lastAppExitTimestampMs > 0L &&
      (nowMs - prefs.lastAppExitTimestampMs) > MainViewModel.INACTIVITY_SPLASH_RESET_MS
    if (prefs.lastAppExitTimestampMs > 0L) {
      prefsStore.updateLastAppExitTimestampMs(0L)
    }
    _state.value = if (!prefs.hasCompletedCinematicIntro || expiredAway) {
      IntroSplashGateState.SHOW_INTRO
    } else {
      IntroSplashGateState.APP_READY
    }
  }

  fun launchInitialEvaluation() {
    scope.launch { evaluateInitialGateNow() }
  }

  suspend fun markCompletedNow() {
    _state.value = IntroSplashGateState.APP_READY
    prefsStore.updateCinematicIntroCompleted(true)
    prefsStore.updateLastAppExitTimestampMs(0L)
  }

  fun markCompleted() {
    _state.value = IntroSplashGateState.APP_READY
    scope.launch {
      prefsStore.updateCinematicIntroCompleted(true)
      prefsStore.updateLastAppExitTimestampMs(0L)
    }
  }

  suspend fun recordBackgroundExitNow(nowMs: Long = nowMillisProvider()) {
    prefsStore.updateLastAppExitTimestampMs(nowMs)
  }

  fun recordBackgroundExit(nowMs: Long = nowMillisProvider()) {
    scope.launch { recordBackgroundExitNow(nowMs) }
  }

  suspend fun checkForegroundResumeNow(nowMs: Long = nowMillisProvider()) {
    val prefs = runCatching { prefsStore.settingsFlow.first() }.getOrDefault(LocalAppSettings())
    val lastExit = prefs.lastAppExitTimestampMs
    if (lastExit > 0L) {
      prefsStore.updateLastAppExitTimestampMs(0L)
      if ((nowMs - lastExit) > MainViewModel.INACTIVITY_SPLASH_RESET_MS) {
        _state.value = IntroSplashGateState.SHOW_INTRO
      }
    }
  }

  fun checkForegroundResume(nowMs: Long = nowMillisProvider()) {
    scope.launch { checkForegroundResumeNow(nowMs) }
  }
}

data class MainUiState(
  val currentUser: FirebaseUser? = null,
  val isGuestMode: Boolean = true,
  val showAuthScreen: Boolean = false,
  val isProfileLoading: Boolean = false,
  val userProfile: UserProfile? = null,
  val isVerifiedAdmin: Boolean = false,
  val isOfflineAdminVerified: Boolean = false,
  val pendingAdminInvite: AdminInviteItem? = null,
  val isClaimingAdmin: Boolean = false,
  val adminClaimError: String? = null,
  val isAuthBusy: Boolean = false,
  val authError: String? = null,
  val statusBanner: String? = null,
  val proActionBusy: Boolean = false,
  val proActionMessage: String? = null,
  val appConfig: AppConfigItem? = null,
  val appBootstrap: AppBootstrapStatus? = null,
  val showLoginFingerprints: Boolean = true,
  val requireUserApproval: Boolean = false,
  val allowGuestEntry: Boolean = true
) {
  val requiresApprovalGate: Boolean
    get() = computeRequiresApprovalGate(
      hasSignedInUser = currentUser != null,
      isVerifiedAdmin = isVerifiedAdmin,
      isProfileLoading = isProfileLoading,
      userProfile = userProfile,
      requireUserApproval = requireUserApproval
    )

  companion object {
    fun computeRequiresApprovalGate(
      hasSignedInUser: Boolean,
      isVerifiedAdmin: Boolean,
      isProfileLoading: Boolean,
      userProfile: UserProfile?,
      requireUserApproval: Boolean
    ): Boolean = hasSignedInUser && !isVerifiedAdmin && (
      isProfileLoading ||
        userProfile == null ||
        (requireUserApproval && userProfile.approvalStatus != "approved")
      )
  }
}

class MainViewModel(
  private val appContext: Context,
  private val firestoreRepo: FirestoreRepository,
  private val prefsStore: UserPreferencesStore,
  private val adhkarRepo: AdhkarRepository = AdhkarRepository(MamoDatabase.getInstance(appContext).adhkarCacheDao()),
  private val offlinePreloader: OfflineDatabasePreloader = OfflineDatabasePreloader.getInstance(appContext),
  private val dailyInspirationRepo: DailyInspirationRepository = DailyInspirationRepository(
    dailyDao = MamoDatabase.getInstance(appContext).dailyInspirationDao(),
    hadithDao = MamoDatabase.getInstance(appContext).hadithCacheDao(),
    hadithRepo = HadithRepository(MamoDatabase.getInstance(appContext).hadithCacheDao()),
    appContext = appContext
  ),
  private val haramImageManager: HaramImageCacheManager = HaramImageCacheManager(appContext),
  private val nowMillisProvider: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

  private val auth by lazy { Firebase.auth }

  private val _uiState = MutableStateFlow(MainUiState())
  val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

  private val introController = IntroSplashGateController(
    prefsStore = prefsStore,
    scope = viewModelScope,
    nowMillisProvider = nowMillisProvider
  )
  val introGateState: StateFlow<IntroSplashGateState> = introController.state

  val localSettings: StateFlow<LocalAppSettings> = prefsStore.settingsFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LocalAppSettings())

  val weeklyAiEvaluation: StateFlow<WeeklyAiEvaluation> = localSettings
    .map { LocalWorshipAiCoach.evaluateWeeklyCommitment(it, nowMillisProvider()) }
    .stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5_000),
      LocalWorshipAiCoach.evaluateWeeklyCommitment(LocalAppSettings(), nowMillisProvider())
    )

  val preloadState: StateFlow<OfflinePreloadState> = offlinePreloader.state

  private val _dailyInspiration = MutableStateFlow(DailyInspirationSnapshot())
  val dailyInspiration: StateFlow<DailyInspirationSnapshot> = _dailyInspiration.asStateFlow()

  private val _dailyDesignerMessage = MutableStateFlow(
    SakinaDailyDesignerMessages.forDate(SakinaDailyDesignerMessages.currentDateKey())
  )
  val dailyDesignerMessage: StateFlow<SakinaDesignerMessage> = _dailyDesignerMessage.asStateFlow()

  val haramImageState: StateFlow<HaramImageState> = haramImageManager.state

  val adhkarCategories: StateFlow<List<AdhkarCategoryInfo>> = adhkarRepo.observeCategories()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AuthenticSeedData.adhkarCategories)

  val adhkarEntries: StateFlow<List<DhikrEntry>> = adhkarRepo.observeAllAdhkar()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AuthenticSeedData.adhkarEntries)

  private val _bookmarks = MutableStateFlow<List<BookmarkItem>>(emptyList())
  val bookmarks: StateFlow<List<BookmarkItem>> = _bookmarks.asStateFlow()

  private val _adhkarProgress = MutableStateFlow<List<AdhkarProgressItem>>(emptyList())
  val adhkarProgress: StateFlow<List<AdhkarProgressItem>> = _adhkarProgress.asStateFlow()

  private val _announcements = MutableStateFlow<List<AnnouncementItem>>(emptyList())
  val announcements: StateFlow<List<AnnouncementItem>> = _announcements.asStateFlow()

  private val _publishedContent = MutableStateFlow<List<IslamicContentItem>>(emptyList())
  val publishedContent: StateFlow<List<IslamicContentItem>> = _publishedContent.asStateFlow()

  private var userListenersJob: Job? = null

  init {
    val isRobolectric = Build.FINGERPRINT.contains("robolectric", ignoreCase = true)
    introController.launchInitialEvaluation()

    viewModelScope.launch(Dispatchers.IO) {
      val existingUser = runCatching { auth.currentUser }.getOrNull()
      if (existingUser != null) {
        withContext(Dispatchers.Main) {
          onSignedInUser(existingUser)
        }
      } else {
        val prefs = prefsStore.settingsFlow.first()
        applyBootstrapVisibilityFromLocal(prefs)
        loadGuestLocalData(prefs)
        _uiState.value = _uiState.value.copy(
          isGuestMode = true,
          showAuthScreen = false,
          userProfile = buildGuestProfile(prefs)
        )
        if (!prefs.isGuestMode || prefs.explicitSignOutRequested) {
          prefsStore.setGuestMode(enabled = true, explicitSignOut = false)
        }
        refreshPublicBootstrapStatus()
      }
    }
    viewModelScope.launch(Dispatchers.IO) {
      if (!isRobolectric) delay(350L)
      val snapshot = offlinePreloader.refreshCounts()
      val prefs = prefsStore.settingsFlow.first()
      if (prefs.autoPreloadOfflineDatabases &&
        (!snapshot.isCoreDatabaseReady || prefs.offlinePreloadVersion < OfflineDatabasePreloader.CURRENT_PRELOAD_VERSION)
      ) {
        offlinePreloader.preloadAll(includeAdhanAudio = prefs.preloadWithAdhanAudio)
      }
    }
    viewModelScope.launch(Dispatchers.IO) {
      if (!isRobolectric) delay(250L)
      refreshDailyInspiration(expandLargePool = true)
    }
    viewModelScope.launch(Dispatchers.IO) {
      if (!isRobolectric) delay(450L)
      haramImageManager.ensureCachedOnce()
      HaramImageCacheManager.enqueueAutoSyncWhenConnected(appContext)
      com.example.audio.SplashQuranAudioController.prefetchDefaultReciter(appContext)
    }
    viewModelScope.launch(Dispatchers.IO) {
      if (!isRobolectric) delay(550L)
      PrayerNotificationScheduler.ensureAlwaysOnDefaultSchedule(appContext)
      SakinaOfflineSpiritualReminders.syncAllSchedules(appContext)
    }
  }

  fun completeCinematicIntro() = introController.markCompleted()

  fun recordAppBackgrounded(nowMs: Long = nowMillisProvider()) =
    introController.recordBackgroundExit(nowMs)

  fun checkInactivityTimeoutOnForeground(nowMs: Long = nowMillisProvider()) =
    introController.checkForegroundResume(nowMs)

  fun toggleSplashSound(enabled: Boolean) {
    viewModelScope.launch {
      prefsStore.updateSplashSoundEnabled(enabled)
    }
  }

  fun markDailyWelcomeSeenToday() {
    introController.markCompleted()
    viewModelScope.launch {
      val tz = localSettings.value.cityTimeZoneId
      val todayKey = SakinaDailyDesignerMessages.currentDateKey(tz)
      _dailyDesignerMessage.value = SakinaDailyDesignerMessages.forDate(todayKey)
      prefsStore.updateLastWelcomeDayKey(todayKey)
    }
  }

  fun dismissAutoAdhanPromptOnce() {
    viewModelScope.launch {
      prefsStore.markAutoAdhanPromptShownOnce()
    }
  }

  fun acceptAutoAdhanConsent(startOfflineDownload: Boolean = true) {
    viewModelScope.launch {
      prefsStore.updateAutoAdhanConsentAccepted(true)
      withContext(Dispatchers.IO) {
        PrayerNotificationScheduler.ensureAlwaysOnDefaultSchedule(appContext)
        SakinaOfflineSpiritualReminders.syncAllSchedules(appContext)
      }
      if (startOfflineDownload) {
        offlinePreloader.preloadAll(includeAdhanAudio = true)
      }
      _uiState.value = _uiState.value.copy(
        statusBanner = "تم تفعيل الأذان والتذكيرات وتجهيز قاعدة البيانات بدون إنترنت ✓"
      )
    }
  }

  fun saveProphetStoryPage(storyId: String, pageIndex: Int) {
    viewModelScope.launch {
      prefsStore.updateProphetStoryPage(storyId, pageIndex)
    }
  }

  fun updateOfflineReminderSettings(
    morningAdhkar: Boolean? = null,
    eveningAndMulk: Boolean? = null,
    fridayKahf: Boolean? = null,
    dailyAyahKursi: Boolean? = null,
    salawatPeriodic: Boolean? = null,
    blessedDays: Boolean? = null
  ) {
    viewModelScope.launch {
      prefsStore.updateOfflineSpiritualReminders(
        morningAdhkar = morningAdhkar,
        eveningAndMulk = eveningAndMulk,
        fridayKahf = fridayKahf,
        dailyAyahKursi = dailyAyahKursi,
        salawatPeriodic = salawatPeriodic,
        blessedDays = blessedDays
      )
      withContext(Dispatchers.IO) {
        SakinaOfflineSpiritualReminders.syncAllSchedules(appContext)
      }
    }
  }

  fun triggerSampleSpiritualNotification(kind: SakinaReminderKind = SakinaReminderKind.MORNING_SALAWAT) {
    val posted = SakinaOfflineSpiritualReminders.postReminderNow(appContext, kind)
    _uiState.value = _uiState.value.copy(
      statusBanner = if (posted) {
        "تم إرسال إشعار تجريبي • الضغط على «موافق» يفتح السورة أو الذكر مباشرة ✓"
      } else {
        "يرجى منح إذن الإشعارات لتصل التذكيرات خارج التطبيق"
      }
    )
  }

  private fun currentWorshipDateKey(): String =
    dailyInspirationRepo.currentDateKey(localSettings.value.cityTimeZoneId)

  fun setTodayPrayersCompleted(count: Int) {
    viewModelScope.launch {
      prefsStore.recordWorshipActivity(
        dateKey = currentWorshipDateKey(),
        prayersCompletedSet = count.coerceIn(0, 5)
      )
    }
  }

  fun toggleTodayWorshipField(field: String) {
    viewModelScope.launch {
      prefsStore.recordWorshipActivity(
        dateKey = currentWorshipDateKey(),
        toggleField = field
      )
    }
  }

  fun markWorshipFieldDone(field: String) {
    if (field.isBlank()) return
    viewModelScope.launch {
      prefsStore.recordWorshipActivity(
        dateKey = currentWorshipDateKey(),
        markFieldTrue = field
      )
    }
  }

  fun incrementTodaySalawat(delta: Int = 10) {
    val clean = delta.coerceIn(1, 1000)
    viewModelScope.launch {
      val next = localSettings.value.tasbeehTotal + clean.toLong()
      prefsStore.updateTasbeehTotal(next)
      prefsStore.recordWorshipActivity(
        dateKey = currentWorshipDateKey(),
        incrementField = "salawat" to clean
      )
    }
  }

  companion object {
    const val INACTIVITY_SPLASH_RESET_MS = 2L * 60L * 1000L
  }

  fun refreshDailyInspiration(expandLargePool: Boolean = false) {
    viewModelScope.launch {
      val prefs = runCatching { prefsStore.settingsFlow.first() }.getOrDefault(LocalAppSettings())
      val dateKey = dailyInspirationRepo.currentDateKey(prefs.cityTimeZoneId)
      _dailyDesignerMessage.value = SakinaDailyDesignerMessages.forDate(
        SakinaDailyDesignerMessages.currentDateKey(prefs.cityTimeZoneId)
      )
      val snap = dailyInspirationRepo.getOrSelectForDate(
        dateKey = dateKey,
        expandLargeHadithPoolFromNetwork = expandLargePool
      )
      _dailyInspiration.value = snap
    }
  }

  fun toggleDailyAdviceApplied(dateKey: String) {
    viewModelScope.launch {
      dailyInspirationRepo.toggleAdviceApplied(dateKey)?.let {
        _dailyInspiration.value = it
      }
    }
  }

  fun syncMassiveHadithDatabase() {
    viewModelScope.launch {
      _dailyInspiration.value = _dailyInspiration.value.copy(isSyncingLargeHadithPool = true)
      val prefs = runCatching { prefsStore.settingsFlow.first() }.getOrDefault(LocalAppSettings())
      val dateKey = dailyInspirationRepo.currentDateKey(prefs.cityTimeZoneId)
      dailyInspirationRepo.syncMassiveHadithDatabaseAndRefresh(dateKey)
        .onSuccess { updated ->
          _dailyInspiration.value = updated.copy(isSyncingLargeHadithPool = false)
          offlinePreloader.refreshCounts()
        }
        .onFailure {
          _dailyInspiration.value = _dailyInspiration.value.copy(isSyncingLargeHadithPool = false)
        }
    }
  }

  fun ensureHaramImageCachedOnce() {
    viewModelScope.launch {
      haramImageManager.ensureCachedOnce()
    }
  }

  fun startOfflineDatabasePreload(includeAdhanAudio: Boolean = true) {
    viewModelScope.launch {
      offlinePreloader.preloadAll(includeAdhanAudio = includeAdhanAudio)
      refreshDailyInspiration(expandLargePool = false)
    }
  }

  fun toggleAutoPreloadDatabases(enabled: Boolean) {
    viewModelScope.launch {
      prefsStore.updateOfflinePreloadPrefs(autoPreload = enabled)
      if (enabled) {
        val snap = offlinePreloader.refreshCounts()
        if (!snap.isCoreDatabaseReady) {
          offlinePreloader.preloadAll(includeAdhanAudio = localSettings.value.preloadWithAdhanAudio)
        }
      }
    }
  }

  fun toggle12HourTimeFormat(use12Hour: Boolean) {
    viewModelScope.launch {
      prefsStore.updateTimeFormat(use12Hour)
    }
  }

  fun deleteDatabaseAndResetApp(onResetUiComplete: () -> Unit = {}) {
    viewModelScope.launch {
      offlinePreloader.deleteAllLocalDatabasesAndReset()
        .onSuccess {
          _bookmarks.value = emptyList()
          _adhkarProgress.value = emptyList()
          _dailyInspiration.value = DailyInspirationSnapshot()
          _uiState.value = _uiState.value.copy(
            statusBanner = "تم حذف قاعدة البيانات وإعادة ضبط الإعدادات والواجهة للوضع الافتراضي ✓"
          )
          onResetUiComplete()
        }
    }
  }

  fun clearStatusBanner() {
    _uiState.value = _uiState.value.copy(statusBanner = null)
  }

  fun toggleDailySunnahItem(itemId: String) {
    viewModelScope.launch {
      val tz = localSettings.value.cityTimeZoneId
      val dateKey = dailyInspirationRepo.currentDateKey(tz)
      prefsStore.toggleDailySunnahItem(itemId, dateKey)
    }
  }

  private fun buildGuestProfile(prefs: LocalAppSettings) = UserProfile(
    id = "guest",
    userId = "guest",
    displayName = "زائر",
    role = "guest",
    isPro = false,
    proPlan = "free",
    lastSurah = prefs.lastSurah,
    lastAyah = prefs.lastAyah,
    lastAudioReciterId = prefs.lastAudioReciterId,
    lastAudioSurah = prefs.lastAudioSurah,
    lastAudioPositionMs = prefs.lastAudioPositionMs,
    tasbeehTotal = prefs.tasbeehTotal,
    adhanEnabled = prefs.adhanEnabled,
    prayerMethod = prefs.prayerMethod,
    languageCode = prefs.languageCode,
    darkTheme = prefs.darkTheme
  )

  fun setAuthBusy(busy: Boolean, error: String? = null) {
    _uiState.value = _uiState.value.copy(isAuthBusy = busy, authError = error)
  }

  fun enterGuestMode() {
    userListenersJob?.cancel()
    viewModelScope.launch {
      prefsStore.clearVerifiedAdminAttestation()
      prefsStore.setGuestMode(enabled = true, explicitSignOut = false)
      val prefs = prefsStore.settingsFlow.first()
      loadGuestLocalData(prefs)
      _announcements.value = emptyList()
      _publishedContent.value = emptyList()
      _uiState.value = _uiState.value.copy(
        currentUser = null,
        isGuestMode = true,
        showAuthScreen = false,
        userProfile = buildGuestProfile(prefs),
        isVerifiedAdmin = false,
        isOfflineAdminVerified = false,
        pendingAdminInvite = null,
        isClaimingAdmin = false,
        adminClaimError = null,
        isAuthBusy = false,
        authError = null
      )
    }
  }

  private fun loadGuestLocalData(prefs: LocalAppSettings) {
    _bookmarks.value = prefsStore.parseLocalBookmarks(prefs.localBookmarksJson)
    _adhkarProgress.value = prefsStore.parseLocalAdhkarProgress(prefs.localAdhkarJson)
  }

  fun exitGuestToSignIn() {
    userListenersJob?.cancel()
    _uiState.value = _uiState.value.copy(
      showAuthScreen = true,
      authError = null
    )
  }

  private fun applyBootstrapVisibilityFromLocal(prefs: LocalAppSettings) {
    val bootstrapped = prefs.adminBootstrappedLocally
    val reqApproval = bootstrapped && prefs.requireApprovalAfterAdminLocally
    val showFingerprints = if (bootstrapped) prefs.showLoginFingerprintsLocally else true
    _uiState.value = _uiState.value.copy(
      showLoginFingerprints = showFingerprints,
      requireUserApproval = reqApproval,
      allowGuestEntry = !reqApproval
    )
  }

  fun refreshPublicBootstrapStatus() {
    viewModelScope.launch {
      val remote = firestoreRepo.getPublicBootstrapStatus()
      if (remote != null) {
        prefsStore.updateAdminBootstrapPrefs(
          adminBootstrapped = remote.adminBootstrapped,
          requireApprovalAfterAdmin = remote.requireApproval,
          showLoginFingerprints = remote.showLoginFingerprints
        )
        val reqApproval = remote.adminBootstrapped && remote.requireApproval
        val showFp = !remote.adminBootstrapped || remote.showLoginFingerprints
        _uiState.value = _uiState.value.copy(
          appBootstrap = remote,
          showLoginFingerprints = showFp,
          requireUserApproval = reqApproval,
          allowGuestEntry = true
        )
      }
    }
  }

  fun onSignedInUser(user: FirebaseUser) {
    _uiState.value = _uiState.value.copy(
      currentUser = user,
      isGuestMode = false,
      showAuthScreen = false,
      isProfileLoading = true,
      isAuthBusy = false,
      authError = null
    )
    userListenersJob?.cancel()
    userListenersJob = viewModelScope.launch {
      prefsStore.setGuestMode(false)
      val prePrefs = runCatching { prefsStore.settingsFlow.first() }.getOrDefault(LocalAppSettings())
      val preAttestedAdmin = FirestoreRepository.evaluateOfflineAdminEligibility(
        currentUid = user.uid,
        currentEmail = user.email,
        isEmailVerified = user.isEmailVerified,
        settings = prePrefs
      )
      if (preAttestedAdmin) {
        _uiState.value = _uiState.value.copy(
          isVerifiedAdmin = true,
          isOfflineAdminVerified = true,
          isProfileLoading = false,
          userProfile = _uiState.value.userProfile ?: UserProfile(
            id = user.uid,
            userId = user.uid,
            email = user.email.orEmpty(),
            displayName = user.displayName.orEmpty().ifBlank { "الأدمن" },
            role = "admin",
            approvalStatus = "approved"
          )
        )
      }

      val detailedAdmin = firestoreRepo.verifyAdminAccessDetailed()
      val adminStatus = detailedAdmin.isVerifiedAdmin
      val ensuredProfile = firestoreRepo.ensureUserProfile(
        displayName = user.displayName.orEmpty(),
        email = user.email.orEmpty(),
        isVerifiedAdmin = adminStatus
      ).getOrNull()

      val bootStatus = if (adminStatus) {
        firestoreRepo.ensureAdminBootstrappedOnSignIn().getOrNull()
          ?: firestoreRepo.getPublicBootstrapStatus()
      } else {
        firestoreRepo.getPublicBootstrapStatus()
      }

      if (adminStatus) {
        val effRequireApproval = bootStatus?.requireApproval ?: true
        val effShowFp = bootStatus?.showLoginFingerprints ?: false
        prefsStore.updateAdminBootstrapPrefs(
          adminBootstrapped = true,
          requireApprovalAfterAdmin = effRequireApproval,
          showLoginFingerprints = effShowFp
        )
      } else {
        // Any non-admin sign-in locks login fingerprints locally so subsequent sign-outs never expose them
        val effBootstrapped = bootStatus?.adminBootstrapped ?: true
        val effRequireApproval = bootStatus?.requireApproval ?: true
        val effShowFp = bootStatus?.showLoginFingerprints ?: false
        prefsStore.updateAdminBootstrapPrefs(
          adminBootstrapped = effBootstrapped,
          requireApprovalAfterAdmin = effRequireApproval,
          showLoginFingerprints = effShowFp
        )
      }

      val pendingInvite = if (!adminStatus) firestoreRepo.findMyPendingAdminInvite() else null
      val config = firestoreRepo.getAppConfig()
      val localPrefsAfter = prefsStore.settingsFlow.first()
      val reqApproval = (bootStatus?.adminBootstrapped ?: localPrefsAfter.adminBootstrappedLocally) &&
        (bootStatus?.requireApproval ?: localPrefsAfter.requireApprovalAfterAdminLocally)
      val showFp = if (bootStatus != null) {
        !bootStatus.adminBootstrapped || bootStatus.showLoginFingerprints
      } else {
        !localPrefsAfter.adminBootstrappedLocally || localPrefsAfter.showLoginFingerprintsLocally
      }

      _uiState.value = _uiState.value.copy(
        isProfileLoading = false,
        userProfile = ensuredProfile ?: _uiState.value.userProfile,
        isVerifiedAdmin = adminStatus,
        isOfflineAdminVerified = detailedAdmin.isOfflineFallback,
        pendingAdminInvite = pendingInvite,
        adminClaimError = null,
        appConfig = config ?: _uiState.value.appConfig,
        appBootstrap = bootStatus ?: _uiState.value.appBootstrap,
        showLoginFingerprints = showFp,
        requireUserApproval = reqApproval,
        allowGuestEntry = !reqApproval
      )

      launch {
        firestoreRepo.observePublicBootstrapStatus()
          .catch { e -> if (e is CancellationException) throw e }
          .collect { liveBoot ->
            if (liveBoot != null) {
              prefsStore.updateAdminBootstrapPrefs(
                adminBootstrapped = liveBoot.adminBootstrapped,
                requireApprovalAfterAdmin = liveBoot.requireApproval,
                showLoginFingerprints = liveBoot.showLoginFingerprints
              )
              val req = liveBoot.adminBootstrapped && liveBoot.requireApproval
              val fp = !liveBoot.adminBootstrapped || liveBoot.showLoginFingerprints
              _uiState.value = _uiState.value.copy(
                appBootstrap = liveBoot,
                showLoginFingerprints = fp,
                requireUserApproval = req,
                allowGuestEntry = !req
              )
            }
          }
      }
      launch {
        firestoreRepo.observeAppConfig()
          .catch { e -> if (e is CancellationException) throw e }
          .collect { liveCfg ->
            if (liveCfg != null) {
              _uiState.value = _uiState.value.copy(appConfig = liveCfg)
            }
          }
      }
      launch {
        firestoreRepo.observeUserProfile(user.uid)
          .catch { e ->
            if (e is CancellationException) throw e
          }
          .collect { profile ->
            _uiState.value = _uiState.value.copy(
              isProfileLoading = false,
              userProfile = profile
            )
            if (profile != null) {
              prefsStore.updateLanguage(profile.languageCode)
              prefsStore.updateDarkTheme(profile.darkTheme)
            }
          }
      }
      launch {
        firestoreRepo.observeBookmarks(user.uid)
          .catch { e -> if (e is CancellationException) throw e }
          .collect { _bookmarks.value = it }
      }
      launch {
        firestoreRepo.observeAdhkarProgress(user.uid)
          .catch { e -> if (e is CancellationException) throw e }
          .collect { _adhkarProgress.value = it }
      }
      launch {
        firestoreRepo.observeActiveAnnouncements()
          .catch { e -> if (e is CancellationException) throw e }
          .collect { list ->
            _announcements.value = list
            val newest = list.firstOrNull()
            if (newest != null && newest.id.isNotBlank()) {
              val lastSeenId = runCatching { prefsStore.settingsFlow.first().lastNotifiedAnnouncementId }.getOrDefault("")
              if (newest.id != lastSeenId) {
                PrayerNotificationScheduler.postAdminAnnouncementNotification(
                  context = appContext,
                  announcementId = newest.id,
                  titleAr = newest.titleAr,
                  bodyAr = newest.bodyAr
                )
                prefsStore.updateLastNotifiedAnnouncementId(newest.id)
              }
            }
          }
      }
      launch {
        firestoreRepo.observePublishedIslamicContent()
          .catch { e -> if (e is CancellationException) throw e }
          .collect { _publishedContent.value = it }
      }
      firestoreRepo.logTelemetry("usage", "auth", "Signed in to MAMO ISLAM")
    }
  }

  fun refreshApprovalStatus() {
    val user = _uiState.value.currentUser ?: return
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isProfileLoading = true)
      val detailed = firestoreRepo.verifyAdminAccessDetailed()
      val adminStatus = detailed.isVerifiedAdmin
      val refreshed = firestoreRepo.refreshMyUserProfile().getOrNull()
      val boot = firestoreRepo.getPublicBootstrapStatus()
      val req = if (boot != null) boot.adminBootstrapped && boot.requireApproval else _uiState.value.requireUserApproval
      _uiState.value = _uiState.value.copy(
        isProfileLoading = false,
        isVerifiedAdmin = adminStatus,
        isOfflineAdminVerified = detailed.isOfflineFallback,
        userProfile = refreshed ?: _uiState.value.userProfile,
        appBootstrap = boot ?: _uiState.value.appBootstrap,
        requireUserApproval = req,
        allowGuestEntry = !req
      )
      if (adminStatus) {
        onSignedInUser(user)
      }
    }
  }

  fun claimPendingAdminAccess(enteredApiKey: String) {
    val invite = _uiState.value.pendingAdminInvite ?: return
    val currentUser = _uiState.value.currentUser
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isClaimingAdmin = true, adminClaimError = null)
      firestoreRepo.claimAdminWithApiKey(invite.id, enteredApiKey)
        .onSuccess {
          val verified = firestoreRepo.verifyServerAdminAccess()
          val updatedProfile = if (verified && currentUser != null) {
            firestoreRepo.ensureUserProfile(
              displayName = currentUser.displayName.orEmpty(),
              email = currentUser.email.orEmpty(),
              isVerifiedAdmin = true
            ).getOrNull()
          } else null
          val bootStatus = if (verified) {
            firestoreRepo.ensureAdminBootstrappedOnSignIn().getOrNull()
              ?: firestoreRepo.getPublicBootstrapStatus()
          } else null
          if (verified) {
            val effReq = bootStatus?.requireApproval ?: true
            val effFp = bootStatus?.showLoginFingerprints ?: false
            prefsStore.updateAdminBootstrapPrefs(
              adminBootstrapped = true,
              requireApprovalAfterAdmin = effReq,
              showLoginFingerprints = effFp
            )
          }
          _uiState.value = _uiState.value.copy(
            isClaimingAdmin = false,
            isVerifiedAdmin = verified,
            isOfflineAdminVerified = false,
            userProfile = updatedProfile ?: _uiState.value.userProfile,
            appBootstrap = bootStatus ?: _uiState.value.appBootstrap,
            showLoginFingerprints = if (verified) (bootStatus?.showLoginFingerprints ?: false) else _uiState.value.showLoginFingerprints,
            requireUserApproval = if (verified) ((bootStatus?.adminBootstrapped ?: true) && (bootStatus?.requireApproval ?: true)) else _uiState.value.requireUserApproval,
            allowGuestEntry = if (verified) !((bootStatus?.adminBootstrapped ?: true) && (bootStatus?.requireApproval ?: true)) else _uiState.value.allowGuestEntry,
            pendingAdminInvite = if (verified) null else invite,
            adminClaimError = if (verified) null else "تعذر التحقق من صلاحيات الأدمن؛ حاول مجدداً.",
            statusBanner = if (verified) "تم تفعيل صلاحيات لوحة تحكم الأدمن بنجاح!" else null
          )
        }
        .onFailure { err ->
          _uiState.value = _uiState.value.copy(
            isClaimingAdmin = false,
            adminClaimError = err.localizedMessage ?: "مفتاح API غير صحيح أو الدعوة غير مفعلة."
          )
        }
    }
  }

  fun signOut() {
    userListenersJob?.cancel()
    auth.signOut()
    viewModelScope.launch {
      prefsStore.clearVerifiedAdminAttestation()
      prefsStore.setGuestMode(enabled = true, explicitSignOut = false)
      val prefs = prefsStore.settingsFlow.first()
      applyBootstrapVisibilityFromLocal(prefs)
      loadGuestLocalData(prefs)
      _uiState.value = _uiState.value.copy(
        userProfile = buildGuestProfile(prefs)
      )
      refreshPublicBootstrapStatus()
    }
    _bookmarks.value = emptyList()
    _adhkarProgress.value = emptyList()
    _announcements.value = emptyList()
    _publishedContent.value = emptyList()
    val keepShowFp = _uiState.value.showLoginFingerprints
    val keepReqApproval = _uiState.value.requireUserApproval
    _uiState.value = MainUiState(
      currentUser = null,
      isGuestMode = true,
      showAuthScreen = false,
      isVerifiedAdmin = false,
      isOfflineAdminVerified = false,
      appBootstrap = _uiState.value.appBootstrap,
      showLoginFingerprints = keepShowFp,
      requireUserApproval = keepReqApproval,
      allowGuestEntry = true,
      statusBanner = "تم تسجيل الخروج والعودة إلى وضع الضيف ✓"
    )
  }

  fun toggleDarkTheme(enabled: Boolean) {
    viewModelScope.launch {
      prefsStore.updateDarkTheme(enabled)
      if (_uiState.value.currentUser != null) {
        firestoreRepo.updateUserPreferences(darkTheme = enabled)
      }
    }
  }

  fun selectAppTheme(style: MamoAppThemeStyle) {
    viewModelScope.launch {
      prefsStore.updateAppTheme(style.id, style.isDark)
      if (_uiState.value.currentUser != null) {
        firestoreRepo.updateUserPreferences(darkTheme = style.isDark)
      }
    }
  }

  fun toggleLanguage(code: String) {
    viewModelScope.launch {
      prefsStore.updateLanguage(code)
      if (_uiState.value.currentUser != null) {
        firestoreRepo.updateUserPreferences(languageCode = code)
      }
    }
  }

  fun toggleQuranBookmark(surahNumber: Int, ayahNumber: Int, surahNameAr: String, ayahText: String) {
    val refKey = "quran_${surahNumber}_$ayahNumber"
    val existing = _bookmarks.value.firstOrNull { it.refKey == refKey }
    viewModelScope.launch {
      if (_uiState.value.currentUser == null) {
        val updated = if (existing != null) {
          _bookmarks.value.filterNot { it.refKey == refKey }
        } else {
          listOf(
            BookmarkItem(
              id = refKey,
              userId = "guest",
              itemType = "quran",
              refKey = refKey,
              title = "$surahNameAr • آية $ayahNumber",
              subtitle = ayahText.take(160),
              surahNumber = surahNumber,
              ayahNumber = ayahNumber
            )
          ) + _bookmarks.value
        }
        _bookmarks.value = updated
        prefsStore.saveLocalBookmarks(updated)
        return@launch
      }

      if (existing != null) {
        firestoreRepo.removeBookmark(existing.id)
      } else {
        firestoreRepo.addBookmark(
          itemType = "quran",
          refKey = refKey,
          title = "$surahNameAr • آية $ayahNumber",
          subtitle = ayahText.take(160),
          surahNumber = surahNumber,
          ayahNumber = ayahNumber
        )
      }
    }
  }

  fun toggleHadithBookmark(collectionId: String, hadithNumber: Int, title: String, preview: String) {
    val refKey = "hadith_${collectionId}_$hadithNumber"
    val existing = _bookmarks.value.firstOrNull { it.refKey == refKey }
    viewModelScope.launch {
      if (_uiState.value.currentUser == null) {
        val updated = if (existing != null) {
          _bookmarks.value.filterNot { it.refKey == refKey }
        } else {
          listOf(
            BookmarkItem(
              id = refKey,
              userId = "guest",
              itemType = "hadith",
              refKey = refKey,
              title = title,
              subtitle = preview.take(160)
            )
          ) + _bookmarks.value
        }
        _bookmarks.value = updated
        prefsStore.saveLocalBookmarks(updated)
        return@launch
      }

      if (existing != null) {
        firestoreRepo.removeBookmark(existing.id)
      } else {
        firestoreRepo.addBookmark(
          itemType = "hadith",
          refKey = refKey,
          title = title,
          subtitle = preview.take(160)
        )
      }
    }
  }

  fun toggleDuaBookmark(duaId: String, sourceTitle: String, preview: String) {
    val refKey = "dua_$duaId"
    val existing = _bookmarks.value.firstOrNull { it.refKey == refKey }
    viewModelScope.launch {
      if (_uiState.value.currentUser == null) {
        val updated = if (existing != null) {
          _bookmarks.value.filterNot { it.refKey == refKey }
        } else {
          listOf(
            BookmarkItem(
              id = refKey,
              userId = "guest",
              itemType = "dua",
              refKey = refKey,
              title = sourceTitle,
              subtitle = preview.take(160)
            )
          ) + _bookmarks.value
        }
        _bookmarks.value = updated
        prefsStore.saveLocalBookmarks(updated)
        return@launch
      }

      if (existing != null) {
        firestoreRepo.removeBookmark(existing.id)
      } else {
        firestoreRepo.addBookmark(
          itemType = "dua",
          refKey = refKey,
          title = sourceTitle,
          subtitle = preview.take(160)
        )
      }
    }
  }

  fun incrementAdhkarProgress(categoryId: String, delta: Int, targetCount: Int) {
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val existing = _adhkarProgress.value.firstOrNull {
      it.categoryId == categoryId && it.dateKey == today
    }
    val nextCount = ((existing?.completedCount ?: 0) + delta).coerceAtMost(targetCount)
    viewModelScope.launch {
      if (_uiState.value.currentUser == null) {
        val id = "${categoryId}_$today"
        val item = AdhkarProgressItem(
          id = id,
          userId = "guest",
          categoryId = categoryId,
          completedCount = nextCount,
          targetCount = targetCount,
          dateKey = today
        )
        val updated = _adhkarProgress.value.filterNot { it.id == id } + item
        _adhkarProgress.value = updated
        prefsStore.saveLocalAdhkarProgress(updated)
        if ((categoryId == "morning" || categoryId == "evening") && nextCount >= targetCount) {
          prefsStore.recordWorshipActivity(dateKey = today, markFieldTrue = categoryId)
        }
        return@launch
      }
      firestoreRepo.saveAdhkarProgress(categoryId, nextCount, targetCount, today)
      if ((categoryId == "morning" || categoryId == "evening") && nextCount >= targetCount) {
        prefsStore.recordWorshipActivity(dateKey = today, markFieldTrue = categoryId)
      }
    }
  }

  fun incrementTasbeeh(delta: Int = 1) {
    val cleanDelta = delta.coerceIn(1, 1000).toLong()
    val next = localSettings.value.tasbeehTotal + cleanDelta
    viewModelScope.launch {
      prefsStore.updateTasbeehTotal(next)
      prefsStore.recordWorshipActivity(
        dateKey = currentWorshipDateKey(),
        incrementField = "salawat" to cleanDelta.toInt()
      )
      if (_uiState.value.currentUser != null && (next % 11L == 0L || next == 1L || cleanDelta > 1L)) {
        firestoreRepo.updateUserPreferences(tasbeehTotal = next)
      }
    }
  }

  fun decrementTasbeeh(delta: Int = 1) {
    val cleanDelta = delta.coerceIn(1, 100).toLong()
    val next = (localSettings.value.tasbeehTotal - cleanDelta).coerceAtLeast(0L)
    viewModelScope.launch {
      prefsStore.updateTasbeehTotal(next)
    }
  }

  fun resetTasbeehSession() {
    viewModelScope.launch {
      prefsStore.updateTasbeehTotal(0L)
      if (_uiState.value.currentUser != null) {
        firestoreRepo.updateUserPreferences(tasbeehTotal = 0L)
      }
    }
  }

  fun updateCounterSettings(
    vibrateEnabled: Boolean? = null,
    vibrateIntensityId: String? = null,
    goal: Int? = null,
    bodyColorId: String? = null,
    ledColorId: String? = null
  ) {
    viewModelScope.launch {
      prefsStore.updateCounterSettings(
        vibrateEnabled = vibrateEnabled,
        vibrateIntensityId = vibrateIntensityId,
        goal = goal,
        bodyColorId = bodyColorId,
        ledColorId = ledColorId
      )
    }
  }

  fun saveReadingPosition(surah: Int, ayah: Int, page: Int? = null) {
    viewModelScope.launch {
      prefsStore.updateLastReadingPosition(surah, ayah, page)
      if (_uiState.value.currentUser != null) {
        firestoreRepo.updateUserPreferences(lastSurah = surah, lastAyah = ayah)
      }
    }
  }

  fun recordMushafPageRead(pageNumber: Int, ayahsOnPage: Int = 15) {
    viewModelScope.launch {
      prefsStore.recordPageRead(pageNumber, ayahsOnPage)
      val autoField = when (pageNumber) {
        42 -> "kursi"
        in 293..304 -> "kahf"
        in 562..564 -> "mulk"
        else -> null
      }
      prefsStore.recordWorshipActivity(
        dateKey = currentWorshipDateKey(),
        markFieldTrue = autoField,
        incrementField = "quranPages" to 1
      )
    }
  }

  fun updateKhatmahTargetDays(days: Int) {
    viewModelScope.launch {
      prefsStore.updateKhatmahPlan(days, localSettings.value.khatmahCurrentPage, markCompleted = false)
    }
  }

  fun completeCurrentKhatmah() {
    viewModelScope.launch {
      prefsStore.updateKhatmahPlan(localSettings.value.khatmahTargetDays, 1, markCompleted = true)
    }
  }

  fun toggleDailyReadingReminder(enabled: Boolean, hour: Int = 20, minute: Int = 0) {
    viewModelScope.launch {
      prefsStore.updateDailyReadingReminder(enabled, hour, minute)
      PrayerNotificationScheduler.scheduleDailyQuranReminder(appContext, enabled, hour, minute)
    }
  }

  fun incrementQuranCounter(delta: Int = 1) {
    val next = (localSettings.value.quranCounterCount + delta).coerceAtLeast(0)
    viewModelScope.launch {
      prefsStore.updateQuranCounter(next)
    }
  }

  fun resetQuranCounter() {
    viewModelScope.launch {
      prefsStore.updateQuranCounter(0)
    }
  }

  fun setQuranCounterTarget(target: Int) {
    viewModelScope.launch {
      prefsStore.updateQuranCounter(localSettings.value.quranCounterCount, target)
    }
  }

  fun redeemProCode(code: String) {
    if (_uiState.value.currentUser == null) {
      _uiState.value = _uiState.value.copy(
        proActionMessage = "يرجى تسجيل الدخول بحساب Google أولاً لتفعيل رموز MAMO PRO ومزامنتها."
      )
      return
    }
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(proActionBusy = true, proActionMessage = null)
      firestoreRepo.redeemActivationCode(code)
        .onSuccess { updated ->
          _uiState.value = _uiState.value.copy(
            proActionBusy = false,
            userProfile = updated,
            proActionMessage = "تم تفعيل اشتراك MAMO PRO بنجاح!"
          )
        }
        .onFailure { err ->
          _uiState.value = _uiState.value.copy(
            proActionBusy = false,
            proActionMessage = err.localizedMessage ?: "تعذر تفعيل الرمز."
          )
        }
    }
  }

  fun restoreProEntitlement() {
    if (_uiState.value.currentUser == null) {
      _uiState.value = _uiState.value.copy(
        proActionMessage = "أنت في وضع الضيف؛ سجّل الدخول بحساب Google للتحقق من اشتراكك السحابي."
      )
      return
    }
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(proActionBusy = true, proActionMessage = null)
      firestoreRepo.restoreEntitlement()
        .onSuccess { profile ->
          val msg = if (profile?.isPro == true) {
            "تمت استعادة ومزامنة اشتراك MAMO PRO بنجاح."
          } else {
            "حسابك حالياً على الباقة المجانية الكاملة."
          }
          _uiState.value = _uiState.value.copy(
            proActionBusy = false,
            userProfile = profile ?: _uiState.value.userProfile,
            proActionMessage = msg
          )
        }
        .onFailure { err ->
          _uiState.value = _uiState.value.copy(
            proActionBusy = false,
            proActionMessage = err.localizedMessage ?: "تعذر التحقق من الاشتراك."
          )
        }
    }
  }

  fun clearProMessage() {
    _uiState.value = _uiState.value.copy(proActionMessage = null)
  }

  fun logModuleUsage(moduleName: String, message: String) {
    if (_uiState.value.currentUser == null) return
    viewModelScope.launch {
      firestoreRepo.logTelemetry("usage", moduleName, message)
    }
  }

  fun todayAdhkarCount(categoryId: String): Int {
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    return _adhkarProgress.value.firstOrNull {
      it.categoryId == categoryId && it.dateKey == today
    }?.completedCount ?: 0
  }

  fun combinedIslamicContent(section: String): List<IslamicContentItem> {
    val seed = AuthenticSeedData.curatedIslamicContent
      .filter { it.section == section }
      .map {
        IslamicContentItem(
          id = it.id,
          section = it.section,
          titleAr = it.titleAr,
          bodyAr = it.bodyAr,
          sourceRef = it.sourceRef,
          isPublished = true
        )
      }
    val cloud = _publishedContent.value.filter { it.section == section }
    return (cloud + seed).distinctBy { it.titleAr }
  }

  class Factory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      val appCtx = context.applicationContext
      val db = MamoDatabase.getInstance(appCtx)
      val hadithRepo = HadithRepository(db.hadithCacheDao())
      return MainViewModel(
        appContext = appCtx,
        firestoreRepo = FirestoreRepository(appCtx),
        prefsStore = UserPreferencesStore(appCtx),
        adhkarRepo = AdhkarRepository(db.adhkarCacheDao()),
        offlinePreloader = OfflineDatabasePreloader.getInstance(appCtx),
        dailyInspirationRepo = DailyInspirationRepository(
          dailyDao = db.dailyInspirationDao(),
          hadithDao = db.hadithCacheDao(),
          hadithRepo = hadithRepo,
          appContext = appCtx
        ),
        haramImageManager = HaramImageCacheManager(appCtx)
      ) as T
    }
  }
}
