package com.example

import com.example.data.remote.AiMessagePayload
import com.example.data.repository.AiChatFailure
import com.example.data.repository.MamoAiRepository
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.AbstractExecutorService
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MamoAiGroqRepositoryTest {

  private fun directClient(interceptor: okhttp3.Interceptor): OkHttpClient {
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

  @Test
  fun `blank question is blocked before any network call`() = runTest {
    var intercepted = false
    val client = directClient { chain ->
      intercepted = true
      chain.proceed(chain.request())
    }

    val repo = MamoAiRepository(
      client = client,
      endpointUrl = "https://bajaj.ghifaramamo.workers.dev/chat"
    )

    var failure: Throwable? = null
    try {
      repo.streamAnswer("   ").toList()
    } catch (e: Throwable) {
      failure = e
    }

    assertFalse(intercepted)
    assertTrue(failure is AiChatFailure.EmptyMessage)
  }

  @Test
  fun `cloudflare proxy sends messages only without API key or Firebase headers`() = runTest {
    var capturedUrl = ""
    var capturedAuthHeader: String? = "unexpected"
    var capturedBody = ""

    val jsonPayload = """
      {"choices":[{"message":{"role":"assistant","content":"آية الكرسي أعظم آية في القرآن."}}]}
    """.trimIndent()

    val client = directClient { chain ->
      val req = chain.request()
      capturedUrl = req.url.toString()
      capturedAuthHeader = req.header("Authorization")
      val buf = Buffer()
      req.body?.writeTo(buf)
      capturedBody = buf.readUtf8()
      Response.Builder()
        .request(req)
        .protocol(Protocol.HTTP_1_1)
        .code(200)
        .message("OK")
        .addHeader("Content-Type", "application/json")
        .body(jsonPayload.toResponseBody("application/json".toMediaType()))
        .build()
    }

    val repo = MamoAiRepository(
      client = client,
      endpointUrl = "https://bajaj.ghifaramamo.workers.dev/chat"
    )

    val payload = repo.buildRequestPayload(
      question = "ما هي أعظم آية؟",
      history = listOf(AiMessagePayload(role = "user", content = "السلام عليكم"))
    )
    assertFalse(payload.has("model"))
    assertEquals(2, payload.getJSONArray("messages").length())
    assertEquals("ما هي أعظم آية؟", payload.getJSONArray("messages").getJSONObject(1).getString("content"))

    val emissions = repo.streamAnswer("ما هي أعظم آية؟").toList()

    assertEquals("https://bajaj.ghifaramamo.workers.dev/chat", capturedUrl)
    assertEquals(null, capturedAuthHeader)
    assertTrue(capturedBody.contains("\"messages\""))
    assertFalse(capturedBody.contains("\"model\""))
    assertEquals(listOf("آية الكرسي أعظم آية في القرآن."), emissions)
  }
}
