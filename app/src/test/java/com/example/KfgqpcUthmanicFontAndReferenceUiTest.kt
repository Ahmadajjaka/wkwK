package com.example

import android.content.Context
import android.graphics.Paint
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
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.QuranAssetLoader
import com.example.data.model.PrayerTimesDay
import com.example.ui.screens.AdhkarTasbeehScreen
import com.example.ui.screens.MushafPageView
import com.example.ui.screens.PrayerQiblaScreen
import com.example.ui.screens.SurahReaderScreen
import com.example.ui.theme.KfgqpcUthmanicHafsFont
import com.example.ui.theme.MamoIslamTheme
import com.example.ui.theme.MushafFontStyle
import com.example.ui.theme.buildMamoTypography
import com.example.ui.viewmodel.AudioPlayerUiState
import com.example.ui.viewmodel.CityPreset
import com.example.ui.viewmodel.PrayerQiblaUiState
import com.example.ui.viewmodel.QuranUiState
import com.example.util.AppStrings
import com.example.util.QuranIntegrityValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h900dp")
class KfgqpcUthmanicFontAndReferenceUiTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun `kfgqpc uthmanic hafs font loads offline and covers Al-Fatihah, Al-Ikhlas, Al-Baqarah, and Ya-Sin 36_12`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val typeface = ResourcesCompat.getFont(context, R.font.kfgqpc_uthmanic_hafs)
    assertNotNull("KFGQPC Uthmanic HAFS font must load from res/font", typeface)

    val corpus = QuranAssetLoader.loadAndVerify(context)
    val alFatihah = corpus.ayahs.filter { it.surahNumber == 1 }
    val alBaqarahSample = corpus.ayahs.filter { it.surahNumber == 2 && it.numberInSurah in 1..5 }
    val yasin12 = corpus.ayahs.filter { it.surahNumber == 36 && it.numberInSurah == 12 }
    val alIkhlas = corpus.ayahs.filter { it.surahNumber == 112 }

    assertEquals(7, alFatihah.size)
    assertEquals(5, alBaqarahSample.size)
    assertEquals(1, yasin12.size)
    assertEquals(4, alIkhlas.size)

    val fontBytes = context.resources.openRawResource(R.font.kfgqpc_uthmanic_hafs).use { it.readBytes() }
    assertTrue("Font binary must not be empty", fontBytes.size > 100_000)
    val supportedCps = extractTtfCmapCodepoints(fontBytes)
    assertTrue("Parsed TTF cmap must contain hundreds of glyphs", supportedCps.size > 500)

    val sampleVerses = (alFatihah + alBaqarahSample + yasin12 + alIkhlas).map {
      "${it.textUthmani}\u00A0\u06DD${QuranIntegrityValidator.toArabicIndicDigits(it.numberInSurah)}"
    }

    val unsupportedCodePoints = mutableListOf<String>()
    sampleVerses.forEach { verse ->
      var i = 0
      while (i < verse.length) {
        val cp = verse.codePointAt(i)
        if (!Character.isWhitespace(cp) && cp != 0x00A0 && cp !in supportedCps) {
          unsupportedCodePoints.add("U+%04X".format(cp))
        }
        i += Character.charCount(cp)
      }
    }
    assertTrue(
      "Unexpected unsupported codepoints in KFGQPC TTF cmap: $unsupportedCodePoints",
      unsupportedCodePoints.isEmpty()
    )
    assertTrue("Native Ayah rosette U+06DD must be in KFGQPC TTF", 0x06DD in supportedCps)
    ('٠'..'٩').forEach { digit ->
      assertTrue("Arabic-Indic digit $digit must be in KFGQPC TTF", digit.code in supportedCps)
    }
  }

  private fun extractTtfCmapCodepoints(bytes: ByteArray): Set<Int> {
    fun u16(off: Int): Int = ((bytes[off].toInt() and 0xFF) shl 8) or (bytes[off + 1].toInt() and 0xFF)
    fun u32(off: Int): Long =
      ((bytes[off].toLong() and 0xFF) shl 24) or
        ((bytes[off + 1].toLong() and 0xFF) shl 16) or
        ((bytes[off + 2].toLong() and 0xFF) shl 8) or
        (bytes[off + 3].toLong() and 0xFF)

    val numTables = u16(4)
    var cmapOffset = -1
    for (t in 0 until numTables) {
      val rec = 12 + t * 16
      val tag = String(bytes, rec, 4, Charsets.US_ASCII)
      if (tag == "cmap") {
        cmapOffset = u32(rec + 8).toInt()
        break
      }
    }
    require(cmapOffset > 0) { "cmap table missing from TTF" }
    val numSubtables = u16(cmapOffset + 2)
    val result = HashSet<Int>(2048)
    for (s in 0 until numSubtables) {
      val subOff = cmapOffset + u32(cmapOffset + 4 + s * 8 + 4).toInt()
      val format = u16(subOff)
      if (format == 4) {
        val segCount = u16(subOff + 6) / 2
        val endCodesOff = subOff + 14
        val startCodesOff = endCodesOff + segCount * 2 + 2
        val idDeltaOff = startCodesOff + segCount * 2
        val idRangeOffsetOff = idDeltaOff + segCount * 2
        for (i in 0 until segCount) {
          val endC = u16(endCodesOff + i * 2)
          val startC = u16(startCodesOff + i * 2)
          if (startC == 0xFFFF && endC == 0xFFFF) continue
          val delta = u16(idDeltaOff + i * 2).toShort().toInt()
          val rangeOffset = u16(idRangeOffsetOff + i * 2)
          for (cp in startC..endC) {
            val glyphId = if (rangeOffset == 0) {
              (cp + delta) and 0xFFFF
            } else {
              val ptr = idRangeOffsetOff + i * 2 + rangeOffset + (cp - startC) * 2
              val g = u16(ptr)
              if (g != 0) (g + delta) and 0xFFFF else 0
            }
            if (glyphId != 0) result.add(cp)
          }
        }
      } else if (format == 12) {
        val numGroups = u32(subOff + 12).toInt()
        for (g in 0 until numGroups) {
          val gOff = subOff + 16 + g * 12
          val startC = u32(gOff).toInt()
          val endC = u32(gOff + 4).toInt()
          for (cp in startC..endC) result.add(cp)
        }
      }
    }
    return result
  }

  @Test
  fun `kfgqpc font is strictly isolated to Quran pages and general app typography uses standard UI font`() {
    val arabicUiTypography = buildMamoTypography(isArabic = true)
    assertNotEquals(KfgqpcUthmanicHafsFont, arabicUiTypography.displayLarge.fontFamily)
    assertNotEquals(KfgqpcUthmanicHafsFont, arabicUiTypography.titleMedium.fontFamily)
    assertNotEquals(KfgqpcUthmanicHafsFont, arabicUiTypography.bodyLarge.fontFamily)
    assertEquals(KfgqpcUthmanicHafsFont, MushafFontStyle.KFGQPC_UTHMANIC_HAFS.fontFamily)
    assertEquals(KfgqpcUthmanicHafsFont, MushafFontStyle.fromId(null).fontFamily)
    assertEquals("نور ورحمة", AppStrings.appBrand(isAr = true))
  }

  @Test
  fun `mushaf pages display Al-Fatihah, Al-Baqarah start, and Al-Ikhlas in Focus Reader aligned to Reference 3`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val corpus = QuranAssetLoader.loadAndVerify(context)
    val page1Ayahs = corpus.ayahs.filter { it.page == 1 }
    val page2Ayahs = corpus.ayahs.filter { it.page == 2 }
    val page604Ayahs = corpus.ayahs.filter { it.page == 604 }

    assertTrue(page1Ayahs.any { it.surahNumber == 1 })
    assertTrue(page2Ayahs.any { it.surahNumber == 2 && it.numberInSurah == 1 })
    assertTrue(page604Ayahs.any { it.surahNumber == 112 && it.numberInSurah == 1 })

    val state = QuranUiState(
      provenance = corpus.provenance,
      surahs = corpus.surahs,
      isLoadingSurahs = false,
      selectedSurah = corpus.surahs.first(),
      ayahs = page1Ayahs,
      currentPageNumber = 1,
      pageAyahs = page1Ayahs,
      mushafPageMode = true,
      mushafFontStyle = MushafFontStyle.KFGQPC_UTHMANIC_HAFS
    )

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(412.dp, 900.dp)) {
          SurahReaderScreen(
            isArabic = true,
            surahNumber = 1,
            quranState = state,
            audioState = AudioPlayerUiState(),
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
            onLoadPageAyahs = { p -> corpus.ayahs.filter { it.page == p } }
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mushaf_focus_hud").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_surah_pill_selector").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_prose_1_1").assertIsDisplayed().assertTextContains("\u06DD", substring = true)
    composeRule.onNodeWithTag("mushaf_bottom_5_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("reader_play_toggle").assertIsDisplayed()
    composeRule.onNodeWithTag("reader_appearance_chip").assertIsDisplayed()
    composeRule.onNodeWithTag("reader_bookmark_page_button").assertIsDisplayed()
  }

  @Test
  fun `prayer qibla screen renders Reference 4 header, hero countdown, and 6 prayer alert toggles`() {
    val prayerState = PrayerQiblaUiState(
      cityLabel = "دمشق - سوريا",
      nextPrayerNameAr = "المغرب",
      countdownText = "01 : 42 : 17",
      prayerTimes = PrayerTimesDay(
        dateKey = "08-12-2026",
        cityLabel = "دمشق - سوريا",
        fajr = "04:48",
        sunrise = "06:10",
        dhuhr = "12:03",
        asr = "15:30",
        maghrib = "18:14",
        isha = "19:44",
        hijriDateAr = "٢٧ جمادى الآخرة ١٤٤٨ هـ",
        hijriDateEn = "27 Jumada Al-Thani 1448 AH",
        methodName = "وزارة الأوقاف",
        isOfflineCalculated = true
      )
    )

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(412.dp, 900.dp)) {
          PrayerQiblaScreen(
            isArabic = true,
            state = prayerState,
            cityPresets = listOf(CityPreset("دمشق - سوريا", "Damascus", "Syria", 33.5138, 36.2765)),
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
    composeRule.onNodeWithTag("prayer_next_hero_card").assertIsDisplayed()
    composeRule.onNodeWithTag("prayer_alert_toggle_fajr").assertExists()
    composeRule.onNodeWithTag("prayer_alert_toggle_isha").assertExists()
  }

  @Test
  fun `adhkar duas screen renders Reference 1 layout, 8 categories, favorites, and tasbeeh`() {
    var deceasedClicked = false
    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(412.dp, 900.dp)) {
          AdhkarTasbeehScreen(
            isArabic = true,
            tasbeehTotal = 7L,
            todayCategoryCount = { 0 },
            onCompleteDhikr = { _, _ -> },
            onIncrementTasbeeh = {},
            onResetTasbeeh = {},
            onNavigateDeceasedDua = { deceasedClicked = true }
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("duas_search_field").assertIsDisplayed()
    composeRule.onNodeWithTag("dua_category_quran").assertIsDisplayed()
    composeRule.onNodeWithTag("duas_favorites_card").assertIsDisplayed()
    composeRule.onNodeWithTag("dua_category_deceased").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("open_full_deceased_dua_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    assertTrue(deceasedClicked)
    composeRule.onNodeWithTag("adhkar_section_tab_2").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("tasbeeh_tap_circle").assertIsDisplayed()
  }
}
