    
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
import okio.BufferedSource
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
    private val authHeaderProvider: suspend () -> BackendAuthHeaders = {
        fetchFirebaseAuthHeaders()
    }
) {

    fun streamAnswer(
        question: String,
        history: List<GroqChatMessage> = emptyList()
    ): Flow<String> = flow {

        val targetUrl = endpointUrl.trim()

        if (!targetUrl.startsWith("https://")) {
            throw IllegalStateException(
                "عنوان خادم الذكاء الاصطناعي غير صالح."
            )
        }

        if (question.isBlank()) {
            throw IllegalArgumentException(
                "اكتب رسالتك أولاً."
            )
        }

        val headers = authHeaderProvider()

        val firebaseToken = headers.firebaseIdToken
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException(
                "يرجى تسجيل الدخول أولاً للاتصال بالمساعد الذكي."
            )

        val payloadJson = buildRequestPayload(
            question = question.trim(),
            history = history
        )

        val requestBuilder = Request.Builder()
            .url(targetUrl)
            .addHeader("Content-Type", "application/json")
            .addHeader(
                "Accept",
                "text/event-stream, application/json"
            )
            .addHeader("Authorization", "Bearer $firebaseToken")
            .post(
                payloadJson.toString().toRequestBody(JSON_MEDIA_TYPE)
            )

        headers.appCheckToken
            ?.takeIf { it.isNotBlank() }
            ?.let { token ->
                requestBuilder.addHeader(
                    "X-Firebase-AppCheck",
                    token
                )
            }

        val request = requestBuilder.build()
        val accumulated = StringBuilder()

        withTimeout(60_000L) {

            client.newCall(request).execute().use { response ->

                if (!response.isSuccessful) {
                    val errorBody = response.body?.string().orEmpty()

                    throw IOException(
                        parseHttpError(response.code, errorBody)
                    )
                }

                val body = response.body
                    ?: throw IOException(
                        "استجابة فارغة من خادم الذكاء الاصطناعي."
                    )

                val contentType = response.header("Content-Type").orEmpty()

                if (
                    contentType.contains(
                        "application/json",
                        ignoreCase = true
                    )
                ) {

                    val rawJson = body.string()

                    val fullText = extractNonStreamingContent(rawJson)

                    if (fullText.isNotBlank()) {
                        accumulated.append(fullText)
                        emit(accumulated.toString())
                    }

                } else {

                    readStreamingResponse(
                        source = body.source(),
                        accumulated = accumulated,
                        onUpdate = { answer ->
                            emit(answer)
                        }
                    )
                }
            }
        }

        if (accumulated.isBlank()) {
            throw IOException(
                "لم تصل إجابة من خادم الذكاء الاصطناعي. " +
                    "تحقق من إعدادات Cloudflare وNumes."
            )
        }

    }.flowOn(Dispatchers.IO)

    internal fun buildRequestPayload(
        question: String,
        history: List<GroqChatMessage> = emptyList()
    ): JSONObject {

        val historyArray = JSONArray().apply {

            history.takeLast(8).forEach { msg ->

                if (
                    msg.content.isNotBlank() &&
                    (msg.role == "user" || msg.role == "assistant")
                ) {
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

    private suspend fun readStreamingResponse(
        source: BufferedSource,
        accumulated: StringBuilder,
        onUpdate: suspend (String) -> Unit
    ) {

        val eventData = StringBuilder()

        suspend fun processEvent(rawEvent: String) {

            val data = rawEvent.trim()

            if (data.isEmpty() || data == "[DONE]") {
                return
            }

            val root = try {
                JSONObject(data)
            } catch (e: Exception) {
                throw IOException(
                    "تعذر قراءة استجابة Numes: ${e.message}"
                )
            }

            // مهم: بعض أخطاء Numes تصل داخل SSE مع HTTP 200.
            val apiError = extractApiError(root)

            if (!apiError.isNullOrBlank()) {
                throw IOException(
                    "خطأ من Numes AI: $apiError"
                )
            }

            val delta = extractStreamingDeltaContent(root)

            if (delta.isNotEmpty()) {
                accumulated.append(delta)
                onUpdate(accumulated.toString())
            }
        }

        while (
            currentCoroutineContext().isActive &&
            !source.exhausted()
        ) {

            val line = source.readUtf8Line() ?: break

            // تجاهل تعليقات SSE مثل keepalive.
            if (line.startsWith(":")) {
                continue
            }

            if (line.isBlank()) {
                if (eventData.isNotEmpty()) {
                    processEvent(eventData.toString())
                    eventData.clear()
                }
                continue
            }

            if (line.startsWith("data:")) {

                if (eventData.isNotEmpty()) {
                    eventData.append('\n')
                }

                eventData.append(
                    line.removePrefix("data:").trimStart()
                )
            }
        }

        // معالجة آخر حدث إذا انتهى الاتصال دون سطر فارغ.
        if (eventData.isNotEmpty()) {
            processEvent(eventData.toString())
        }
    }

    private fun extractStreamingDeltaContent(
        root: JSONObject
    ): String {

        val choices = root.optJSONArray("choices")
            ?: return ""

        if (choices.length() == 0) {
            // قد تكون هذه رسالة usage النهائية وليست إجابة.
            return ""
        }

        val delta = choices.optJSONObject(0)
            ?.optJSONObject("delta")
            ?: return ""

        return extractContent(delta.opt("content"))
    }

    private fun extractNonStreamingContent(
        rawJson: String
    ): String {

        val root = try {
            JSONObject(rawJson)
        } catch (e: Exception) {
            throw IOException(
                "استجابة الخادم ليست JSON صالحاً: ${e.message}"
            )
        }

        val apiError = extractApiError(root)

        if (!apiError.isNullOrBlank()) {
            throw IOException(
                "خطأ من Numes AI: $apiError"
            )
        }

        val choices = root.optJSONArray("choices")
            ?: throw IOException(
                "لم يُرجع Numes قائمة choices في الاستجابة."
            )

        if (choices.length() == 0) {
            throw IOException(
                "أعاد Numes استجابة فارغة دون أي إجابة."
            )
        }

        val message = choices.optJSONObject(0)
            ?.optJSONObject("message")
            ?: throw IOException(
                "لم يتم العثور على محتوى الرسالة في استجابة Numes."
            )

        return extractContent(message.opt("content"))
    }

    private fun extractContent(value: Any?): String {

        return when (value) {

            null,
            JSONObject.NULL -> ""

            is String -> value

            is JSONArray -> {
                buildString {
                    for (i in 0 until value.length()) {
                        val item = value.opt(i)

                        when (item) {
                            is JSONObject -> {
                                val text = item.optString("text", "")
                                if (text.isNotBlank()) {
                                    append(text)
                                }
                            }

                            is String -> append(item)
                        }
                    }
                }
            }

            else -> ""
        }
    }

    private fun extractApiError(root: JSONObject): String? {

        val error = root.opt("error")

        val errorMessage = when (error) {

            is JSONObject -> {
                error.optString("message")
                    .takeIf { it.isNotBlank() }
                    ?: error.optString("detail")
                        .takeIf { it.isNotBlank() }
                    ?: error.optString("code")
                        .takeIf { it.isNotBlank() }
            }

            is String -> error.takeIf { it.isNotBlank() }

            else -> null
        }

        return errorMessage
            ?: root.optString("message")
                .takeIf {
                    it.isNotBlank() &&
                        root.has("error")
                }
    }

    private fun parseHttpError(
        code: Int,
        errorBody: String
    ): String {

        val details = runCatching {

            val root = JSONObject(errorBody)

            val error = root.opt("error")

            val errorMessage = when (error) {
                is JSONObject -> error.optString("message")
                is String -> error
                else -> ""
            }

            val extraDetails = root.optString("details", "")

            listOf(errorMessage, extraDetails)
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(" - ")

        }.getOrDefault("")

        return when (code) {

            400 -> details.ifBlank {
                "بيانات الطلب غير صحيحة."
            }

            401 -> details.ifBlank {
                "انتهت صلاحية تسجيل الدخول. أعد تسجيل الدخول."
            }

            403 -> details.ifBlank {
                "رفض الخادم الطلب بسبب التحقق الأمني."
            }

            404 -> details.ifBlank {
                "مسار Cloudflare Worker غير موجود. تحقق من رابط /chat."
            }

            429 -> details.ifBlank {
                "طلبات كثيرة جداً. حاول مجدداً بعد قليل."
            }

            500, 502 -> details.ifBlank {
                "حدث خطأ داخل خادم الذكاء الاصطناعي."
            }

            503 -> details.ifBlank {
                "خدمة Numes AI غير متاحة مؤقتاً."
            }

            else -> details.ifBlank {
                "تعذر الاتصال بالخادم. رمز الخطأ: $code"
            }
        }
    }

    companion object {

        private val JSON_MEDIA_TYPE =
            "application/json; charset=utf-8".toMediaType()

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
                    Firebase.auth.currentUser
                        ?.getIdToken(false)
                        ?.awaitOrNull()
                        ?.token
                }.getOrNull()
            }

            val appCheckToken = withTimeoutOrNull(4_000L) {

                runCatching {
                    FirebaseAppCheck.getInstance()
                        .getAppCheckToken(false)
                        .awaitOrNull()
                        ?.token
                }.getOrNull()
            }

            return BackendAuthHeaders(
                firebaseIdToken = idToken,
                appCheckToken = appCheckToken
            )
        }

        private suspend fun <T> Task<T>.awaitOrNull(): T? =
            suspendCancellableCoroutine { continuation ->

                addOnSuccessListener { result ->
                    if (continuation.isActive) {
                        continuation.resume(result)
                    }
                }

                addOnFailureListener {
                    if (continuation.isActive) {
                        continuation.resume(null)
                    }
                }

                addOnCanceledListener {
                    if (continuation.isActive) {
                        continuation.resume(null)
                    }
                }
            }
    }
}

    }
}
