package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LocalAppSettings
import com.example.data.local.QuranAssetLoader
import com.example.data.model.AdminInviteItem
import com.example.data.model.AppConfigItem
import com.example.data.model.PrayerTimesDay
import com.example.data.model.RecitationCategory
import com.example.data.model.ReciterProfile
import com.example.data.model.UserProfile
import com.example.ui.components.QuranAudioMiniPlayerBar
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProSubscriptionScreen
import com.example.ui.screens.SurahReaderScreen
import com.example.ui.theme.MamoIslamTheme
import com.example.ui.viewmodel.AdminDashboardUiState
import com.example.ui.viewmodel.AudioPlayerUiState
import com.example.ui.viewmodel.PrayerQiblaUiState
import com.example.ui.viewmodel.QuranUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h900dp")
class MamoNewFeaturesRobolectricTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun `mushaf focus mode shows full page hides chrome opens side index and stops audio under icon`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val corpus = QuranAssetLoader.loadAndVerify(context)
    val page1Ayahs = corpus.ayahs.filter { it.page == 1 }
    val reciter = ReciterProfile(
      id = "afasy",
      nameAr = "مشاري راشد العفاسي",
      nameEn = "Mishary Alafasy",
      riwayah = "حفص عن عاصم",
      category = RecitationCategory.MURATTAL,
      serverBaseUrl = "https://server8.mp3quran.net/afs/",
      availableSurahs = setOf(1, 2)
    )
    val quranState = QuranUiState(
      provenance = corpus.provenance,
      surahs = corpus.surahs,
      isLoadingSurahs = false,
      selectedSurah = corpus.surahs.first(),
      ayahs = page1Ayahs,
      currentPageNumber = 1,
      pageAyahs = page1Ayahs,
      mushafPageMode = true
    )
    val audioState = AudioPlayerUiState(
      reciters = listOf(reciter),
      currentReciter = reciter,
      currentSurahNumber = 1,
      currentSurahNameAr = "سورة الفاتحة",
      isPlaying = true,
      hasActivePlaybackSession = true
    )

    var stopCalled = false
    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(412.dp, 880.dp)) {
          SurahReaderScreen(
            isArabic = true,
            surahNumber = 1,
            quranState = quranState,
            audioState = audioState,
            bookmarks = emptyList(),
            onBack = {},
            onOpenPage = {},
            onToggleMushafPageMode = {},
            onAdjustFontSize = {},
            onMarkPageRead = { _, _ -> },
            onSaveLastPosition = { _, _, _ -> },
            onToggleBookmark = { _, _, _, _ -> },
            onShowTafsir = {},
            onSelectTafsirEdition = {},
            onSelectTranslationLang = {},
            onPlaySurah = { _, _ -> },
            onTogglePlayPause = {},
            onSeekToAyah = {},
            onToggleRepeatAyah = {},
            onSetAyahRangeLoop = { _, _ -> },
            onSwitchReciter = {},
            focusMode = true,
            onToggleFocusMode = {},
            onStopAudio = { stopCalled = true },
            onLoadPageAyahs = { p -> corpus.ayahs.filter { it.page == p } }
          )
        }
      }
    }
    composeRule.waitForIdle()

    // Counter card and bottom reader toolbar must be hidden in Focus Mode
    composeRule.onNodeWithTag("mushaf_counter_card").assertDoesNotExist()
    composeRule.onNodeWithTag("mushaf_mark_page_read_button").assertDoesNotExist()

    // Full-screen Mushaf page, HUD, and "توقيف التسجيل" directly underneath audio icon are visible
    composeRule.onNodeWithTag("mushaf_focus_hud").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_horizontal_pager").assertIsDisplayed()
    composeRule.onNodeWithTag("reader_play_toggle").assertIsDisplayed()
    composeRule.onNodeWithTag("reader_stop_audio_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    assertTrue(stopCalled)

    // Side index drawer opens cleanly from Focus HUD
    composeRule.onNodeWithTag("mushaf_side_index_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mushaf_side_index_drawer").assertIsDisplayed()
  }

  @Test
  fun `mini audio player bar shows stop recording action under play toggle`() {
    val reciter = ReciterProfile(
      id = "afasy",
      nameAr = "مشاري العفاسي",
      nameEn = "Alafasy",
      riwayah = "حفص عن عاصم",
      category = RecitationCategory.MURATTAL,
      serverBaseUrl = "https://server8.mp3quran.net/afs/",
      availableSurahs = setOf(1)
    )
    var stopped = false
    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        QuranAudioMiniPlayerBar(
          audioState = AudioPlayerUiState(
            reciters = listOf(reciter),
            currentReciter = reciter,
            currentSurahNumber = 1,
            currentSurahNameAr = "سورة الفاتحة",
            isPlaying = true,
            hasActivePlaybackSession = true
          ),
          onTogglePlayPause = {},
          onSwitchReciter = {},
          onOpenFullPlayer = {},
          onStopAudio = { stopped = true }
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mini_player_toggle").assertIsDisplayed()
    composeRule.onNodeWithTag("mini_player_stop").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    assertTrue(stopped)
  }

  @Test
  fun `home screen renders admin invite claim card and submits api key`() {
    var submittedKey = ""
    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(412.dp, 900.dp)) {
          HomeScreen(
            isArabic = true,
            isDarkTheme = false,
            isGuestMode = false,
            isVerifiedAdmin = false,
            userProfile = UserProfile(userId = "u2", email = "co_admin@gmail.com", displayName = "مشرف"),
            localSettings = LocalAppSettings(),
            prayerState = PrayerQiblaUiState(
              prayerTimes = PrayerTimesDay(
                dateKey = "26-11-2026",
                cityLabel = "دمشق",
                fajr = "05:00",
                sunrise = "06:20",
                dhuhr = "12:15",
                asr = "15:10",
                maghrib = "17:32",
                isha = "18:55",
                hijriDateAr = "16 جمادى الأولى",
                hijriDateEn = "",
                methodName = "دمشق"
              )
            ),
            audioState = AudioPlayerUiState(),
            announcements = emptyList(),
            morningAdhkarCount = 0,
            onToggleTheme = {},
            onToggleLanguage = {},
            onOpenQuranSurah = {},
            onOpenMushafPage = {},
            onSelectKhatmahDays = {},
            onCompleteKhatmah = {},
            onToggleDailyReminder = {},
            onResumeAudio = {},
            onNavigateAudio = {},
            onNavigatePrayers = {},
            onNavigateAdhkar = {},
            onNavigateHadith = {},
            onNavigateAi = {},
            onNavigateIslamicContent = {},
            onNavigatePro = {},
            onNavigateAdmin = {},
            onSignOut = {},
            pendingAdminInvite = AdminInviteItem(
              id = "inv1",
              email = "co_admin@gmail.com",
              apiKey = "MAMO-ADM-SECRET1234",
              labelAr = "أدمن المبيعات",
              isActive = true
            ),
            onClaimAdminInvite = { submittedKey = it }
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("pending_admin_claim_card"))
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("pending_admin_claim_card").assertIsDisplayed()
    composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("admin_claim_submit_button"))
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_claim_apikey_input").performScrollTo().performTextInput("MAMO-ADM-SECRET1234")
    composeRule.onNodeWithTag("admin_claim_submit_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("MAMO-ADM-SECRET1234", submittedKey)
  }

  @Test
  fun `admin dashboard invites tab and pro subscription live pricing work end to end`() {
    var savedEmail = ""
    var savedKey = ""
    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(412.dp, 900.dp)) {
          AdminDashboardScreen(
            isArabic = true,
            state = AdminDashboardUiState(
              isLoading = false,
              isVerifiedAdmin = true,
              appConfig = AppConfigItem(
                proTitleAr = "MAMO PRO VIP",
                proRechargePriceAmount = 19.5,
                proCurrency = "USD",
                proFeaturesAr = listOf("تنزيل المصحف كاملاً", "تخزين سحابي للختمات")
              )
            ),
            onBack = {},
            onRefresh = {},
            onToggleUserPro = { _, _ -> },
            onCreateActivationCode = { _, _, _ -> },
            onPublishContent = { _, _, _, _ -> },
            onPublishAnnouncement = { _, _ -> },
            onSaveAppConfig = { _, _, _, _, _ -> },
            onCheckAudioLink = {},
            onSaveReciter = { _, _, _, _, _, _, _, _, _ -> },
            onSaveTrack = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
            onToggleTrackActive = { _, _ -> },
            onGenerateApiKey = { "MAMO-ADM-GENERATED99" },
            onSaveInvite = { e, k, _, _ ->
              savedEmail = e
              savedKey = k
            }
          )
        }
      }
    }
    composeRule.waitForIdle()

    // Open Admins & API Key tab
    composeRule.onNodeWithText("الأدمن ومفتاح API").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_invite_email_input").performScrollTo().performTextInput("newadmin@gmail.com")
    composeRule.onNodeWithTag("admin_save_invite_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("newadmin@gmail.com", savedEmail)
    assertEquals("MAMO-ADM-GENERATED99", savedKey)

    // Open Pro Pricing & Features tab
    composeRule.onNodeWithText("البرو والتكلفة والمستخدمون").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_pro_recharge_amount_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("admin_save_pro_config_button").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `pro subscription screen displays dynamic features and recharge price from appConfig`() {
    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(412.dp, 880.dp)) {
          ProSubscriptionScreen(
            isArabic = true,
            userProfile = null,
            isBusy = false,
            statusMessage = null,
            onRedeemCode = {},
            onRestoreEntitlement = {},
            appConfig = AppConfigItem(
              proTitleAr = "باقة التميز الذهبية",
              proRechargePriceAmount = 25.0,
              proCurrency = "USD",
              proFeaturesAr = listOf("ميزة تحميل كافة القراءات", "ميزة التقارير القرآنية"),
              proRechargeNotesAr = "تواصل لشحن الرصيد فوراً"
            )
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithText("باقة التميز الذهبية").assertIsDisplayed()
    composeRule.onNodeWithTag("pro_recharge_price_chip").assertIsDisplayed().assertTextContains("25.0 USD", substring = true)
    composeRule.onNodeWithText("ميزة تحميل كافة القراءات").assertIsDisplayed()
  }
}
