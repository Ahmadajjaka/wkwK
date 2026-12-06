package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.VoiceModelRegistryEntity
import com.example.ui.theme.MamoThemeExtras
import com.example.voice.OfflineAsrEngineMode
import com.example.voice.VoiceAsrQualityPreset
import com.example.voice.VoiceAssistantPhase
import com.example.voice.VoiceUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineVoiceAssistantSheet(
  isArabic: Boolean,
  uiState: VoiceUiState,
  onDismiss: () -> Unit,
  onOrbTap: () -> Unit,
  onStopAll: () -> Unit,
  onRetryLast: () -> Unit,
  onSpeakReply: (String?) -> Unit,
  onClearConversation: () -> Unit,
  onSubmitCommandText: (String) -> Unit,
  onConfirmAction: () -> Unit,
  onCancelAction: () -> Unit,
  onDownloadModel: (String) -> Unit,
  onActivateModel: (String) -> Unit,
  onDeleteModel: (String) -> Unit,
  onCancelDownload: () -> Unit,
  onUpdateAutoSpeak: (Boolean) -> Unit,
  onUpdateSpeechRate: (Float) -> Unit,
  onUpdateQualityPreset: (VoiceAsrQualityPreset) -> Unit,
  onUpdateSaveRecordings: (Boolean) -> Unit,
  onClearLogs: () -> Unit,
  onLaunchSystemVoiceDialog: (() -> Unit)? = null,
  onDownloadRecommendedVosk: (() -> Unit)? = null,
  onDownloadSystemArabicPack: (() -> Unit)? = null,
  onOpenSystemVoiceSettings: (() -> Unit)? = null,
  onUpdateStrictOfflineOnly: ((Boolean) -> Unit)? = null
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedTab by remember { mutableIntStateOf(0) }
  var textInput by remember { mutableStateOf("") }
  val extras = MamoThemeExtras.colors

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.background
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp)
        .padding(bottom = 16.dp)
        .testTag("voice_sheet_root"),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      // Top Header with Status Pill & Context Badge
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isArabic) "المساعد الصوتي الذكي المحلي" else "Offline Arabic Voice AI",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Surface(
              color = when (uiState.phase) {
                VoiceAssistantPhase.LISTENING -> MaterialTheme.colorScheme.primaryContainer
                VoiceAssistantPhase.ERROR -> MaterialTheme.colorScheme.errorContainer
                VoiceAssistantPhase.AWAITING_CONFIRMATION -> MaterialTheme.colorScheme.secondaryContainer
                else -> MaterialTheme.colorScheme.surfaceVariant
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.testTag("voice_status_pill")
            ) {
              Text(
                text = if (isArabic) uiState.phase.labelAr else uiState.phase.labelEn,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
              )
            }
            Surface(
              color = if (uiState.hasLocalVoskModel || uiState.activeAsrEngineMode == OfflineAsrEngineMode.ANDROID_ON_DEVICE) {
                MaterialTheme.colorScheme.primaryContainer
              } else {
                MaterialTheme.colorScheme.surfaceVariant
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.testTag("voice_engine_mode_pill")
            ) {
              Text(
                text = if (isArabic) uiState.activeAsrEngineMode.labelAr else uiState.activeAsrEngineMode.labelEn,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
              )
            }
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(12.dp)
            ) {
              Text(
                text = if (isArabic) "سياق: ${uiState.activeScreen.titleAr}" else uiState.activeScreen.titleEn,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
              )
            }
          }
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.size(48.dp).testTag("voice_sheet_close_button")
        ) {
          Icon(Icons.Filled.Close, contentDescription = if (isArabic) "إغلاق" else "Close")
        }
      }

      // Sheet Tabs: Chat / Models / Logs
      TabRow(selectedTabIndex = selectedTab) {
        Tab(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          text = { Text(if (isArabic) "المحادثة والأوامر" else "Assistant") },
          modifier = Modifier.testTag("voice_tab_chat")
        )
        Tab(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          text = { Text(if (isArabic) "النماذج والإعدادات" else "Models") },
          modifier = Modifier.testTag("voice_tab_models")
        )
        Tab(
          selected = selectedTab == 2,
          onClick = { selectedTab = 2 },
          text = { Text(if (isArabic) "سجل العمليات" else "Logs") },
          modifier = Modifier.testTag("voice_tab_logs")
        )
      }

      when (selectedTab) {
        0 -> {
          // 1. 3D Mic Orb + Live Waveform + Streaming Partial Transcript
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.4f))
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                VoiceOrb3D(
                  phase = uiState.phase,
                  liveRmsNormalized = uiState.liveRmsNormalized,
                  onClick = onOrbTap,
                  orbSize = 62.dp,
                  testTag = "voice_orb_main_trigger",
                  contentDescriptionText = if (uiState.phase == VoiceAssistantPhase.LISTENING) "إيقاف الاستماع" else "تحدث الآن"
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  VoiceWaveformVisualizer(
                    phase = uiState.phase,
                    liveRmsNormalized = uiState.liveRmsNormalized
                  )
                  val transcriptDisplay = uiState.partialTranscript.ifBlank { uiState.statusHintAr }
                  Text(
                    text = if (uiState.phase == VoiceAssistantPhase.LISTENING && uiState.recordingDurationSec > 0) {
                      "$transcriptDisplay (${uiState.recordingDurationSec}ث)"
                    } else {
                      transcriptDisplay
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (!uiState.errorMessage.isNullOrBlank()) {
                      MaterialTheme.colorScheme.error
                    } else {
                      MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("voice_partial_transcript")
                  )
                  if (onLaunchSystemVoiceDialog != null && !uiState.strictOfflineOnly &&
                    (uiState.suggestSystemVoiceDialog || !uiState.errorMessage.isNullOrBlank())
                  ) {
                    OutlinedButton(
                      onClick = onLaunchSystemVoiceDialog,
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                      modifier = Modifier.heightIn(min = 48.dp).testTag("voice_system_dialog_button")
                    ) {
                      Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(
                        text = if (isArabic) "التحدث عبر نافذة الصوت بالنظام" else "Use System Voice Dialog",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                  }
                }
              }

              // Active model download bar directly visible in Assistant tab
              uiState.activeDownload?.let { dl ->
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(
                      text = "جاري تنزيل المحرك الأوفلاين (${(dl.fraction * 100).toInt()}%)",
                      style = MaterialTheme.typography.labelMedium
                    )
                    OutlinedButton(onClick = onCancelDownload) {
                      Text(if (isArabic) "إلغاء" else "Cancel")
                    }
                  }
                  LinearProgressIndicator(progress = { dl.fraction }, modifier = Modifier.fillMaxWidth())
                }
              }

              // Offline Arabic STT quick setup CTA when Vosk isn't downloaded yet & offline pack is missing or failed
              val needsOfflineVoiceSetup = !uiState.hasLocalVoskModel && uiState.activeDownload == null && (
                uiState.activeAsrEngineMode == OfflineAsrEngineMode.OFFLINE_PACK_NEEDED ||
                  uiState.phase == VoiceAssistantPhase.ERROR ||
                  uiState.isSystemArabicOfflineInstalled == false
                )
              if (needsOfflineVoiceSetup && (onDownloadRecommendedVosk != null || onDownloadSystemArabicPack != null || onOpenSystemVoiceSettings != null)) {
                Card(
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                  modifier = Modifier.fillMaxWidth().testTag("voice_offline_setup_banner")
                ) {
                  Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                      text = if (isArabic) {
                        "لتشغيل تحويل الصوت لنص عربي بدون إنترنت تماماً، نزّل محرك Vosk العربي لمرة واحدة (أو ثبّت حزمة النظام الأوفلاين):"
                      } else {
                        "Install offline Arabic Vosk model or system offline Arabic pack:"
                      },
                      style = MaterialTheme.typography.labelMedium
                    )
                    Row(
                      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                      horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                      if (onDownloadRecommendedVosk != null) {
                        Button(
                          onClick = onDownloadRecommendedVosk,
                          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                          modifier = Modifier.heightIn(min = 48.dp).testTag("voice_quick_download_vosk_button")
                        ) {
                          Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                          Spacer(modifier = Modifier.width(4.dp))
                          Text(if (isArabic) "تنزيل Vosk العربي الأوفلاين" else "Download Vosk Arabic")
                        }
                      }
                      if (onDownloadSystemArabicPack != null && uiState.canDownloadSystemArabicPack) {
                        OutlinedButton(
                          onClick = onDownloadSystemArabicPack,
                          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                          modifier = Modifier.heightIn(min = 48.dp).testTag("voice_download_system_pack_button")
                        ) {
                          Text(if (isArabic) "تثبيت حزمة النظام" else "System Arabic Pack")
                        }
                      }
                      if (onOpenSystemVoiceSettings != null) {
                        OutlinedButton(
                          onClick = onOpenSystemVoiceSettings,
                          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                          modifier = Modifier.heightIn(min = 48.dp).testTag("voice_open_system_settings_button")
                        ) {
                          Text(if (isArabic) "إعدادات الصوت" else "Voice Settings")
                        }
                      }
                    }
                  }
                }
              }

              // Controls Bar: Stop, Retry, Listen/Speak Reply, Clear Chat
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                OutlinedButton(
                  onClick = onStopAll,
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                  modifier = Modifier.heightIn(min = 48.dp).testTag("voice_stop_button")
                ) {
                  Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(if (isArabic) "إيقاف" else "Stop")
                }
                OutlinedButton(
                  onClick = onRetryLast,
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                  modifier = Modifier.heightIn(min = 48.dp).testTag("voice_retry_button")
                ) {
                  Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(if (isArabic) "إعادة" else "Retry")
                }
                OutlinedButton(
                  onClick = { onSpeakReply(null) },
                  enabled = uiState.latestReplyText.isNotBlank(),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                  modifier = Modifier.heightIn(min = 48.dp).testTag("voice_speak_reply_button")
                ) {
                  Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(if (isArabic) "استماع للرد" else "Speak")
                }
                OutlinedButton(
                  onClick = onClearConversation,
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                  modifier = Modifier.heightIn(min = 48.dp).testTag("voice_clear_button")
                ) {
                  Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(if (isArabic) "مسح" else "Clear")
                }
              }
            }
          }

          // 2. Interactive Confirmation Card for mutations & admin commands
          uiState.pendingConfirmation?.let { pending ->
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
              border = BorderStroke(1.5.dp, extras.goldAccent),
              modifier = Modifier.fillMaxWidth().testTag("voice_confirmation_card")
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                  text = if (isArabic) "تأكيد تنفيذ العملية:" else "Confirm Action:",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = if (isArabic) pending.summaryAr else pending.summaryEn,
                  style = MaterialTheme.typography.bodyMedium
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Button(
                    onClick = onConfirmAction,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("voice_confirm_execute_button")
                  ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isArabic) "نعم، نفّذ" else "Confirm")
                  }
                  OutlinedButton(
                    onClick = onCancelAction,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("voice_confirm_cancel_button")
                  ) {
                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isArabic) "إلغاء" else "Cancel")
                  }
                }
              }
            }
          }

          // 3. Context-aware Quick Suggestion Chips
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            uiState.activeScreen.quickSuggestionsAr.forEach { suggestion ->
              AssistChip(
                onClick = { onSubmitCommandText(suggestion) },
                label = { Text(suggestion, maxLines = 1) }
              )
            }
          }

          // 4. Conversation Messages History
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 80.dp, max = 210.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
          ) {
            if (uiState.messages.isEmpty()) {
              item {
                Text(
                  text = if (isArabic) {
                    "يعمل المساعد محلياً دون إنترنت. جرّب الضغط على الميكروفون أو كتابة أمر مثل: «افتح سورة الكهف»."
                  } else {
                    "Runs completely offline. Tap the mic orb or type an Arabic command."
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            } else {
              items(uiState.messages.takeLast(24), key = { it.id }) { msg ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = if (msg.isFromUser) Arrangement.End else Arrangement.Start
                ) {
                  Card(
                    colors = CardDefaults.cardColors(
                      containerColor = when {
                        msg.executionStatus == "DENIED" -> MaterialTheme.colorScheme.errorContainer
                        msg.isFromUser -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surface
                      }
                    ),
                    modifier = Modifier.fillMaxWidth(0.9f)
                  ) {
                    Row(
                      modifier = Modifier.padding(10.dp),
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                        Text(
                          text = msg.screenContext.titleAr,
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                      }
                      if (!msg.isFromUser) {
                        IconButton(
                          onClick = { onSpeakReply(msg.text) },
                          modifier = Modifier.size(48.dp)
                        ) {
                          Icon(
                            Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (isArabic) "استماع للرد" else "Speak reply",
                            tint = MaterialTheme.colorScheme.primary
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          // 5. Fallback / Direct Command Text Input Bar (100% offline NLU + Room execution)
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedTextField(
              value = textInput,
              onValueChange = { textInput = it },
              modifier = Modifier.weight(1f).testTag("voice_command_text_input"),
              placeholder = {
                Text(if (isArabic) "اكتب أمراً صوتياً بالعربية..." else "Type Arabic command...")
              },
              singleLine = true
            )
            IconButton(
              onClick = {
                val cmd = textInput.trim()
                if (cmd.isNotBlank()) {
                  textInput = ""
                  onSubmitCommandText(cmd)
                }
              },
              modifier = Modifier.size(48.dp).testTag("voice_command_send_button")
            ) {
              Icon(
                Icons.AutoMirrored.Filled.Send,
                contentDescription = if (isArabic) "إرسال الأمر" else "Send command",
                tint = MaterialTheme.colorScheme.primary
              )
            }
          }
        }

        1 -> {
          VoiceModelsAndSettingsTab(
            isArabic = isArabic,
            uiState = uiState,
            onDownloadModel = onDownloadModel,
            onActivateModel = onActivateModel,
            onDeleteModel = onDeleteModel,
            onCancelDownload = onCancelDownload,
            onUpdateAutoSpeak = onUpdateAutoSpeak,
            onUpdateSpeechRate = onUpdateSpeechRate,
            onUpdateQualityPreset = onUpdateQualityPreset,
            onUpdateSaveRecordings = onUpdateSaveRecordings,
            onUpdateStrictOfflineOnly = onUpdateStrictOfflineOnly
          )
        }

        else -> {
          VoiceActivityLogsTab(
            isArabic = isArabic,
            uiState = uiState,
            onClearLogs = onClearLogs
          )
        }
      }
    }
  }
}

@Composable
private fun VoiceModelsAndSettingsTab(
  isArabic: Boolean,
  uiState: VoiceUiState,
  onDownloadModel: (String) -> Unit,
  onActivateModel: (String) -> Unit,
  onDeleteModel: (String) -> Unit,
  onCancelDownload: () -> Unit,
  onUpdateAutoSpeak: (Boolean) -> Unit,
  onUpdateSpeechRate: (Float) -> Unit,
  onUpdateQualityPreset: (VoiceAsrQualityPreset) -> Unit,
  onUpdateSaveRecordings: (Boolean) -> Unit,
  onUpdateStrictOfflineOnly: ((Boolean) -> Unit)? = null
) {
  val res = uiState.resourceProfile
  LazyColumn(
    modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    contentPadding = PaddingValues(vertical = 4.dp)
  ) {
    // Device RAM & Storage Profile
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
              text = if (isArabic) "توصيف الجهاز: ${res.ramTier.labelAr}" else res.ramTier.labelEn,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold
            )
          }
          Text(
            text = "الذاكرة: ${res.totalRamMb} MB • المساحة المتوفرة: ${res.freeStorageMb} MB",
            style = MaterialTheme.typography.bodySmall
          )
          Text(
            text = "النموذج اللغوي النشط: ${uiState.loadedLlmModelName ?: "النظام الهجين المدمج"}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
          )
        }
      }
    }

    // Voice & Privacy Preferences
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(
                if (uiState.autoSpeakEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                contentDescription = null
              )
              Text(if (isArabic) "النطق التلقائي للردود العربية (TTS)" else "Auto-speak Arabic TTS")
            }
            Switch(
              checked = uiState.autoSpeakEnabled,
              onCheckedChange = onUpdateAutoSpeak,
              modifier = Modifier.testTag("voice_auto_speak_switch")
            )
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (isArabic) "سرعة النطق:" else "Rate:", style = MaterialTheme.typography.labelMedium)
            listOf(0.85f to "بطيء", 1.0f to "عادي", 1.2f to "سريع").forEach { (rateVal, label) ->
              FilterChip(
                selected = kotlin.math.abs(uiState.ttsSpeechRate - rateVal) < 0.08f,
                onClick = { onUpdateSpeechRate(rateVal) },
                label = { Text(label) }
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(if (isArabic) "دقة الاستماع:" else "ASR:", style = MaterialTheme.typography.labelMedium)
            VoiceAsrQualityPreset.entries.forEach { preset ->
              FilterChip(
                selected = uiState.asrQualityPreset == preset,
                onClick = { onUpdateQualityPreset(preset) },
                label = { Text(if (isArabic) preset.labelAr else preset.labelEn) }
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Filled.Security, contentDescription = null)
              Text(if (isArabic) "حفظ الصوت محلياً على الجهاز فقط" else "Save audio locally only")
            }
            Switch(
              checked = uiState.saveAudioRecordings,
              onCheckedChange = onUpdateSaveRecordings
            )
          }

          if (onUpdateStrictOfflineOnly != null) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                  text = if (isArabic) "وضع بدون إنترنت فقط (Offline Only)" else "Strict Offline-Only ASR",
                  style = MaterialTheme.typography.bodyMedium
                )
                Text(
                  text = if (isArabic) {
                    "يمنع أي إرسال للإنترنت ويعتمد كلياً على Vosk المحلي وحزمة الجهاز."
                  } else {
                    "Never sends audio to cloud speech servers."
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Switch(
                checked = uiState.strictOfflineOnly,
                onCheckedChange = onUpdateStrictOfflineOnly,
                modifier = Modifier.testTag("voice_strict_offline_switch")
              )
            }
          }
        }
      }
    }

    // Active Download Progress
    uiState.activeDownload?.let { dl ->
      item {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("جاري تنزيل النموذج (${(dl.fraction * 100).toInt()}%)")
              OutlinedButton(onClick = onCancelDownload) { Text("إلغاء") }
            }
            LinearProgressIndicator(progress = { dl.fraction }, modifier = Modifier.fillMaxWidth())
          }
        }
      }
    }

    item {
      Text(
        text = if (isArabic) "نماذج الصوت والذكاء المحلي (Vosk / GGUF)" else "Offline Vosk ASR & GGUF Models",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold
      )
    }

    items(uiState.registeredModels, key = { it.modelId }) { model ->
      VoiceModelRowCard(
        model = model,
        isRecommended = model.modelId == res.recommendedAsrModelId || model.modelId == res.recommendedLlmModelId,
        isDownloadBusy = uiState.activeDownload != null,
        onDownload = { onDownloadModel(model.modelId) },
        onActivate = { onActivateModel(model.modelId) },
        onDelete = { onDeleteModel(model.modelId) }
      )
    }
  }
}

@Composable
private fun VoiceModelRowCard(
  model: VoiceModelRegistryEntity,
  isRecommended: Boolean,
  isDownloadBusy: Boolean,
  onDownload: () -> Unit,
  onActivate: () -> Unit,
  onDelete: () -> Unit
) {
  val sizeMb = model.sizeBytes / (1024L * 1024L)
  Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(model.displayNameAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Text(
            text = "${model.kind} • ${model.versionTag} • RAM >= ${model.requiredRamMb} MB" +
              if (sizeMb > 0L) " • الحجم: $sizeMb MB" else " • مدمج جاهز",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        if (isRecommended) {
          Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)) {
            Text(
              "موصى به لجهازك",
              style = MaterialTheme.typography.labelSmall,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
          }
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (model.isActive) {
          AssistChip(onClick = {}, label = { Text("مفعّل حالياً ✓") })
        } else if (model.isDownloaded || model.sizeBytes == 0L) {
          Button(
            onClick = onActivate,
            modifier = Modifier.heightIn(min = 48.dp).testTag("voice_model_activate_${model.modelId}")
          ) {
            Text("تفعيل")
          }
        } else {
          OutlinedButton(
            onClick = onDownload,
            enabled = !isDownloadBusy,
            modifier = Modifier.heightIn(min = 48.dp).testTag("voice_model_download_${model.modelId}")
          ) {
            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("تنزيل لمرة واحدة ($sizeMb MB)")
          }
        }
        if (model.isDownloaded && model.sizeBytes > 0L) {
          OutlinedButton(
            onClick = onDelete,
            modifier = Modifier.heightIn(min = 48.dp).testTag("voice_model_delete_${model.modelId}")
          ) {
            Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("حذف")
          }
        }
      }
    }
  }
}

@Composable
private fun VoiceActivityLogsTab(
  isArabic: Boolean,
  uiState: VoiceUiState,
  onClearLogs: () -> Unit
) {
  val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = if (isArabic) "سجل العمليات المحلية (${uiState.activityLogs.size})" else "Activity Logs",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold
      )
      OutlinedButton(
        onClick = onClearLogs,
        modifier = Modifier.heightIn(min = 48.dp).testTag("voice_clear_logs_button")
      ) {
        Text(if (isArabic) "مسح السجل" else "Clear Logs")
      }
    }
    LazyColumn(
      modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 380.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      if (uiState.activityLogs.isEmpty()) {
        item {
          Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            Text(if (isArabic) "لا توجد عمليات مسجلة بعد." else "No logs recorded yet.")
          }
        }
      } else {
        items(uiState.activityLogs, key = { it.id }) { log ->
          Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${log.actionType} • ${log.screenContext}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text(fmt.format(Date(log.timestampMillis)), style = MaterialTheme.typography.labelSmall)
              }
              Text(log.summaryAr, style = MaterialTheme.typography.bodySmall)
              Text(
                text = "الحالة: ${log.executionStatus}",
                style = MaterialTheme.typography.labelSmall,
                color = if (log.executionStatus == "DENIED") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
              )
            }
          }
        }
      }
    }
  }
}
