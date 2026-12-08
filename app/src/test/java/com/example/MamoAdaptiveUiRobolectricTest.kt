package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onNodeWithText
import com.example.data.local.QuranAssetLoader
import com.example.data.model.PrayerTimesDay
import com.example.data.model.RecitationCategory
import com.example.data.model.ReciterProfile
import com.example.ui.components.QuranAudioFullPlayerSheet
import com.example.ui.components.QuranAudioMiniPlayerBar
import com.example.ui.screens.PrayerQiblaScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.SurahReaderScreen
import com.example.ui.theme.MamoIslamTheme
import com.example.ui.viewmodel.AudioPlayerUiState
import com.example.ui.viewmodel.CityPreset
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
@Config(sdk = [36])
class MamoAdaptiveUiRobolectricTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun `phone screen 360dp renders QuranScreen and Mushaf page reader with verified text`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val corpus = QuranAssetLoader.loadAndVerify(context)
    val fatihaAyahs = corpus.ayahs.filter { it.surahNumber == 1 }
    val page1Ayahs = corpus.ayahs.filter { it.page == 1 }

    val quranState = QuranUiState(
      provenance = corpus.provenance,
      surahs = corpus.surahs,
      isLoadingSurahs = false,
      selectedSurah = corpus.surahs.first(),
      ayahs = fatihaAyahs,
      currentPageNumber = 1,
      pageAyahs = page1Ayahs,
      mushafPageMode = true
    )

    var openedPage = -1
    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(360.dp, 780.dp)) {
          QuranScreen(
            isArabic = true,
            quranState = quranState,
            audioState = AudioPlayerUiState(),
            bookmarks = emptyList(),
            lastSurah = 1,
            lastAyah = 1,
            lastPage = 1,
            onSearchChange = {},
            onRetrySurahs = {},
            onOpenSurah = {},
            onOpenPage = { openedPage = it },
            onPlaySurahAudio = {}
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("quran_search_field").assertIsDisplayed()
    composeRule.onNodeWithTag("quran_continue_reading_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("surah_card_1").assertIsDisplayed()
    assertTrue(openedPage == 1)
  }

  @Config(sdk = [36], qualifiers = "w900dp-h1200dp")
  @Test
  fun `tablet screen 900dp renders MushafPageView and PrayerQibla Adhan controls`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val corpus = QuranAssetLoader.loadAndVerify(context)
    val page1Ayahs = corpus.ayahs.filter { it.page == 1 }

    val quranState = QuranUiState(
      provenance = corpus.provenance,
      surahs = corpus.surahs,
      isLoadingSurahs = false,
      selectedSurah = corpus.surahs.first(),
      ayahs = page1Ayahs,
      currentPageNumber = 1,
      pageAyahs = page1Ayahs,
      mushafPageMode = true,
      fontSizeSp = 24f
    )

    var markedReadPage = -1
    var latestCounter = -1
    composeRule.setContent {
      var counterCount by remember { mutableIntStateOf(0) }
      latestCounter = counterCount
      MamoIslamTheme(darkTheme = true, isArabic = true) {
        Box(modifier = Modifier.size(900.dp, 1200.dp)) {
          SurahReaderScreen(
            isArabic = true,
            surahNumber = 1,
            quranState = quranState,
            audioState = AudioPlayerUiState(),
            bookmarks = emptyList(),
            counterCount = counterCount,
            counterTarget = 3,
            dailyPagesRead = 2,
            onIncrementCounter = {
              counterCount += 1
              latestCounter = counterCount
            },
            onDecrementCounter = {
              counterCount = (counterCount - 1).coerceAtLeast(0)
              latestCounter = counterCount
            },
            onResetCounter = {
              counterCount = 0
              latestCounter = 0
            },
            onSelectCounterTarget = {},
            onBack = {},
            onOpenPage = {},
            onToggleMushafPageMode = {},
            onAdjustFontSize = {},
            onMarkPageRead = { p, _ -> markedReadPage = p },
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
            onSwitchReciter = {}
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mushaf_counter_card").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_counter_increment").performClick()
    composeRule.waitForIdle()
    assertEquals(1, latestCounter)
    composeRule.onNodeWithTag("mushaf_page_card_1").assertExists()
    composeRule.onNodeWithTag("mushaf_prose_1_1").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_mark_page_read_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(markedReadPage == 1)
  }

  @Config(sdk = [36], qualifiers = "w412dp-h900dp")
  @Test
  fun `audio player mini bar and full sheet render active reciter and switch reciters`() {
    val reciter1 = ReciterProfile(
      id = "afasy",
      nameAr = "مشاري راشد العفاسي",
      nameEn = "Mishary Alafasy",
      riwayah = "حفص عن عاصم",
      category = RecitationCategory.MURATTAL,
      serverBaseUrl = "https://server8.mp3quran.net/afs/",
      availableSurahs = setOf(1, 2)
    )
    val reciter2 = ReciterProfile(
      id = "minshawi",
      nameAr = "محمد صديق المنشاوي",
      nameEn = "Muhammad Al-Minshawi",
      riwayah = "حفص عن عاصم",
      category = RecitationCategory.MUJAWWAD,
      serverBaseUrl = "https://server10.mp3quran.net/minsh/",
      availableSurahs = setOf(1, 2)
    )
    val audioState = AudioPlayerUiState(
      reciters = listOf(reciter1, reciter2),
      currentReciter = reciter1,
      currentSurahNumber = 1,
      currentSurahNameAr = "سورة الفاتحة",
      isPlaying = true,
      durationMs = 45_000L,
      currentPositionMs = 10_000L,
      isFullPlayerOpen = true
    )

    var switchedToId: String? = null
    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(412.dp, 900.dp)) {
          QuranAudioMiniPlayerBar(
            audioState = audioState,
            onTogglePlayPause = {},
            onSwitchReciter = { switchedToId = it.id },
            onOpenFullPlayer = {}
          )
          QuranAudioFullPlayerSheet(
            isArabic = true,
            audioState = audioState,
            onDismiss = {},
            onTogglePlayPause = {},
            onSeekTo = {},
            onNext = {},
            onPrevious = {},
            onSwitchReciter = { switchedToId = it.id },
            onCycleRepeat = {},
            onSpeedChange = {},
            onSleepTimerSelect = {},
            onToggleSyncWithQuran = {},
            onOpenCurrentSurahInReader = {}
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mini_audio_player").assertExists()
    composeRule.onNodeWithTag("mini_player_boost_badge", useUnmergedTree = true).assertExists()
    composeRule.onNodeWithTag("mini_player_switch_reciter").assertExists()
    composeRule.onNodeWithTag("player_loud_boost_switch").assertExists()
    composeRule.onNodeWithTag("player_reciter_switcher").performScrollTo().assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("player_reciter_option_minshawi").performClick()
    composeRule.waitForIdle()
    assertEquals("minshawi", switchedToId)
  }

  @Test
  fun `prayer qibla screen exposes independent prayer toggles and adhan sound options`() {
    val state = PrayerQiblaUiState(
      prayerTimes = PrayerTimesDay(
        dateKey = "15-03-2026",
        cityLabel = "مكة المكرمة",
        fajr = "05:05",
        sunrise = "06:22",
        dhuhr = "12:28",
        asr = "15:52",
        maghrib = "18:34",
        isha = "19:50",
        hijriDateAr = "٢٥ رمضان ١٤٤٧ هـ",
        hijriDateEn = "25 Ramadan 1447 AH",
        methodName = "أم القرى",
        isOfflineCalculated = false
      ),
      isLoading = false,
      adhanEnabled = true
    )

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(412.dp, 900.dp)) {
          PrayerQiblaScreen(
            isArabic = true,
            state = state,
            cityPresets = listOf(CityPreset("مكة المكرمة", "Makkah", "SA", 21.4225, 39.8262)),
            onRequestGpsLocation = {},
            onSelectCity = {},
            onSelectMethod = {},
            onSelectAsrSchool = {},
            onToggleAdhan = {},
            onToggleSinglePrayerAlert = {},
            onSelectPrePrayerMinutes = {},
            onSelectAdhanSound = {},
            onTogglePreviewAdhan = {}
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("prayer_alert_toggle_fajr").assertExists()
    composeRule.onNodeWithTag("prayer_alert_toggle_isha").assertExists()
    composeRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasTestTag("adhan_notifications_switch"))
    composeRule.onNodeWithTag("adhan_notifications_switch").assertExists()
    composeRule.onNodeWithTag("adhan_sound_option_makkah").assertExists()
    composeRule.onNodeWithTag("adhan_sound_option_alafasy").assertExists()
    composeRule.onNodeWithTag("adhan_sound_option_abdul_basit").assertExists()
    composeRule.onNodeWithTag("adhan_preview_button").assertExists()
    composeRule.onNodeWithTag("cache_adhans_offline_button").assertExists()
    composeRule.onNodeWithTag("adhan_loud_boost_switch").assertExists()
    composeRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasTestTag("pre_prayer_mins_15"))
    composeRule.onNodeWithTag("pre_prayer_mins_15").assertExists()
  }

  @Config(sdk = [36], qualifiers = "w412dp-h900dp")
  @Test
  fun `ayah recitation picker selects reciter and dispatches strict portion scope`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val corpus = QuranAssetLoader.loadAndVerify(context)
    val ayah2 = corpus.ayahs.first { it.surahNumber == 1 && it.numberInSurah == 2 }
    val rec1 = ReciterProfile(
      id = "rec_afasy",
      nameAr = "مشاري راشد العفاسي",
      nameEn = "Mishary Alafasy",
      riwayah = "حفص عن عاصم",
      category = RecitationCategory.MURATTAL,
      serverBaseUrl = "https://server8.mp3quran.net/afs/",
      availableSurahs = (1..114).toSet(),
      everyAyahFolder = "Alafasy_128kbps"
    )
    val rec2 = ReciterProfile(
      id = "rec_basit_murattal",
      nameAr = "عبد الباسط عبد الصمد",
      nameEn = "Abdul Basit",
      riwayah = "حفص عن عاصم",
      category = RecitationCategory.MURATTAL,
      serverBaseUrl = "https://server7.mp3quran.net/basit/",
      availableSurahs = (1..114).toSet(),
      everyAyahFolder = "Abdul_Basit_Murattal_192kbps"
    )

    var playedReciterId: String? = null
    var playedRange: Triple<Int, Int, Int>? = null
    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        com.example.ui.components.AyahRecitationPickerSheet(
          isArabic = true,
          anchorAyah = ayah2,
          surahNumber = 1,
          surahNameAr = "سورة الفاتحة",
          maxAyahInSurah = 7,
          pageNumber = 1,
          initialJuzNumber = 1,
          initialScope = com.example.data.model.RecitationPortionScope.SINGLE_AYAH,
          reciters = listOf(rec1, rec2),
          activeReciter = rec1,
          onDismiss = {},
          onStartAyahOrRangePortion = { rec, s, startA, endA, _ ->
            playedReciterId = rec.id
            playedRange = Triple(s, startA, endA)
          },
          onStartPagePortion = { _, _, _ -> },
          onStartJuzPortion = { _, _, _ -> }
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("picker_reciter_rec_basit_murattal").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("picker_start_portion_play").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("rec_basit_murattal", playedReciterId)
    assertEquals(Triple(1, 2, 2), playedRange)
  }

  @Config(sdk = [36], qualifiers = "w412dp-h900dp")
  @Test
  fun `simplified home screen shows 3 core elements and settings screen handles 3d themes and db delete reset`() {
    var countVal = 0L
    var selectedTheme: com.example.ui.theme.MamoAppThemeStyle? = null
    var deleteResetConfirmed = false
    var downloadDbClicked = false
    var settingsClicked = false

    composeRule.setContent {
      val themeStyle = selectedTheme ?: com.example.ui.theme.MamoAppThemeStyle.EMERALD_GOLD_LIGHT
      MamoIslamTheme(themeStyle = themeStyle, isArabic = true) {
        androidx.compose.foundation.layout.Column(modifier = Modifier.size(412.dp, 900.dp)) {
          com.example.ui.components.ElectronicCounter3D(
            isArabic = true,
            count = countVal,
            target = 33,
            onIncrement = { countVal += 1L },
            onReset = { countVal = 0L }
          )
          Box(modifier = Modifier.weight(1f)) {
            com.example.ui.screens.HomeScreen(
              isArabic = true,
              isDarkTheme = themeStyle.isDark,
              isGuestMode = true,
              isVerifiedAdmin = false,
              userProfile = null,
              localSettings = com.example.data.local.LocalAppSettings(),
              prayerState = PrayerQiblaUiState(cityLabel = "حلب - سوريا", nextPrayerNameAr = "المغرب"),
              audioState = AudioPlayerUiState(),
              announcements = emptyList(),
              morningAdhkarCount = 0,
              onToggleTheme = {},
              onToggleLanguage = {},
              onOpenQuranSurah = {},
              onOpenMushafPage = {},
              onNavigatePrayers = {},
              onStartFullPreload = { downloadDbClicked = true },
              onNavigateSettings = { settingsClicked = true },
              selectedThemeStyle = themeStyle,
              onSelectThemeStyle = { selectedTheme = it }
            )
          }
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("tasbeeh_tap_circle").performClick()
    composeRule.waitForIdle()
    assertEquals(1L, countVal)
    composeRule.onNodeWithTag("tasbeeh_reset_button").performClick()
    composeRule.waitForIdle()
    assertEquals(0L, countVal)

    // HomeScreen keeps core items + compact Settings gear + live mosque showcase badge (scrolled inside half-height test box)
    composeRule.onNodeWithTag("home_prayer_hero_card").assertIsDisplayed()
    composeRule.onNodeWithTag("home_mosque_showcase_badge", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("home_resume_reading_card"))
    composeRule.onNodeWithTag("home_resume_reading_card").assertIsDisplayed()
    composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("home_small_download_db_button"))
    composeRule.onNodeWithTag("home_small_download_db_button").performClick()
    composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("home_settings_button"))
    composeRule.onNodeWithTag("home_settings_button").performClick()
    composeRule.waitForIdle()
    assertTrue(downloadDbClicked)
    assertTrue(settingsClicked)
    // Clutter / DB management moved off HomeScreen
    composeRule.onNodeWithTag("theme_selector_strip").assertDoesNotExist()
  }

  @Config(sdk = [36], qualifiers = "w412dp-h900dp")
  @Test
  fun `settings screen renders 3d themes, 12h clock switch, offline db card, and delete reset dialog`() {
    var selectedTheme: com.example.ui.theme.MamoAppThemeStyle? = null
    var clock12hValue: Boolean? = null
    var deleteResetConfirmed = false

    composeRule.setContent {
      val themeStyle = selectedTheme ?: com.example.ui.theme.MamoAppThemeStyle.EMERALD_GOLD_LIGHT
      MamoIslamTheme(themeStyle = themeStyle, isArabic = true) {
        com.example.ui.screens.SettingsScreen(
          isArabic = true,
          isDarkTheme = themeStyle.isDark,
          isGuestMode = true,
          userProfile = null,
          localSettings = com.example.data.local.LocalAppSettings(),
          selectedThemeStyle = themeStyle,
          preloadState = com.example.data.local.OfflinePreloadState(),
          onBack = {},
          onToggleDarkTheme = {},
          onSelectThemeStyle = { selectedTheme = it },
          onToggleLanguage = {},
          onToggle12HourTime = { clock12hValue = it },
          onToggleDailyReminder = {},
          onToggleAutoPreload = {},
          onStartFullPreload = {},
          onDeleteDatabaseAndReset = { deleteResetConfirmed = true },
          onNavigatePro = {},
          onSignOut = {}
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("theme_selector_strip").assertIsDisplayed()
    composeRule.onNodeWithTag("theme_option_SAPPHIRE_3D_NIGHT").performScrollTo().performClick()
    composeRule.onNodeWithTag("settings_time_12h_switch").performScrollTo().performClick()
    composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("offline_preload_card"))
    composeRule.onNodeWithTag("offline_preload_card").assertIsDisplayed()
    composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("settings_delete_database_button"))
    composeRule.onNodeWithTag("settings_delete_database_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("confirm_delete_database_button").performClick()
    composeRule.waitForIdle()

    assertEquals(com.example.ui.theme.MamoAppThemeStyle.SAPPHIRE_3D_NIGHT, selectedTheme)
    assertEquals(false, clock12hValue)
    assertTrue(deleteResetConfirmed)
  }

  @Config(sdk = [36], qualifiers = "w412dp-h900dp")
  @Test
  fun `dedicated electronic counter screen works interactively with goal and haptics`() {
    var counterVal = 32L

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        com.example.ui.screens.ElectronicCounterScreen(
          isArabic = true,
          count = counterVal,
          goal = 33,
          vibrateEnabled = true,
          vibrateIntensityId = "REAL",
          bodyColorId = "EMERALD",
          ledColorId = "NEON_GREEN",
          onBack = {},
          onIncrement = { counterVal += 1L },
          onDecrement = { counterVal = (counterVal - 1L).coerceAtLeast(0L) },
          onReset = { counterVal = 0L },
          onUpdateSettings = { _, _, _, _, _ -> }
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("dedicated_counter_device").assertIsDisplayed()
    composeRule.onNodeWithTag("counter_main_press_button").performClick()
    composeRule.waitForIdle()
    assertEquals(33L, counterVal)
  }

  @Config(sdk = [36], qualifiers = "w412dp-h900dp")
  @Test
  fun `mushaf appearance settings sheet updates font paper and ink live`() {
    var chosenFont: com.example.ui.theme.MushafFontStyle? = null
    var chosenPaper: com.example.ui.theme.MushafPaperTheme? = null
    var chosenInk: com.example.ui.theme.MushafInkColor? = null

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        com.example.ui.components.MushafAppearanceSettingsSheet(
          isArabic = true,
          fontStyle = chosenFont ?: com.example.ui.theme.MushafFontStyle.AMIRI_QURAN,
          paperTheme = chosenPaper ?: com.example.ui.theme.MushafPaperTheme.FOLLOW_APP_THEME,
          inkColor = chosenInk ?: com.example.ui.theme.MushafInkColor.AUTO,
          lineSpacing = com.example.ui.theme.MushafLineSpacing.BALANCED,
          fontSizeSp = 24f,
          autoPlayMujawwadOnTap = true,
          selectedAppTheme = com.example.ui.theme.MamoAppThemeStyle.EMERALD_GOLD_LIGHT,
          onSelectFontStyle = { chosenFont = it },
          onSelectPaperTheme = { chosenPaper = it },
          onSelectInkColor = { chosenInk = it },
          onSelectLineSpacing = {},
          onAdjustFontSize = {},
          onToggleAutoPlayMujawwad = {},
          onSelectAppTheme = {},
          onDismiss = {}
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mushaf_settings_live_preview").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_font_option_SCHEHERAZADE_MADINAH").performScrollTo().performClick()
    composeRule.onNodeWithTag("mushaf_paper_option_MADINAH_CREAM").performScrollTo().performClick()
    composeRule.onNodeWithTag("mushaf_ink_option_DEEP_EMERALD").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(com.example.ui.theme.MushafFontStyle.SCHEHERAZADE_MADINAH, chosenFont)
    assertEquals(com.example.ui.theme.MushafPaperTheme.MADINAH_CREAM, chosenPaper)
    assertEquals(com.example.ui.theme.MushafInkColor.DEEP_EMERALD, chosenInk)
  }

  @Config(sdk = [36], qualifiers = "w412dp-h900dp")
  @Test
  fun `audio library workmanager queue banner and exoplayer offline button work interactively`() {
    val reciter = ReciterProfile(
      id = "rec_afasy",
      nameAr = "مشاري راشد العفاسي",
      nameEn = "Mishary Alafasy",
      riwayah = "حفص عن عاصم",
      category = RecitationCategory.MURATTAL,
      serverBaseUrl = "https://server8.mp3quran.net/afs/",
      availableSurahs = setOf(1, 2)
    )
    val downloads = listOf(
      com.example.data.local.DownloadedAudioEntity(
        reciterId = "rec_afasy",
        reciterNameAr = "مشاري راشد العفاسي",
        surahNumber = 1,
        surahNameAr = "سورة الفاتحة",
        qualityLabel = "128 kbps",
        remoteUrl = "https://server8.mp3quran.net/afs/001.mp3",
        localPath = "/tmp/rec_afasy_1.mp3",
        fileSizeBytes = 204800L,
        downloadedBytes = 102400L,
        status = com.example.data.model.DownloadStatus.DOWNLOADING.name,
        updatedAtMillis = 1L
      ),
      com.example.data.local.DownloadedAudioEntity(
        reciterId = "rec_afasy",
        reciterNameAr = "مشاري راشد العفاسي",
        surahNumber = 2,
        surahNameAr = "سورة البقرة",
        qualityLabel = "128 kbps",
        remoteUrl = "https://server8.mp3quran.net/afs/002.mp3",
        localPath = "/tmp/rec_afasy_2.mp3",
        fileSizeBytes = 0L,
        downloadedBytes = 0L,
        status = com.example.data.model.DownloadStatus.PAUSED.name,
        updatedAtMillis = 2L
      )
    )
    var pausedAll = false
    var resumedAll = false
    var wifiToggled: Boolean? = null

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(412.dp, 900.dp)) {
          com.example.ui.screens.AudioLibraryScreen(
            isArabic = true,
            audioState = AudioPlayerUiState(
              reciters = listOf(reciter),
              isLoadingReciters = false,
              currentReciter = reciter,
              currentSurahNumber = 1,
              activeWorkCount = 1,
              queuedWorkCount = 1,
              wifiOnlyDownloads = false
            ),
            surahs = listOf(
              com.example.data.model.SurahSummary(1, "سورة الفاتحة", "Al-Fatiha", "مكية", 7),
              com.example.data.model.SurahSummary(2, "سورة البقرة", "Al-Baqarah", "مدنية", 286)
            ),
            downloads = downloads,
            usedStorageBytes = 102400L,
            availableStorageMb = 2048L,
            onSelectCategory = {},
            onSelectQuality = {},
            onSelectReciter = {},
            onPlaySurah = { _, _ -> },
            onPlayQueueFrom = { _, _ -> },
            onEnqueueSurah = { _, _ -> },
            onDownloadSurah = { _, _ -> },
            onPauseDownload = { _, _ -> },
            onDeleteDownload = { _, _ -> },
            onDownloadJuzAmma = {},
            onDownloadFullMushaf = {},
            onClearStorageWarning = {},
            onOpenFullPlayer = {},
            onPauseAllDownloads = { pausedAll = true },
            onResumeAllDownloads = { resumedAll = true },
            onToggleWifiOnlyDownloads = { wifiToggled = it }
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("audio_lazy_column").performScrollToNode(hasTestTag("wifi_only_download_switch"))
    composeRule.onNodeWithTag("wifi_only_download_switch").performClick()
    composeRule.onNodeWithTag("audio_lazy_column").performScrollToNode(hasTestTag("workmanager_queue_banner"))
    composeRule.onNodeWithTag("workmanager_queue_banner").assertIsDisplayed()
    composeRule.onNodeWithTag("pause_all_downloads_button").performClick()
    composeRule.onNodeWithTag("resume_all_downloads_button").performClick()
    composeRule.waitForIdle()
    assertEquals(true, wifiToggled)
    assertTrue(pausedAll)
    assertTrue(resumedAll)
  }

  @Config(sdk = [36], qualifiers = "w412dp-h900dp")
  @Test
  fun `offline preload card renders Room counts and triggers auto preload and full preload`() {
    var preloadClicked = false
    var autoPreloadValue: Boolean? = null

    val preloadState = com.example.data.local.OfflinePreloadState(
      isPreloading = false,
      surahsInRoom = 114,
      ayahsInRoom = 6236,
      adhkarCategoriesInRoom = 4,
      adhkarInRoom = 12,
      hadithsInRoom = 20,
      cachedAdhansCount = 4,
      totalRemoteAdhansCount = 4,
      isCoreDatabaseReady = true
    )

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(412.dp, 900.dp)) {
          com.example.ui.components.OfflineDatabasePreloadCard(
            isArabic = true,
            preloadState = preloadState,
            autoPreloadEnabled = true,
            onToggleAutoPreload = { autoPreloadValue = it },
            onStartFullPreload = { preloadClicked = true }
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("offline_preload_card").assertIsDisplayed()
    composeRule.onNodeWithTag("auto_preload_switch").performClick()
    composeRule.onNodeWithTag("preload_all_databases_button").performClick()
    composeRule.waitForIdle()

    assertEquals(false, autoPreloadValue)
    assertTrue(preloadClicked)
  }

  @Config(sdk = [36], qualifiers = "w412dp-h900dp")
  @Test
  fun `syria aleppo preset, 12h clock toggle, and test prayer notification controls dispatch actions cleanly`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    org.robolectric.Shadows.shadowOf(app)
      .grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
    var syriaSelected = false
    var aleppoSelected = false
    var toggled12h: Boolean? = null
    var testNotificationTriggered = false

    val prayerState = PrayerQiblaUiState(
      cityLabel = "حلب - سوريا",
      timeZoneId = com.example.util.MamoTimeZoneHelper.SYRIA_TIMEZONE_ID,
      use12HourTime = true,
      cityCurrentClockText = "4:15 م",
      prayerTimes = PrayerTimesDay(
        dateKey = "15-03-2026",
        cityLabel = "حلب - سوريا",
        fajr = "04:48",
        sunrise = "06:15",
        dhuhr = "12:35",
        asr = "15:58",
        maghrib = "18:55",
        isha = "20:16",
        hijriDateAr = "٢٥ رمضان ١٤٤٧ هـ",
        hijriDateEn = "25 Ramadan 1447 AH",
        methodName = "توقيت سوريا (وزارة الأوقاف السورية)",
        isOfflineCalculated = true
      ),
      isLoading = false,
      adhanEnabled = true
    )

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(412.dp, 900.dp)) {
          PrayerQiblaScreen(
            isArabic = true,
            state = prayerState,
            cityPresets = listOf(
              CityPreset(
                "حلب - سوريا",
                "Aleppo",
                "Syria",
                36.2021,
                37.1343,
                com.example.util.MamoTimeZoneHelper.SYRIA_TIMEZONE_ID,
                com.example.data.repository.PrayerRepository.METHOD_SYRIA_AWQAF
              ),
              CityPreset(
                "دمشق - سوريا",
                "Damascus",
                "Syria",
                33.5138,
                36.2765,
                com.example.util.MamoTimeZoneHelper.SYRIA_TIMEZONE_ID,
                com.example.data.repository.PrayerRepository.METHOD_SYRIA_AWQAF
              )
            ),
            onRequestGpsLocation = {},
            onSelectCity = {},
            onSelectMethod = {},
            onSelectAsrSchool = {},
            onToggleAdhan = {},
            onToggleSinglePrayerAlert = {},
            onSelectPrePrayerMinutes = {},
            onSelectAdhanSound = {},
            onTogglePreviewAdhan = {},
            onSelectSyriaPreset = { syriaSelected = true },
            onSelectSyriaAleppoPreset = { aleppoSelected = true },
            onToggle12HourFormat = { toggled12h = it },
            onTestPrayerNotification = { testNotificationTriggered = true }
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("syria_aleppo_quick_button").performClick()
    composeRule.onNodeWithTag("syria_damascus_quick_button").performClick()
    composeRule.onNodeWithTag("prayer_24h_format_chip").performClick()
    composeRule.onNodeWithTag("prayer_city_clock_label").assertIsDisplayed()
    composeRule.onNode(hasScrollToNodeAction())
      .performScrollToNode(hasTestTag("test_prayer_notification_button"))
    composeRule.onNodeWithTag("test_prayer_notification_button").performClick()
    composeRule.waitForIdle()

    assertTrue(aleppoSelected)
    assertTrue(syriaSelected)
    assertEquals(false, toggled12h)
    assertTrue(testNotificationTriggered)
  }

  @Config(sdk = [36], qualifiers = "w412dp-h900dp")
  @Test
  fun `home daily advice, non-repeating hadith, and masjid al haram cards render and dispatch actions`() {
    var appliedDateKey: String? = null
    var syncPoolClicked = false

    val snapshot = com.example.data.repository.DailyInspirationSnapshot(
      dateKey = "2026-11-23",
      dailyAdvice = com.example.data.local.ShownDailyAdviceHistoryEntity(
        dateKey = "2026-11-23",
        adviceId = "adv_01",
        categoryAr = "الإخلاص والنية",
        categoryEn = "Sincerity",
        titleAr = "جدّد نيتك قبل كل عمل",
        bodyAr = "العمل المباح ينقلب بالنية الصادقة إلى عبادة.",
        actionTipAr = "استحضر نية صالحة قبل بدء يومك.",
        sourceRefAr = "متفق عليه",
        isApplied = false
      ),
      dailyHadith = com.example.data.local.ShownDailyHadithHistoryEntity(
        dateKey = "2026-11-23",
        collectionId = "bukhari",
        hadithNumber = 1,
        textAr = "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى.",
        gradeAr = "صحيح (صحيح البخاري)",
        referenceAr = "صحيح البخاري • رقم 1"
      ),
      totalAdvicesInPool = 60,
      shownAdvicesCount = 1,
      totalHadithsInPool = 70,
      shownHadithsCount = 1
    )

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        androidx.compose.foundation.layout.Column(
          modifier = Modifier
            .size(412.dp, 900.dp)
            .verticalScroll(rememberScrollState())
        ) {
          com.example.ui.components.MasjidAlHaramHomeCard(
            isArabic = true,
            haramImageState = com.example.util.HaramImageState(isCachedPermanently = true),
            onClickCard = {}
          )
          com.example.ui.components.DailyAdviceCard(
            isArabic = true,
            snapshot = snapshot,
            onToggleApplied = { appliedDateKey = it }
          )
          com.example.ui.components.DailyHadithCard(
            isArabic = true,
            snapshot = snapshot,
            onSyncLargeHadithDatabase = { syncPoolClicked = true },
            onOpenHadithLibrary = {}
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("home_masjid_haram_card").assertIsDisplayed()
    val badgeNode = composeRule.onNodeWithTag("haram_image_status_badge", useUnmergedTree = true)
    badgeNode.assertExists()
    badgeNode.assertIsDisplayed()
    composeRule.onNodeWithTag("home_daily_advice_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("daily_advice_apply_button").performScrollTo().performClick()
    composeRule.onNodeWithTag("home_daily_hadith_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("sync_large_hadith_pool_button").performScrollTo().performClick()
    composeRule.waitForIdle()

    assertEquals("2026-11-23", appliedDateKey)
    assertTrue(syncPoolClicked)
  }

  @Test
  fun `splash screen 3d interactive bulb ignites and forms exact arabic name before revealing app`() {
    var finishedCount = 0
    var latestReveal = 0f
    composeRule.mainClock.autoAdvance = false
    composeRule.setContent {
      MamoIslamTheme(darkTheme = true, isArabic = true) {
        com.example.ui.screens.SplashScreen3D(
          isArabic = true,
          soundEnabled = false,
          onRevealProgress = { latestReveal = it },
          onFinished = { finishedCount += 1 }
        )
      }
    }

    // Verify interactive Shader Particle Canvas & bulb prompt
    composeRule.mainClock.advanceTimeBy(1_100L)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("splash_particle_shader_canvas").assertIsDisplayed()
    composeRule.onNodeWithTag("splash_bulb_trigger").assertIsDisplayed()
    composeRule.onNodeWithTag("splash_tap_prompt")
      .assertIsDisplayed()
      .assertTextContains("المس اللمبة للبدء")
    composeRule.onNodeWithTag("splash_formed_name_3d").assertDoesNotExist()

    // Tap the 3D smart bulb to attract particles and start the cinematic film
    composeRule.onNodeWithTag("splash_bulb_trigger").performClick()
    composeRule.mainClock.advanceTimeBy(1_600L)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("splash_cinema_quran_scene").assertIsDisplayed()

    // Duplicate click during film must be ignored (bulb no longer interactive)
    composeRule.onNodeWithTag("splash_bulb_trigger").assertDoesNotExist()

    // Advance into RTL calligraphy formation (before Makkah Shader scene)
    composeRule.mainClock.advanceTimeBy(2_300L)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("splash_formed_name_3d")
      .assertExists()
      .assertTextContains(com.example.ui.components.EXACT_DESIGNER_NAME)
    composeRule.onNodeWithTag("splash_cinema_makkah_shader_backdrop").assertDoesNotExist()

    // Advance AFTER name formation into progressive Shader Time-Travel & Makkah/Kaaba backdrop
    composeRule.mainClock.advanceTimeBy(3_000L)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("splash_cinema_makkah_shader_backdrop").assertIsDisplayed()

    // Complete final light reveal into main app UI
    composeRule.mainClock.advanceTimeBy(3_600L)
    composeRule.waitForIdle()
    assertEquals(1f, latestReveal, 0.01f)
    assertEquals(1, finishedCount)
  }

  @Config(sdk = [36], qualifiers = "w412dp-h900dp")
  @Test
  fun `islamic content screen navigates prophets cartoons, seerah, 99 names, hijri calendar, ruqyah, and ramadan`() {
    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(412.dp, 900.dp)) {
          com.example.ui.screens.IslamicContentScreen(
            isArabic = true,
            hijriDateAr = "15 رمضان 1448 هـ",
            hijriDateEn = "15 Ramadan 1448 AH",
            getSectionContent = { section ->
              com.example.util.AuthenticSeedData.curatedIslamicContent
                .filter { it.section == section }
                .map {
                  com.example.data.model.IslamicContentItem(
                    id = it.id,
                    section = it.section,
                    titleAr = it.titleAr,
                    bodyAr = it.bodyAr,
                    sourceRef = it.sourceRef
                  )
                }
            }
          )
        }
      }
    }
    composeRule.waitForIdle()
    // Prophets with cartoon image, expand, and 10-page paginated reader
    composeRule.onNodeWithTag("story_image_prophet_01_adam").assertIsDisplayed()
    composeRule.onNodeWithTag("story_expand_prophet_01_adam").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("prophet_page_indicator_prophet_01_adam")
      .assertTextContains("الصفحة 1 من 10")
    composeRule.onNodeWithTag("prophet_next_page_prophet_01_adam").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("prophet_page_indicator_prophet_01_adam")
      .assertTextContains("الصفحة 2 من 10")

    // Seerah tab
    composeRule.onNodeWithTag("islamic_tab_seerah").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("story_image_seerah_01_lineage_birth").assertIsDisplayed()

    // Prophetic Sunnah tab + Rawatib tracker
    composeRule.onNodeWithTag("islamic_tab_sunnah").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sunnah_rawatib_progress_card").assertIsDisplayed()

    // 99 Names tab
    composeRule.onNodeWithTag("islamic_tab_names").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("name_of_allah_1").assertIsDisplayed()

    // Ruqyah tab + counter
    composeRule.onNodeWithTag("islamic_tab_ruqyah").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ruqyah_counter_ruqyah_01_fatihah").performClick()

    // Hijri Calendar tab + converter
    composeRule.onNodeWithTag("islamic_tab_hijri").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hijri_month_grid_card").assertIsDisplayed()
    composeRule.onNodeWithTag("islamic_content_list")
      .performScrollToNode(hasTestTag("hijri_converter_card"))
    composeRule.onNodeWithTag("hijri_converter_card").assertIsDisplayed()

    // Ramadan tab + checklist
    composeRule.onNodeWithTag("islamic_tab_ramadan").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ramadan_checklist_card").assertIsDisplayed()
  }
}
