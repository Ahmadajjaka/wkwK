package com.example

import android.content.Context
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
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
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LocalAppSettings
import com.example.data.local.MamoDatabase
import com.example.data.local.QuranAssetLoader
import com.example.data.local.VoiceActivityLogEntity
import com.example.data.local.VoiceModelRegistryEntity
import com.example.data.repository.DailyInspirationSnapshot
import com.example.ui.components.OfflineVoiceAssistantSheet
import com.example.ui.components.VoiceOrb3D
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.HadithScreen
import com.example.ui.screens.ProSubscriptionScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.theme.MamoIslamTheme
import com.example.ui.viewmodel.AdminDashboardUiState
import com.example.ui.viewmodel.AudioPlayerUiState
import com.example.ui.viewmodel.HadithUiState
import com.example.ui.viewmodel.PrayerQiblaUiState
import com.example.ui.viewmodel.QuranUiState
import com.example.voice.ArabicTtsManager
import com.example.voice.ArabicVoiceNluParser
import com.example.voice.ArabicVoiceNormalizer
import com.example.voice.DeviceRamTier
import com.example.voice.DeviceResourceProfile
import com.example.voice.GgufModelInspector
import com.example.voice.LocalAsrRouter
import com.example.voice.LocalLlmAndKnowledgeEngine
import com.example.voice.ModelStorageManager
import com.example.voice.OfflineAsrEngineMode
import com.example.voice.PendingVoiceConfirmation
import com.example.voice.ScreenFieldUpdateEvent
import com.example.voice.VoiceActionBridge
import com.example.voice.VoiceAsrQualityPreset
import com.example.voice.VoiceAssistantPhase
import com.example.voice.VoiceCommandExecutor
import com.example.voice.VoiceConversationUiItem
import com.example.voice.VoiceExecutionStatus
import com.example.voice.VoiceIntentEnvelope
import com.example.voice.VoiceIntentSensitivity
import com.example.voice.VoiceIntentType
import com.example.voice.VoiceScreenContext
import com.example.voice.VoiceSessionContextMemory
import com.example.voice.VoiceUiState
import java.io.ByteArrayOutputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h900dp")
class OfflineVoiceAssistantTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var db: MamoDatabase

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(context, MamoDatabase::class.java)
      .allowMainThreadQueries()
      .build()
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `arabic voice normalizer parses digits compounds and colloquial spoken numbers`() {
    assertEquals(listOf(25), ArabicVoiceNormalizer.extractSpokenNumbers("افتح صفحة خمسة وعشرين"))
    assertEquals(listOf(293), ArabicVoiceNormalizer.extractSpokenNumbers("اذهب الى صفحه ميتين وثلاثة وتسعين"))
    assertEquals(listOf(13), ArabicVoiceNormalizer.extractSpokenNumbers("سبح تلاتاشر مره"))
    assertEquals(listOf(604), ArabicVoiceNormalizer.extractSpokenNumbers("صفحة ٦٠٤"))
    assertEquals(listOf(33), ArabicVoiceNormalizer.extractSpokenNumbers("ثلاثة وثلاثين"))
  }

  @Test
  fun `arabic voice nlu resolves surahs compound intents prayers tasbeeh admin and clarification`() {
    val homeSession = VoiceSessionContextMemory(activeScreen = VoiceScreenContext.HOME)

    val quranOpen = ArabicVoiceNluParser.parse("افتح سورة الكهف", homeSession)
    assertEquals(VoiceIntentType.OPEN_QURAN_SURAH, quranOpen.intentType)
    assertEquals("18", quranOpen.slots["surahNumber"])
    assertFalse(quranOpen.requiresUserConfirmation())
    assertTrue(quranOpen.toJsonString().contains("OPEN_QURAN_SURAH"))

    val pageJump = ArabicVoiceNluParser.parse(
      "اذهب إلى صفحة ميتين وثلاثة وتسعين",
      homeSession.copy(activeScreen = VoiceScreenContext.SURAH_READER)
    )
    assertEquals(VoiceIntentType.OPEN_QURAN_PAGE, pageJump.intentType)
    assertEquals("293", pageJump.slots["pageNumber"])

    val playRecitation = ArabicVoiceNluParser.parse(
      "شغل تلاوة سورة يس بصوت العفاسي",
      homeSession.copy(activeScreen = VoiceScreenContext.AUDIO)
    )
    assertEquals(VoiceIntentType.PLAY_QURAN_RECITATION, playRecitation.intentType)
    assertEquals("36", playRecitation.slots["surahNumber"])
    assertEquals("مشاري راشد العفاسي", playRecitation.slots["reciterName"])

    val compound = ArabicVoiceNluParser.parse("افتح سورة الكهف ثم شغل تلاوة سورة الكهف", homeSession)
    assertEquals(2, compound.steps.size)
    assertEquals(VoiceIntentType.OPEN_QURAN_SURAH, compound.steps[0].intentType)
    assertEquals(VoiceIntentType.PLAY_QURAN_RECITATION, compound.steps[1].intentType)

    val tasbeehAdd = ArabicVoiceNluParser.parse(
      "سبح عشر مرات",
      homeSession.copy(activeScreen = VoiceScreenContext.ADHKAR)
    )
    assertEquals(VoiceIntentType.INCREMENT_TASBEEH, tasbeehAdd.intentType)
    assertEquals("10", tasbeehAdd.slots["delta"])

    val tasbeehReset = ArabicVoiceNluParser.parse(
      "صفر العداد",
      homeSession.copy(activeScreen = VoiceScreenContext.COUNTER)
    )
    assertEquals(VoiceIntentType.RESET_TASBEEH, tasbeehReset.intentType)
    assertTrue(tasbeehReset.requiresUserConfirmation())

    val prayerCity = ArabicVoiceNluParser.parse(
      "غير المدينة إلى دمشق",
      homeSession.copy(activeScreen = VoiceScreenContext.PRAYERS)
    )
    assertEquals(VoiceIntentType.CHANGE_PRAYER_CITY, prayerCity.intentType)
    assertEquals("دمشق - سوريا", prayerCity.slots["cityName"])
    assertTrue(prayerCity.requiresUserConfirmation())

    val adminAnnounce = ArabicVoiceNluParser.parse(
      "ارسل اشعار للمستخدمين تحديث جديد مهم",
      homeSession.copy(activeScreen = VoiceScreenContext.ADMIN)
    )
    assertEquals(VoiceIntentType.ADMIN_SEND_ANNOUNCEMENT, adminAnnounce.intentType)
    assertTrue(adminAnnounce.requiresUserConfirmation())
    assertEquals(VoiceIntentSensitivity.ADMIN_PRIVILEGED, adminAnnounce.sensitivity)

    val clarify = ArabicVoiceNluParser.parse("امم", homeSession)
    assertEquals(VoiceIntentType.CLARIFY_REQUEST, clarify.intentType)
  }

  @Test
  fun `gguf model inspector validates real gguf header and rejects invalid file`() {
    val tmpDir = File(context.cacheDir, "gguf_test").apply { mkdirs() }
    val validFile = File(tmpDir, "valid_model.gguf")
    val headerBuf = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
    headerBuf.put("GGUF".toByteArray(Charsets.US_ASCII))
    headerBuf.putInt(3)
    headerBuf.putLong(192L)
    headerBuf.putLong(24L)
    validFile.writeBytes(headerBuf.array())

    val info = GgufModelInspector.inspectGguf(validFile)
    assertTrue(info.isValidGguf)
    assertEquals(3, info.formatVersion)
    assertEquals(192L, info.tensorCount)
    assertEquals(24L, info.metadataCount)

    val badFile = File(tmpDir, "invalid.gguf")
    badFile.writeText("NOT_A_GGUF_FILE")
    assertFalse(GgufModelInspector.inspectGguf(badFile).isValidGguf)
  }

  @Test
  fun `room migration 4 to 5 preserves existing v4 tables and creates voice tables`() = runBlocking {
    val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
      .name(null)
      .callback(object : SupportSQLiteOpenHelper.Callback(4) {
        override fun onCreate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS cached_surahs (" +
              "number INTEGER NOT NULL PRIMARY KEY, nameAr TEXT NOT NULL, nameEn TEXT NOT NULL, " +
              "revelationTypeAr TEXT NOT NULL, ayahCount INTEGER NOT NULL, " +
              "startPage INTEGER NOT NULL DEFAULT 1, startJuz INTEGER NOT NULL DEFAULT 1)"
          )
          db.execSQL(
            "INSERT INTO cached_surahs (number, nameAr, nameEn, revelationTypeAr, ayahCount) " +
              "VALUES (1, 'سورة الفاتحة', 'Al-Fatihah', 'مكية', 7)"
          )
        }

        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
      })
      .build()

    val sqliteDb = FrameworkSQLiteOpenHelperFactory().create(helperConfig).writableDatabase
    MamoDatabase.MIGRATION_4_5.migrate(sqliteDb)

    sqliteDb.query("SELECT COUNT(*) FROM cached_surahs").use { c ->
      assertTrue(c.moveToFirst())
      assertEquals(1, c.getInt(0))
    }

    sqliteDb.execSQL(
      "INSERT INTO voice_activity_logs (timestampMillis, screenContext, actionType, summaryAr, executionStatus, confirmedByUser) " +
        "VALUES (1000, 'HOME', 'OPEN_QURAN_SURAH', 'تم فتح الكهف', 'EXECUTED', 0)"
    )
    sqliteDb.query("SELECT actionType FROM voice_activity_logs").use { c ->
      assertTrue(c.moveToFirst())
      assertEquals("OPEN_QURAN_SURAH", c.getString(0))
    }
    sqliteDb.close()
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun `voice command executor enforces admin permissions and confirmation gates offline`() {
    Dispatchers.setMain(UnconfinedTestDispatcher())
    try {
      runBlocking {
        val dao = db.voiceAssistantDao()
        val knowledge = LocalLlmAndKnowledgeEngine(db)
        val executor = VoiceCommandExecutor(db, knowledge)

    var adminIsVerified = false
    var resetCalledCount = 0
    var announcementPublished: String? = null
    val emittedFields = mutableListOf<ScreenFieldUpdateEvent>()

    val bridge = FakeVoiceActionBridge(
      isAdmin = { adminIsVerified },
      onReset = { resetCalledCount++ },
      onPublishAnnouncement = { _, body -> announcementPublished = body },
      onFieldUpdate = { emittedFields.add(it) }
    )

    val session = VoiceSessionContextMemory(activeScreen = VoiceScreenContext.ADMIN)
    val adminEnvelope = VoiceIntentEnvelope(
      intentType = VoiceIntentType.ADMIN_SEND_ANNOUNCEMENT,
      rawTranscript = "ارسل اشعار للمستخدمين صيام عرفة غداً",
      normalizedText = "ارسل اشعار للمستخدمين صيام عرفه غدا",
      confidence = 0.96f,
      sensitivity = VoiceIntentSensitivity.ADMIN_PRIVILEGED,
      targetScreen = VoiceScreenContext.ADMIN,
      slots = mapOf("title" to "تنبيه من الإدارة", "body" to "صيام عرفة غداً")
    )

    // 1. Non-admin MUST be denied immediately even if confirmedByUser is true
    val denied = executor.execute(
      envelope = adminEnvelope,
      session = session,
      bridge = bridge,
      confirmedByUser = true
    )
    assertEquals(VoiceExecutionStatus.DENIED, denied.status)
    assertNull(announcementPublished)

    // 2. Verified admin hits CONFIRM_REQUIRED before executing
    adminIsVerified = true
    val confirmGate = executor.execute(
      envelope = adminEnvelope,
      session = session,
      bridge = bridge,
      confirmedByUser = false
    )
    assertEquals(VoiceExecutionStatus.CONFIRM_REQUIRED, confirmGate.status)
    assertNotNull(confirmGate.pendingConfirmation)
    assertNull(announcementPublished)

    // 3. After confirmation -> executes cleanly and emits field update
    val executed = executor.execute(
      envelope = adminEnvelope,
      session = session,
      bridge = bridge,
      confirmedByUser = true
    )
    assertEquals(VoiceExecutionStatus.EXECUTED, executed.status)
    assertEquals("صيام عرفة غداً", announcementPublished)
    assertTrue(emittedFields.any { it.fieldKey == "admin_announcement_body_input" && it.value == "صيام عرفة غداً" })

    // 4. Reset counter gate blocks mutation until confirmed
    val resetEnv = VoiceIntentEnvelope(
      intentType = VoiceIntentType.RESET_TASBEEH,
      rawTranscript = "صفر العداد",
      normalizedText = "صفر العداد",
      confidence = 0.95f,
      sensitivity = VoiceIntentSensitivity.STATE_MUTATION,
      targetScreen = VoiceScreenContext.COUNTER
    )
    val resetGate = executor.execute(resetEnv, session, bridge, confirmedByUser = false)
    assertEquals(VoiceExecutionStatus.CONFIRM_REQUIRED, resetGate.status)
    assertEquals(0, resetCalledCount)

        val logs = dao.observeActivityLogs().first()
        assertTrue(logs.any { it.executionStatus == VoiceExecutionStatus.DENIED.name })
        assertTrue(logs.any { it.executionStatus == VoiceExecutionStatus.EXECUTED.name && it.confirmedByUser })
      }
    } finally {
      Dispatchers.resetMain()
    }
  }

  @Test
  fun `floating 3d orb triggers click cleanly`() {
    var orbClicked = false
    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(200.dp)) {
          VoiceOrb3D(
            phase = VoiceAssistantPhase.IDLE,
            liveRmsNormalized = 0.25f,
            onClick = { orbClicked = true },
            testTag = "floating_voice_orb"
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("floating_voice_orb").assertIsDisplayed().performClick()
    assertTrue(orbClicked)
  }

  @Test
  fun `offline voice sheet confirmation controls models settings and logs tabs work cleanly`() {
    var stopAllCalled = false
    var retryCalled = false
    var speakCalled = false
    var clearCalled = false
    var confirmCalled = false
    var cancelCalled = false
    var submittedText: String? = null
    var autoSpeakChanged: Boolean? = null

    val models = listOf(
      VoiceModelRegistryEntity(
        modelId = "builtin_rule_nlu",
        kind = "NLU_RULE",
        displayNameAr = "محلل الأوامر العربية المدمج",
        displayNameEn = "Built-in Arabic Rule NLU",
        versionTag = "1.0",
        downloadUrl = "",
        sizeBytes = 0L,
        requiredRamMb = 128,
        localPath = "",
        sha256 = "",
        isDownloaded = true,
        isActive = true,
        updatedAtMillis = 1L
      ),
      VoiceModelRegistryEntity(
        modelId = "qwen25_0_5b_q4_gguf",
        kind = "LLM",
        displayNameAr = "Qwen 2.5 0.5B GGUF",
        displayNameEn = "Qwen 2.5 0.5B Instruct Q4",
        versionTag = "q4_k_m",
        downloadUrl = "https://example.invalid/qwen.gguf",
        sizeBytes = 380_000_000L,
        requiredRamMb = 2048,
        localPath = "",
        sha256 = "abc",
        isDownloaded = false,
        isActive = false,
        updatedAtMillis = 1L
      )
    )

    val logs = listOf(
      VoiceActivityLogEntity(
        id = 1L,
        timestampMillis = System.currentTimeMillis(),
        screenContext = "PRAYERS",
        actionType = "READ_PRAYER_TIMES",
        summaryAr = "الفجر 04:30، الظهر 12:15",
        executionStatus = "EXECUTED",
        confirmedByUser = false
      )
    )

    val messages = listOf(
      VoiceConversationUiItem(id = "u1", isFromUser = true, text = "متى الصلاة القادمة", screenContext = VoiceScreenContext.PRAYERS),
      VoiceConversationUiItem(id = "a1", isFromUser = false, text = "الفجر 04:30، الظهر 12:15", screenContext = VoiceScreenContext.PRAYERS)
    )

    val fakeUiState = VoiceUiState(
      isSheetVisible = true,
      activeScreen = VoiceScreenContext.PRAYERS,
      phase = VoiceAssistantPhase.AWAITING_CONFIRMATION,
      partialTranscript = "صفر العداد",
      latestReplyText = "هل تؤكد تصفير عدّادة التسبيح بالكامل؟",
      autoSpeakEnabled = true,
      resourceProfile = DeviceResourceProfile(
        totalRamMb = 4096,
        availableRamMb = 2100,
        freeStorageMb = 12_000,
        ramTier = DeviceRamTier.MEDIUM
      ),
      pendingConfirmation = PendingVoiceConfirmation(
        envelope = VoiceIntentEnvelope(
          intentType = VoiceIntentType.RESET_TASBEEH,
          rawTranscript = "صفر العداد",
          normalizedText = "صفر العداد",
          confidence = 0.95f,
          sensitivity = VoiceIntentSensitivity.STATE_MUTATION,
          targetScreen = VoiceScreenContext.COUNTER
        ),
        summaryAr = "تصفير عدّادة التسبيح بالكامل",
        summaryEn = "Reset Tasbeeh Counter",
        screenContext = VoiceScreenContext.COUNTER
      ),
      messages = messages,
      activityLogs = logs,
      registeredModels = models
    )

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        OfflineVoiceAssistantSheet(
          isArabic = true,
          uiState = fakeUiState,
          onDismiss = {},
          onOrbTap = {},
          onStopAll = { stopAllCalled = true },
          onRetryLast = { retryCalled = true },
          onSpeakReply = { speakCalled = true },
          onClearConversation = { clearCalled = true },
          onSubmitCommandText = { submittedText = it },
          onConfirmAction = { confirmCalled = true },
          onCancelAction = { cancelCalled = true },
          onDownloadModel = {},
          onActivateModel = {},
          onDeleteModel = {},
          onCancelDownload = {},
          onUpdateAutoSpeak = { autoSpeakChanged = it },
          onUpdateSpeechRate = {},
          onUpdateQualityPreset = {},
          onUpdateSaveRecordings = {},
          onClearLogs = {}
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("voice_confirmation_card").assertIsDisplayed()
    composeRule.onNodeWithTag("voice_confirm_execute_button").performClick()
    composeRule.onNodeWithTag("voice_confirm_cancel_button").performClick()
    composeRule.onNodeWithTag("voice_stop_button").performClick()
    composeRule.onNodeWithTag("voice_retry_button").performClick()
    composeRule.onNodeWithTag("voice_speak_reply_button").performClick()
    composeRule.onNodeWithTag("voice_clear_button").performClick()

    assertTrue(confirmCalled)
    assertTrue(cancelCalled)
    assertTrue(stopAllCalled)
    assertTrue(retryCalled)
    assertTrue(speakCalled)
    assertTrue(clearCalled)

    composeRule.onNodeWithTag("voice_command_text_input").performTextInput("افتح سورة الكهف")
    composeRule.onNodeWithTag("voice_command_send_button").performClick()
    composeRule.waitForIdle()
    assertEquals("افتح سورة الكهف", submittedText)

    composeRule.onNodeWithTag("voice_tab_models").performClick()
    composeRule.waitForIdle()
    composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("voice_auto_speak_switch"))
    composeRule.onNodeWithTag("voice_auto_speak_switch").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(false, autoSpeakChanged)
    composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("voice_model_download_qwen25_0_5b_q4_gguf"))
    composeRule.onNodeWithTag("voice_model_download_qwen25_0_5b_q4_gguf").assertIsDisplayed()

    composeRule.onNodeWithTag("voice_tab_logs").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("READ_PRAYER_TIMES", substring = true).assertIsDisplayed()
  }

  @Test
  fun `inline mic renders on quran screen`() {
    val corpus = QuranAssetLoader.loadAndVerify(context)
    var quranMicClicks = 0

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        QuranScreen(
          isArabic = true,
          quranState = QuranUiState(
            provenance = corpus.provenance,
            surahs = corpus.surahs,
            searchQuery = "الكهف",
            isLoadingSurahs = false
          ),
          audioState = AudioPlayerUiState(),
          bookmarks = emptyList(),
          lastSurah = 1,
          lastAyah = 1,
          lastPage = 1,
          onSearchChange = {},
          onRetrySurahs = {},
          onOpenSurah = {},
          onOpenPage = {},
          onPlaySurahAudio = {},
          onVoiceMicClick = { quranMicClicks++ }
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("inline_voice_mic_quran").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("quran_search_field").assertTextContains("الكهف")
    assertEquals(1, quranMicClicks)
  }

  @Test
  fun `inline mic renders on hadith screen`() {
    var hadithMicClicks = 0

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        HadithScreen(
          isArabic = true,
          state = HadithUiState(isLoading = false, searchQuery = "النية"),
          bookmarks = emptyList(),
          onSelectCollection = {},
          onSearchChange = {},
          onToggleBookmark = { _, _, _, _ -> },
          onVoiceMicClick = { hadithMicClicks++ }
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("inline_voice_mic_hadith").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("hadith_search_field").assertTextContains("النية")
    assertEquals(1, hadithMicClicks)
  }

  @Test
  fun `inline mic renders and autofills pro code field`() {
    var proMicClicks = 0

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        ProSubscriptionScreen(
          isArabic = true,
          userProfile = null,
          isBusy = false,
          statusMessage = null,
          onRedeemCode = {},
          onRestoreEntitlement = {},
          externalCode = "MAMO-PRO-2026",
          onVoiceMicClick = { proMicClicks++ }
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("inline_voice_mic_pro"))
    composeRule.onNodeWithTag("inline_voice_mic_pro").assertIsDisplayed().performClick()
    composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("pro_code_input"))
    composeRule.onNodeWithTag("pro_code_input").assertTextContains("MAMO-PRO-2026")
    assertEquals(1, proMicClicks)
  }

  @Test
  fun `inline mic renders and autofills admin dashboard fields`() {
    var adminMicClicks = 0

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        AdminDashboardScreen(
          isArabic = true,
          state = AdminDashboardUiState(isLoading = false, isVerifiedAdmin = true),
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
          externalInviteEmail = "admin@mamo.org",
          externalAnnouncementBody = "رمضان مبارك",
          onVoiceMicClick = { adminMicClicks++ }
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("inline_voice_mic_admin").assertIsDisplayed().performClick()
    assertEquals(1, adminMicClicks)

    composeRule.onNodeWithTag("admin_tab_2").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("admin_invite_email_input"))
    composeRule.onNodeWithTag("admin_invite_email_input").assertTextContains("admin@mamo.org")

    composeRule.onNodeWithTag("admin_tab_4").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("admin_announcement_body_input"))
    composeRule.onNodeWithTag("admin_announcement_body_input").assertTextContains("رمضان مبارك")
  }

  @Test
  fun `local asr router normalizes loud rms smoothly rescues partials and retries offline errors`() {
    val router = LocalAsrRouter(context)

    // 1. Intent building preserves calling package & switches off EXTRA_PREFER_OFFLINE on fallback retry
    val offlineIntent = router.buildRecognizerIntent("ar-SA", preferOffline = true, VoiceAsrQualityPreset.BALANCED)
    assertEquals(context.packageName, offlineIntent.getStringExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE))
    assertEquals("ar-SA", offlineIntent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE))
    assertTrue(offlineIntent.getBooleanExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false))

    val fallbackIntent = router.buildRecognizerIntent("ar", preferOffline = false, VoiceAsrQualityPreset.ACCURATE)
    assertEquals("ar", fallbackIntent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE))
    assertFalse(fallbackIntent.getBooleanExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false))

    // 2. Loud RMS dB values stay smooth and do not clamp at 1.0 under typical speech
    val midSpeechRms = LocalAsrRouter.normalizeRmsDb(6f)
    assertTrue(midSpeechRms in 0.4f..0.7f)
    val nanRms = LocalAsrRouter.normalizeRmsDb(Float.NaN)
    assertTrue(nanRms in 0.05f..0.2f)

    // 3. Partial transcript rescue saves speech if onError(ERROR_NO_MATCH) fires right after partial
    val rescued = LocalAsrRouter.resolveBestTranscript(
      accumulated = emptyList(),
      latestPartial = "افتح سورة الكهف",
      finalPiece = ""
    )
    assertEquals("افتح سورة الكهف", rescued)
    assertTrue(LocalAsrRouter.isTranscriptRescuableError(SpeechRecognizer.ERROR_NO_MATCH))
    assertTrue(LocalAsrRouter.isTranscriptRescuableError(SpeechRecognizer.ERROR_SPEECH_TIMEOUT))

    // 4. Retry policy escalates across offline-pack & audio/busy errors
    assertTrue(LocalAsrRouter.shouldRetryNextAttempt(error = 12, attemptIndex = 0))
    assertTrue(LocalAsrRouter.shouldRetryNextAttempt(error = 13, attemptIndex = 1))
    assertTrue(LocalAsrRouter.shouldRetryNextAttempt(error = SpeechRecognizer.ERROR_AUDIO, attemptIndex = 0))
    assertFalse(LocalAsrRouter.shouldRetryNextAttempt(error = SpeechRecognizer.ERROR_AUDIO, attemptIndex = 1))
    assertFalse(LocalAsrRouter.shouldRetryNextAttempt(error = 12, attemptIndex = 2))
  }

  @Test
  fun `voice sheet shows offline vosk download banner when strict offline enabled and system dialog only when allowed`() {
    var systemDialogTapped = false
    var downloadVoskTapped = false

    // Strong Quran recitation volume boost is auto-enabled by default while voice TTS stays clear
    assertTrue(LocalAppSettings().highVolumeBoostEnabled)
    assertTrue(LocalAppSettings().audioBoostGainMb >= 1400)
    assertTrue(AudioPlayerUiState().highVolumeBoostEnabled)
    assertTrue(AudioPlayerUiState().audioBoostGainMb >= 1400)
    assertTrue(ArabicTtsManager.DEFAULT_TTS_RELATIVE_VOLUME < 0.85f)
    assertTrue(LocalAppSettings().voiceStrictOfflineOnly)

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        OfflineVoiceAssistantSheet(
          isArabic = true,
          uiState = VoiceUiState(
            isSheetVisible = true,
            phase = VoiceAssistantPhase.ERROR,
            activeAsrEngineMode = OfflineAsrEngineMode.OFFLINE_PACK_NEEDED,
            strictOfflineOnly = false,
            errorMessage = "لم يتم التقاط كلام واضح؛ يمكنك استخدام نافذة الصوت بالنظام.",
            suggestSystemVoiceDialog = true
          ),
          onDismiss = {},
          onOrbTap = {},
          onStopAll = {},
          onRetryLast = {},
          onSpeakReply = {},
          onClearConversation = {},
          onSubmitCommandText = {},
          onConfirmAction = {},
          onCancelAction = {},
          onDownloadModel = {},
          onActivateModel = {},
          onDeleteModel = {},
          onCancelDownload = {},
          onUpdateAutoSpeak = {},
          onUpdateSpeechRate = {},
          onUpdateQualityPreset = {},
          onUpdateSaveRecordings = {},
          onClearLogs = {},
          onLaunchSystemVoiceDialog = { systemDialogTapped = true },
          onDownloadRecommendedVosk = { downloadVoskTapped = true }
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("voice_offline_setup_banner").assertIsDisplayed()
    composeRule.onNodeWithTag("voice_quick_download_vosk_button").performClick()
    composeRule.onNodeWithTag("voice_system_dialog_button").assertIsDisplayed().performClick()
    assertTrue(downloadVoskTapped)
    assertTrue(systemDialogTapped)
  }

  @Test
  fun `offline asr attempt plan vosk json parsing pcm rms and safe zip extraction work without internet`() {
    // 1. Strict offline attempt plan MUST never include online fallback (preferOffline == false)
    val strictPlan = LocalAsrRouter.buildAttemptPlan(
      strictOfflineOnly = true,
      installedArabicLocale = "ar-EG",
      preferOnDeviceApi = true
    )
    assertTrue(strictPlan.isNotEmpty())
    assertTrue(strictPlan.all { it.preferOffline })
    assertEquals("ar-EG", strictPlan.first().localeTag)
    assertTrue(strictPlan.first().useOnDeviceEngine)

    val relaxedPlan = LocalAsrRouter.buildAttemptPlan(
      strictOfflineOnly = false,
      installedArabicLocale = null,
      preferOnDeviceApi = false
    )
    assertTrue(relaxedPlan.any { !it.preferOffline })

    // 2. Vosk partial & final JSON parsing
    assertEquals("افتح سورة", LocalAsrRouter.parseVoskPartialText("""{"partial": "افتح سورة"}"""))
    assertEquals("افتح سورة الكهف", LocalAsrRouter.parseVoskResultText("""{"text": "افتح سورة الكهف"}"""))
    assertEquals("", LocalAsrRouter.parseVoskResultText("malformed"))

    // 3. 16-bit PCM RMS stays smoothly bounded across quiet & loud frames
    val quietPcm = ShortArray(256) { 200 }
    val loudPcm = ShortArray(256) { 18_000 }
    val quietRms = LocalAsrRouter.computePcmRmsNormalized(quietPcm, quietPcm.size)
    val loudRms = LocalAsrRouter.computePcmRmsNormalized(loudPcm, loudPcm.size)
    assertTrue(quietRms in 0.05f..0.2f)
    assertTrue(loudRms > quietRms && loudRms <= 1f)

    // 4. Safe ZIP extraction resolves nested Vosk dir and rejects Zip-Slip traversal
    val workDir = File(context.cacheDir, "vosk_zip_test").apply {
      deleteRecursively()
      mkdirs()
    }
    val validZip = File(workDir, "valid_vosk.zip")
    ZipOutputStream(FileOutputStream(validZip)).use { zos ->
      zos.putNextEntry(ZipEntry("vosk-model-ar/am/final.mdl"))
      zos.write(ByteArray(2048) { 7 })
      zos.closeEntry()
      zos.putNextEntry(ZipEntry("vosk-model-ar/conf/mfcc.conf"))
      zos.write("--sample-frequency=16000".toByteArray())
      zos.closeEntry()
    }
    val extractDest = File(workDir, "extracted").apply { mkdirs() }
    ModelStorageManager.extractZipSafely(validZip, extractDest)
    val resolved = ModelStorageManager.resolveVoskModelDir(extractDest)
    assertNotNull(resolved)
    assertEquals("vosk-model-ar", resolved!!.name)

    val evilZip = File(workDir, "evil.zip")
    ZipOutputStream(FileOutputStream(evilZip)).use { zos ->
      zos.putNextEntry(ZipEntry("../../outside_escape.txt"))
      zos.write("escape".toByteArray())
      zos.closeEntry()
    }
    var traversalBlocked = false
    try {
      ModelStorageManager.extractZipSafely(evilZip, File(workDir, "evil_dest").apply { mkdirs() })
    } catch (_: IllegalArgumentException) {
      traversalBlocked = true
    }
    assertTrue("Zip-Slip traversal entry must be rejected", traversalBlocked)
    workDir.deleteRecursively()
  }

  private class FakeVoiceActionBridge(
    private val isAdmin: () -> Boolean,
    private val onReset: () -> Unit,
    private val onPublishAnnouncement: (String, String) -> Unit,
    private val onFieldUpdate: suspend (ScreenFieldUpdateEvent) -> Unit
  ) : VoiceActionBridge {
    override fun navigateToScreen(screen: VoiceScreenContext) = Unit
    override fun openSurah(surahNumber: Int) = Unit
    override fun openQuranPage(pageNumber: Int) = Unit
    override fun searchQuran(query: String) = Unit
    override fun toggleQuranBookmark(surahNumber: Int, ayahNumber: Int) = Unit
    override fun turnMushafPage(direction: String): Int? = 2
    override fun playQuranRecitation(surahNumber: Int, reciterNameHint: String?) = Unit
    override fun controlAudioPlayback(action: String): String = "ok"
    override fun switchReciter(reciterNameHint: String): String = reciterNameHint
    override fun downloadSurahAudio(surahNumber: Int, reciterNameHint: String?): String = "ok"
    override fun currentPrayerState(): PrayerQiblaUiState = PrayerQiblaUiState()
    override fun changePrayerCity(cityName: String): Boolean = true
    override fun toggleAdhanAlerts(enabled: Boolean, prayerKey: String?) = Unit
    override fun openAdhkarCategory(categoryId: String) = Unit
    override fun incrementTasbeeh(delta: Int): Long = delta.toLong()
    override fun decrementTasbeeh(delta: Int): Long = 0L
    override fun resetTasbeeh() = onReset()
    override fun setCounterGoal(goal: Int) = Unit
    override fun selectHadithCollection(collectionId: String) = Unit
    override fun searchHadith(query: String) = Unit
    override fun openIslamicSection(section: String) = Unit
    override fun toggleTheme(mode: String) = Unit
    override fun toggleLanguage(lang: String) = Unit
    override fun redeemProCode(code: String) = Unit
    override fun restoreProEntitlement() = Unit
    override fun currentDailyInspiration(): DailyInspirationSnapshot = DailyInspirationSnapshot()
    override fun isVerifiedAdmin(): Boolean = isAdmin()
    override fun refreshAdminDashboard() = Unit
    override fun publishAdminAnnouncement(title: String, body: String) = onPublishAnnouncement(title, body)
    override suspend fun emitFieldUpdate(event: ScreenFieldUpdateEvent) = onFieldUpdate(event)
  }
}
