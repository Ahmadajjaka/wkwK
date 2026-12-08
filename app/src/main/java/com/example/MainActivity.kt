package com.example

import android.Manifest
import android.app.Activity
import android.content.ComponentCallbacks2
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.core.firebase.configureAppCheck
import com.example.data.repository.FirestoreRepository
import com.example.ui.components.OfflineVoiceAssistantSheet
import com.example.ui.components.PropheticSunnahScreen
import com.example.ui.components.QuranAudioFullPlayerSheet
import com.example.ui.components.QuranAudioMiniPlayerBar
import com.example.ui.components.SakinaAutoAdhanConsentDialog
import com.example.ui.components.VoiceOrb3D
import com.example.ui.screens.AchievementsDashboardScreen
import com.example.ui.screens.AdhkarTasbeehScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.ApprovalPendingScreen
import com.example.ui.screens.AudioLibraryScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DeceasedDuaScreen
import com.example.ui.screens.ElectronicCounterScreen
import com.example.ui.screens.HadithScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IslamicContentScreen
import com.example.ui.screens.MamoAiScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.PrayerQiblaScreen
import com.example.ui.screens.ProSubscriptionScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.SakinaWelcomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SurahReaderScreen
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MamoAppThemeStyle
import com.example.ui.theme.MamoIslamTheme
import com.example.ui.theme.WarmIvoryBackground
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.HadithViewModel
import com.example.ui.viewmodel.IntroSplashGateState
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MamoAiViewModel
import com.example.ui.viewmodel.PrayerQiblaViewModel
import com.example.ui.viewmodel.QuranAudioViewModel
import com.example.ui.viewmodel.QuranViewModel
import com.example.util.AppStrings
import com.example.util.MamoTimeZoneHelper
import com.example.util.PrayerNotificationScheduler
import com.example.util.SakinaDailyDesignerMessages
import com.example.util.SakinaOfflineSpiritualReminders
import com.example.util.SakinaPermissionStep
import com.example.util.SakinaPermissionsHelper
import com.example.voice.OfflineVoiceAssistantViewModel
import com.example.voice.ScreenFieldUpdateEvent
import com.example.voice.VoiceActionBridge
import com.example.voice.VoiceAssistantPhase
import com.example.voice.VoiceScreenContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object QuranRoute
@Serializable data class SurahReaderRoute(val surahNumber: Int, val initialPage: Int = 0)
@Serializable data object AudioRoute
@Serializable data object PrayerQiblaRoute
@Serializable data object MoreRoute
@Serializable data object SettingsRoute
@Serializable data object AdhkarRoute
@Serializable data object HadithRoute
@Serializable data object IslamicContentRoute
@Serializable data object MamoAiRoute
@Serializable data object ProRoute
@Serializable data object AdminRoute
@Serializable data object CounterRoute
@Serializable data object SunnahRoute
@Serializable data object AchievementsRoute
@Serializable data object DeceasedDuaRoute

private data class PendingNotificationDeepLink(
  val nonce: Long,
  val route: String,
  val surah: Int,
  val page: Int,
  val adhkarCategory: String,
  val worshipField: String
)

class MainActivity : ComponentActivity() {
  private val mainViewModel: MainViewModel by lazy {
    ViewModelProvider(this, MainViewModel.Factory(applicationContext))[MainViewModel::class.java]
  }
  private var hasStoppedSinceActive = false
  private var onMemoryPressureTrim: (() -> Unit)? = null
  private val pendingDeepLinkState = mutableStateOf<PendingNotificationDeepLink?>(null)

  private fun parseNotificationDeepLink(intent: Intent?) {
    val route = intent?.getStringExtra(SakinaOfflineSpiritualReminders.EXTRA_TARGET_ROUTE)
      ?.takeIf { it.isNotBlank() } ?: return
    pendingDeepLinkState.value = PendingNotificationDeepLink(
      nonce = System.nanoTime(),
      route = route,
      surah = intent.getIntExtra(SakinaOfflineSpiritualReminders.EXTRA_TARGET_SURAH, 0),
      page = intent.getIntExtra(SakinaOfflineSpiritualReminders.EXTRA_TARGET_PAGE, 0),
      adhkarCategory = intent.getStringExtra(SakinaOfflineSpiritualReminders.EXTRA_TARGET_ADHKAR).orEmpty(),
      worshipField = intent.getStringExtra(SakinaOfflineSpiritualReminders.EXTRA_WORSHIP_FIELD).orEmpty()
    )
    intent.removeExtra(SakinaOfflineSpiritualReminders.EXTRA_TARGET_ROUTE)
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    parseNotificationDeepLink(intent)
  }

  override fun onTrimMemory(level: Int) {
    super.onTrimMemory(level)
    if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
      onMemoryPressureTrim?.invoke()
    }
  }

  override fun onStart() {
    super.onStart()
    mainViewModel.refreshDailyInspiration(expandLargePool = false)
    if (hasStoppedSinceActive) {
      hasStoppedSinceActive = false
      mainViewModel.checkInactivityTimeoutOnForeground()
    }
  }

  override fun onStop() {
    super.onStop()
    if (!isChangingConfigurations) {
      hasStoppedSinceActive = true
      mainViewModel.recordAppBackgrounded()
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    // Configure Firebase App Check before any Firestore / AI Logic access
    configureAppCheck(this, intent)
    parseNotificationDeepLink(intent)

    setContent {
      val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
      val localSettings by mainViewModel.localSettings.collectAsStateWithLifecycle()
      val dailyDesignerMessage by mainViewModel.dailyDesignerMessage.collectAsStateWithLifecycle()
      val todayKey = remember(localSettings.cityTimeZoneId, dailyDesignerMessage.dateKey) {
        SakinaDailyDesignerMessages.currentDateKey(localSettings.cityTimeZoneId)
      }

      val introGateState by mainViewModel.introGateState.collectAsStateWithLifecycle()
      val pendingDeepLink by pendingDeepLinkState
      var showSakinaWelcome by rememberSaveable { mutableStateOf(true) }
      var welcomeDismissedDayKey by rememberSaveable { mutableStateOf("") }
      var openDeceasedDuaOnLaunch by rememberSaveable { mutableStateOf(false) }

      LaunchedEffect(introGateState, localSettings.lastWelcomeDayKey, todayKey, pendingDeepLink) {
        if (pendingDeepLink != null) {
          welcomeDismissedDayKey = todayKey
          showSakinaWelcome = false
          mainViewModel.markDailyWelcomeSeenToday()
        } else {
          val unseenToday = localSettings.lastWelcomeDayKey.isNotBlank() &&
            localSettings.lastWelcomeDayKey != todayKey &&
            welcomeDismissedDayKey != todayKey
          if (introGateState == IntroSplashGateState.SHOW_INTRO || unseenToday) {
            showSakinaWelcome = true
          }
        }
      }

      val isArabic = localSettings.languageCode != "en"
      val darkTheme = localSettings.darkTheme
      val selectedThemeStyle = MamoAppThemeStyle.fromId(localSettings.appThemeId)

      MamoIslamTheme(
        darkTheme = darkTheme,
        isArabic = isArabic,
        themeStyle = selectedThemeStyle
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(if (showSakinaWelcome) EmeraldDeep else MaterialTheme.colorScheme.background)
        ) {
          if (showSakinaWelcome) {
            SakinaWelcomeScreen(
              isArabic = isArabic,
              designerMessage = dailyDesignerMessage,
              soundEnabled = localSettings.splashSoundEnabled,
              autoAdvance = true,
              onToggleSound = { enabled -> mainViewModel.toggleSplashSound(enabled) },
              onToggleLanguage = {
                mainViewModel.toggleLanguage(if (isArabic) "en" else "ar")
              },
              onOpenDeceasedDua = {
                openDeceasedDuaOnLaunch = true
                welcomeDismissedDayKey = todayKey
                showSakinaWelcome = false
                mainViewModel.markDailyWelcomeSeenToday()
              },
              onShareReward = {
                com.example.util.SadaqahShareHelper.launchShareApkChooser(this@MainActivity, isArabic)
              },
              onStartDay = {
                welcomeDismissedDayKey = todayKey
                showSakinaWelcome = false
                mainViewModel.markDailyWelcomeSeenToday()
              }
            )
          } else if (uiState.currentUser == null && uiState.showAuthScreen) {
            BackHandler {
              mainViewModel.enterGuestMode()
            }
            AuthScreen(
              isArabic = isArabic,
              isBusy = uiState.isAuthBusy,
              errorMessage = uiState.authError,
              onSetBusy = { busy, err -> mainViewModel.setAuthBusy(busy, err) },
              onSignedIn = { user -> mainViewModel.onSignedInUser(user) },
              onContinueAsGuest = { mainViewModel.enterGuestMode() },
              onToggleLanguage = {
                mainViewModel.toggleLanguage(if (isArabic) "en" else "ar")
              },
              showFingerprintsOnLogin = uiState.showLoginFingerprints,
              allowGuestMode = true
            )
          } else if (uiState.requiresApprovalGate) {
            ApprovalPendingScreen(
              isArabic = isArabic,
              isLoading = uiState.isProfileLoading,
              userEmail = uiState.currentUser?.email.orEmpty(),
              userDisplayName = uiState.currentUser?.displayName.orEmpty(),
              userProfile = uiState.userProfile,
              pendingAdminInvite = uiState.pendingAdminInvite,
              isClaimingAdmin = uiState.isClaimingAdmin,
              adminClaimError = uiState.adminClaimError,
              onClaimAdminInvite = { mainViewModel.claimPendingAdminAccess(it) },
              onRefreshStatus = { mainViewModel.refreshApprovalStatus() },
              onSignOut = { mainViewModel.signOut() },
              onToggleLanguage = {
                mainViewModel.toggleLanguage(if (isArabic) "en" else "ar")
              }
            )
          } else {
            // Scope feature ViewModels to authenticated UID or local guest session
            key(uiState.currentUser?.uid ?: "guest_session") {
              MamoAuthenticatedApp(
                isArabic = isArabic,
                isDarkTheme = darkTheme,
                selectedThemeStyle = selectedThemeStyle,
                mainViewModel = mainViewModel,
                pendingDeepLink = pendingDeepLink,
                onConsumeDeepLink = { pendingDeepLinkState.value = null },
                openDeceasedDuaOnLaunch = openDeceasedDuaOnLaunch,
                onConsumeOpenDeceasedDua = { openDeceasedDuaOnLaunch = false },
                onRegisterTrimMemory = { cb -> onMemoryPressureTrim = cb }
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MamoAuthenticatedApp(
  isArabic: Boolean,
  isDarkTheme: Boolean,
  selectedThemeStyle: MamoAppThemeStyle,
  mainViewModel: MainViewModel,
  pendingDeepLink: PendingNotificationDeepLink? = null,
  onConsumeDeepLink: () -> Unit = {},
  openDeceasedDuaOnLaunch: Boolean = false,
  onConsumeOpenDeceasedDua: () -> Unit = {},
  onRegisterTrimMemory: ((() -> Unit)?) -> Unit = {}
) {
  val context = LocalContext.current
  val appScope = rememberCoroutineScope()
  val navController = rememberNavController()
  val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
  val localSettings by mainViewModel.localSettings.collectAsStateWithLifecycle()
  val weeklyAiEvaluation by mainViewModel.weeklyAiEvaluation.collectAsStateWithLifecycle()
  val preloadState by mainViewModel.preloadState.collectAsStateWithLifecycle()
  val dailyInspiration by mainViewModel.dailyInspiration.collectAsStateWithLifecycle()
  val dailyDesignerMessage by mainViewModel.dailyDesignerMessage.collectAsStateWithLifecycle()
  val haramImageState by mainViewModel.haramImageState.collectAsStateWithLifecycle()
  val adhkarCategories by mainViewModel.adhkarCategories.collectAsStateWithLifecycle()
  val adhkarEntries by mainViewModel.adhkarEntries.collectAsStateWithLifecycle()
  val bookmarks by mainViewModel.bookmarks.collectAsStateWithLifecycle()
  val announcements by mainViewModel.announcements.collectAsStateWithLifecycle()

  var showAutoAdhanDialog by rememberSaveable { mutableStateOf(false) }
  var autoPromptTriggered by rememberSaveable { mutableStateOf(false) }
  var permissionWalkthroughActive by rememberSaveable { mutableStateOf(false) }
  var permissionStatus by remember { mutableStateOf(SakinaPermissionsHelper.inspect(context)) }

  val lifecycleOwner = LocalLifecycleOwner.current

  LaunchedEffect(Unit) {
    val persisted = runCatching {
      com.example.data.local.UserPreferencesStore(context.applicationContext).settingsFlow.first()
    }.getOrNull()
    val shownOnce = persisted?.autoAdhanPromptShownOnce ?: localSettings.autoAdhanPromptShownOnce
    if (!shownOnce && !autoPromptTriggered) {
      autoPromptTriggered = true
      showAutoAdhanDialog = true
    }
  }

  val quranViewModel: QuranViewModel = viewModel(factory = QuranViewModel.Factory(context))
  val audioViewModel: QuranAudioViewModel = viewModel(factory = QuranAudioViewModel.Factory(context))
  val prayerViewModel: PrayerQiblaViewModel = viewModel(factory = PrayerQiblaViewModel.Factory(context))
  val hadithViewModel: HadithViewModel = viewModel(factory = HadithViewModel.Factory(context))
  val aiViewModel: MamoAiViewModel = viewModel(factory = MamoAiViewModel.Factory(context))
  val offlineVoiceViewModel: OfflineVoiceAssistantViewModel = viewModel(
    factory = OfflineVoiceAssistantViewModel.Factory(context)
  )

  val quranState by quranViewModel.uiState.collectAsStateWithLifecycle()
  val audioState by audioViewModel.uiState.collectAsStateWithLifecycle()
  val downloads by audioViewModel.downloads.collectAsStateWithLifecycle()
  val usedBytes by audioViewModel.usedStorageBytes.collectAsStateWithLifecycle()
  val prayerState by prayerViewModel.uiState.collectAsStateWithLifecycle()
  val hadithState by hadithViewModel.uiState.collectAsStateWithLifecycle()
  val aiState by aiViewModel.uiState.collectAsStateWithLifecycle()
  val voiceState by offlineVoiceViewModel.uiState.collectAsStateWithLifecycle()

  var voiceAdhkarCategoryOverride by remember { mutableStateOf<String?>(null) }
  var voiceIslamicSectionOverride by remember { mutableStateOf<String?>(null) }
  var voiceProCodeDraft by remember { mutableStateOf<String?>(null) }
  var voiceMamoAiPromptDraft by remember { mutableStateOf<String?>(null) }
  var voiceAdminInviteEmailDraft by remember { mutableStateOf<String?>(null) }
  var voiceAdminAnnouncementBodyDraft by remember { mutableStateOf<String?>(null) }
  var adminRefreshNonce by remember { mutableIntStateOf(0) }

  DisposableEffect(offlineVoiceViewModel) {
    onRegisterTrimMemory { offlineVoiceViewModel.unloadOnMemoryPressure() }
    onDispose { onRegisterTrimMemory(null) }
  }

  LaunchedEffect(Unit) {
    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
      PackageManager.PERMISSION_GRANTED
    offlineVoiceViewModel.updateMicPermission(granted)
  }

  LaunchedEffect(prayerState.timeZoneId) {
    mainViewModel.refreshDailyInspiration(expandLargePool = false)
  }

  LaunchedEffect(openDeceasedDuaOnLaunch) {
    if (openDeceasedDuaOnLaunch) {
      onConsumeOpenDeceasedDua()
      navController.navigate(DeceasedDuaRoute) { launchSingleTop = true }
    }
  }

  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDest = navBackStackEntry?.destination
  var mushafFocusMode by rememberSaveable { mutableStateOf(true) }
  val isOnSurahReader = currentDest?.hasRoute<SurahReaderRoute>() == true
  val hideFloatingVoiceOrbForMushaf = isOnSurahReader && mushafFocusMode

  val currentVoiceScreen = remember(currentDest) {
    when {
      currentDest?.hasRoute<QuranRoute>() == true -> VoiceScreenContext.QURAN
      currentDest?.hasRoute<SurahReaderRoute>() == true -> VoiceScreenContext.SURAH_READER
      currentDest?.hasRoute<AudioRoute>() == true -> VoiceScreenContext.AUDIO
      currentDest?.hasRoute<PrayerQiblaRoute>() == true -> VoiceScreenContext.PRAYERS
      currentDest?.hasRoute<AdhkarRoute>() == true -> VoiceScreenContext.ADHKAR
      currentDest?.hasRoute<CounterRoute>() == true -> VoiceScreenContext.COUNTER
      currentDest?.hasRoute<HadithRoute>() == true -> VoiceScreenContext.HADITH
      currentDest?.hasRoute<IslamicContentRoute>() == true -> VoiceScreenContext.ISLAMIC_CONTENT
      currentDest?.hasRoute<MamoAiRoute>() == true -> VoiceScreenContext.MAMO_AI
      currentDest?.hasRoute<ProRoute>() == true -> VoiceScreenContext.PRO
      currentDest?.hasRoute<MoreRoute>() == true -> VoiceScreenContext.MORE
      currentDest?.hasRoute<AdminRoute>() == true -> VoiceScreenContext.ADMIN
      else -> VoiceScreenContext.HOME
    }
  }

  LaunchedEffect(currentVoiceScreen) {
    offlineVoiceViewModel.updateScreenContext(currentVoiceScreen)
  }

  val postNotifLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { _ ->
    val updated = SakinaPermissionsHelper.inspect(context)
    permissionStatus = updated
    prayerViewModel.forceRescheduleWorkManagerAlerts()
    if (permissionWalkthroughActive && updated.allEssentialGranted) {
      permissionWalkthroughActive = false
      showAutoAdhanDialog = false
      mainViewModel.acceptAutoAdhanConsent()
    }
  }

  DisposableEffect(lifecycleOwner, context) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        val updated = SakinaPermissionsHelper.inspect(context)
        permissionStatus = updated
        if (permissionWalkthroughActive && updated.allEssentialGranted) {
          permissionWalkthroughActive = false
          showAutoAdhanDialog = false
          mainViewModel.acceptAutoAdhanConsent()
          prayerViewModel.forceRescheduleWorkManagerAlerts()
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  var pendingMicStartAfterPermission by remember { mutableStateOf(false) }
  val micPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    offlineVoiceViewModel.updateMicPermission(granted)
    val shouldStart = granted && pendingMicStartAfterPermission
    pendingMicStartAfterPermission = false
    offlineVoiceViewModel.openSheetForScreen(
      screen = currentVoiceScreen,
      startListeningImmediately = shouldStart
    )
  }

  val systemSpeechDialogLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult()
  ) { result ->
    if (result.resultCode == Activity.RESULT_OK) {
      val spoken = result.data
        ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        ?.firstOrNull { it.isNotBlank() }
        ?.trim()
      if (!spoken.isNullOrBlank()) {
        offlineVoiceViewModel.submitTextCommand(spoken)
      }
    }
  }

  val launchSystemSpeechDialog: () -> Unit = {
    audioViewModel.pauseForVoiceAssistant()
    offlineVoiceViewModel.stopListening()
    offlineVoiceViewModel.stopSpeaking()
    runCatching {
      val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-SA")
        putExtra(RecognizerIntent.EXTRA_PROMPT, if (isArabic) "تحدث الآن بالعربية..." else "Speak Arabic command...")
      }
      systemSpeechDialogLauncher.launch(intent)
    }
  }

  val triggerVoiceMicForScreen: () -> Unit = {
    if (voiceState.phase == VoiceAssistantPhase.LISTENING) {
      offlineVoiceViewModel.stopListening()
    } else {
      audioViewModel.pauseForVoiceAssistant()
      val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
      offlineVoiceViewModel.updateMicPermission(hasPerm)
      if (hasPerm) {
        offlineVoiceViewModel.openSheetForScreen(currentVoiceScreen, startListeningImmediately = true)
      } else {
        pendingMicStartAfterPermission = true
        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
      }
    }
  }

  LaunchedEffect(offlineVoiceViewModel) {
    offlineVoiceViewModel.fieldUpdates.collect { evt ->
      when (evt.fieldKey) {
        "quran_search_field" -> quranViewModel.updateSearchQuery(evt.value)
        "hadith_search_field" -> hadithViewModel.updateSearch(evt.value)
        "mamo_ai_input" -> voiceMamoAiPromptDraft = evt.value
        "pro_code_input" -> voiceProCodeDraft = evt.value
        "admin_invite_email_input" -> voiceAdminInviteEmailDraft = evt.value
        "admin_announcement_body_input" -> voiceAdminAnnouncementBodyDraft = evt.value
      }
    }
  }

  val navigateTopLevel: (Any) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  val openSurahReader: (Int) -> Unit = { surahNum ->
    mushafFocusMode = true
    quranViewModel.openSurah(surahNum)
    navController.navigate(SurahReaderRoute(surahNumber = surahNum, initialPage = 0)) {
      launchSingleTop = true
    }
  }

  val openPageReader: (Int) -> Unit = { pageNum ->
    mushafFocusMode = true
    val targetPage = pageNum.coerceIn(1, 604)
    quranViewModel.openPage(targetPage)
    val leadSurah = quranState.selectedSurah?.number ?: 1
    navController.navigate(SurahReaderRoute(surahNumber = leadSurah, initialPage = targetPage)) {
      launchSingleTop = true
    }
  }

  LaunchedEffect(pendingDeepLink?.nonce) {
    val dl = pendingDeepLink ?: return@LaunchedEffect
    if (dl.worshipField.isNotBlank()) {
      mainViewModel.markWorshipFieldDone(dl.worshipField)
    }
    when (dl.route) {
      SakinaOfflineSpiritualReminders.ROUTE_SURAH -> {
        if (dl.surah == 2 && dl.page > 0) {
          openPageReader(dl.page)
        } else if (dl.surah > 0) {
          openSurahReader(dl.surah)
        } else if (dl.page > 0) {
          openPageReader(dl.page)
        } else {
          navigateTopLevel(QuranRoute)
        }
      }
      SakinaOfflineSpiritualReminders.ROUTE_ADHKAR -> {
        voiceAdhkarCategoryOverride = dl.adhkarCategory.ifBlank { "morning" }
        navController.navigate(AdhkarRoute) { launchSingleTop = true }
      }
      SakinaOfflineSpiritualReminders.ROUTE_COUNTER -> {
        navController.navigate(CounterRoute) { launchSingleTop = true }
      }
      SakinaOfflineSpiritualReminders.ROUTE_QURAN -> {
        navigateTopLevel(QuranRoute)
      }
    }
    onConsumeDeepLink()
  }

  val latestUiState by rememberUpdatedState(uiState)
  val latestLocalSettings by rememberUpdatedState(localSettings)
  val latestQuranState by rememberUpdatedState(quranState)
  val latestAudioState by rememberUpdatedState(audioState)
  val latestPrayerState by rememberUpdatedState(prayerState)
  val latestHadithState by rememberUpdatedState(hadithState)
  val latestDailyInspiration by rememberUpdatedState(dailyInspiration)
  val latestIsArabic by rememberUpdatedState(isArabic)
  val firestoreRepoForVoice = remember(context) { FirestoreRepository(context.applicationContext) }

  LaunchedEffect(offlineVoiceViewModel) {
    offlineVoiceViewModel.attachActionBridge(
      object : VoiceActionBridge {
        override fun navigateToScreen(screen: VoiceScreenContext) {
          when (screen) {
            VoiceScreenContext.HOME -> navigateTopLevel(HomeRoute)
            VoiceScreenContext.QURAN -> navigateTopLevel(QuranRoute)
            VoiceScreenContext.SURAH_READER -> openPageReader(latestQuranState.currentPageNumber)
            VoiceScreenContext.AUDIO -> navigateTopLevel(AudioRoute)
            VoiceScreenContext.PRAYERS -> navigateTopLevel(PrayerQiblaRoute)
            VoiceScreenContext.MORE -> navigateTopLevel(MoreRoute)
            VoiceScreenContext.ADHKAR -> navController.navigate(AdhkarRoute)
            VoiceScreenContext.COUNTER -> navController.navigate(CounterRoute)
            VoiceScreenContext.HADITH -> navController.navigate(HadithRoute)
            VoiceScreenContext.ISLAMIC_CONTENT -> navController.navigate(IslamicContentRoute)
            VoiceScreenContext.MAMO_AI -> navController.navigate(MamoAiRoute)
            VoiceScreenContext.PRO -> navController.navigate(ProRoute)
            VoiceScreenContext.ADMIN -> {
              if (latestUiState.isVerifiedAdmin) navController.navigate(AdminRoute)
            }
          }
        }

        override fun openSurah(surahNumber: Int) {
          openSurahReader(surahNumber)
        }

        override fun openQuranPage(pageNumber: Int) {
          openPageReader(pageNumber)
        }

        override fun searchQuran(query: String) {
          quranViewModel.updateSearchQuery(query)
        }

        override fun toggleQuranBookmark(surahNumber: Int, ayahNumber: Int) {
          val sName = latestQuranState.selectedSurah?.nameAr ?: "سورة $surahNumber"
          val ayahText = latestQuranState.ayahs.firstOrNull { it.numberInSurah == ayahNumber }?.textUthmani
            ?: latestQuranState.pageAyahs.firstOrNull { it.numberInSurah == ayahNumber }?.textUthmani
            ?: "آية $ayahNumber"
          mainViewModel.toggleQuranBookmark(surahNumber, ayahNumber, sName, ayahText)
        }

        override fun turnMushafPage(direction: String): Int? {
          val delta = if (direction == "previous") -1 else 1
          val nextPage = (latestQuranState.currentPageNumber + delta).coerceIn(1, 604)
          quranViewModel.openPage(nextPage)
          return nextPage
        }

        override fun playQuranRecitation(surahNumber: Int, reciterNameHint: String?) {
          val rec = reciterNameHint?.let { hint ->
            latestAudioState.reciters.firstOrNull {
              it.nameAr.contains(hint, ignoreCase = true) ||
                it.nameEn.contains(hint, ignoreCase = true) ||
                it.id.contains(hint, ignoreCase = true)
            }
          } ?: latestAudioState.currentReciter ?: latestAudioState.reciters.firstOrNull() ?: return
          audioViewModel.playSurah(reciter = rec, surahNumber = surahNumber, openSurahCallback = null)
        }

        override fun controlAudioPlayback(action: String): String {
          return when (action) {
            "stop" -> {
              audioViewModel.stopPlayback()
              "تم إيقاف التلاوة."
            }
            "next" -> {
              audioViewModel.skipNextSurah()
              "تم الانتقال إلى السورة التالية."
            }
            "previous" -> {
              audioViewModel.skipPreviousSurah()
              "تم الرجوع إلى السورة السابقة."
            }
            else -> {
              audioViewModel.togglePlayPause()
              "تم تبديل حالة التشغيل للتلاوة."
            }
          }
        }

        override fun switchReciter(reciterNameHint: String): String {
          val rec = latestAudioState.reciters.firstOrNull {
            it.nameAr.contains(reciterNameHint, ignoreCase = true) ||
              it.nameEn.contains(reciterNameHint, ignoreCase = true) ||
              it.id.contains(reciterNameHint, ignoreCase = true)
          } ?: return reciterNameHint
          audioViewModel.selectReciter(rec, keepCurrentSurahAndAyah = true)
          return rec.nameAr
        }

        override fun downloadSurahAudio(surahNumber: Int, reciterNameHint: String?): String {
          val rec = reciterNameHint?.let { hint ->
            latestAudioState.reciters.firstOrNull {
              it.nameAr.contains(hint, ignoreCase = true) ||
                it.nameEn.contains(hint, ignoreCase = true)
            }
          } ?: latestAudioState.currentReciter ?: latestAudioState.reciters.firstOrNull()
            ?: return "تعذر تحديد القارئ للتنزيل."
          audioViewModel.downloadSurah(rec, surahNumber)
          return "تم بدء تنزيل السورة رقم $surahNumber بصوت ${rec.nameAr} محلياً."
        }

        override fun currentPrayerState() = latestPrayerState

        override fun changePrayerCity(cityName: String): Boolean {
          val match = prayerViewModel.cityPresets.firstOrNull {
            it.nameEn.equals(cityName, ignoreCase = true) ||
              it.nameAr.contains(cityName, ignoreCase = true)
          } ?: return false
          prayerViewModel.selectCityPreset(match)
          return true
        }

        override fun toggleAdhanAlerts(enabled: Boolean, prayerKey: String?) {
          if (!prayerKey.isNullOrBlank()) {
            val currentlyEnabled = latestLocalSettings.enabledPrayerKeys().contains(prayerKey.lowercase())
            if (currentlyEnabled != enabled) {
              prayerViewModel.toggleSinglePrayerAlert(prayerKey)
            }
          }
          if (enabled) {
            prayerViewModel.toggleAdhanNotifications(true)
          } else if (prayerKey.isNullOrBlank()) {
            prayerViewModel.toggleAdhanNotifications(false)
          }
        }

        override fun openAdhkarCategory(categoryId: String) {
          voiceAdhkarCategoryOverride = categoryId
        }

        override fun incrementTasbeeh(delta: Int): Long {
          mainViewModel.incrementTasbeeh(delta)
          return latestLocalSettings.tasbeehTotal + delta
        }

        override fun decrementTasbeeh(delta: Int): Long {
          mainViewModel.decrementTasbeeh(delta)
          return (latestLocalSettings.tasbeehTotal - delta).coerceAtLeast(0L)
        }

        override fun resetTasbeeh() {
          mainViewModel.resetTasbeehSession()
        }

        override fun setCounterGoal(goal: Int) {
          mainViewModel.updateCounterSettings(goal = goal)
        }

        override fun selectHadithCollection(collectionId: String) {
          val col = latestHadithState.collections.firstOrNull { it.id == collectionId } ?: return
          hadithViewModel.selectCollection(col)
        }

        override fun searchHadith(query: String) {
          hadithViewModel.updateSearch(query)
        }

        override fun openIslamicSection(section: String) {
          voiceIslamicSectionOverride = section
        }

        override fun toggleTheme(mode: String) {
          val dark = when (mode) {
            "dark" -> true
            "light" -> false
            else -> !latestLocalSettings.darkTheme
          }
          mainViewModel.toggleDarkTheme(dark)
        }

        override fun toggleLanguage(lang: String) {
          val target = when (lang) {
            "ar", "en" -> lang
            else -> if (latestIsArabic) "en" else "ar"
          }
          mainViewModel.toggleLanguage(target)
        }

        override fun redeemProCode(code: String) {
          mainViewModel.redeemProCode(code)
        }

        override fun restoreProEntitlement() {
          mainViewModel.restoreProEntitlement()
        }

        override fun currentDailyInspiration() = latestDailyInspiration

        override fun isVerifiedAdmin(): Boolean = latestUiState.isVerifiedAdmin

        override fun refreshAdminDashboard() {
          adminRefreshNonce++
        }

        override fun publishAdminAnnouncement(title: String, body: String) {
          if (!latestUiState.isVerifiedAdmin) return
          appScope.launch {
            firestoreRepoForVoice.adminPublishAnnouncement(title, body)
          }
        }

        override suspend fun emitFieldUpdate(event: ScreenFieldUpdateEvent) {
          offlineVoiceViewModel.publishFieldEvent(event)
        }
      }
    )
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      bottomBar = {
        val barColors = NavigationBarItemDefaults.colors(
          selectedIconColor = ChampagneGoldBright,
          selectedTextColor = ChampagneGoldBright,
          indicatorColor = EmeraldPrimary,
          unselectedIconColor = WarmIvoryBackground.copy(alpha = 0.72f),
          unselectedTextColor = WarmIvoryBackground.copy(alpha = 0.72f)
        )
        Column {
          if (audioState.reciters.isNotEmpty() &&
            !hideFloatingVoiceOrbForMushaf &&
            (audioState.hasActivePlaybackSession || audioState.isPlaying)
          ) {
            val currentDl = downloads.firstOrNull {
              it.reciterId == audioState.currentReciter?.id && it.surahNumber == audioState.currentSurahNumber
            }
            QuranAudioMiniPlayerBar(
              audioState = audioState,
              onTogglePlayPause = { audioViewModel.togglePlayPause() },
              onSwitchReciter = { audioViewModel.selectReciter(it, keepCurrentSurahAndAyah = true) },
              onOpenFullPlayer = { audioViewModel.setFullPlayerOpen(true) },
              isCurrentSurahOffline = currentDl?.status == com.example.data.model.DownloadStatus.COMPLETED.name,
              onStopAudio = { audioViewModel.stopPlayback() }
            )
          }
          if (!useRail) {
            HorizontalDivider(thickness = 0.8.dp, color = ChampagneGold.copy(alpha = 0.35f))
            NavigationBar(
              containerColor = EmeraldDeep,
              contentColor = WarmIvoryBackground
            ) {
              NavigationBarItem(
                selected = currentDest?.hasRoute<HomeRoute>() == true,
                onClick = { navigateTopLevel(HomeRoute) },
                icon = { Icon(Icons.Filled.Home, contentDescription = AppStrings.navHome(isArabic)) },
                label = { Text(AppStrings.navHome(isArabic), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = barColors,
                modifier = Modifier.testTag("nav_home")
              )
              NavigationBarItem(
                selected = currentDest?.hasRoute<QuranRoute>() == true || currentDest?.hasRoute<SurahReaderRoute>() == true,
                onClick = { navigateTopLevel(QuranRoute) },
                icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = AppStrings.navQuran(isArabic)) },
                label = { Text(AppStrings.navQuran(isArabic), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = barColors,
                modifier = Modifier.testTag("nav_quran")
              )
              NavigationBarItem(
                selected = currentDest?.hasRoute<AdhkarRoute>() == true,
                onClick = { navigateTopLevel(AdhkarRoute) },
                icon = { Icon(Icons.Filled.Favorite, contentDescription = AppStrings.navAdhkar(isArabic)) },
                label = { Text(AppStrings.navAdhkar(isArabic), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = barColors,
                modifier = Modifier.testTag("nav_adhkar")
              )
              NavigationBarItem(
                selected = currentDest?.hasRoute<CounterRoute>() == true,
                onClick = { navigateTopLevel(CounterRoute) },
                icon = { Icon(Icons.Filled.TouchApp, contentDescription = if (isArabic) "التسبيح" else "Tasbeeh") },
                label = { Text(if (isArabic) "التسبيح" else "Tasbeeh", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = barColors,
                modifier = Modifier.testTag("nav_counter")
              )
              NavigationBarItem(
                selected = currentDest?.hasRoute<MoreRoute>() == true,
                onClick = { navigateTopLevel(MoreRoute) },
                icon = { Icon(Icons.Filled.MoreHoriz, contentDescription = AppStrings.navMore(isArabic)) },
                label = { Text(AppStrings.navMore(isArabic), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = barColors,
                modifier = Modifier.testTag("nav_more")
              )
            }
          }
        }
      }
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useRail) {
          val railColors = NavigationRailItemDefaults.colors(
            selectedIconColor = ChampagneGoldBright,
            selectedTextColor = ChampagneGoldBright,
            indicatorColor = EmeraldPrimary,
            unselectedIconColor = WarmIvoryBackground.copy(alpha = 0.72f),
            unselectedTextColor = WarmIvoryBackground.copy(alpha = 0.72f)
          )
          NavigationRail(
            containerColor = EmeraldDeep,
            contentColor = WarmIvoryBackground,
            modifier = Modifier.fillMaxHeight()
          ) {
            NavigationRailItem(
              selected = currentDest?.hasRoute<HomeRoute>() == true,
              onClick = { navigateTopLevel(HomeRoute) },
              icon = { Icon(Icons.Filled.Home, contentDescription = AppStrings.navHome(isArabic)) },
              label = { Text(AppStrings.navHome(isArabic)) },
              colors = railColors
            )
            NavigationRailItem(
              selected = currentDest?.hasRoute<QuranRoute>() == true || currentDest?.hasRoute<SurahReaderRoute>() == true,
              onClick = { navigateTopLevel(QuranRoute) },
              icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = AppStrings.navQuran(isArabic)) },
              label = { Text(AppStrings.navQuran(isArabic)) },
              colors = railColors
            )
            NavigationRailItem(
              selected = currentDest?.hasRoute<AdhkarRoute>() == true,
              onClick = { navigateTopLevel(AdhkarRoute) },
              icon = { Icon(Icons.Filled.Favorite, contentDescription = AppStrings.navAdhkar(isArabic)) },
              label = { Text(AppStrings.navAdhkar(isArabic)) },
              colors = railColors
            )
            NavigationRailItem(
              selected = currentDest?.hasRoute<CounterRoute>() == true,
              onClick = { navigateTopLevel(CounterRoute) },
              icon = { Icon(Icons.Filled.TouchApp, contentDescription = if (isArabic) "التسبيح" else "Tasbeeh") },
              label = { Text(if (isArabic) "التسبيح" else "Tasbeeh") },
              colors = railColors
            )
            NavigationRailItem(
              selected = currentDest?.hasRoute<MoreRoute>() == true,
              onClick = { navigateTopLevel(MoreRoute) },
              icon = { Icon(Icons.Filled.MoreHoriz, contentDescription = AppStrings.navMore(isArabic)) },
              label = { Text(AppStrings.navMore(isArabic)) },
              colors = railColors
            )
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
          NavHost(navController = navController, startDestination = HomeRoute) {
            composable<HomeRoute> {
              HomeScreen(
                isArabic = isArabic,
                isDarkTheme = isDarkTheme,
                isGuestMode = uiState.isGuestMode,
                isVerifiedAdmin = uiState.isVerifiedAdmin,
                userProfile = uiState.userProfile,
                localSettings = localSettings,
                prayerState = prayerState,
                audioState = audioState,
                announcements = announcements,
                morningAdhkarCount = mainViewModel.todayAdhkarCount("morning"),
                onToggleTheme = { mainViewModel.toggleDarkTheme(!isDarkTheme) },
                onToggleLanguage = { mainViewModel.toggleLanguage(if (isArabic) "en" else "ar") },
                onOpenQuranSurah = { openSurahReader(it) },
                onOpenMushafPage = { openPageReader(it) },
                onSelectKhatmahDays = { mainViewModel.updateKhatmahTargetDays(it) },
                onCompleteKhatmah = { mainViewModel.completeCurrentKhatmah() },
                onToggleDailyReminder = { enabled -> mainViewModel.toggleDailyReadingReminder(enabled) },
                onResumeAudio = {
                  val rec = audioState.currentReciter
                  if (rec != null) {
                    audioViewModel.playSurah(
                      reciter = rec,
                      surahNumber = localSettings.lastAudioSurah,
                      startPositionMs = localSettings.lastAudioPositionMs,
                      openSurahCallback = openSurahReader
                    )
                  }
                },
                onNavigateAudio = { navigateTopLevel(AudioRoute) },
                onNavigatePrayers = { navigateTopLevel(PrayerQiblaRoute) },
                onNavigateAdhkar = { navController.navigate(AdhkarRoute) },
                onNavigateHadith = { navController.navigate(HadithRoute) },
                onNavigateAi = { navController.navigate(MamoAiRoute) },
                onNavigateIslamicContent = { navController.navigate(IslamicContentRoute) },
                onNavigatePro = { navController.navigate(ProRoute) },
                onNavigateAdmin = {
                  if (uiState.isVerifiedAdmin) navController.navigate(AdminRoute)
                },
                onSignOut = {
                  if (uiState.isGuestMode) mainViewModel.exitGuestToSignIn()
                  else mainViewModel.signOut()
                },
                selectedThemeStyle = selectedThemeStyle,
                onSelectThemeStyle = { mainViewModel.selectAppTheme(it) },
                onNavigateCounter = { navController.navigate(CounterRoute) },
                preloadState = preloadState,
                autoPreloadEnabled = localSettings.autoPreloadOfflineDatabases,
                onToggleAutoPreload = { mainViewModel.toggleAutoPreloadDatabases(it) },
                onStartFullPreload = { mainViewModel.startOfflineDatabasePreload(includeAdhanAudio = true) },
                haramImageState = haramImageState,
                onRefreshHaramImage = { mainViewModel.ensureHaramImageCachedOnce() },
                dailyInspiration = dailyInspiration,
                onToggleDailyAdviceApplied = { mainViewModel.toggleDailyAdviceApplied(it) },
                onSyncLargeHadithDatabase = { mainViewModel.syncMassiveHadithDatabase() },
                pendingAdminInvite = uiState.pendingAdminInvite,
                isClaimingAdmin = uiState.isClaimingAdmin,
                adminClaimError = uiState.adminClaimError,
                onClaimAdminInvite = { mainViewModel.claimPendingAdminAccess(it) },
                onVoiceMicClick = triggerVoiceMicForScreen,
                isVoiceListeningHere = voiceState.phase == VoiceAssistantPhase.LISTENING &&
                  voiceState.activeScreen == VoiceScreenContext.HOME,
                onNavigateSettings = { navController.navigate(SettingsRoute) },
                statusBanner = uiState.statusBanner,
                designerMessage = dailyDesignerMessage,
                autoAdhanConsentAccepted = localSettings.autoAdhanConsentAccepted,
                onOpenAutoAdhanConsent = { showAutoAdhanDialog = true },
                weeklyScore = weeklyAiEvaluation.weeklyScore,
                onNavigateAchievements = { navController.navigate(AchievementsRoute) },
                onNavigateDeceasedDua = { navController.navigate(DeceasedDuaRoute) },
                blessedDayAlert = if (localSettings.blessedDaysReminderEnabled) {
                  SakinaOfflineSpiritualReminders.findActiveOrUpcomingBlessedDay(
                    timeZone = MamoTimeZoneHelper.resolveTimeZone(localSettings.cityTimeZoneId)
                  )
                } else null,
                onOpenBlessedDayTarget = { alert ->
                  when (alert.targetRoute) {
                    SakinaOfflineSpiritualReminders.ROUTE_SURAH -> {
                      if (alert.targetSurah > 0) openSurahReader(alert.targetSurah)
                      else if (alert.targetPage > 0) openPageReader(alert.targetPage)
                    }
                    SakinaOfflineSpiritualReminders.ROUTE_ADHKAR -> {
                      voiceAdhkarCategoryOverride = alert.targetAdhkarCategory.ifBlank { "morning" }
                      navController.navigate(AdhkarRoute)
                    }
                    else -> navigateTopLevel(QuranRoute)
                  }
                }
              )
            }

            composable<QuranRoute> {
              QuranScreen(
                isArabic = isArabic,
                quranState = quranState,
                audioState = audioState,
                bookmarks = bookmarks,
                lastSurah = localSettings.lastSurah,
                lastAyah = localSettings.lastAyah,
                lastPage = localSettings.lastPage,
                onSearchChange = { quranViewModel.updateSearchQuery(it) },
                onRetrySurahs = { quranViewModel.loadSurahs() },
                onOpenSurah = { openSurahReader(it) },
                onOpenPage = { openPageReader(it) },
                onPlaySurahAudio = { surah ->
                  val rec = audioState.currentReciter ?: audioState.reciters.firstOrNull()
                  if (rec != null) {
                    audioViewModel.playSurah(
                      reciter = rec,
                      surahNumber = surah.number,
                      openSurahCallback = openSurahReader
                    )
                  }
                },
                onPlayJuzPortion = { rec, juz, repeat ->
                  audioViewModel.playJuzOnly(rec, juz, repeat)
                },
                onPlayAyahOrRangePortion = { rec, surah, startA, endA, repeat ->
                  audioViewModel.playSelectedPortion(rec, surah, startA, endA, repeatPortion = repeat)
                },
                onPlayPagePortion = { rec, page, repeat ->
                  audioViewModel.playPageOnly(rec, page, repeat)
                },
                selectedAppTheme = selectedThemeStyle,
                onSelectMushafFontStyle = { quranViewModel.selectMushafFontStyle(it) },
                onSelectMushafPaperTheme = { quranViewModel.selectMushafPaperTheme(it) },
                onSelectMushafInkColor = { quranViewModel.selectMushafInkColor(it) },
                onSelectMushafLineSpacing = { quranViewModel.selectMushafLineSpacing(it) },
                onAdjustFontSize = { quranViewModel.adjustFontSize(it) },
                onToggleAutoPlayMujawwad = { quranViewModel.setAutoPlayMujawwadOnTap(it) },
                onSelectAppTheme = { mainViewModel.selectAppTheme(it) },
                onVoiceMicClick = triggerVoiceMicForScreen,
                isVoiceListeningHere = voiceState.phase == VoiceAssistantPhase.LISTENING &&
                  voiceState.activeScreen == VoiceScreenContext.QURAN
              )
            }

            composable<SurahReaderRoute> { entry ->
              val route = entry.toRoute<SurahReaderRoute>()
              SurahReaderScreen(
                isArabic = isArabic,
                surahNumber = quranState.selectedSurah?.number ?: route.surahNumber,
                quranState = quranState,
                audioState = audioState,
                bookmarks = bookmarks,
                counterCount = localSettings.quranCounterCount,
                counterTarget = localSettings.quranCounterTarget,
                dailyPagesRead = localSettings.dailyPagesRead,
                onIncrementCounter = { mainViewModel.incrementQuranCounter() },
                onDecrementCounter = { mainViewModel.incrementQuranCounter(-1) },
                onResetCounter = { mainViewModel.resetQuranCounter() },
                onSelectCounterTarget = { mainViewModel.setQuranCounterTarget(it) },
                onBack = { navController.popBackStack() },
                onOpenPage = { p -> quranViewModel.openPage(p) },
                onToggleMushafPageMode = { enabled -> quranViewModel.toggleMushafPageMode(enabled) },
                onAdjustFontSize = { delta -> quranViewModel.adjustFontSize(delta) },
                onMarkPageRead = { page, count -> mainViewModel.recordMushafPageRead(page, count) },
                onSaveLastPosition = { s, a, p -> mainViewModel.saveReadingPosition(s, a, p) },
                onToggleBookmark = { s, a, name, txt -> mainViewModel.toggleQuranBookmark(s, a, name, txt) },
                onShowTafsir = { quranViewModel.showTafsir(it) },
                onSelectTafsirEdition = { quranViewModel.selectTafsirEdition(it) },
                onSelectTranslationLang = { quranViewModel.selectTranslationLanguage(it) },
                onPlaySurah = { s, startAyah ->
                  val rec = audioState.currentReciter ?: audioState.reciters.firstOrNull()
                  if (rec != null) {
                    audioViewModel.playSurah(
                      reciter = rec,
                      surahNumber = s,
                      startAyahNumber = startAyah,
                      openSurahCallback = null
                    )
                  }
                },
                onTogglePlayPause = { audioViewModel.togglePlayPause() },
                onSeekToAyah = { audioViewModel.seekToAyah(it) },
                onToggleRepeatAyah = { audioViewModel.toggleRepeatSingleAyah(it) },
                onSetAyahRangeLoop = { start, end -> audioViewModel.setAyahRangeLoop(start, end) },
                onSwitchReciter = { audioViewModel.selectReciter(it, keepCurrentSurahAndAyah = true) },
                onPlayAyahOrRangePortion = { rec, surah, startA, endA, repeat ->
                  audioViewModel.playSelectedPortion(rec, surah, startA, endA, repeatPortion = repeat)
                },
                onPlayPagePortion = { rec, page, repeat ->
                  audioViewModel.playPageOnly(rec, page, repeat)
                },
                onPlayJuzPortion = { rec, juz, repeat ->
                  audioViewModel.playJuzOnly(rec, juz, repeat)
                },
                onAutoPlayAyahMujawwad = { surah, ayah ->
                  audioViewModel.playSingleAyahMujawwad(surah, ayah)
                },
                selectedAppTheme = selectedThemeStyle,
                onSelectMushafFontStyle = { quranViewModel.selectMushafFontStyle(it) },
                onSelectMushafPaperTheme = { quranViewModel.selectMushafPaperTheme(it) },
                onSelectMushafInkColor = { quranViewModel.selectMushafInkColor(it) },
                onSelectMushafLineSpacing = { quranViewModel.selectMushafLineSpacing(it) },
                onToggleAutoPlayMujawwad = { quranViewModel.setAutoPlayMujawwadOnTap(it) },
                onSelectAppTheme = { mainViewModel.selectAppTheme(it) },
                onClearAudioError = { audioViewModel.clearAudioPlaybackError() },
                focusMode = mushafFocusMode,
                onToggleFocusMode = { mushafFocusMode = it },
                onStopAudio = { audioViewModel.stopPlayback() },
                onLoadPageAyahs = { page -> quranViewModel.loadPageAyahs(page) },
                onVoiceMicClick = triggerVoiceMicForScreen,
                isVoiceListeningHere = voiceState.phase == VoiceAssistantPhase.LISTENING &&
                  voiceState.activeScreen == VoiceScreenContext.SURAH_READER
              )
            }

            composable<AudioRoute> {
              AudioLibraryScreen(
                isArabic = isArabic,
                audioState = audioState,
                surahs = quranState.surahs,
                downloads = downloads,
                usedStorageBytes = usedBytes,
                availableStorageMb = audioViewModel.availableStorageMb(),
                onSelectCategory = { audioViewModel.selectCategory(it) },
                onSelectQuality = { audioViewModel.selectQuality(it) },
                onSelectReciter = { audioViewModel.selectReciter(it, keepCurrentSurahAndAyah = false) },
                onPlaySurah = { rec, surah ->
                  audioViewModel.playSurah(
                    reciter = rec,
                    surahNumber = surah,
                    openSurahCallback = openSurahReader
                  )
                },
                onPlayQueueFrom = { rec, surah -> audioViewModel.playQueueFromSurah(rec, surah) },
                onEnqueueSurah = { rec, surah -> audioViewModel.enqueueSurah(rec, surah) },
                onDownloadSurah = { rec, surah -> audioViewModel.downloadSurah(rec, surah) },
                onPauseDownload = { rId, s -> audioViewModel.pauseDownload(rId, s) },
                onDeleteDownload = { rId, s -> audioViewModel.deleteDownload(rId, s) },
                onDownloadJuzAmma = { rec -> audioViewModel.downloadMultipleSurahs(rec, (78..114).toList()) },
                onDownloadFullMushaf = { rec -> audioViewModel.downloadFullMushaf(rec) },
                onClearStorageWarning = { audioViewModel.clearStorageWarning() },
                onOpenFullPlayer = { audioViewModel.setFullPlayerOpen(true) },
                onClearAudioError = { audioViewModel.clearAudioPlaybackError() },
                onPauseAllDownloads = { audioViewModel.pauseAllDownloads() },
                onResumeAllDownloads = { audioViewModel.resumeAllPausedDownloads() },
                onToggleWifiOnlyDownloads = { audioViewModel.setWifiOnlyDownloads(it) },
                onVoiceMicClick = triggerVoiceMicForScreen,
                isVoiceListeningHere = voiceState.phase == VoiceAssistantPhase.LISTENING &&
                  voiceState.activeScreen == VoiceScreenContext.AUDIO
              )
            }

            composable<PrayerQiblaRoute> {
              PrayerQiblaScreen(
                isArabic = isArabic,
                state = prayerState,
                cityPresets = prayerViewModel.cityPresets,
                onRequestGpsLocation = { prayerViewModel.fetchDeviceGpsLocation() },
                onSelectCity = { prayerViewModel.selectCityPreset(it) },
                onSelectMethod = { prayerViewModel.updateCalculationMethod(it) },
                onSelectAsrSchool = { prayerViewModel.updateAsrSchool(it) },
                onToggleAdhan = { prayerViewModel.toggleAdhanNotifications(it) },
                onToggleSinglePrayerAlert = { prayerViewModel.toggleSinglePrayerAlert(it) },
                onSelectPrePrayerMinutes = { prayerViewModel.setPrePrayerReminderMinutes(it) },
                onSelectAdhanSound = { prayerViewModel.selectAdhanSound(it) },
                onTogglePreviewAdhan = { prayerViewModel.togglePreviewAdhan() },
                onToggleHighVolumeBoost = { enabled, gain ->
                  prayerViewModel.toggleHighVolumeBoost(enabled, gain)
                },
                onCacheAdhansOffline = { prayerViewModel.cacheAllAdhansForOffline(silent = false) },
                onSelectSyriaPreset = { prayerViewModel.selectSyriaDamascusPreset() },
                onSelectSyriaAleppoPreset = { prayerViewModel.selectSyriaAleppoPreset() },
                onToggle12HourFormat = { prayerViewModel.toggle12HourFormat(it) },
                onTestPrayerNotification = { prayerViewModel.testPrayerNotificationNow(playAdhanAudio = true) },
                onRescheduleWorkManagerAlerts = { prayerViewModel.forceRescheduleWorkManagerAlerts() },
                onVoiceMicClick = triggerVoiceMicForScreen,
                isVoiceListeningHere = voiceState.phase == VoiceAssistantPhase.LISTENING &&
                  voiceState.activeScreen == VoiceScreenContext.PRAYERS,
                onOpenSettings = { navController.navigate(SettingsRoute) }
              )
            }

            composable<MoreRoute> {
              MoreHubScreen(
                isArabic = isArabic,
                isVerifiedAdmin = uiState.isVerifiedAdmin,
                onNavigateAdhkar = { navController.navigate(AdhkarRoute) },
                onNavigateHadith = { navController.navigate(HadithRoute) },
                onNavigateAi = { navController.navigate(MamoAiRoute) },
                onNavigateIslamicContent = { navController.navigate(IslamicContentRoute) },
                onNavigatePro = { navController.navigate(ProRoute) },
                onNavigateAdmin = { if (uiState.isVerifiedAdmin) navController.navigate(AdminRoute) },
                onNavigateCounter = { navController.navigate(CounterRoute) },
                preloadState = preloadState,
                autoPreloadEnabled = localSettings.autoPreloadOfflineDatabases,
                onToggleAutoPreload = { mainViewModel.toggleAutoPreloadDatabases(it) },
                onStartFullPreload = { mainViewModel.startOfflineDatabasePreload(includeAdhanAudio = true) },
                pendingAdminInvite = uiState.pendingAdminInvite,
                isClaimingAdmin = uiState.isClaimingAdmin,
                adminClaimError = uiState.adminClaimError,
                onClaimAdminInvite = { mainViewModel.claimPendingAdminAccess(it) },
                onVoiceMicClick = triggerVoiceMicForScreen,
                isVoiceListeningHere = voiceState.phase == VoiceAssistantPhase.LISTENING &&
                  voiceState.activeScreen == VoiceScreenContext.MORE,
                onNavigateSettings = { navController.navigate(SettingsRoute) },
                onNavigateSunnah = { navController.navigate(SunnahRoute) },
                onNavigatePrayers = { navController.navigate(PrayerQiblaRoute) },
                onNavigateAchievements = { navController.navigate(AchievementsRoute) },
                onNavigateDeceasedDua = { navController.navigate(DeceasedDuaRoute) },
                onShareApkReward = {
                  com.example.util.SadaqahShareHelper.launchShareApkChooser(context, isArabic)
                },
                onNavigateAudio = { navigateTopLevel(AudioRoute) }
              )
            }

            composable<SettingsRoute> {
              SettingsScreen(
                isArabic = isArabic,
                isDarkTheme = isDarkTheme,
                isGuestMode = uiState.isGuestMode,
                userProfile = uiState.userProfile,
                localSettings = localSettings,
                selectedThemeStyle = selectedThemeStyle,
                preloadState = preloadState,
                onBack = { navController.popBackStack() },
                onToggleDarkTheme = { mainViewModel.toggleDarkTheme(it) },
                onSelectThemeStyle = { mainViewModel.selectAppTheme(it) },
                onToggleLanguage = { mainViewModel.toggleLanguage(if (isArabic) "en" else "ar") },
                onToggle12HourTime = {
                  mainViewModel.toggle12HourTimeFormat(it)
                  prayerViewModel.toggle12HourFormat(it)
                },
                onToggleDailyReminder = { mainViewModel.toggleDailyReadingReminder(it) },
                onToggleAutoPreload = { mainViewModel.toggleAutoPreloadDatabases(it) },
                onStartFullPreload = { mainViewModel.startOfflineDatabasePreload(includeAdhanAudio = true) },
                onDeleteDatabaseAndReset = {
                  mainViewModel.deleteDatabaseAndResetApp {
                    prayerViewModel.reloadFromDefaultSettings()
                    navController.popBackStack(HomeRoute, inclusive = false)
                  }
                },
                onNavigatePro = { navController.navigate(ProRoute) },
                onSignOut = {
                  if (uiState.isGuestMode) mainViewModel.exitGuestToSignIn()
                  else mainViewModel.signOut()
                },
                onUpdateOfflineReminder = { kind, enabled ->
                  when (kind) {
                    "morning" -> mainViewModel.updateOfflineReminderSettings(morningAdhkar = enabled)
                    "salawat" -> mainViewModel.updateOfflineReminderSettings(salawatPeriodic = enabled)
                    "kursi" -> mainViewModel.updateOfflineReminderSettings(dailyAyahKursi = enabled)
                    "evening_mulk" -> mainViewModel.updateOfflineReminderSettings(eveningAndMulk = enabled)
                    "kahf" -> mainViewModel.updateOfflineReminderSettings(fridayKahf = enabled)
                    "blessed" -> mainViewModel.updateOfflineReminderSettings(blessedDays = enabled)
                  }
                },
                onTestSpiritualReminder = { mainViewModel.triggerSampleSpiritualNotification() }
              )
            }

            composable<CounterRoute> {
              ElectronicCounterScreen(
                isArabic = isArabic,
                count = localSettings.tasbeehTotal,
                goal = localSettings.counterGoal,
                vibrateEnabled = localSettings.counterVibrateEnabled,
                vibrateIntensityId = localSettings.counterVibrateIntensityId,
                bodyColorId = localSettings.counterBodyColorId,
                ledColorId = localSettings.counterLedColorId,
                onBack = { navController.popBackStack() },
                onIncrement = { mainViewModel.incrementTasbeeh() },
                onDecrement = { mainViewModel.decrementTasbeeh() },
                onReset = { mainViewModel.resetTasbeehSession() },
                onUpdateSettings = { vib, inten, g, body, led ->
                  mainViewModel.updateCounterSettings(vib, inten, g, body, led)
                },
                onVoiceMicClick = triggerVoiceMicForScreen,
                isVoiceListeningHere = voiceState.phase == VoiceAssistantPhase.LISTENING &&
                  voiceState.activeScreen == VoiceScreenContext.COUNTER
              )
            }

            composable<AdhkarRoute> {
              AdhkarTasbeehScreen(
                isArabic = isArabic,
                tasbeehTotal = localSettings.tasbeehTotal,
                todayCategoryCount = { catId -> mainViewModel.todayAdhkarCount(catId) },
                onCompleteDhikr = { catId, target -> mainViewModel.incrementAdhkarProgress(catId, 1, target) },
                onIncrementTasbeeh = { mainViewModel.incrementTasbeeh() },
                onResetTasbeeh = { mainViewModel.resetTasbeehSession() },
                categories = adhkarCategories,
                allEntries = adhkarEntries,
                voiceSelectedCategoryId = voiceAdhkarCategoryOverride,
                onVoiceMicClick = triggerVoiceMicForScreen,
                isVoiceListeningHere = voiceState.phase == VoiceAssistantPhase.LISTENING &&
                  voiceState.activeScreen == VoiceScreenContext.ADHKAR,
                bookmarks = bookmarks,
                onToggleFavoriteDua = { duaId, src, txt ->
                  mainViewModel.toggleDuaBookmark(duaId, src, txt)
                },
                onNavigateDeceasedDua = { navController.navigate(DeceasedDuaRoute) }
              )
            }

            composable<HadithRoute> {
              HadithScreen(
                isArabic = isArabic,
                state = hadithState,
                bookmarks = bookmarks,
                onSelectCollection = { hadithViewModel.selectCollection(it) },
                onSearchChange = { hadithViewModel.updateSearch(it) },
                onToggleBookmark = { col, num, title, txt ->
                  mainViewModel.toggleHadithBookmark(col, num, title, txt)
                },
                onVoiceMicClick = triggerVoiceMicForScreen,
                isVoiceListeningHere = voiceState.phase == VoiceAssistantPhase.LISTENING &&
                  voiceState.activeScreen == VoiceScreenContext.HADITH
              )
            }

            composable<IslamicContentRoute> {
              val todayDateKey = dailyInspiration.dateKey.ifBlank {
                java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
              }
              IslamicContentScreen(
                isArabic = isArabic,
                hijriDateAr = prayerState.prayerTimes?.hijriDateAr ?: "التقويم الهجري",
                hijriDateEn = prayerState.prayerTimes?.hijriDateEn ?: "Hijri Calendar",
                getSectionContent = { section -> mainViewModel.combinedIslamicContent(section) },
                voiceSelectedSection = voiceIslamicSectionOverride,
                onVoiceMicClick = triggerVoiceMicForScreen,
                isVoiceListeningHere = voiceState.phase == VoiceAssistantPhase.LISTENING &&
                  voiceState.activeScreen == VoiceScreenContext.ISLAMIC_CONTENT,
                completedSunnahIds = localSettings.completedSunnahIdsForDate(todayDateKey),
                onToggleSunnahCompleted = { itemId -> mainViewModel.toggleDailySunnahItem(itemId) },
                prophetStoryProgress = localSettings.parsedProphetProgress(),
                onSaveProphetStoryPage = { storyId, pageIdx ->
                  mainViewModel.saveProphetStoryPage(storyId, pageIdx)
                }
              )
            }

            composable<AchievementsRoute> {
              AchievementsDashboardScreen(
                isArabic = isArabic,
                evaluation = weeklyAiEvaluation,
                onBack = { navController.popBackStack() },
                onSetTodayPrayers = { count -> mainViewModel.setTodayPrayersCompleted(count) },
                onToggleWorshipField = { field -> mainViewModel.toggleTodayWorshipField(field) },
                onAddSalawat10 = { mainViewModel.incrementTodaySalawat(10) },
                onExecuteAiAction = { target ->
                  when (target) {
                    "prayers" -> navigateTopLevel(PrayerQiblaRoute)
                    "surah_18" -> openSurahReader(18)
                    "ayah_kursi" -> openPageReader(42)
                    "surah_67" -> openSurahReader(67)
                    "quran" -> openPageReader(localSettings.lastPage)
                    "adhkar_morning" -> {
                      voiceAdhkarCategoryOverride = "morning"
                      navController.navigate(AdhkarRoute)
                    }
                    "adhkar_evening" -> {
                      voiceAdhkarCategoryOverride = "evening"
                      navController.navigate(AdhkarRoute)
                    }
                    "tasbeeh" -> navController.navigate(CounterRoute)
                  }
                }
              )
            }

            composable<SunnahRoute> {
              val todayDateKey = dailyInspiration.dateKey.ifBlank {
                java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
              }
              PropheticSunnahScreen(
                isArabic = isArabic,
                completedSunnahIds = localSettings.completedSunnahIdsForDate(todayDateKey),
                onToggleSunnahCompleted = { itemId -> mainViewModel.toggleDailySunnahItem(itemId) },
                onBack = { navController.popBackStack() },
                onVoiceMicClick = triggerVoiceMicForScreen,
                isVoiceListeningHere = voiceState.phase == VoiceAssistantPhase.LISTENING &&
                  voiceState.activeScreen == VoiceScreenContext.ISLAMIC_CONTENT
              )
            }

            composable<DeceasedDuaRoute> {
              DeceasedDuaScreen(
                isArabic = isArabic,
                onBack = { navController.popBackStack() },
                onShareApkReward = {
                  com.example.util.SadaqahShareHelper.launchShareApkChooser(context, isArabic)
                }
              )
            }

            composable<MamoAiRoute> {
              MamoAiScreen(
                isArabic = isArabic,
                state = aiState,
                onSendQuestion = {
                  mainViewModel.logModuleUsage("mamo_ai", "Asked question")
                  aiViewModel.sendQuestion(it)
                },
                onRetryQuestion = { errorMessageId ->
                  aiViewModel.retryMessage(errorMessageId)
                },
                onCheckServerHealth = {
                  aiViewModel.checkServerHealth()
                },
                externalDraftPrompt = voiceMamoAiPromptDraft,
                onConsumeExternalDraftPrompt = { voiceMamoAiPromptDraft = null },
                onVoiceMicClick = triggerVoiceMicForScreen,
                isVoiceListeningHere = voiceState.phase == VoiceAssistantPhase.LISTENING &&
                  voiceState.activeScreen == VoiceScreenContext.MAMO_AI
              )
            }

            composable<ProRoute> {
              ProSubscriptionScreen(
                isArabic = isArabic,
                userProfile = uiState.userProfile,
                isBusy = uiState.proActionBusy,
                statusMessage = uiState.proActionMessage,
                onRedeemCode = { mainViewModel.redeemProCode(it) },
                onRestoreEntitlement = { mainViewModel.restoreProEntitlement() },
                appConfig = uiState.appConfig,
                externalCode = voiceProCodeDraft,
                onConsumeExternalCode = { voiceProCodeDraft = null },
                onVoiceMicClick = triggerVoiceMicForScreen,
                isVoiceListeningHere = voiceState.phase == VoiceAssistantPhase.LISTENING &&
                  voiceState.activeScreen == VoiceScreenContext.PRO
              )
            }

            composable<AdminRoute> {
              val adminViewModel: AdminViewModel = viewModel(factory = AdminViewModel.Factory(context))
              val adminState by adminViewModel.uiState.collectAsStateWithLifecycle()
              LaunchedEffect(adminRefreshNonce) {
                if (adminRefreshNonce > 0) adminViewModel.loadDashboardData()
              }
              AdminDashboardScreen(
                isArabic = isArabic,
                state = adminState,
                onBack = { navController.popBackStack() },
                onRefresh = { adminViewModel.loadDashboardData() },
                onToggleUserPro = { uid, enable -> adminViewModel.toggleUserPro(uid, enable) },
                onCreateActivationCode = { code, tier, days ->
                  adminViewModel.createActivationCode(code, tier, days)
                },
                onPublishContent = { sec, title, body, src ->
                  adminViewModel.publishIslamicContent(sec, title, body, src)
                },
                onPublishAnnouncement = { title, body ->
                  adminViewModel.publishAnnouncement(title, body)
                },
                onSaveAppConfig = { vName, vCode, minCode, notes, maint ->
                  adminViewModel.saveAppConfig(vName, vCode, minCode, notes, maint)
                },
                onCheckAudioLink = { url -> adminViewModel.checkAudioLink(url) },
                onSaveReciter = { id, nAr, nEn, riw, cat, srv, img, lic, act ->
                  adminViewModel.saveAdminReciter(id, nAr, nEn, riw, cat, srv, img, lic, act)
                },
                onSaveTrack = { id, rId, rName, sNum, sName, riw, cat, q, url, lv, ls, st, act ->
                  adminViewModel.saveAdminAudioTrack(id, rId, rName, sNum, sName, riw, cat, q, url, lv, ls, st, act)
                },
                onToggleTrackActive = { id, act -> adminViewModel.toggleTrackActive(id, act) },
                onGenerateApiKey = { adminViewModel.generateAdminApiKey() },
                onSaveInvite = { email, key, label, active ->
                  adminViewModel.saveAdminInvite(email, key, label, active)
                },
                onDeleteInvite = { inviteId -> adminViewModel.deleteAdminInvite(inviteId) },
                onRevokeAdmin = { uid, invId -> adminViewModel.revokeAdminMember(uid, invId) },
                onSaveProAndAppConfig = { vName, vCode, minCode, notes, maint, pTitle, pMo, pYr, pAmt, pCurr, pFeats, pNotes ->
                  adminViewModel.saveAppConfig(
                    latestVersionName = vName,
                    latestVersionCode = vCode,
                    minSupportedVersionCode = minCode,
                    releaseNotesAr = notes,
                    maintenanceMode = maint,
                    proTitleAr = pTitle,
                    proMonthlyPriceLabel = pMo,
                    proYearlyPriceLabel = pYr,
                    proRechargePriceAmount = pAmt,
                    proCurrency = pCurr,
                    proFeaturesAr = pFeats,
                    proRechargeNotesAr = pNotes
                  )
                },
                onApproveUser = { uid -> adminViewModel.approveUser(uid) },
                onRejectUser = { uid -> adminViewModel.rejectUser(uid) },
                onUpdateBootstrapControls = { req, showFp ->
                  adminViewModel.updateBootstrapControls(req, showFp)
                },
                externalInviteEmail = voiceAdminInviteEmailDraft,
                onConsumeExternalInviteEmail = { voiceAdminInviteEmailDraft = null },
                externalAnnouncementBody = voiceAdminAnnouncementBodyDraft,
                onConsumeExternalAnnouncementBody = { voiceAdminAnnouncementBodyDraft = null },
                onVoiceMicClick = triggerVoiceMicForScreen,
                isVoiceListeningHere = voiceState.phase == VoiceAssistantPhase.LISTENING &&
                  voiceState.activeScreen == VoiceScreenContext.ADMIN
              )
            }
          }

          if (!hideFloatingVoiceOrbForMushaf) {
            VoiceOrb3D(
              phase = voiceState.phase,
              liveRmsNormalized = voiceState.liveRmsNormalized,
              onClick = triggerVoiceMicForScreen,
              orbSize = 60.dp,
              testTag = "floating_voice_orb",
              contentDescriptionText = if (isArabic) "المساعد الصوتي الذكي المحلي" else "Offline AI Voice Assistant",
              modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp)
            )
          }
        }
      }
    }
  }

  if (voiceState.isSheetVisible) {
    OfflineVoiceAssistantSheet(
      isArabic = isArabic,
      uiState = voiceState,
      onDismiss = { offlineVoiceViewModel.dismissSheet() },
      onOrbTap = {
        if (voiceState.phase == VoiceAssistantPhase.LISTENING) {
          offlineVoiceViewModel.stopListening()
        } else {
          triggerVoiceMicForScreen()
        }
      },
      onStopAll = {
        offlineVoiceViewModel.stopListening()
        offlineVoiceViewModel.stopSpeaking()
      },
      onRetryLast = {
        audioViewModel.pauseForVoiceAssistant()
        offlineVoiceViewModel.retryLastCommand()
      },
      onSpeakReply = { text -> offlineVoiceViewModel.replayReply(text) },
      onClearConversation = { offlineVoiceViewModel.clearConversation() },
      onSubmitCommandText = { text -> offlineVoiceViewModel.submitTextCommand(text) },
      onConfirmAction = { offlineVoiceViewModel.confirmPendingAction() },
      onCancelAction = { offlineVoiceViewModel.cancelPendingAction() },
      onDownloadModel = { modelId -> offlineVoiceViewModel.downloadModel(modelId) },
      onActivateModel = { modelId -> offlineVoiceViewModel.activateModel(modelId) },
      onDeleteModel = { modelId -> offlineVoiceViewModel.deleteModel(modelId) },
      onCancelDownload = { offlineVoiceViewModel.cancelModelDownload() },
      onUpdateAutoSpeak = { enabled -> offlineVoiceViewModel.updateAutoSpeak(enabled) },
      onUpdateSpeechRate = { rate -> offlineVoiceViewModel.updateSpeechRate(rate) },
      onUpdateQualityPreset = { preset -> offlineVoiceViewModel.updateQualityPreset(preset) },
      onUpdateSaveRecordings = { save -> offlineVoiceViewModel.updateSaveRecordings(save) },
      onClearLogs = { offlineVoiceViewModel.clearActivityLogs() },
      onLaunchSystemVoiceDialog = launchSystemSpeechDialog,
      onDownloadRecommendedVosk = { offlineVoiceViewModel.downloadRecommendedOfflineVoskModel() },
      onDownloadSystemArabicPack = { offlineVoiceViewModel.downloadSystemArabicPack() },
      onOpenSystemVoiceSettings = {
        runCatching { context.startActivity(offlineVoiceViewModel.buildVoiceInputSettingsIntent()) }
      },
      onUpdateStrictOfflineOnly = { strict -> offlineVoiceViewModel.updateStrictOfflineOnly(strict) }
    )
  }

  if (audioState.isFullPlayerOpen) {
    val currentDl = downloads.firstOrNull {
      it.reciterId == audioState.currentReciter?.id && it.surahNumber == audioState.currentSurahNumber
    }
    QuranAudioFullPlayerSheet(
      isArabic = isArabic,
      audioState = audioState,
      onDismiss = { audioViewModel.setFullPlayerOpen(false) },
      onTogglePlayPause = { audioViewModel.togglePlayPause() },
      onSeekTo = { audioViewModel.seekTo(it) },
      onNext = { audioViewModel.skipNextSurah() },
      onPrevious = { audioViewModel.skipPreviousSurah() },
      onSwitchReciter = { audioViewModel.selectReciter(it, keepCurrentSurahAndAyah = true) },
      onCycleRepeat = { audioViewModel.cycleRepeatMode() },
      onSpeedChange = { audioViewModel.setPlaybackSpeed(it) },
      onSleepTimerSelect = { audioViewModel.setSleepTimerMinutes(it) },
      onToggleSyncWithQuran = { audioViewModel.setSyncWithQuranReader(it) },
      onOpenCurrentSurahInReader = openSurahReader,
      onAudioBoostChange = { enabled, gain -> audioViewModel.setAudioVolumeBoost(enabled, gain) },
      currentSurahDownload = currentDl,
      onDownloadCurrentSurah = { audioViewModel.downloadCurrentSurah() },
      onPauseCurrentDownload = { audioViewModel.pauseCurrentDownload() },
      onStopAudio = { audioViewModel.stopPlayback() }
    )
  }

  if (showAutoAdhanDialog) {
    SakinaAutoAdhanConsentDialog(
      isArabic = isArabic,
      cityLabel = prayerState.cityLabel,
      permissionStatus = permissionStatus,
      onRequestNextPermission = { step ->
        permissionWalkthroughActive = true
        when (step) {
          SakinaPermissionStep.NOTIFICATIONS -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
              permissionStatus = SakinaPermissionsHelper.inspect(context)
            }
          }
          SakinaPermissionStep.EXACT_ALARMS,
          SakinaPermissionStep.FULL_SCREEN_INTENT,
          SakinaPermissionStep.BATTERY_OPTIMIZATION -> {
            SakinaPermissionsHelper.launchSystemSettingsForStep(context, step)
          }
        }
      },
      onApprove = {
        permissionWalkthroughActive = false
        showAutoAdhanDialog = false
        mainViewModel.acceptAutoAdhanConsent(startOfflineDownload = true)
        prayerViewModel.forceRescheduleWorkManagerAlerts()
      },
      onLater = {
        permissionWalkthroughActive = false
        showAutoAdhanDialog = false
        mainViewModel.dismissAutoAdhanPromptOnce()
      }
    )
  }
}
