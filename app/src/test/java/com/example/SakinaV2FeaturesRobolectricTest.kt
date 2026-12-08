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
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LocalAppSettings
import com.example.data.local.UserPreferencesStore
import com.example.ui.components.SakinaAutoAdhanConsentDialog
import com.example.ui.screens.AchievementsDashboardScreen
import com.example.ui.screens.IslamicContentScreen
import com.example.ui.theme.MamoIslamTheme
import com.example.util.AstronomicalPrayerCalculator
import com.example.util.LocalWorshipAiCoach
import com.example.util.ProphetsStoriesData
import com.example.util.SakinaOfflineSpiritualReminders
import com.example.util.SakinaReminderKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SakinaV2FeaturesRobolectricTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun `all 25 prophets have 10 authentic numbered pages totaling 250 pages`() {
    assertEquals(25, ProphetsStoriesData.prophets.size)
    val totalPages = ProphetsStoriesData.prophets.sumOf { it.pages.size }
    assertEquals(250, totalPages)
    ProphetsStoriesData.prophets.forEach { prophet ->
      assertEquals("Prophet ${prophet.id} pages count", 10, prophet.pages.size)
      assertEquals((1..10).toList(), prophet.pages.map { it.pageNumber })
      prophet.pages.forEach { page ->
        assertTrue(page.chapterTitleAr.isNotBlank())
        assertTrue(page.bodyAr.length > 80)
        assertTrue(page.classicalSourceAr.isNotBlank())
      }
    }
  }

  @Config(sdk = [36], qualifiers = "w412dp-h900dp")
  @Test
  fun `prophet full screen real book pager opens saved page and persists page turns`() {
    val savedCalls = mutableListOf<Pair<String, Int>>()

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(412.dp, 900.dp)) {
          IslamicContentScreen(
            isArabic = true,
            hijriDateAr = "١٢ ربيع الأول ١٤٤٨ هـ",
            hijriDateEn = "12 Rabi Al-Awwal 1448 AH",
            getSectionContent = { emptyList() },
            prophetStoryProgress = mapOf("prophet_01_adam" to 2),
            onSaveProphetStoryPage = { id, idx -> savedCalls.add(id to idx) }
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("story_progress_prophet_01_adam")
      .assertIsDisplayed()
    composeRule.onNodeWithTag("story_open_book_prophet_01_adam")
      .assertIsDisplayed()
      .performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("prophet_fullscreen_book_prophet_01_adam").assertIsDisplayed()
    composeRule.onNodeWithTag("prophet_book_pager_prophet_01_adam").assertIsDisplayed()
    composeRule.onNodeWithTag("prophet_book_page_indicator_prophet_01_adam")
      .assertTextContains("3", substring = true)

    composeRule.onNodeWithTag("prophet_book_next_prophet_01_adam").performClick()
    composeRule.waitForIdle()
    assertTrue(savedCalls.any { it.first == "prophet_01_adam" && it.second >= 3 })
  }

  @Test
  fun `one time consent flag autoAdhanPromptShownOnce persists after mark and consent accept`() = runBlocking {
    val ctx = ApplicationProvider.getApplicationContext<Context>()
    val store = UserPreferencesStore(ctx)
    store.resetPreferencesForDatabaseDelete()

    val before = store.settingsFlow.first()
    assertFalse(before.autoAdhanPromptShownOnce)

    store.markAutoAdhanPromptShownOnce()
    val afterDismiss = store.settingsFlow.first()
    assertTrue(afterDismiss.autoAdhanPromptShownOnce)

    store.updateProphetStoryPage("prophet_01_adam", 6)
    val withProgress = store.settingsFlow.first()
    assertEquals(6, withProgress.parsedProphetProgress()["prophet_01_adam"])
  }

  @Config(sdk = [36], qualifiers = "w412dp-h900dp")
  @Test
  fun `consent dialog highlights offline Quran and Adhan database preload banner`() {
    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        SakinaAutoAdhanConsentDialog(
          isArabic = true,
          cityLabel = "دمشق",
          onApprove = {},
          onLater = {}
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("auto_adhan_offline_db_banner")
      .assertIsDisplayed()
      .assertTextContains("القرآن الكريم", substring = true)
    composeRule.onNodeWithTag("auto_adhan_approve_button")
      .assertIsDisplayed()
      .assertTextContains("موافق", substring = true)
  }

  @Test
  fun `offline reminders carry Ahmed Nawar attribution, approve deep-link, and blessed Hijri detection`() {
    val ctx = ApplicationProvider.getApplicationContext<Context>()

    val morning = SakinaOfflineSpiritualReminders.buildPayloadForKind(SakinaReminderKind.MORNING_SALAWAT)!!
    assertTrue(morning.titleAr.contains("أصبحنا وأصبح الملك لله"))
    assertTrue(morning.bodyAr.contains("عطر فمك بالصلاة على النبي"))
    assertTrue(morning.bodyAr.contains("الحجة نفّوس يوسف شيخو النبهان"))
    assertEquals(SakinaOfflineSpiritualReminders.ROUTE_ADHKAR, morning.targetRoute)

    val morningNotif = SakinaOfflineSpiritualReminders.buildNotification(ctx, morning)
    assertEquals(Notification.VISIBILITY_PUBLIC, morningNotif.visibility)
    assertEquals("موافق", morningNotif.actions?.firstOrNull()?.title?.toString())

    val kursi = SakinaOfflineSpiritualReminders.buildPayloadForKind(SakinaReminderKind.DAILY_AYAH_KURSI)!!
    assertEquals(SakinaOfflineSpiritualReminders.ROUTE_SURAH, kursi.targetRoute)
    assertEquals(2, kursi.targetSurah)
    assertEquals(42, kursi.targetPage)

    val mulk = SakinaOfflineSpiritualReminders.buildPayloadForKind(SakinaReminderKind.NIGHTLY_SURAH_MULK)!!
    assertEquals(67, mulk.targetSurah)
    assertEquals(562, mulk.targetPage)

    val kahf = SakinaOfflineSpiritualReminders.buildPayloadForKind(SakinaReminderKind.FRIDAY_SURAH_KAHF)!!
    assertEquals(18, kahf.targetSurah)
    assertEquals(293, kahf.targetPage)

    // Verify Arafah lookahead (12/9 Hijri) converts offline cleanly and surfaces BlessedDayAlert
    val (aY, aM, aD) = AstronomicalPrayerCalculator.hijriToGregorian(1448, 12, 8)
    val arafahEve = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      set(aY, aM - 1, aD, 10, 0, 0)
    }.timeInMillis
    val alert = SakinaOfflineSpiritualReminders.findActiveOrUpcomingBlessedDay(
      nowMillis = arafahEve,
      timeZone = TimeZone.getTimeZone("UTC")
    )
    assertNotNull(alert)
    assertTrue(alert!!.titleAr.contains("عرفة"))
    assertEquals(1, alert.daysAway)
  }

  @Config(sdk = [36], qualifiers = "w412dp-h900dp")
  @Test
  fun `local AI weekly coach scores commitment accurately and achievements dashboard handles interactions`() {
    val tz = TimeZone.getTimeZone("Asia/Damascus")
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
    val cal = Calendar.getInstance(tz)
    val logRoot = JSONObject()
    repeat(6) { offset ->
      val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
      val key = fmt.format(Date(c.timeInMillis))
      logRoot.put(
        key,
        JSONObject().apply {
          put("prayers", 5)
          put("kursi", true)
          put("mulk", true)
          put("kahf", offset == 0)
          put("morning", true)
          put("evening", true)
          put("salawat", 20)
          put("quranPages", 3)
        }
      )
    }

    val settings = LocalAppSettings(
      cityTimeZoneId = "Asia/Damascus",
      worshipLogJson = logRoot.toString(),
      tasbeehTotal = 150L
    )
    val eval = LocalWorshipAiCoach.evaluateWeeklyCommitment(settings, cal.timeInMillis, tz)
    assertTrue("Expected high score >= 75, was ${eval.weeklyScore}", eval.weeklyScore >= 75)
    assertEquals(30, eval.weeklyPrayersTotal)
    assertTrue(eval.badges.first { it.id == "badge_prayer_guardian" }.unlocked)
    assertTrue(eval.badges.first { it.id == "badge_kursi_shield" }.unlocked)
    assertTrue(eval.badges.first { it.id == "badge_mulk_protector" }.unlocked)
    assertTrue(eval.badges.first { it.id == "badge_kahf_light" }.unlocked)

    var prayersSelected = -1
    var toggledField = ""
    var addedSalawat = false

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(412.dp, 900.dp)) {
          AchievementsDashboardScreen(
            isArabic = true,
            evaluation = eval,
            onBack = {},
            onSetTodayPrayers = { prayersSelected = it },
            onToggleWorshipField = { toggledField = it },
            onAddSalawat10 = { addedSalawat = true },
            onExecuteAiAction = {}
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("achievements_weekly_score_card").assertIsDisplayed()
    composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("worship_prayers_count_4"))
    composeRule.onNodeWithTag("worship_prayers_count_4").performClick()
    composeRule.waitForIdle()
    assertEquals(4, prayersSelected)

    composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("worship_toggle_kursi"))
    composeRule.onNodeWithTag("worship_toggle_kursi").performClick()
    composeRule.waitForIdle()
    assertEquals("kursi", toggledField)

    composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("worship_add_salawat_10"))
    composeRule.onNodeWithTag("worship_add_salawat_10").performClick()
    composeRule.waitForIdle()
    assertTrue(addedSalawat)
  }
}
