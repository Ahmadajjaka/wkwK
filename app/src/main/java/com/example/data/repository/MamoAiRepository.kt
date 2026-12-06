package com.example.data.repository

import com.example.BuildConfig
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class GroqChatMessage(
  val role: String,
  val content: String
)

data class BackendAuthHeaders(
  val firebaseIdToken: String? = null,
  val appCheckToken: String? = null
)

class MamoAiRepository(
  private val client: OkHttpClient = defaultOkHttpClient,
  private val endpointUrl: String = BuildConfig.MAMO_AI_PROXY_URL,
  private val authHeaderProvider: suspend () -> BackendAuthHeaders = { fetchFirebaseAuthHeaders() }
) {

  fun streamAnswer(
    question: String,
    history: List<GroqChatMessage> = emptyList()
  ): Flow<String> = flow {
    val targetUrl = endpointUrl.trim()
    if (!targetUrl.startsWith("https://") && !targetUrl.startsWith("http://127.0.0.1") && !targetUrl.startsWith("http://10.0.2.2")) {
      throw IllegalStateException("عنوان الخادم الخلفي للمساعد الذكي غير صالح.")
    }

    val headers = authHeaderProvider()
    if (headers.firebaseIdToken.isNullOrBlank() && headers.appCheckToken.isNullOrBlank()) {
      throw IllegalStateException(
        "يرجى تسجيل الدخول بحساب Google أو التأكد من تفعيل التحقق الأمني للتطبيق للاتصال بالخادم الخلفي."
      )
    }

    val payloadJson = buildRequestPayload(question = question, history = history)
    val requestBuilder = Request.Builder()
      .url(targetUrl)
      .addHeader("Content-Type", "application/json")
      .addHeader("Accept", "text/event-stream")
      .post(payloadJson.toString().toRequestBody(JSON_MEDIA_TYPE))

    headers.firebaseIdToken?.takeIf { it.isNotBlank() }?.let { token ->
      requestBuilder.addHeader("Authorization", "Bearer $token")
    }
    headers.appCheckToken?.takeIf { it.isNotBlank() }?.let { appCheck ->
      requestBuilder.addHeader("X-Firebase-AppCheck", appCheck)
    }

    val request = requestBuilder.build()
    val accumulated = StringBuilder()

    withTimeout(60_000L) {
      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
          val errorBody = response.body?.string().orEmpty()
          throw IOException(parseHttpError(response.code, errorBody))
        }

        val body = response.body ?: throw IOException("استجابة فارغة من الخادم الخلفي.")
        val contentType = response.header("Content-Type").orEmpty()

        if (contentType.contains("application/json", ignoreCase = true)) {
          val fullText = extractNonStreamingContent(body.string())
          if (fullText.isNotBlank()) {
            accumulated.append(fullText)
            emit(accumulated.toString())
          }
        } else {
          val source = body.source()
          while (currentCoroutineContext().isActive && !source.exhausted()) {
            val line = source.readUtf8Line() ?: break
            if (!line.startsWith("data:")) continue
            val data = line.removePrefix("data:").trim()
            if (data.isEmpty()) continue
            if (data == "[DONE]") break

            val deltaContent = extractStreamingDeltaContent(data)
            if (deltaContent.isNotEmpty()) {
              accumulated.append(deltaContent)
              emit(accumulated.toString())
            }
          }
        }
      }
    }

    if (accumulated.isBlank()) {
      throw IllegalStateException("لم يُرجع الخادم الخلفي استجابة نصية. يرجى المحاولة مرة أخرى.")
    }
  }.flowOn(Dispatchers.IO)

  internal fun buildRequestPayload(
    question: String,
    history: List<GroqChatMessage> = emptyList()
  ): JSONObject {
    val historyArray = JSONArray().apply {
      history.takeLast(8).forEach { msg ->
        if (msg.content.isNotBlank() && (msg.role == "user" || msg.role == "assistant")) {
          put(
            JSONObject().apply {
              put("role", msg.role)
              put("content", msg.content)
            }
          )
        }
      }
    }

    return JSONObject().apply {
      put("question", question)
      put("history", historyArray)
    }
  }

  private fun extractStreamingDeltaContent(jsonLine: String): String {
    return runCatching {
      val root = JSONObject(jsonLine)
      val choices = root.optJSONArray("choices") ?: return ""
      if (choices.length() == 0) return ""
      val delta = choices.optJSONObject(0)?.optJSONObject("delta") ?: return ""
      if (delta.isNull("content")) "" else delta.optString("content", "")
    }.getOrDefault("")
  }

  private fun extractNonStreamingContent(rawJson: String): String {
    return runCatching {
      val root = JSONObject(rawJson)
      val choices = root.optJSONArray("choices") ?: return ""
      if (choices.length() == 0) return ""
      val msg = choices.optJSONObject(0)?.optJSONObject("message") ?: return ""
      if (msg.isNull("content")) "" else msg.optString("content", "")
    }.getOrDefault("")
  }

  private fun parseHttpError(code: Int, errorBody: String): String {
    val parsedMessage = runCatching {
      JSONObject(errorBody).optJSONObject("error")?.optString("message").orEmpty()
    }.getOrDefault("")

    return when (code) {
      401, 403 -> parsedMessage.ifBlank {
        "تعذر التحقق من صلاحية الجلسة أو App Check مع الخادم الخلفي."
      }
      404 -> "دالة الخادم الخلفي (mamoAiChat) غير منشورة بعد على Firebase Functions."
      429 -> "تم تجاوز الحد المسموح للطلبات مؤقتاً. يرجى المحاولة بعد قليل."
      503 -> parsedMessage.ifBlank {
        "الخادم الخلفي بانتظار ضبط سر GROQ_API_KEY على Firebase Secret Manager."
      }
      else -> parsedMessage.ifBlank { "تعذر الاتصال بالخادم الخلفي (رمز الخطأ: $code)." }
    }
  }

  companion object {
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val defaultOkHttpClient: OkHttpClient by lazy {
      OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
    }

    private suspend fun fetchFirebaseAuthHeaders(): BackendAuthHeaders {
      val idToken = withTimeoutOrNull(4_000L) {
        runCatching {
          Firebase.auth.currentUser?.getIdToken(false)?.awaitOrNull()?.token
        }.getOrNull()
      }
      val appCheckToken = withTimeoutOrNull(4_000L) {
        runCatching {
          FirebaseAppCheck.getInstance().getAppCheckToken(false).awaitOrNull()?.token
        }.getOrNull()
      }
      return BackendAuthHeaders(firebaseIdToken = idToken, appCheckToken = appCheckToken)
    }

    private suspend fun <T> Task<T>.awaitOrNull(): T? =
      suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
          if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener {
          if (cont.isActive) cont.resume(null)
        }
        addOnCanceledListener {
          if (cont.isActive) cont.resume(null)
        }
      }
  }
}
