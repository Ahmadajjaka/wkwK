package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.GroqChatMessage
import com.example.data.repository.MamoAiRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class AiChatMessage(
  val id: String = UUID.randomUUID().toString(),
  val isFromUser: Boolean,
  val text: String,
  val isError: Boolean = false
)

data class MamoAiUiState(
  val messages: List<AiChatMessage> = listOf(
    AiChatMessage(
      isFromUser = false,
      text = "السلام عليكم ورحمة الله وبركاته.\nأنا MAMO AI (نموذج GPT عبر الخادم الخلفي الآمن)، مساعدك الإسلامي الموثوق. أسألُ الله لك التوفيق، تفضل بطرح سؤالك في التفسير أو الفقه أو السيرة أو العقيدة وسأجيبك بذكر المصادر الموثوقة والتمييز بين المتفق عليه والمختلف فيه."
    )
  ),
  val isStreaming: Boolean = false
)

class MamoAiViewModel(
  private val aiRepo: MamoAiRepository = MamoAiRepository()
) : ViewModel() {

  private val _uiState = MutableStateFlow(MamoAiUiState())
  val uiState: StateFlow<MamoAiUiState> = _uiState.asStateFlow()

  fun sendQuestion(question: String) {
    val trimmed = question.trim()
    if (trimmed.isBlank() || _uiState.value.isStreaming) return

    val priorHistory = _uiState.value.messages
      .drop(1) // Skip static greeting message
      .filter { !it.isError && it.text.isNotBlank() }
      .map { msg ->
        GroqChatMessage(
          role = if (msg.isFromUser) "user" else "assistant",
          content = msg.text
        )
      }

    val userMsg = AiChatMessage(isFromUser = true, text = trimmed)
    val assistantId = UUID.randomUUID().toString()
    val placeholderMsg = AiChatMessage(id = assistantId, isFromUser = false, text = "جارٍ البحث والمراجعة في المصادر الشرعية...")

    _uiState.value = _uiState.value.copy(
      messages = _uiState.value.messages + userMsg + placeholderMsg,
      isStreaming = true
    )

    viewModelScope.launch {
      try {
        aiRepo.streamAnswer(question = trimmed, history = priorHistory).collect { partial ->
          updateAssistantMessage(assistantId, partial, isError = false)
        }
        _uiState.value = _uiState.value.copy(isStreaming = false)
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        val rawMsg = e.localizedMessage.orEmpty()
        val isOfflineErr = rawMsg.contains("Unable to resolve host", true) ||
          rawMsg.contains("Failed to connect", true) ||
          rawMsg.contains("Network", true) ||
          rawMsg.contains("timeout", true)
        val friendly = if (isOfflineErr) {
          "المساعد الذكي MAMO AI يتطلب اتصالاً بالإنترنت.\nجميع أقسام التطبيق الأخرى (المصحف الشريف، الأذان، الحديث، الأذكار، والقبلة) تعمل معك الآن بدون إنترنت."
        } else {
          "تعذر الحصول على رد من MAMO AI: ${rawMsg.ifBlank { "خطأ في الاتصال بالخدمة" }}"
        }
        updateAssistantMessage(assistantId, friendly, isError = true)
        _uiState.value = _uiState.value.copy(isStreaming = false)
      }
    }
  }

  private fun updateAssistantMessage(id: String, text: String, isError: Boolean) {
    val updated = _uiState.value.messages.map { msg ->
      if (msg.id == id) msg.copy(text = text, isError = isError) else msg
    }
    _uiState.value = _uiState.value.copy(messages = updated)
  }
}
