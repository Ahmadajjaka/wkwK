package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.InlineVoiceMicButton
import com.example.ui.viewmodel.MamoAiUiState

@Composable
fun MamoAiScreen(
  isArabic: Boolean,
  state: MamoAiUiState,
  onSendQuestion: (String) -> Unit,
  externalDraftPrompt: String? = null,
  onConsumeExternalDraftPrompt: () -> Unit = {},
  onVoiceMicClick: () -> Unit = {},
  isVoiceListeningHere: Boolean = false
) {
  var promptInput by remember { mutableStateOf("") }
  val listState = rememberLazyListState()

  LaunchedEffect(externalDraftPrompt) {
    if (!externalDraftPrompt.isNullOrBlank()) {
      promptInput = externalDraftPrompt
      onConsumeExternalDraftPrompt()
    }
  }

  val quickPrompts = listOf(
    "ما فضل آية الكرسي ومصادرها الصحيحة؟",
    "ما المسائل المتفق عليها والمختلف فيها في قضاء الصلاة الفائتة؟",
    "اذكر لي آداب الدعاء من القرآن والسنة الصحيحة"
  )

  LaunchedEffect(state.messages.size) {
    if (state.messages.isNotEmpty()) {
      listState.animateScrollToItem(state.messages.lastIndex)
    }
  }

  Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
    Spacer(modifier = Modifier.height(10.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = "MAMO AI",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
          )
          Text(
            text = if (isArabic) "إجابات موثقة بالمصادر • GPT عبر الخادم السحابي" else "Source-cited guidance • Secure Cloud GPT",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      items(quickPrompts) { qp ->
        AssistChip(
          onClick = { onSendQuestion(qp) },
          label = { Text(qp, maxLines = 1) }
        )
      }
    }

    LazyColumn(
      state = listState,
      modifier = Modifier.weight(1f),
      contentPadding = PaddingValues(vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      items(state.messages, key = { it.id }) { msg ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = if (msg.isFromUser) Arrangement.End else Arrangement.Start
        ) {
          Card(
            colors = CardDefaults.cardColors(
              containerColor = when {
                msg.isError -> MaterialTheme.colorScheme.errorContainer
                msg.isFromUser -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surface
              }
            ),
            modifier = Modifier.fillMaxWidth(0.88f)
          ) {
            Text(
              text = msg.text,
              style = MaterialTheme.typography.bodyLarge,
              modifier = Modifier.padding(14.dp)
            )
          }
        }
      }
    }

    Surface(tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        OutlinedTextField(
          value = promptInput,
          onValueChange = { promptInput = it },
          modifier = Modifier.weight(1f).testTag("mamo_ai_input"),
          placeholder = {
            Text(if (isArabic) "اسأل MAMO AI مع ذكر المراجع..." else "Ask MAMO AI...")
          },
          maxLines = 3
        )
        Spacer(modifier = Modifier.width(4.dp))
        InlineVoiceMicButton(
          tagSuffix = "mamo_ai",
          isListeningHere = isVoiceListeningHere,
          onClick = onVoiceMicClick,
          contentDescriptionText = if (isArabic) "إملاء سؤال MAMO AI" else "Dictate MAMO AI question"
        )
        Spacer(modifier = Modifier.width(4.dp))
        if (state.isStreaming) {
          CircularProgressIndicator(modifier = Modifier.size(28.dp))
        } else {
          IconButton(
            onClick = {
              val q = promptInput.trim()
              if (q.isNotBlank()) {
                promptInput = ""
                onSendQuestion(q)
              }
            },
            modifier = Modifier.testTag("mamo_ai_send_button")
          ) {
            Icon(
              Icons.AutoMirrored.Filled.Send,
              contentDescription = "Send",
              tint = MaterialTheme.colorScheme.primary
            )
          }
        }
      }
    }
    Spacer(modifier = Modifier.height(64.dp))
  }
}
