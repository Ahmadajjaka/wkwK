package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AiChatMessageEntity
import com.example.data.local.MamoDatabase
import com.example.data.remote.AiMessagePayload
import com.example.data.repository.AIRepository
import com.example.data.repository.AiChatFailure
import com.example.data.repository.WorkerHealthStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

sealed class ServerHealthBannerState {
  data object Idle : ServerHealthBannerState()
  data object Checking : ServerHealthBannerState()
  data class Online(val model: String) : ServerHealthBannerState()
  data class Warning(val messageAr: String) : ServerHealthBannerState()
}

data class AiChatMessage(
  val id: String = UUID.randomUUID().toString(),
  val isFromUser: Boolean,
  val text: String,
  val isError: Boolean = false,
  val isLoading: Boolean = false,
  val retryQuestion: String? = null
)

data class MamoAiUiState(
  val messages: List<AiChatMessage> = listOf(defaultGreetingMessage()),
  val isStreaming: Boolean = false,
  val errorMessage: String? = null,
  val serverHealth: ServerHealthBannerState = ServerHealthBannerState.Idle
) {
  val isLoading: Boolean get() = isStreaming
}

private fun defaultGreetingMessage(): AiChatMessage = AiChatMessage(
  id = "greeting_default",
  isFromUser = false,
  text = "السلام عليكم ورحمة الله وبركاته.\nأنا MAMO AI في تطبيق «نور ورحمة»، مساعدك الإسلامي الموثوق. أسألُ الله لك التوفيق، تفضل بطرح سؤالك في التفسير أو الفقه أو السيرة أو العقيدة وسأجيبك بذكر المصادر الموثوقة والتمييز بين المتفق عليه والمختلف فيه."
)

class MamoAiViewModel(
  private val aiRepo: AIRepository = AIRepository()
) : ViewModel() {

  private val _uiState = MutableStateFlow(MamoAiUiState())
  val uiState: StateFlow<MamoAiUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      val saved = runCatching { aiRepo.getSavedMessages() }.getOrDefault(emptyList())
      if (saved.isNotEmpty() && _uiState.value.messages.size <= 1 && !_uiState.value.isStreaming) {
        val restored = saved.map { entity ->
          AiChatMessage(
            id = entity.id,
            isFromUser = entity.role == AIRepository.ROLE_USER,
            text = entity.content,
            isError = entity.isError,
            isLoading = false,
            retryQuestion = entity.retryQuestion
          )
        }
        _uiState.value = _uiState.value.copy(messages = listOf(defaultGreetingMessage()) + restored)
      }
    }
  }

  fun checkServerHealth() {
    if (_uiState.value.serverHealth is ServerHealthBannerState.Checking) return
    _uiState.value = _uiState.value.copy(serverHealth = ServerHealthBannerState.Checking)
    viewModelScope.launch {
      val mapped = when (val status = aiRepo.checkServerHealth()) {
        is WorkerHealthStatus.Healthy -> ServerHealthBannerState.Online(status.model)
        is WorkerHealthStatus.MissingApiKey -> ServerHealthBannerState.Warning(
          "الخادم متصل لكن مفتاح NUMES_API_KEY غير مضاف على Cloudflare"
        )
        is WorkerHealthStatus.OutdatedOrAuthRequired -> ServerHealthBannerState.Warning(
          "عامل Cloudflare المنشور قديم (رمز ${status.statusCode})؛ شغّل النشر في GitHub Actions"
        )
        is WorkerHealthStatus.Unreachable -> ServerHealthBannerState.Warning(
          "تعذر الوصول إلى خادم Cloudflare (${status.reasonCode})؛ تحقق من الشبكة أو حجب workers.dev"
        )
      }
      _uiState.value = _uiState.value.copy(serverHealth = mapped)
    }
  }

  fun sendQuestion(question: String) {
    val trimmed = question.trim()
    if (trimmed.isBlank() || _uiState.value.isStreaming) return

    val priorHistory = buildHistoryUpTo(messages = _uiState.value.messages)

    val userNow = System.currentTimeMillis()
    val userMsg = AiChatMessage(isFromUser = true, text = trimmed)
    val assistantId = UUID.randomUUID().toString()
    val loadingMsg = AiChatMessage(
      id = assistantId,
      isFromUser = false,
      text = "جارٍ البحث والمراجعة في المصادر الشرعية...",
      isLoading = true
    )

    _uiState.value = _uiState.value.copy(
      messages = _uiState.value.messages + userMsg + loadingMsg,
      isStreaming = true,
      errorMessage = null
    )

    viewModelScope.launch {
      runCatching {
        aiRepo.saveMessage(
          AiChatMessageEntity(
            id = userMsg.id,
            role = AIRepository.ROLE_USER,
            content = userMsg.text,
            isError = false,
            retryQuestion = null,
            createdAtMillis = userNow
          )
        )
      }

      executeAiCall(
        assistantId = assistantId,
        questionText = trimmed,
        priorHistory = priorHistory,
        assistantTimestamp = userNow + 1L
      )
    }
  }

  fun retryMessage(errorMessageId: String) {
    if (_uiState.value.isStreaming) return
    val currentMessages = _uiState.value.messages
    val errorIdx = currentMessages.indexOfFirst { it.id == errorMessageId && it.isError }
    if (errorIdx == -1) return

    val retryText = currentMessages[errorIdx].retryQuestion?.trim().orEmpty()
    if (retryText.isBlank()) return

    val matchingUserIdx = (errorIdx - 1 downTo 0).firstOrNull { idx ->
      currentMessages[idx].isFromUser && currentMessages[idx].text.trim() == retryText
    }
    val historyEndExclusive = matchingUserIdx ?: errorIdx
    val priorHistory = buildHistoryUpTo(currentMessages.subList(0, historyEndExclusive))

    _uiState.value = _uiState.value.copy(
      messages = currentMessages.map { msg ->
        if (msg.id == errorMessageId) {
          msg.copy(
            text = "جارٍ إعادة المحاولة...",
            isError = false,
            isLoading = true
          )
        } else {
          msg
        }
      },
      isStreaming = true,
      errorMessage = null
    )

    viewModelScope.launch {
      executeAiCall(
        assistantId = errorMessageId,
        questionText = retryText,
        priorHistory = priorHistory,
        assistantTimestamp = System.currentTimeMillis()
      )
    }
  }

  private suspend fun executeAiCall(
    assistantId: String,
    questionText: String,
    priorHistory: List<AiMessagePayload>,
    assistantTimestamp: Long
  ) {
    try {
      val result = aiRepo.sendMessage(
        userMessage = questionText,
        conversationHistory = priorHistory
      )
      result.fold(
        onSuccess = { reply ->
          updateAssistantMessage(
            id = assistantId,
            text = reply,
            isError = false,
            isLoading = false,
            retryQuestion = null
          )
          _uiState.value = _uiState.value.copy(isStreaming = false, errorMessage = null)
          runCatching {
            aiRepo.saveMessage(
              AiChatMessageEntity(
                id = assistantId,
                role = AIRepository.ROLE_ASSISTANT,
                content = reply,
                isError = false,
                retryQuestion = null,
                createdAtMillis = assistantTimestamp
              )
            )
          }
        },
        onFailure = { throwable ->
          val friendly = (throwable as? AiChatFailure)?.userMessageAr
            ?: "تعذر الحصول على رد من المساعد الذكي. يرجى الضغط على إعادة المحاولة."
          updateAssistantMessage(
            id = assistantId,
            text = friendly,
            isError = true,
            isLoading = false,
            retryQuestion = questionText
          )
          _uiState.value = _uiState.value.copy(isStreaming = false, errorMessage = friendly)
          runCatching {
            aiRepo.saveMessage(
              AiChatMessageEntity(
                id = assistantId,
                role = AIRepository.ROLE_ASSISTANT,
                content = friendly,
                isError = true,
                retryQuestion = questionText,
                createdAtMillis = assistantTimestamp
              )
            )
          }
        }
      )
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: Exception) {
      val fallbackMsg = AiChatFailure.InvalidResponse.userMessageAr
      updateAssistantMessage(
        id = assistantId,
        text = fallbackMsg,
        isError = true,
        isLoading = false,
        retryQuestion = questionText
      )
      _uiState.value = _uiState.value.copy(isStreaming = false, errorMessage = fallbackMsg)
    }
  }

  private fun buildHistoryUpTo(messages: List<AiChatMessage>): List<AiMessagePayload> {
    return messages
      .drop(1) // Skip static greeting message
      .filter { !it.isError && !it.isLoading && it.text.isNotBlank() }
      .map { msg ->
        AiMessagePayload(
          role = if (msg.isFromUser) AIRepository.ROLE_USER else AIRepository.ROLE_ASSISTANT,
          content = msg.text
        )
      }
  }

  private fun updateAssistantMessage(
    id: String,
    text: String,
    isError: Boolean,
    isLoading: Boolean,
    retryQuestion: String?
  ) {
    val updated = _uiState.value.messages.map { msg ->
      if (msg.id == id) {
        msg.copy(
          text = text,
          isError = isError,
          isLoading = isLoading,
          retryQuestion = retryQuestion
        )
      } else {
        msg
      }
    }
    _uiState.value = _uiState.value.copy(messages = updated)
  }

  class Factory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      val dao = MamoDatabase.getInstance(context.applicationContext).aiChatDao()
      return MamoAiViewModel(aiRepo = AIRepository(chatDao = dao)) as T
    }
  }
}
