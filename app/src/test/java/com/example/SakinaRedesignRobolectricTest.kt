package com.example

import android.app.Notification
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LocalAppSettings
import com.example.data.local.OfflinePreloadState
import com.example.data.model.AdhanSoundOption
import com.example.data.model.PrayerTimesDay
import com.example.ui.components.SakinaAutoAdhanConsentDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SakinaWelcomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MamoAppThemeStyle
import com.example.ui.theme.MamoIslamTheme
import com.example.ui.viewmodel.AudioPlayerUiState
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.PrayerQiblaUiState
import com.example.util.PrayerNotificationScheduler
import com.example.util.SakinaDailyDesignerMessages
import com.example.util.SakinaPermissionStatus
import com.example.util.SakinaPermissionStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SakinaRedesignRobolectricTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun `daily designer messages rotate across consecutive days and carry Sadaqah Jariyah credit`() {
    val messages = (1..15).map { day ->
      val key = "2026-12-%02d".format(day)
      SakinaDailyDesignerMessages.forDate(key)
    }
    assertTrue(messages.map { it.messageAr }.toSet().size >= 14)
    for (i in 1 until messages.size) {
      assertNotEquals(messages[i - 1].messageAr, messages[i].messageAr)
    }
    assertEquals(com.example.util.SadaqahShareHelper.SHORT_CREDIT_AR, messages.first().authorAr)
  }

  @Test
  fun `daily designer pool contains 10000 unique religious messages dedicated to Sadaqah Jariyah`() {
    assertEquals(10_000, SakinaDailyDesignerMessages.TOTAL_MESSAGES)
    val allArabic = (0 until SakinaDailyDesignerMessages.TOTAL_MESSAGES)
      .map { SakinaDailyDesignerMessages.forIndex(it, "2026-12-06") }
    assertEquals(10_000, allArabic.map { it.messageAr }.toSet().size)
    assertEquals(10_000, allArabic.map { it.messageEn }.toSet().size)
    assertTrue(
      allArabic.all {
        it.displayNumber in 1..10_000 &&
          it.authorAr == com.example.util.SadaqahShareHelper.SHORT_CREDIT_AR
      }
    )
  }

  @Test
  fun `guest mode is enabled by default in both MainUiState and LocalAppSettings`() {
    val uiDefaults = MainUiState()
    val settingsDefaults = LocalAppSettings()
    assertTrue(uiDefaults.isGuestMode)
    assertFalse(uiDefaults.showAuthScreen)
    assertTrue(settingsDefaults.isGuestMode)
    assertFalse(settingsDefaults.autoAdhanConsentAccepted)
  }

  @Config(sdk = [36], qualifiers = "w412dp-h900dp")
  @Test
  fun `sakina welcome screen displays emerald Sadaqah Jariyah dedication, prayer, and direct buttons`() {
    val msg = SakinaDailyDesignerMessages.forDate("2026-12-06")
    var started = false
    var openedDua = false
    var sharedReward = false

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(412.dp, 900.dp)) {
          SakinaWelcomeScreen(
            isArabic = true,
            designerMessage = msg,
            onOpenDeceasedDua = { openedDua = true },
            onShareReward = { sharedReward = true },
            onStartDay = { started = true }
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sakina_welcome_brand_title").assertIsDisplayed().assertTextContains("نور", substring = true)
    composeRule.onNodeWithTag("sakina_welcome_deceased_dedication")
      .assertIsDisplayed()
      .assertTextContains("هذا العمل لوجه الله ولروح المرحومة", substring = true)
    composeRule.onNodeWithTag("sakina_welcome_dedication_dua")
      .assertIsDisplayed()
      .assertTextContains("اللهم اجعله نوراً وأجراً لا ينقطع", substring = true)
    composeRule.onNodeWithTag("sakina_welcome_designer_credit")
      .assertIsDisplayed()
      .assertTextContains("نفوس يوسف شيخو النبهان", substring = true)
    composeRule.onNodeWithTag("sakina_welcome_open_dua_button").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("sakina_welcome_share_reward_button").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("sakina_start_day_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    assertTrue(openedDua)
    assertTrue(sharedReward)
    assertTrue(started)
  }

  @Config(sdk = [36], qualifiers = "w412dp-h900dp")
  @Test
  fun `sakina home screen displays daily designer card, 5 prayers strip, and auto adhan bell button`() {
    val msg = SakinaDailyDesignerMessages.forDate("2026-12-07")
    var bellOpened = false

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(412.dp, 900.dp)) {
          HomeScreen(
            isArabic = true,
            isDarkTheme = false,
            isGuestMode = true,
            isVerifiedAdmin = false,
            userProfile = null,
            localSettings = LocalAppSettings(),
            prayerState = PrayerQiblaUiState(
              cityLabel = "دمشق - سوريا",
              nextPrayerNameAr = "العصر",
              prayerTimes = PrayerTimesDay(
                dateKey = "06-12-2026",
                cityLabel = "دمشق - سوريا",
                fajr = "05:32",
                sunrise = "06:45",
                dhuhr = "11:56",
                asr = "15:27",
                maghrib = "17:48",
                isha = "19:12",
                hijriDateAr = "١٢ ربيع الأول ١٤٤٦ هـ",
                hijriDateEn = "12 Rabi Al-Awwal 1446 AH",
                methodName = "توقيت سوريا",
                isOfflineCalculated = true
              )
            ),
            audioState = AudioPlayerUiState(),
            announcements = emptyList(),
            morningAdhkarCount = 0,
            onToggleTheme = {},
            onToggleLanguage = {},
            onOpenQuranSurah = {},
            onOpenMushafPage = {},
            onNavigatePrayers = {},
            designerMessage = msg,
            autoAdhanConsentAccepted = false,
            onOpenAutoAdhanConsent = { bellOpened = true }
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("home_prayer_hero_card").assertIsDisplayed()
    composeRule.onNodeWithTag("home_5prayers_strip").assertIsDisplayed()
    composeRule.onNodeWithTag("home_guest_mode_card").assertIsDisplayed()
    composeRule.onNodeWithTag("home_guest_signin_button").assertIsDisplayed()
    composeRule.onNodeWithTag("home_auto_adhan_bell_button").performClick()
    composeRule.waitForIdle()
    assertTrue(bellOpened)
    composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("home_daily_message_counter_badge"))
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("home_designer_daily_message_card").assertIsDisplayed()
    composeRule.onNodeWithTag("home_daily_message_counter_badge").assertIsDisplayed().assertTextContains("10,000", substring = true)
    composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(msg.messageAr, substring = true))
    composeRule.waitForIdle()
    composeRule.onNodeWithText(msg.messageAr, substring = true).assertIsDisplayed()
    composeRule.onNodeWithTag("theme_selector_strip").assertDoesNotExist()
  }

  @Config(sdk = [36], qualifiers = "w412dp-h900dp")
  @Test
  fun `auto adhan consent dialog shows lockscreen preview and triggers approval on agree`() {
    var approved = false

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        SakinaAutoAdhanConsentDialog(
          isArabic = true,
          cityLabel = "حلب - سوريا",
          onApprove = { approved = true },
          onLater = {}
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("auto_adhan_lockscreen_preview").assertIsDisplayed()
    composeRule.onNodeWithTag("auto_adhan_approve_button").assertIsDisplayed().assertTextContains("موافق").performClick()
    composeRule.waitForIdle()
    assertTrue(approved)
  }

  @Test
  fun `lockscreen adhan notification is visibility public with stop and open actions`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val (_, notification) = PrayerNotificationScheduler.buildPrayerNotification(
      context = context,
      prayerName = "العصر",
      timeStr = "3:27 م",
      cityLabel = "دمشق",
      isPreReminder = false,
      adhanSound = AdhanSoundOption.MAKKAH,
      ongoingAdhan = true
    )
    assertEquals(Notification.VISIBILITY_PUBLIC, notification.visibility)
    val title = notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
    val text = notification.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
    assertTrue(title.contains("الأذان الآن"))
    assertTrue(text.contains("حي على الصلاة"))
    assertEquals(2, notification.actions?.size ?: 0)
    assertEquals("إيقاف الأذان", notification.actions[0].title.toString())
    assertEquals("فتح التطبيق", notification.actions[1].title.toString())
  }

  @Config(sdk = [36], qualifiers = "w412dp-h900dp")
  @Test
  fun `settings screen shows guest profile zair and create account card`() {
    composeRule.setContent {
      MamoIslamTheme(themeStyle = MamoAppThemeStyle.EMERALD_GOLD_LIGHT, isArabic = true) {
        SettingsScreen(
          isArabic = true,
          isDarkTheme = false,
          isGuestMode = true,
          userProfile = null,
          localSettings = LocalAppSettings(),
          selectedThemeStyle = MamoAppThemeStyle.EMERALD_GOLD_LIGHT,
          preloadState = OfflinePreloadState(),
          onBack = {},
          onToggleDarkTheme = {},
          onSelectThemeStyle = {},
          onToggleLanguage = {},
          onToggle12HourTime = {},
          onToggleDailyReminder = {},
          onToggleAutoPreload = {},
          onStartFullPreload = {},
          onDeleteDatabaseAndReset = {},
          onNavigatePro = {},
          onSignOut = {}
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_guest_profile_card").assertIsDisplayed()
    composeRule.onNodeWithText("زائر", substring = true).assertIsDisplayed()
    composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("settings_sign_out_button"))
    composeRule.onNodeWithTag("settings_sign_out_button").assertIsDisplayed()
  }

  @Test
  fun `adhan notification includes fullScreenIntent and FullScreenAdhanContent triggers stop and open`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val (_, notification) = PrayerNotificationScheduler.buildPrayerNotification(
      context = context,
      prayerName = "الفجر",
      timeStr = "5:15 ص",
      cityLabel = "دمشق",
      isPreReminder = false,
      adhanSound = AdhanSoundOption.MAKKAH,
      ongoingAdhan = true
    )
    assertNotNull(notification.fullScreenIntent)

    var stopped = false
    var opened = false
    composeRule.setContent {
      MamoIslamTheme(darkTheme = true, isArabic = true) {
        FullScreenAdhanContent(
          isArabic = true,
          prayerName = "الفجر",
          prayerTime = "5:15 ص",
          cityLabel = "دمشق",
          adhanLabel = "أذان الحرم المكي",
          onStopAdhan = { stopped = true },
          onOpenApp = { opened = true }
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("adhan_fullscreen_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("adhan_fullscreen_prayer_name").assertTextContains("الفجر")
    composeRule.onNodeWithTag("adhan_fullscreen_stop_button").performClick()
    composeRule.onNodeWithTag("adhan_fullscreen_open_app_button").performClick()
    composeRule.waitForIdle()
    assertTrue(stopped)
    assertTrue(opened)
  }

  @Test
  fun `sequential consent dialog requests missing permissions in order before final approval`() {
    val requestedSteps = mutableListOf<SakinaPermissionStep>()
    var approved = false

    val partialStatus = SakinaPermissionStatus(
      notificationsGranted = true,
      exactAlarmsGranted = false,
      fullScreenIntentGranted = false,
      batteryOptimizationIgnored = false
    )
    assertEquals(SakinaPermissionStep.EXACT_ALARMS, partialStatus.nextMissingStep())

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        SakinaAutoAdhanConsentDialog(
          isArabic = true,
          cityLabel = "حلب",
          permissionStatus = partialStatus,
          onRequestNextPermission = { requestedSteps.add(it) },
          onApprove = { approved = true },
          onLater = {}
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("auto_adhan_permissions_checklist").assertIsDisplayed()
    composeRule.onNodeWithTag("auto_adhan_approve_button").performClick()
    composeRule.waitForIdle()
    assertEquals(listOf(SakinaPermissionStep.EXACT_ALARMS), requestedSteps)
    assertFalse(approved)
  }

  @Config(sdk = [36], qualifiers = "w412dp-h900dp")
  @Test
  fun `deceased dua screen displays prayers, ameen counter, and share apk reward intent`() {
    var shareRewardClicked = false

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        com.example.ui.screens.DeceasedDuaScreen(
          isArabic = true,
          onBack = {},
          onShareApkReward = { shareRewardClicked = true }
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("deceased_dua_hero_card").assertIsDisplayed()
    composeRule.onNodeWithTag("deceased_dua_share_apk_button").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("deceased_dua_ameen_button_dua_maghfirah").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    assertTrue(shareRewardClicked)
    composeRule.onNodeWithText("آمين × 1", substring = true).assertIsDisplayed()

    val context = ApplicationProvider.getApplicationContext<Context>()
    val shareIntent = com.example.util.SadaqahShareHelper.buildShareApkIntent(context, isArabic = true)
    assertEquals(android.content.Intent.ACTION_SEND, shareIntent.action)
    assertTrue(
      shareIntent.getStringExtra(android.content.Intent.EXTRA_TEXT).orEmpty()
        .contains("الحجة نفّوس يوسف شيخو النبهان")
    )
  }

  @Config(sdk = [36], qualifiers = "w412dp-h900dp")
  @Test
  fun `more hub displays deceased dua and share apk reward tiles and triggers callbacks`() {
    var duaNavigatedFromMore = false
    var shareFromMoreClicked = false

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        com.example.ui.screens.MoreHubScreen(
          isArabic = true,
          isVerifiedAdmin = false,
          onNavigateAdhkar = {},
          onNavigateHadith = {},
          onNavigateAi = {},
          onNavigateIslamicContent = {},
          onNavigatePro = {},
          onNavigateAdmin = {},
          onNavigateDeceasedDua = { duaNavigatedFromMore = true },
          onShareApkReward = { shareFromMoreClicked = true }
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("more_deceased_dua_tile").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("more_share_reward_tile").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    assertTrue(duaNavigatedFromMore)
    assertTrue(shareFromMoreClicked)
  }
}
