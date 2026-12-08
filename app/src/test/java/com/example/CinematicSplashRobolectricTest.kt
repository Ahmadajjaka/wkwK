package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.UserPreferencesStore
import com.example.data.repository.FirestoreRepository
import com.example.ui.components.EXACT_DESIGNER_NAME
import com.example.ui.components.buildInteractiveShaderParticles
import com.example.ui.components.sampleArabicGlyphTargets
import com.example.ui.screens.SplashScreen3D
import com.example.ui.theme.MamoIslamTheme
import com.example.ui.viewmodel.IntroSplashGateState
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CinematicSplashRobolectricTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun `sampleArabicGlyphTargets orders coordinates right to left for exact designer name`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val targets = sampleArabicGlyphTargets(context = context, text = EXACT_DESIGNER_NAME, count = 80)
    assertEquals(80, targets.size)
    assertTrue(
      "Expected RTL ordering so rightmost pixels arrive first",
      targets.first().x >= targets.last().x
    )
    assertTrue(targets.all { it.x in 0f..1f && it.y in 0f..1f && it.delayWeight in 0f..1f })
  }

  @Test
  fun `buildInteractiveShaderParticles creates valid normalized orbits for center attraction`() {
    val particles = buildInteractiveShaderParticles(64)
    assertEquals(64, particles.size)
    assertTrue(particles.all { it.baseOrbitFraction in 0.1f..1f && it.radiusPx > 0f })
  }

  @Test
  fun `splash screen plays bulb attraction, quran, exact designer name, then shader makkah time travel before reveal`() {
    var soundState = true
    var revealProgress = 0f
    var finishedCount = 0

    composeRule.mainClock.autoAdvance = false
    composeRule.setContent {
      MamoIslamTheme(darkTheme = true, isArabic = true) {
        SplashScreen3D(
          isArabic = true,
          soundEnabled = soundState,
          onToggleSound = { soundState = it },
          onRevealProgress = { revealProgress = it },
          onFinished = { finishedCount += 1 }
        )
      }
    }

    composeRule.mainClock.advanceTimeBy(1_200L)
    composeRule.waitForIdle()

    // Shader Particle Canvas is mounted and sound toggle works cleanly
    composeRule.onNodeWithTag("splash_particle_shader_canvas").assertIsDisplayed()
    composeRule.onNodeWithTag("splash_sound_toggle").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    assertFalse(soundState)

    // Verify prompt and absence of premature film scenes or designer name
    composeRule.onNodeWithTag("splash_tap_prompt")
      .assertIsDisplayed()
      .assertTextContains("المس اللمبة للبدء")
    composeRule.onNodeWithTag("splash_formed_name_3d").assertDoesNotExist()
    composeRule.onNodeWithTag("splash_cinema_makkah_shader_backdrop").assertDoesNotExist()

    // Tap bulb to attract particles toward center and start film
    composeRule.onNodeWithTag("splash_bulb_trigger").performClick()

    // Act 2: Slow Quran formation
    composeRule.mainClock.advanceTimeBy(1_600L)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("splash_cinema_quran_scene").assertIsDisplayed()

    // Act 3 & 4: Exact designer name "أحمد نوار المامو" forms BEFORE Makkah Time-Travel Shader backdrop
    composeRule.mainClock.advanceTimeBy(2_300L)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("splash_formed_name_3d")
      .assertIsDisplayed()
      .assertTextContains(EXACT_DESIGNER_NAME)
    composeRule.onNodeWithTag("splash_cinema_makkah_shader_backdrop").assertDoesNotExist()

    // Act 5: Progressive Shader Time-Travel & Makkah/Kaaba backdrop AFTER name and BEFORE App UI
    composeRule.mainClock.advanceTimeBy(3_000L)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("splash_cinema_makkah_shader_backdrop").assertIsDisplayed()

    // Act 6: Radial Light Reveal completes transition to Main UI
    composeRule.mainClock.advanceTimeBy(3_600L)
    composeRule.waitForIdle()
    assertEquals(1f, revealProgress, 0.01f)
    assertEquals(1, finishedCount)
  }

  @Test
  fun `user preferences store persists cinematic intro completion, sound preference, and exit timestamp`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = UserPreferencesStore(context)

    store.updateCinematicIntroCompleted(false)
    store.updateSplashSoundEnabled(true)
    store.updateLastAppExitTimestampMs(0L)
    val initial = store.settingsFlow.first()
    assertFalse(initial.hasCompletedCinematicIntro)
    assertTrue(initial.splashSoundEnabled)
    assertEquals(0L, initial.lastAppExitTimestampMs)

    store.updateCinematicIntroCompleted(true)
    store.updateSplashSoundEnabled(false)
    store.updateLastAppExitTimestampMs(123_456L)
    val updated = store.settingsFlow.first()
    assertTrue(updated.hasCompletedCinematicIntro)
    assertFalse(updated.splashSoundEnabled)
    assertEquals(123_456L, updated.lastAppExitTimestampMs)
  }

  @Test
  fun `returning after more than 2 minutes resets splash gate to SHOW_INTRO while under 2 minutes stays APP_READY`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = UserPreferencesStore(context)
    store.updateCinematicIntroCompleted(true)
    store.updateLastAppExitTimestampMs(0L)

    var fakeNowMs = 1_000_000L
    val controller = com.example.ui.viewmodel.IntroSplashGateController(
      prefsStore = store,
      scope = this,
      nowMillisProvider = { fakeNowMs }
    )
    controller.evaluateInitialGateNow()
    assertEquals(IntroSplashGateState.APP_READY, controller.state.value)

    // Exit app and return within 1 minute (< 2 minutes) -> must remain APP_READY
    controller.recordBackgroundExitNow(fakeNowMs)
    fakeNowMs += 60_000L
    controller.checkForegroundResumeNow(fakeNowMs)
    assertEquals(IntroSplashGateState.APP_READY, controller.state.value)

    // Exit app and return after 2 minutes + 5 seconds (> 2 minutes) -> must return to SHOW_INTRO
    controller.recordBackgroundExitNow(fakeNowMs)
    fakeNowMs += MainViewModel.INACTIVITY_SPLASH_RESET_MS + 5_000L
    controller.checkForegroundResumeNow(fakeNowMs)
    assertEquals(IntroSplashGateState.SHOW_INTRO, controller.state.value)

    // Simulate completing splash again, exiting, killing app, and reopening after > 2 minutes
    controller.markCompletedNow()
    assertEquals(IntroSplashGateState.APP_READY, controller.state.value)
    store.updateLastAppExitTimestampMs(fakeNowMs)
    fakeNowMs += MainViewModel.INACTIVITY_SPLASH_RESET_MS + 10_000L

    val coldRelaunchedController = com.example.ui.viewmodel.IntroSplashGateController(
      prefsStore = store,
      scope = this,
      nowMillisProvider = { fakeNowMs }
    )
    coldRelaunchedController.evaluateInitialGateNow()
    assertEquals(IntroSplashGateState.SHOW_INTRO, coldRelaunchedController.state.value)
  }

  @Test
  fun `quran splash screen renders kaaba quran canvas bismillah title verse reciter toggle and invokes onFinished`() {
    var finished = false
    var soundEnabled = true
    composeRule.mainClock.autoAdvance = false
    composeRule.setContent {
      MamoIslamTheme(darkTheme = true, isArabic = true) {
        com.example.ui.screens.QuranSplashScreen(
          isArabic = true,
          appNameArabic = "إسلامك مفتاح نجاتك",
          fontFamily = com.example.ui.theme.AmiriQuranFont,
          soundEnabled = soundEnabled,
          onToggleSound = { soundEnabled = it },
          onFinished = { finished = true }
        )
      }
    }

    composeRule.mainClock.advanceTimeBy(1_800L)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("quran_splash_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("quran_splash_canvas").assertIsDisplayed()
    composeRule.onNodeWithTag("quran_splash_bismillah").assertExists()
    composeRule.onNodeWithTag("quran_splash_sound_toggle").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    assertFalse(soundEnabled)

    composeRule.mainClock.advanceTimeBy(4_800L)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("quran_splash_title").assertExists()
    composeRule.onNodeWithTag("quran_splash_verse").assertExists()
    composeRule.onNodeWithTag("quran_splash_reciter").assertExists()
    assertTrue(finished)
  }

  @Test
  fun `quran splash screen skip button exits cleanly and reciter candidates target Surah Ya-Sin Ayah 12`() {
    val candidates = com.example.audio.SplashQuranAudioController.RECITER_CANDIDATES
    assertTrue(candidates.isNotEmpty())
    assertTrue(candidates.all { it.audioUrl.endsWith("/036012.mp3") })
    assertEquals("dosari", candidates.first().id)

    var finished = false
    composeRule.mainClock.autoAdvance = false
    composeRule.setContent {
      MamoIslamTheme(darkTheme = true, isArabic = true) {
        com.example.ui.screens.QuranSplashScreen(
          isArabic = true,
          appNameArabic = "إسلامك مفتاح نجاتك",
          fontFamily = com.example.ui.theme.AmiriQuranFont,
          onFinished = { finished = true }
        )
      }
    }

    composeRule.mainClock.advanceTimeBy(1_600L)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("quran_splash_skip_button").assertIsDisplayed().performClick()
    composeRule.mainClock.advanceTimeBy(600L)
    composeRule.waitForIdle()
    assertTrue(finished)
  }
}
