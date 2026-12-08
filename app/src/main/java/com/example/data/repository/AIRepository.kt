package com.example.data.repository

import com.example.BuildConfig
import com.example.data.local.AiChatDao
import com.example.data.local.AiChatMessageEntity
import com.example.data.remote.AiMessagePayload
import com.example.data.remote.NumesChatRequest
import com.example.data.remote.NumesCloudflareApi
import com.example.data.remote.NumesCloudflareClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.json.JSONObject
import java.io.EOFException
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

sealed class AiChatFailure(
  val userMessageAr: String,
  val isRetryable: Boolean = true
) : Exception(userMessageAr) {
  data object EmptyMessage : AiChatFailure(
    userMessageAr = "يرجى كتابة سؤالك أولاً قبل الإرسال.",
    isRetryable = false
  )

  data object InvalidEndpoint : AiChatFailure(
    userMessageAr = "عنوان خادم الذكاء الاصطناعي غير صالح.",
    isRetryable = false
  )

  data object NoInternet : AiChatFailure(
    userMessageAr = "تعذر الاتصال بالخادم السحابي أو بالإنترنت (DNS/Network). تأكد من الشبكة، أو من نشر عامل Cloudflare وتوفر الوصول إلى نطاق workers.dev من شبكتك ثم اضغط إعادة المحاولة.\nجميع أقسام التطبيق الأخرى (المصحف الشريف، الأذان، الحديث، الأذكار، والقبلة) تعمل معك الآن بدون إنترنت.",
    isRetryable = true
  )

  data object Timeout : AiChatFailure(
    userMessageAr = "انتهت مهلة الاتصال بالخادم. يرجى الضغط على إعادة المحاولة.",
    isRetryable = true
  )

  data object RateLimited : AiChatFailure(
    userMessageAr = "تم إرسال طلبات كثيرة خلال وقت قصير (429). يرجى الانتظار قليلاً ثم الضغط على إعادة المحاولة.",
    isRetryable = true
  )

  data object ServiceUnconfigured : AiChatFailure(
    userMessageAr = "الخادم السحابي متصل لكن مفتاح الذكاء الاصطناعي (NUMES_API_KEY) غير مهيأ على Cloudflare Worker. يرجى إضافته في GitHub Secrets وتشغيل النشر التلقائي (رمز 503).",
    isRetryable = true
  )

  data class EndpointMismatch(val statusCode: Int) : AiChatFailure(
    userMessageAr = "نسخة عامل Cloudflare المنشورة حالياً غير محدثة أو تطلب مصادقة قديمة (رمز $statusCode). يرجى تشغيل نشر Cloudflare عبر GitHub Actions ثم إعادة المحاولة.",
    isRetryable = true
  )

  data class ConnectionDiagnostics(val reasonCode: String) : AiChatFailure(
    userMessageAr = "تعذر إتمام الاتصال الآمن بالخادم السحابي ($reasonCode). تحقق من اتصال الشبكة أو حجب النطاق ثم اضغط إعادة المحاولة.",
    isRetryable = true
  )

  data class ServerError(val statusCode: Int) : AiChatFailure(
    userMessageAr = "الخادم غير متاح مؤقتاً (رمز $statusCode). يرجى الضغط على إعادة المحاولة.",
    isRetryable = true
  )

  data object InvalidResponse : AiChatFailure(
    userMessageAr = "تعذر قراءة رد صالح من الخادم. يرجى الضغط على إعادة المحاولة.",
    isRetryable = true
  )

  data class RequestRejected(val detailAr: String) : AiChatFailure(
    userMessageAr = detailAr,
    isRetryable = true
  )
}

sealed class WorkerHealthStatus {
  data class Healthy(val model: String) : WorkerHealthStatus()
  data object MissingApiKey : WorkerHealthStatus()
  data class OutdatedOrAuthRequired(val statusCode: Int) : WorkerHealthStatus()
  data class Unreachable(val reasonCode: String) : WorkerHealthStatus()
}

private sealed class ParsedApiPayload {
  data class Content(val text: String) : ParsedApiPayload()
  data object ReasoningExhaustedLength : ParsedApiPayload()
  data class EmbeddedError(val failure: AiChatFailure) : ParsedApiPayload()
  data object Invalid : ParsedApiPayload()
}

class AIRepository(
  private val api: NumesCloudflareApi = NumesCloudflareClient.createApi(),
  private val endpointUrl: String = BuildConfig.SAKINA_AI_CHAT_URL,
  private val chatDao: AiChatDao? = null,
  private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

  fun observeSavedMessages(): Flow<List<AiChatMessageEntity>> {
    return chatDao?.observeMessages() ?: flowOf(emptyList())
  }

  suspend fun getSavedMessages(): List<AiChatMessageEntity> {
    return chatDao?.getAllMessages() ?: emptyList()
  }

  suspend fun saveMessage(entity: AiChatMessageEntity) {
    chatDao?.upsertMessage(entity)
  }

  suspend fun deleteMessage(id: String) {
    chatDao?.deleteMessageById(id)
  }

  suspend fun clearMessages() {
    chatDao?.clearMessages()
  }

  fun buildRequest(
    userMessage: String,
    conversationHistory: List<AiMessagePayload> = emptyList()
  ): NumesChatRequest {
    val sanitizedHistory = conversationHistory
      .asSequence()
      .filter { msg ->
        (msg.role == ROLE_USER || msg.role == ROLE_ASSISTANT) && msg.content.isNotBlank()
      }
      .map { msg ->
        AiMessagePayload(
          role = msg.role,
          content = msg.content.trim().take(MAX_MESSAGE_CHARS)
        )
      }
      .toList()
      .takeLast(MAX_HISTORY_MESSAGES)

    val currentUserTurn = AiMessagePayload(
      role = ROLE_USER,
      content = userMessage.trim().take(MAX_MESSAGE_CHARS)
    )

    return NumesChatRequest(messages = sanitizedHistory + currentUserTurn)
  }

  suspend fun sendMessage(
    userMessage: String,
    conversationHistory: List<AiMessagePayload> = emptyList()
  ): Result<String> {
    val trimmed = userMessage.trim()
    if (trimmed.isBlank()) {
      return Result.failure(AiChatFailure.EmptyMessage)
    }

    val targetUrl = endpointUrl.trim()
    if (!isValidEndpoint(targetUrl)) {
      return Result.failure(AiChatFailure.InvalidEndpoint)
    }

    val requestBody = buildRequest(trimmed, conversationHistory)

    return withContext(ioDispatcher) {
      val firstAttempt = executeOnce(targetUrl = targetUrl, requestBody = requestBody)
      when (firstAttempt) {
        is AttemptOutcome.Success -> Result.success(firstAttempt.reply)
        is AttemptOutcome.NeedsConciseRetry -> {
          val concisePrompt = "$trimmed\n$CONCISE_RETRY_HINT".take(MAX_MESSAGE_CHARS)
          val conciseRequest = buildRequest(concisePrompt, conversationHistory)
          when (val secondAttempt = executeOnce(targetUrl = targetUrl, requestBody = conciseRequest)) {
            is AttemptOutcome.Success -> Result.success(secondAttempt.reply)
            is AttemptOutcome.NeedsConciseRetry -> Result.failure(AiChatFailure.InvalidResponse)
            is AttemptOutcome.TransientDrop -> Result.failure(secondAttempt.error)
            is AttemptOutcome.Failure -> Result.failure(secondAttempt.error)
          }
        }
        is AttemptOutcome.TransientDrop -> {
          when (val secondAttempt = executeOnce(targetUrl = targetUrl, requestBody = requestBody)) {
            is AttemptOutcome.Success -> Result.success(secondAttempt.reply)
            is AttemptOutcome.NeedsConciseRetry -> Result.failure(AiChatFailure.InvalidResponse)
            is AttemptOutcome.TransientDrop -> Result.failure(secondAttempt.error)
            is AttemptOutcome.Failure -> Result.failure(secondAttempt.error)
          }
        }
        is AttemptOutcome.Failure -> Result.failure(firstAttempt.error)
      }
    }
  }

  suspend fun checkServerHealth(): WorkerHealthStatus {
    val targetUrl = endpointUrl.trim()
    if (!isValidEndpoint(targetUrl)) {
      return WorkerHealthStatus.Unreachable("INVALID_URL")
    }
    val healthUrl = deriveHealthUrl(targetUrl)
    return withContext(ioDispatcher) {
      try {
        val response = api.checkHealth(url = healthUrl)
        val rawBody = runCatching { response.body()?.string().orEmpty() }.getOrDefault("")
        val rawErr = runCatching { response.errorBody()?.string().orEmpty() }.getOrDefault("")
        val payloadText = rawBody.ifBlank { rawErr }.trim()
        when (response.code()) {
          in 200..299 -> {
            val json = runCatching { JSONObject(payloadText) }.getOrNull()
            val ok = json?.optBoolean("ok", true) ?: true
            val configured = json?.optBoolean("configured", true) ?: true
            val model = json?.optString("model").orEmpty().ifBlank { "deepseek/deepseek-v4.1-flash" }
            if (ok && configured) {
              WorkerHealthStatus.Healthy(model)
            } else {
              WorkerHealthStatus.MissingApiKey
            }
          }
          503 -> WorkerHealthStatus.MissingApiKey
          401, 403, 404, 405 -> WorkerHealthStatus.OutdatedOrAuthRequired(response.code())
          else -> WorkerHealthStatus.Unreachable("HTTP_${response.code()}")
        }
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: SocketTimeoutException) {
        WorkerHealthStatus.Unreachable("TIMEOUT")
      } catch (_: UnknownHostException) {
        WorkerHealthStatus.Unreachable("DNS")
      } catch (_: SSLException) {
        WorkerHealthStatus.Unreachable("SSL")
      } catch (_: IOException) {
        WorkerHealthStatus.Unreachable("NETWORK")
      } catch (_: Exception) {
        WorkerHealthStatus.Unreachable("ERROR")
      }
    }
  }

  private sealed class AttemptOutcome {
    data class Success(val reply: String) : AttemptOutcome()
    data object NeedsConciseRetry : AttemptOutcome()
    data class TransientDrop(val error: AiChatFailure) : AttemptOutcome()
    data class Failure(val error: AiChatFailure) : AttemptOutcome()
  }

  private suspend fun executeOnce(
    targetUrl: String,
    requestBody: NumesChatRequest
  ): AttemptOutcome {
    return try {
      val response = api.sendChat(url = targetUrl, request = requestBody)
      val contentType = response.headers()["Content-Type"].orEmpty()

      if (!response.isSuccessful) {
        val rawErr = runCatching { response.errorBody()?.string().orEmpty() }.getOrDefault("")
        val mapped = mapHttpError(response.code(), rawErr)
        return if (response.code() == 502 || response.code() == 504) {
          AttemptOutcome.TransientDrop(mapped)
        } else {
          AttemptOutcome.Failure(mapped)
        }
      }

      val rawBody = runCatching { response.body()?.string().orEmpty() }.getOrDefault("")
      when (val parsed = parseSuccessfulBody(rawBody, contentType)) {
        is ParsedApiPayload.Content -> AttemptOutcome.Success(parsed.text)
        is ParsedApiPayload.ReasoningExhaustedLength -> AttemptOutcome.NeedsConciseRetry
        is ParsedApiPayload.EmbeddedError -> AttemptOutcome.Failure(parsed.failure)
        is ParsedApiPayload.Invalid -> AttemptOutcome.Failure(AiChatFailure.InvalidResponse)
      }
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: SocketTimeoutException) {
      AttemptOutcome.Failure(AiChatFailure.Timeout)
    } catch (e: InterruptedIOException) {
      if (e.message?.contains("timeout", ignoreCase = true) == true) {
        AttemptOutcome.Failure(AiChatFailure.Timeout)
      } else {
        AttemptOutcome.Failure(AiChatFailure.NoInternet)
      }
    } catch (_: UnknownHostException) {
      AttemptOutcome.Failure(AiChatFailure.NoInternet)
    } catch (_: ConnectException) {
      AttemptOutcome.Failure(AiChatFailure.NoInternet)
    } catch (_: NoRouteToHostException) {
      AttemptOutcome.Failure(AiChatFailure.NoInternet)
    } catch (_: SSLException) {
      AttemptOutcome.Failure(AiChatFailure.ConnectionDiagnostics("SSL"))
    } catch (_: EOFException) {
      AttemptOutcome.TransientDrop(AiChatFailure.InvalidResponse)
    } catch (_: IOException) {
      AttemptOutcome.Failure(AiChatFailure.NoInternet)
    } catch (_: Exception) {
      AttemptOutcome.Failure(AiChatFailure.InvalidResponse)
    }
  }

  private fun parseSuccessfulBody(rawBody: String, contentType: String): ParsedApiPayload {
    val trimmed = rawBody.trim()
    if (trimmed.isBlank()) return ParsedApiPayload.Invalid

    if (contentType.contains("text/event-stream", ignoreCase = true) || trimmed.startsWith("data:")) {
      val sseContent = extractSseContent(trimmed)
      if (sseContent.isNotBlank()) return ParsedApiPayload.Content(sseContent)
    }

    val root = runCatching { JSONObject(trimmed) }.getOrNull() ?: return ParsedApiPayload.Invalid

    val errorObj = root.optJSONObject("error")
    if (errorObj != null) {
      val numericCode = errorObj.optInt("code", -1)
      val stringCode = errorObj.optString("code", "").trim()
      val message = errorObj.optString("message", "").trim()
      return when {
        numericCode == 429 || stringCode == "429" || stringCode.contains("RATE", ignoreCase = true) ->
          ParsedApiPayload.EmbeddedError(AiChatFailure.RateLimited)
        numericCode in 500..599 ->
          ParsedApiPayload.EmbeddedError(AiChatFailure.ServerError(numericCode))
        numericCode in listOf(400, 413, 415, 422) ->
          ParsedApiPayload.EmbeddedError(
            AiChatFailure.RequestRejected(
              message.ifBlank { "تعذر قبول الطلب (رمز $numericCode). تأكد من أن النص مختصر وواضح ثم أعد المحاولة." }
            )
          )
        else -> ParsedApiPayload.EmbeddedError(AiChatFailure.ServerError(if (numericCode > 0) numericCode else 502))
      }
    }

    val choices = root.optJSONArray("choices") ?: return ParsedApiPayload.Invalid
    if (choices.length() == 0) return ParsedApiPayload.Invalid

    val firstChoice = choices.optJSONObject(0) ?: return ParsedApiPayload.Invalid
    val finishReason = firstChoice.optString("finish_reason", "").trim()
    val messageObj = firstChoice.optJSONObject("message")

    val contentText = if (messageObj != null && !messageObj.isNull("content")) {
      messageObj.optString("content", "").trim()
    } else {
      ""
    }
    if (contentText.isNotBlank()) {
      return ParsedApiPayload.Content(contentText)
    }

    val legacyText = if (!firstChoice.isNull("text")) {
      firstChoice.optString("text", "").trim()
    } else {
      ""
    }
    if (legacyText.isNotBlank()) {
      return ParsedApiPayload.Content(legacyText)
    }

    val hasReasoning = messageObj != null && !messageObj.isNull("reasoning") &&
      messageObj.optString("reasoning", "").isNotBlank()
    if (finishReason.equals("length", ignoreCase = true) || hasReasoning) {
      return ParsedApiPayload.ReasoningExhaustedLength
    }

    return ParsedApiPayload.Invalid
  }

  private fun extractSseContent(rawSse: String): String {
    val sb = StringBuilder()
    rawSse.lineSequence().forEach { line ->
      if (!line.startsWith("data:")) return@forEach
      val data = line.removePrefix("data:").trim()
      if (data.isEmpty() || data == "[DONE]") return@forEach
      runCatching {
        val root = JSONObject(data)
        val first = root.optJSONArray("choices")?.optJSONObject(0) ?: return@runCatching
        val delta = first.optJSONObject("delta")
        if (delta != null && !delta.isNull("content")) {
          sb.append(delta.optString("content", ""))
        } else {
          val msg = first.optJSONObject("message")
          if (msg != null && !msg.isNull("content")) {
            sb.append(msg.optString("content", ""))
          }
        }
      }
    }
    return sb.toString().trim()
  }

  private fun mapHttpError(code: Int, rawErrorBody: String): AiChatFailure {
    val safeServerMessage = runCatching {
      val errObj = JSONObject(rawErrorBody).optJSONObject("error")
      errObj?.optString("message")?.trim().orEmpty()
    }.getOrDefault("")

    return when (code) {
      429 -> AiChatFailure.RateLimited
      503 -> AiChatFailure.ServiceUnconfigured
      401, 403, 404, 405 -> AiChatFailure.EndpointMismatch(code)
      400, 413, 415, 422 -> AiChatFailure.RequestRejected(
        safeServerMessage.ifBlank {
          "تعذر قبول الطلب (رمز $code). تأكد من أن النص مختصر وواضح ثم أعد المحاولة."
        }
      )
      in 500..599 -> AiChatFailure.ServerError(code)
      else -> AiChatFailure.ServerError(code)
    }
  }

  private fun isValidEndpoint(url: String): Boolean {
    return url.startsWith("https://") ||
      url.startsWith("http://127.0.0.1") ||
      url.startsWith("http://localhost") ||
      url.startsWith("http://10.0.2.2")
  }

  private fun deriveHealthUrl(chatEndpointUrl: String): String {
    val clean = chatEndpointUrl.trim().trimEnd('/')
    return if (clean.endsWith("/chat")) {
      clean.removeSuffix("/chat") + "/health"
    } else {
      "${extractBaseUrl(clean)}health"
    }
  }

  companion object {
    const val ROLE_USER = "user"
    const val ROLE_ASSISTANT = "assistant"
    private const val MAX_HISTORY_MESSAGES = 16
    private const val MAX_MESSAGE_CHARS = 2000
    private const val CONCISE_RETRY_HINT = "(أجب مباشرة باللغة العربية بإيجاز واضح مع ذكر المصدر دون إطالة)"

    fun fromOkHttp(
      okHttpClient: OkHttpClient,
      endpointUrl: String = BuildConfig.SAKINA_AI_CHAT_URL,
      chatDao: AiChatDao? = null,
      ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    ): AIRepository {
      val baseUrl = extractBaseUrl(endpointUrl)
      return AIRepository(
        api = NumesCloudflareClient.createApi(okHttpClient = okHttpClient, baseUrl = baseUrl),
        endpointUrl = endpointUrl,
        chatDao = chatDao,
        ioDispatcher = ioDispatcher
      )
    }

    private fun extractBaseUrl(fullUrl: String): String {
      val trimmed = fullUrl.trim()
      val schemeEnd = trimmed.indexOf("://")
      if (schemeEnd == -1) return "https://bajaj.ghifaramamo.workers.dev/"
      val pathStart = trimmed.indexOf('/', schemeEnd + 3)
      return if (pathStart == -1) "$trimmed/" else "${trimmed.substring(0, pathStart)}/"
    }
  }
}
