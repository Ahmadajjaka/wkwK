package com.example

import com.example.data.repository.BackendAuthHeaders
import com.example.data.repository.GroqChatMessage
import com.example.data.repository.MamoAiRepository
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MamoAiGroqRepositoryTest {

  @Test
  fun `missing both Auth and App Check tokens fails clearly before network call`() = runTest {
    var intercepted = false
    val client = OkHttpClient.Builder()
      .addInterceptor(Interceptor { chain ->
        intercepted = true
        chain.proceed(chain.request())
      })
      .build()

    val repo = MamoAiRepository(
      client = client,
      endpointUrl = "https://us-central1-gen-lang-client-0674523557.cloudfunctions.net/mamoAiChat",
      authHeaderProvider = { BackendAuthHeaders() }
    )

    var thrownMessage: String? = null
    try {
      repo.streamAnswer("ما فضل آية الكرسي؟").toList()
    } catch (e: IllegalStateException) {
      thrownMessage = e.message
    }

    assertFalse(intercepted)
    assertTrue(thrownMessage.orEmpty().contains("Google"))
  }

  @Test
  fun `backend proxy sends Firebase Auth plus App Check headers without any API key and streams SSE deltas`() = runTest {
    var capturedAuthHeader = ""
    var capturedAppCheckHeader = ""
    var capturedUrl = ""

    val ssePayload = """
      data: {"choices":[{"delta":{"content":"آية الكرسي "}}]}

      data: {"choices":[{"delta":{"content":"أعظم آية في القرآن."}}]}

      data: [DONE]
    """.trimIndent()

    val client = OkHttpClient.Builder()
      .addInterceptor(Interceptor { chain ->
        val req = chain.request()
        capturedUrl = req.url.toString()
        capturedAuthHeader = req.header("Authorization").orEmpty()
        capturedAppCheckHeader = req.header("X-Firebase-AppCheck").orEmpty()
        Response.Builder()
          .request(req)
          .protocol(Protocol.HTTP_1_1)
          .code(200)
          .message("OK")
          .addHeader("Content-Type", "text/event-stream")
          .body(ssePayload.toResponseBody("text/event-stream".toMediaType()))
          .build()
      })
      .build()

    val repo = MamoAiRepository(
      client = client,
      endpointUrl = "https://us-central1-gen-lang-client-0674523557.cloudfunctions.net/mamoAiChat",
      authHeaderProvider = {
        BackendAuthHeaders(
          firebaseIdToken = "firebase_id_tok_abc",
          appCheckToken = "app_check_tok_xyz"
        )
      }
    )

    val payload = repo.buildRequestPayload(
      question = "ما هي أعظم آية؟",
      history = listOf(GroqChatMessage(role = "user", content = "السلام عليكم"))
    )
    assertEquals("ما هي أعظم آية؟", payload.getString("question"))
    assertEquals(1, payload.getJSONArray("history").length())
    assertFalse(payload.has("model"))

    val emissions = repo.streamAnswer("ما هي أعظم آية؟").toList()

    assertTrue(capturedUrl.endsWith("/mamoAiChat"))
    assertEquals("Bearer firebase_id_tok_abc", capturedAuthHeader)
    assertEquals("app_check_tok_xyz", capturedAppCheckHeader)
    assertEquals(listOf("آية الكرسي ", "آية الكرسي أعظم آية في القرآن."), emissions)
  }
}
