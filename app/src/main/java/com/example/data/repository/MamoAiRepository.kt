package com.example.data.repository

import com.example.BuildConfig
import com.example.data.remote.AiMessagePayload
import com.example.data.remote.NumesCloudflareClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

class MamoAiRepository(
  private val client: OkHttpClient = NumesCloudflareClient.defaultOkHttpClient,
  private val endpointUrl: String = BuildConfig.SAKINA_AI_CHAT_URL
) {

  fun streamAnswer(
    question: String,
    history: List<AiMessagePayload> = emptyList()
  ): Flow<String> = flow {
    val trimmed = question.trim()
    if (trimmed.isBlank()) {
      throw AiChatFailure.EmptyMessage
    }

    val targetUrl = endpointUrl.trim()
    if (
      !targetUrl.startsWith("https://") &&
      !targetUrl.startsWith("http://127.0.0.1") &&
      !targetUrl.startsWith("http://localhost") &&
      !targetUrl.startsWith("http://10.0.2.2")
    ) {
      throw AiChatFailure.InvalidEndpoint
    }

    val payloadJson = buildRequestPayload(question = trimmed, history = history)
    val request = Request.Builder()
      .url(targetUrl)
      .addHeader("Content-Type", "application/json")
      .addHeader("Accept", "application/json")
      .post(payloadJson.toString().toRequestBody(JSON_MEDIA_TYPE))
      .build()

    val accumulated = StringBuilder()

    client.newCall(request).execute().use { response ->
      if (!response.isSuccessful) {
        val errorBody = response.body?.string().orEmpty()
        throw IOException(parseHttpError(response.code, errorBody))
      }

      val body = response.body ?: throw AiChatFailure.InvalidResponse
      val contentType = response.header("Content-Type").orEmpty()

      if (contentType.contains("text/event-stream", ignoreCase = true)) {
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
      } else {
        val fullText = extractNonStreamingContent(body.string())
        if (fullText.isNotBlank()) {
          accumulated.append(fullText)
          emit(accumulated.toString())
        }
      }
    }

    if (accumulated.isBlank()) {
      throw AiChatFailure.InvalidResponse
    }
  }.flowOn(Dispatchers.IO)

  internal fun buildRequestPayload(
    question: String,
    history: List<AiMessagePayload> = emptyList()
  ): JSONObject {
    val messagesArray = JSONArray().apply {
      history
        .filter { (it.role == "user" || it.role == "assistant") && it.content.isNotBlank() }
        .takeLast(16)
        .forEach { msg ->
          put(
            JSONObject().apply {
              put("role", msg.role)
              put("content", msg.content.trim())
            }
          )
        }
      put(
        JSONObject().apply {
          put("role", "user")
          put("content", question.trim())
        }
      )
    }

    return JSONObject().apply {
      put("messages", messagesArray)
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
      429 -> "تم إرسال طلبات كثيرة خلال وقت قصير (429). يرجى الانتظار قليلاً ثم المحاولة مرة أخرى."
      in 500..599 -> "الخادم غير متاح مؤقتاً (رمز $code). يرجى المحاولة مرة أخرى."
      else -> parsedMessage.ifBlank { "تعذر الاتصال بخادم الذكاء الاصطناعي (رمز الخطأ: $code)." }
    }
  }

  companion object {
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
  }
}
