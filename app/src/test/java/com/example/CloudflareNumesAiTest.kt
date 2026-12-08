package com.example

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MamoDatabase
import com.example.data.remote.AiMessagePayload
import com.example.data.repository.AIRepository
import com.example.data.repository.AiChatFailure
import com.example.ui.screens.MamoAiScreen
import com.example.ui.theme.MamoIslamTheme
import com.example.ui.viewmodel.MamoAiViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.AbstractExecutorService
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CloudflareNumesAiTest {

  private fun directClient(interceptor: Interceptor): OkHttpClient {
    val directExecutorService = object : AbstractExecutorService() {
      override fun execute(command: Runnable) = command.run()
      override fun shutdown() = Unit
      override fun shutdownNow(): MutableList<Runnable> = mutableListOf()
      override fun isShutdown(): Boolean = false
      override fun isTerminated(): Boolean = false
      override fun awaitTermination(timeout: Long, unit: TimeUnit): Boolean = true
    }
    return OkHttpClient.Builder()
      .dispatcher(okhttp3.Dispatcher(directExecutorService))
      .addInterceptor(interceptor)
      .build()
  }

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var db: MamoDatabase
  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    val directExecutor = java.util.concurrent.Executor { it.run() }
    db = Room.inMemoryDatabaseBuilder(context, MamoDatabase::class.java)
      .allowMainThreadQueries()
      .setQueryExecutor(directExecutor)
      .setTransactionExecutor(directExecutor)
      .build()
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `1_send Arabic message to Cloudflare worker and extract choices_0_message_content without API keys`() = runTest {
    var capturedUrl = ""
    var capturedMethod = ""
    var capturedBody = ""
    var capturedAuthHeader: String? = "unexpected"
    var capturedContentType = ""

    val client = directClient { chain ->
        val req = chain.request()
        capturedUrl = req.url.toString()
        capturedMethod = req.method
        capturedAuthHeader = req.header("Authorization")
        capturedContentType = req.body?.contentType()?.toString().orEmpty()
        val buf = Buffer()
        req.body?.writeTo(buf)
        capturedBody = buf.readUtf8()

        val responseJson = """
          {
            "choices": [
              {
                "message": {
                  "role": "assistant",
                  "content": "مرحبا بك"
                }
              }
            ]
          }
        """.trimIndent()

        Response.Builder()
          .request(req)
          .protocol(Protocol.HTTP_1_1)
          .code(200)
          .message("OK")
          .addHeader("Content-Type", "application/json")
          .body(responseJson.toResponseBody("application/json".toMediaType()))
          .build()
      }

    val repo = AIRepository.fromOkHttp(
      okHttpClient = client,
      endpointUrl = "https://bajaj.ghifaramamo.workers.dev/chat",
      chatDao = db.aiChatDao()
    )

    val result = repo.sendMessage("مرحبا")
    assertTrue(result.isSuccess)
    assertEquals("مرحبا بك", result.getOrNull())
    assertEquals("https://bajaj.ghifaramamo.workers.dev/chat", capturedUrl)
    assertEquals("POST", capturedMethod)
    assertTrue(capturedContentType.contains("application/json"))
    assertEquals(null, capturedAuthHeader)

    val sentJson = JSONObject(capturedBody)
    assertFalse(sentJson.has("model"))
    val messages = sentJson.getJSONArray("messages")
    assertEquals(1, messages.length())
    assertEquals("user", messages.getJSONObject(0).getString("role"))
    assertEquals("مرحبا", messages.getJSONObject(0).getString("content"))
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun `2_continue conversation sends prior context and persists chat history in Room`() = runTest {
    val testDispatcher = StandardTestDispatcher(testScheduler)
    Dispatchers.setMain(testDispatcher)
    try {
      val capturedBodies = mutableListOf<String>()
      val callCount = AtomicInteger(0)

      val client = directClient { chain ->
          val req = chain.request()
          val buf = Buffer()
          req.body?.writeTo(buf)
          capturedBodies += buf.readUtf8()
          val idx = callCount.incrementAndGet()
          val replyText = if (idx == 1) "مرحبا بك في سكينة" else "الصدقة تطفئ الخطيئة كما يطفئ الماء النار."
          val json = """
            {"choices":[{"message":{"role":"assistant","content":"$replyText"}}]}
          """.trimIndent()
          Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(json.toResponseBody("application/json".toMediaType()))
            .build()
        }

      val repo = AIRepository.fromOkHttp(
        okHttpClient = client,
        endpointUrl = "https://bajaj.ghifaramamo.workers.dev/chat",
        chatDao = db.aiChatDao(),
        ioDispatcher = testDispatcher
      )

      val vm = MamoAiViewModel(aiRepo = repo)
      advanceUntilIdle()

      // Blank input must be ignored
      vm.sendQuestion("   \n  ")
      advanceUntilIdle()
      assertEquals(0, capturedBodies.size)

      // Turn 1
      vm.sendQuestion("مرحبا")
      advanceUntilIdle()
      assertEquals(1, capturedBodies.size)

      // Turn 2 with prior context
      vm.sendQuestion("ما فضل الصدقة؟")
      advanceUntilIdle()
      assertEquals(2, capturedBodies.size)

      val secondPayload = JSONObject(capturedBodies[1]).getJSONArray("messages")
      assertEquals(3, secondPayload.length())
      assertEquals("user", secondPayload.getJSONObject(0).getString("role"))
      assertEquals("مرحبا", secondPayload.getJSONObject(0).getString("content"))
      assertEquals("assistant", secondPayload.getJSONObject(1).getString("role"))
      assertEquals("مرحبا بك في سكينة", secondPayload.getJSONObject(1).getString("content"))
      assertEquals("user", secondPayload.getJSONObject(2).getString("role"))
      assertEquals("ما فضل الصدقة؟", secondPayload.getJSONObject(2).getString("content"))

      // Verify persisted across fresh ViewModel instance via Room
      val restoredVm = MamoAiViewModel(aiRepo = repo)
      advanceUntilIdle()
      val restoredTexts = restoredVm.uiState.value.messages.map { it.text }
      assertTrue(restoredTexts.contains("مرحبا"))
      assertTrue(restoredTexts.contains("مرحبا بك في سكينة"))
      assertTrue(restoredTexts.contains("ما فضل الصدقة؟"))
      assertTrue(restoredTexts.contains("الصدقة تطفئ الخطيئة كما يطفئ الماء النار."))
    } finally {
      Dispatchers.resetMain()
    }
  }

  @Test
  fun `3_handles no internet and timeout cleanly`() = runTest {
    val offlineClient = directClient { _ -> throw UnknownHostException("Unable to resolve host") }
    val offlineRepo = AIRepository.fromOkHttp(
      okHttpClient = offlineClient,
      endpointUrl = "https://bajaj.ghifaramamo.workers.dev/chat"
    )
    val offlineResult = offlineRepo.sendMessage("السلام عليكم")
    assertTrue(offlineResult.isFailure)
    assertTrue(offlineResult.exceptionOrNull() is AiChatFailure.NoInternet)

    val timeoutClient = directClient { _ -> throw SocketTimeoutException("timeout") }
    val timeoutRepo = AIRepository.fromOkHttp(
      okHttpClient = timeoutClient,
      endpointUrl = "https://bajaj.ghifaramamo.workers.dev/chat"
    )
    val timeoutResult = timeoutRepo.sendMessage("السلام عليكم")
    assertTrue(timeoutResult.isFailure)
    assertTrue(timeoutResult.exceptionOrNull() is AiChatFailure.Timeout)
  }

  @Test
  fun `4_handles malformed or empty API response safely`() = runTest {
    val payloads = listOf(
      "{not-valid-json",
      """{"choices":[]}""",
      """{"choices":[{"message":{"role":"assistant","content":"   "}}]}"""
    )

    for (badBody in payloads) {
      val client = directClient { chain ->
          Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(badBody.toResponseBody("application/json".toMediaType()))
            .build()
        }

      val repo = AIRepository.fromOkHttp(
        okHttpClient = client,
        endpointUrl = "https://bajaj.ghifaramamo.workers.dev/chat"
      )
      val result = repo.sendMessage("سؤال")
      assertTrue("Expected failure for body: $badBody", result.isFailure)
      assertTrue(result.exceptionOrNull() is AiChatFailure.InvalidResponse)
    }
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun `5_handles HTTP 429 and 500 with Error bubble and working Retry flow in UI`() = runTest {
    val testDispatcher = StandardTestDispatcher(testScheduler)
    Dispatchers.setMain(testDispatcher)
    try {
      val attempt = AtomicInteger(0)
      val client = directClient { chain ->
          val current = attempt.incrementAndGet()
          when (current) {
            1 -> Response.Builder()
              .request(chain.request())
              .protocol(Protocol.HTTP_1_1)
              .code(429)
              .message("Too Many Requests")
              .body("""{"error":{"code":"RATE_LIMITED"}}""".toResponseBody("application/json".toMediaType()))
              .build()
            2 -> Response.Builder()
              .request(chain.request())
              .protocol(Protocol.HTTP_1_1)
              .code(500)
              .message("Internal Server Error")
              .body("""{"error":{"code":"SERVER_ERROR"}}""".toResponseBody("application/json".toMediaType()))
              .build()
            else -> Response.Builder()
              .request(chain.request())
              .protocol(Protocol.HTTP_1_1)
              .code(200)
              .message("OK")
              .body("""{"choices":[{"message":{"role":"assistant","content":"الذكر يطمئن القلوب."}}]}""".toResponseBody("application/json".toMediaType()))
              .build()
          }
        }

      val repo = AIRepository.fromOkHttp(
        okHttpClient = client,
        endpointUrl = "https://bajaj.ghifaramamo.workers.dev/chat",
        chatDao = db.aiChatDao(),
        ioDispatcher = testDispatcher
      )

      // Direct repo checks for 429 and 500
      val r429 = repo.sendMessage("اذكر لي فضائل الذكر", listOf(AiMessagePayload("user", "مرحبا")))
      assertTrue(
        "Expected RateLimited but got ${r429.exceptionOrNull()?.javaClass?.name}: ${r429.exceptionOrNull()?.message}",
        r429.exceptionOrNull() is AiChatFailure.RateLimited
      )

      val r500 = repo.sendMessage("اذكر لي فضائل الذكر")
      assertTrue(
        "Expected ServerError but got ${r500.exceptionOrNull()?.javaClass?.name}: ${r500.exceptionOrNull()?.message}",
        r500.exceptionOrNull() is AiChatFailure.ServerError
      )
      assertEquals(500, (r500.exceptionOrNull() as AiChatFailure.ServerError).statusCode)

      // Reset attempt to fail first with 429 then recover on Retry button click in Compose UI
      attempt.set(0)
      val vm = MamoAiViewModel(aiRepo = repo)
      advanceUntilIdle()

      vm.sendQuestion("ما فضل الذكر؟")
      advanceUntilIdle()
      val errMsg = vm.uiState.value.messages.last()
      assertTrue(errMsg.isError)
      assertEquals("ما فضل الذكر؟", errMsg.retryQuestion)

      composeRule.setContent {
        val liveState by vm.uiState.collectAsState()
        MamoIslamTheme {
          MamoAiScreen(
            isArabic = true,
            state = liveState,
            onSendQuestion = { vm.sendQuestion(it) },
            onRetryQuestion = { vm.retryMessage(it) }
          )
        }
      }
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("mamo_ai_retry_button").assertIsDisplayed().performClick()
      advanceUntilIdle()
      composeRule.waitForIdle()

      // 2nd attempt returned 500 -> still error, retry once more -> 3rd attempt returns 200
      assertTrue(vm.uiState.value.messages.last().isError)
      vm.retryMessage(vm.uiState.value.messages.last().id)
      advanceUntilIdle()

      val finalMsg = vm.uiState.value.messages.last()
      assertFalse(finalMsg.isError)
      assertEquals("الذكر يطمئن القلوب.", finalMsg.text)
    } finally {
      Dispatchers.resetMain()
    }
  }

  @Test
  fun `6_BuildConfig and Android resources contain no Numes API key or static secret`() {
    assertEquals("https://bajaj.ghifaramamo.workers.dev/chat", BuildConfig.SAKINA_AI_CHAT_URL)
    assertEquals("https://bajaj.ghifaramamo.workers.dev/chat", BuildConfig.MAMO_AI_PROXY_URL)

    val buildConfigFields = BuildConfig::class.java.declaredFields.map { it.name to runCatching { it.get(null)?.toString().orEmpty() }.getOrDefault("") }
    for ((name, value) in buildConfigFields) {
      assertFalse("BuildConfig must not contain NUMES key field: $name", name.contains("NUMES", ignoreCase = true))
      assertFalse("BuildConfig must not contain GROQ key field: $name", name.contains("GROQ", ignoreCase = true))
      assertFalse("BuildConfig must not contain secret key field: $name", name.contains("API_KEY", ignoreCase = true))
      assertFalse("BuildConfig value must not embed secret key: $name", value.contains("sk-or-") || value.contains("gsk_"))
      assertFalse("BuildConfig value must not point to legacy Firebase mamoAiChat: $name", value.contains("mamoAiChat"))
    }

    val appName = context.getString(R.string.app_name)
    assertEquals("نور ورحمة", appName)
    assertNotNull(BuildConfig.APPLICATION_ID)
    assertEquals("com.aistudio.mamoislam.k7m2nq", BuildConfig.APPLICATION_ID)
  }

  @Test
  fun `migration 5 to 6 adds ai_chat_messages table without losing existing Room data`() {
    val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
      .name(null)
      .callback(object : SupportSQLiteOpenHelper.Callback(5) {
        override fun onCreate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS cached_surahs (" +
              "number INTEGER NOT NULL PRIMARY KEY, nameAr TEXT NOT NULL, " +
              "nameEn TEXT NOT NULL, revelationTypeAr TEXT NOT NULL, ayahCount INTEGER NOT NULL)"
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
    MamoDatabase.MIGRATION_5_6.migrate(sqliteDb)

    sqliteDb.query("SELECT COUNT(*) FROM cached_surahs").use { c ->
      assertTrue(c.moveToFirst())
      assertEquals(1, c.getInt(0))
    }

    sqliteDb.execSQL(
      "INSERT INTO ai_chat_messages (id, role, content, isError, retryQuestion, createdAtMillis) " +
        "VALUES ('m1', 'user', 'مرحبا', 0, NULL, 1000)"
    )
    sqliteDb.query("SELECT content FROM ai_chat_messages WHERE id = 'm1'").use { c ->
      assertTrue(c.moveToFirst())
      assertEquals("مرحبا", c.getString(0))
    }
    sqliteDb.close()
  }

  @Test
  fun `7_recovers automatically when finish_reason is length with null content and reasoning`() = runTest {
    val calls = AtomicInteger(0)
    val capturedRequests = mutableListOf<String>()

    val client = directClient { chain ->
      val req = chain.request()
      val buf = Buffer()
      req.body?.writeTo(buf)
      capturedRequests += buf.readUtf8()
      val n = calls.incrementAndGet()
      val body = if (n == 1) {
        """
        {
          "choices": [
            {
              "finish_reason": "length",
              "index": 0,
              "message": {
                "content": null,
                "reasoning": "We need answer Arabic in 4 lines..."
              }
            }
          ]
        }
        """.trimIndent()
      } else {
        """
        {
          "choices": [
            {
              "finish_reason": "stop",
              "index": 0,
              "message": {
                "role": "assistant",
                "content": "فضل آية الكرسي أنها أعظم آية في كتاب الله (صحيح مسلم 810)."
              }
            }
          ]
        }
        """.trimIndent()
      }
      Response.Builder()
        .request(req)
        .protocol(Protocol.HTTP_1_1)
        .code(200)
        .message("OK")
        .addHeader("Content-Type", "application/json")
        .body(body.toResponseBody("application/json".toMediaType()))
        .build()
    }

    val repo = AIRepository.fromOkHttp(
      okHttpClient = client,
      endpointUrl = "https://bajaj.ghifaramamo.workers.dev/chat"
    )
    val result = repo.sendMessage("ما فضل آية الكرسي ومصادرها الصحيحة؟")
    assertTrue(result.isSuccess)
    assertEquals("فضل آية الكرسي أنها أعظم آية في كتاب الله (صحيح مسلم 810).", result.getOrNull())
    assertEquals(2, calls.get())
    assertTrue(capturedRequests[1].contains("بإيجاز"))
  }

  @Test
  fun `8_handles numeric 429 error code in JSON and SSE stream without JsonDataException`() = runTest {
    val numericErrClient = directClient { chain ->
      Response.Builder()
        .request(chain.request())
        .protocol(Protocol.HTTP_1_1)
        .code(200)
        .message("OK")
        .addHeader("Content-Type", "application/json")
        .body("""{"error":{"code":429,"message":"provider capacity is exhausted"}}""".toResponseBody("application/json".toMediaType()))
        .build()
    }
    val errRepo = AIRepository.fromOkHttp(okHttpClient = numericErrClient)
    val errRes = errRepo.sendMessage("السلام عليكم")
    assertTrue(errRes.exceptionOrNull() is AiChatFailure.RateLimited)

    val sseBody = """
      data: {"choices":[{"delta":{"content":"وعليكم "}}]}
      data: {"choices":[{"delta":{"content":"السلام"}}]}
      data: [DONE]
    """.trimIndent()
    val sseClient = directClient { chain ->
      Response.Builder()
        .request(chain.request())
        .protocol(Protocol.HTTP_1_1)
        .code(200)
        .message("OK")
        .addHeader("Content-Type", "text/event-stream")
        .body(sseBody.toResponseBody("text/event-stream".toMediaType()))
        .build()
    }
    val sseRepo = AIRepository.fromOkHttp(okHttpClient = sseClient)
    val sseRes = sseRepo.sendMessage("السلام عليكم")
    assertTrue(sseRes.isSuccess)
    assertEquals("وعليكم السلام", sseRes.getOrNull())
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun `9_guest mode without Google sign-in can use AI and default client timeout supports slow reasoning`() = runTest {
    val defaultClient = com.example.data.remote.NumesCloudflareClient.defaultOkHttpClient
    assertTrue(defaultClient.readTimeoutMillis >= 120_000)
    assertTrue(defaultClient.callTimeoutMillis >= 120_000)

    val guestState = com.example.ui.viewmodel.MainUiState()
    assertEquals(null, guestState.currentUser)
    assertTrue(guestState.isGuestMode)
    assertFalse(guestState.showAuthScreen)
    assertTrue(guestState.allowGuestEntry)
    assertFalse(guestState.requiresApprovalGate)

    val testDispatcher = StandardTestDispatcher(testScheduler)
    Dispatchers.setMain(testDispatcher)
    try {
      var authHeaderInGuest: String? = "unexpected"
      val client = directClient { chain ->
        authHeaderInGuest = chain.request().header("Authorization")
        Response.Builder()
          .request(chain.request())
          .protocol(Protocol.HTTP_1_1)
          .code(200)
          .message("OK")
          .addHeader("Content-Type", "application/json")
          .body("""{"choices":[{"message":{"role":"assistant","content":"يعمل الذكاء الاصطناعي في وضع الضيف بنجاح."}}]}""".toResponseBody("application/json".toMediaType()))
          .build()
      }
      val repo = AIRepository.fromOkHttp(
        okHttpClient = client,
        chatDao = db.aiChatDao(),
        ioDispatcher = testDispatcher
      )
      val vm = MamoAiViewModel(aiRepo = repo)
      advanceUntilIdle()
      vm.sendQuestion("ما فضل آية الكرسي باختصار؟")
      advanceUntilIdle()

      assertEquals(null, authHeaderInGuest)
      val last = vm.uiState.value.messages.last()
      assertFalse(last.isError)
      assertEquals("يعمل الذكاء الاصطناعي في وضع الضيف بنجاح.", last.text)
    } finally {
      Dispatchers.resetMain()
    }
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun `10_server health check, 503 missing key, 401 mismatch, transient EOF retry, and health UI work cleanly`() = runTest {
    val testDispatcher = StandardTestDispatcher(testScheduler)
    Dispatchers.setMain(testDispatcher)
    try {
      // 1. Transient EOFException recovers automatically on retry
      val eofCalls = AtomicInteger(0)
      val eofClient = directClient { chain ->
        if (eofCalls.incrementAndGet() == 1) {
          throw java.io.EOFException("Unexpected end of stream")
        }
        Response.Builder()
          .request(chain.request())
          .protocol(Protocol.HTTP_1_1)
          .code(200)
          .message("OK")
          .body("""{"choices":[{"message":{"role":"assistant","content":"تمت استعادة الاتصال تلقائياً."}}]}""".toResponseBody("application/json".toMediaType()))
          .build()
      }
      val eofRepo = AIRepository.fromOkHttp(okHttpClient = eofClient, ioDispatcher = testDispatcher)
      val eofRes = eofRepo.sendMessage("السلام عليكم")
      assertTrue(eofRes.isSuccess)
      assertEquals(2, eofCalls.get())

      // 2. 503 -> ServiceUnconfigured & 401 -> EndpointMismatch
      val unconfiguredRepo = AIRepository.fromOkHttp(
        okHttpClient = directClient { chain ->
          Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(503)
            .message("Service Unavailable")
            .body("""{"error":{"code":"SERVICE_UNCONFIGURED"}}""".toResponseBody("application/json".toMediaType()))
            .build()
        },
        ioDispatcher = testDispatcher
      )
      assertTrue(unconfiguredRepo.sendMessage("سؤال").exceptionOrNull() is AiChatFailure.ServiceUnconfigured)
      assertTrue(unconfiguredRepo.checkServerHealth() is com.example.data.repository.WorkerHealthStatus.MissingApiKey)

      val outdatedRepo = AIRepository.fromOkHttp(
        okHttpClient = directClient { chain ->
          Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(401)
            .message("Unauthorized")
            .body("""{"error":"Authentication required"}""".toResponseBody("application/json".toMediaType()))
            .build()
        },
        ioDispatcher = testDispatcher
      )
      assertTrue(outdatedRepo.sendMessage("سؤال").exceptionOrNull() is AiChatFailure.EndpointMismatch)
      assertTrue(outdatedRepo.checkServerHealth() is com.example.data.repository.WorkerHealthStatus.OutdatedOrAuthRequired)

      // 3. Healthy /health + MamoAiScreen UI check button
      var capturedHealthUrl = ""
      val healthyClient = directClient { chain ->
        capturedHealthUrl = chain.request().url.toString()
        Response.Builder()
          .request(chain.request())
          .protocol(Protocol.HTTP_1_1)
          .code(200)
          .message("OK")
          .body("""{"ok":true,"configured":true,"model":"deepseek/deepseek-v4.1-flash"}""".toResponseBody("application/json".toMediaType()))
          .build()
      }
      val healthyRepo = AIRepository.fromOkHttp(
        okHttpClient = healthyClient,
        endpointUrl = "https://bajaj.ghifaramamo.workers.dev/chat",
        chatDao = db.aiChatDao(),
        ioDispatcher = testDispatcher
      )
      val vm = MamoAiViewModel(aiRepo = healthyRepo)
      advanceUntilIdle()

      composeRule.setContent {
        val liveState by vm.uiState.collectAsState()
        MamoIslamTheme {
          MamoAiScreen(
            isArabic = true,
            state = liveState,
            onSendQuestion = { vm.sendQuestion(it) },
            onRetryQuestion = { vm.retryMessage(it) },
            onCheckServerHealth = { vm.checkServerHealth() }
          )
        }
      }
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("mamo_ai_health_check_button").assertIsDisplayed().performClick()
      advanceUntilIdle()
      composeRule.waitForIdle()

      assertEquals("https://bajaj.ghifaramamo.workers.dev/health", capturedHealthUrl)
      composeRule.onNodeWithTag("mamo_ai_health_status_badge").assertIsDisplayed()
      assertTrue(vm.uiState.value.serverHealth is com.example.ui.viewmodel.ServerHealthBannerState.Online)
    } finally {
      Dispatchers.resetMain()
    }
  }
}
