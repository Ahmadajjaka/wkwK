package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.LinearProgressIndicator
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.DownloadedAudioEntity
import com.example.data.model.DownloadStatus
import com.example.data.model.ReciterProfile
import com.example.ui.theme.AnimatedAudioWaveform
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.viewmodel.AudioPlayerUiState
import java.util.Locale

/**
 * Reusable persistent Media3 ExoPlayer mini-bar component supporting inline reciter switching,
 * play/pause control, and opening the full background player sheet.
 */
@Composable
fun QuranAudioMiniPlayerBar(
  audioState: AudioPlayerUiState,
  onTogglePlayPause: () -> Unit,
  onSwitchReciter: (ReciterProfile) -> Unit,
  onOpenFullPlayer: () -> Unit,
  isCurrentSurahOffline: Boolean = false,
  onStopAudio: () -> Unit = {}
) {
  var reciterMenuOpen by remember { mutableStateOf(false) }

  Surface(
    tonalElevation = 6.dp,
    shadowElevation = 10.dp,
    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    color = EmeraldDeep,
    border = androidx.compose.foundation.BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onOpenFullPlayer() }
      .testTag("mini_audio_player")
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      AnimatedAudioWaveform(
        isPlaying = audioState.isPlaying,
        modifier = Modifier.size(width = 42.dp, height = 26.dp),
        barColor = ChampagneGoldBright
      )
      Spacer(modifier = Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = audioState.activePortionTitle ?: audioState.currentSurahNameAr,
            style = MaterialTheme.typography.titleMedium,
            color = Color(0xFFFAF6EB),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
          )
          if (isCurrentSurahOffline) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
              imageVector = Icons.Filled.OfflinePin,
              contentDescription = "Offline Available",
              tint = ChampagneGoldBright,
              modifier = Modifier.size(16.dp).testTag("mini_player_offline_badge")
            )
          }
          if (audioState.highVolumeBoostEnabled) {
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
              color = ChampagneGold.copy(alpha = 0.25f),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.testTag("mini_player_boost_badge")
            ) {
              Text(
                text = "تضخيم قوي",
                style = MaterialTheme.typography.labelSmall,
                color = ChampagneGoldBright,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
              )
            }
          }
        }
        Text(
          text = audioState.currentReciter?.nameAr ?: "سَكِينَة • التلاوات",
          style = MaterialTheme.typography.labelSmall,
          color = ChampagneGoldBright.copy(alpha = 0.88f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }

      if (audioState.reciters.isNotEmpty()) {
        Box {
          IconButton(
            onClick = { reciterMenuOpen = true },
            modifier = Modifier.size(48.dp).testTag("mini_player_switch_reciter")
          ) {
            Icon(
              imageVector = Icons.Filled.SwapHoriz,
              contentDescription = "Switch Reciter",
              tint = ChampagneGoldBright
            )
          }
          DropdownMenu(
            expanded = reciterMenuOpen,
            onDismissRequest = { reciterMenuOpen = false }
          ) {
            audioState.reciters.forEach { reciter ->
              DropdownMenuItem(
                text = {
                  Column {
                    Text(reciter.nameAr, fontWeight = FontWeight.SemiBold)
                    Text(reciter.riwayah, style = MaterialTheme.typography.labelSmall)
                  }
                },
                onClick = {
                  reciterMenuOpen = false
                  onSwitchReciter(reciter)
                }
              )
            }
          }
        }
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
      ) {
        IconButton(
          onClick = onTogglePlayPause,
          modifier = Modifier.size(48.dp).testTag("mini_player_toggle")
        ) {
          Surface(
            shape = CircleShape,
            color = Color(0xFFFAF6EB),
            modifier = Modifier.size(34.dp)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = "Play/Pause",
                tint = EmeraldDeep,
                modifier = Modifier.size(20.dp)
              )
            }
          }
        }
        Surface(
          onClick = onStopAudio,
          color = MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.testTag("mini_player_stop")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.Stop,
              contentDescription = "توقيف التسجيل",
              tint = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.size(13.dp)
            )
            Text(
              text = "توقيف التسجيل",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onErrorContainer
            )
          }
        }
      }
    }
  }
}

/**
 * Full Media3 ExoPlayer Quran Audio Player component with inline multi-reciter switching,
 * background playback status, persistent notification permission check, repeat & sleep timer,
 * and synchronization with the Mushaf Reader.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranAudioFullPlayerSheet(
  isArabic: Boolean,
  audioState: AudioPlayerUiState,
  onDismiss: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onNext: () -> Unit,
  onPrevious: () -> Unit,
  onSwitchReciter: (ReciterProfile) -> Unit,
  onCycleRepeat: () -> Unit,
  onSpeedChange: (Float) -> Unit,
  onSleepTimerSelect: (Int?) -> Unit,
  onToggleSyncWithQuran: (Boolean) -> Unit,
  onOpenCurrentSurahInReader: (Int) -> Unit,
  onAudioBoostChange: (Boolean, Int) -> Unit = { _, _ -> },
  currentSurahDownload: DownloadedAudioEntity? = null,
  onDownloadCurrentSurah: () -> Unit = {},
  onPauseCurrentDownload: () -> Unit = {},
  onStopAudio: () -> Unit = {}
) {
  val context = LocalContext.current
  var showSleepMenu by remember { mutableStateOf(false) }
  var reciterDropdownOpen by remember { mutableStateOf(false) }
  var notifPermissionGranted by remember {
    mutableStateOf(
      Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  val notifLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    notifPermissionGranted = granted
  }

  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 22.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // Cover Artwork & Animated Waveform
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(180.dp)
          .clip(RoundedCornerShape(22.dp))
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_quran_audio_cover),
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize()
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(Color.Transparent, EmeraldDeep.copy(alpha = 0.90f))
              )
            )
        )
        Column(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(16.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          AnimatedAudioWaveform(
            isPlaying = audioState.isPlaying,
            modifier = Modifier.fillMaxWidth().height(34.dp),
            barColor = ChampagneGoldBright
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = audioState.activePortionTitle ?: audioState.currentSurahNameAr,
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = audioState.currentReciter?.nameAr ?: "",
            style = MaterialTheme.typography.titleMedium,
            color = ChampagneGoldBright
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Inline Reciter Switcher + Background Notification Status
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box {
          AssistChip(
            onClick = { reciterDropdownOpen = true },
            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = {
              Text(
                text = if (isArabic) {
                  "تبديل القارئ: ${audioState.currentReciter?.nameAr ?: "اختر"}"
                } else {
                  "Reciter: ${audioState.currentReciter?.nameEn ?: "Select"}"
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            },
            modifier = Modifier.testTag("player_reciter_switcher")
          )
          DropdownMenu(
            expanded = reciterDropdownOpen,
            onDismissRequest = { reciterDropdownOpen = false }
          ) {
            audioState.reciters.forEach { reciter ->
              DropdownMenuItem(
                text = {
                  Column {
                    Text(reciter.nameAr, fontWeight = FontWeight.Bold)
                    Text("${reciter.riwayah} • ${reciter.category.labelAr}", style = MaterialTheme.typography.labelSmall)
                  }
                },
                onClick = {
                  reciterDropdownOpen = false
                  onSwitchReciter(reciter)
                },
                modifier = Modifier.testTag("player_reciter_option_${reciter.id}")
              )
            }
          }
        }

        // Offline Surah Background Download action right on the ExoPlayer sheet
        when (currentSurahDownload?.status) {
          DownloadStatus.COMPLETED.name -> {
            AssistChip(
              onClick = {},
              leadingIcon = {
                Icon(
                  Icons.Filled.OfflinePin,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp)
                )
              },
              label = { Text(if (isArabic) "محمّلة بدون إنترنت" else "Offline Ready") },
              modifier = Modifier.testTag("player_surah_offline_ready_chip")
            )
          }
          DownloadStatus.DOWNLOADING.name, DownloadStatus.QUEUED.name -> {
            AssistChip(
              onClick = onPauseCurrentDownload,
              leadingIcon = {
                Icon(
                  Icons.Filled.Pause,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp)
                )
              },
              label = {
                val pct = if (currentSurahDownload.fileSizeBytes > 0L) {
                  ((currentSurahDownload.downloadedBytes * 100L) / currentSurahDownload.fileSizeBytes).toInt().coerceIn(0, 99)
                } else 0
                Text(
                  if (currentSurahDownload.status == DownloadStatus.QUEUED.name) {
                    if (isArabic) "في الانتظار..." else "Queued..."
                  } else {
                    if (isArabic) "جاري التحميل $pct%" else "Downloading $pct%"
                  }
                )
              },
              modifier = Modifier.testTag("player_download_surah_button")
            )
          }
          else -> {
            AssistChip(
              onClick = onDownloadCurrentSurah,
              leadingIcon = {
                Icon(
                  if (currentSurahDownload?.status == DownloadStatus.FAILED.name) Icons.Filled.Refresh else Icons.Filled.CloudDownload,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp)
                )
              },
              label = {
                Text(
                  when (currentSurahDownload?.status) {
                    DownloadStatus.PAUSED.name -> if (isArabic) "استكمال التحميل" else "Resume Download"
                    DownloadStatus.FAILED.name -> if (isArabic) "إعادة التحميل" else "Retry Download"
                    else -> if (isArabic) "تحميل السورة" else "Download Surah"
                  }
                )
              },
              modifier = Modifier.testTag("player_download_surah_button")
            )
          }
        }
      }

      if (currentSurahDownload != null && currentSurahDownload.status == DownloadStatus.DOWNLOADING.name) {
        Spacer(modifier = Modifier.height(6.dp))
        val progress = if (currentSurahDownload.fileSizeBytes > 0L) {
          (currentSurahDownload.downloadedBytes.toFloat() / currentSurahDownload.fileSizeBytes).coerceIn(0f, 1f)
        } else 0f
        if (currentSurahDownload.fileSizeBytes > 0L) {
          LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        } else {
          LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .clickable(enabled = !notifPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
          }
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            Icons.Filled.NotificationsActive,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (notifPermissionGranted) {
              if (isArabic) "التشغيل في الخلفية وإشعار التحكم المستمر مفعّلان" else "Background playback & persistent notification active"
            } else {
              if (isArabic) "اضغط لتفعيل إشعار التحكم المستمر بالتلاوة في الخلفية" else "Tap to enable persistent media notification"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      val duration = audioState.durationMs.coerceAtLeast(1L)
      Slider(
        value = (audioState.currentPositionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f),
        onValueChange = { frac -> onSeekTo((frac * duration).toLong()) }
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(formatAudioMillis(audioState.currentPositionMs), style = MaterialTheme.typography.labelSmall)
        Text(formatAudioMillis(audioState.durationMs), style = MaterialTheme.typography.labelSmall)
      }

      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(onClick = onCycleRepeat, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Filled.Repeat, contentDescription = "Repeat")
        }
        IconButton(onClick = onPrevious, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(32.dp))
        }
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier
            .size(64.dp)
            .clickable { onTogglePlayPause() }
            .testTag("full_player_play_pause")
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
              contentDescription = "Play/Pause",
              tint = Color.White,
              modifier = Modifier.size(36.dp)
            )
          }
        }
        IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Filled.SkipNext, contentDescription = "Next", modifier = Modifier.size(32.dp))
        }
        Box {
          IconButton(onClick = { showSleepMenu = true }, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Filled.Bedtime, contentDescription = "Sleep Timer")
          }
          DropdownMenu(expanded = showSleepMenu, onDismissRequest = { showSleepMenu = false }) {
            listOf(null to "إيقاف المؤقت", 15 to "15 دقيقة", 30 to "30 دقيقة", 60 to "60 دقيقة").forEach { (mins, label) ->
              DropdownMenuItem(
                text = { Text(label) },
                onClick = {
                  showSleepMenu = false
                  onSleepTimerSelect(mins)
                }
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
      OutlinedButton(
        onClick = onStopAudio,
        modifier = Modifier.testTag("full_player_stop_button")
      ) {
        Icon(
          imageVector = Icons.Filled.Stop,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.error,
          modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = if (isArabic) "توقيف التسجيل" else "Stop Audio",
          color = MaterialTheme.colorScheme.error
        )
      }

      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        AssistChip(
          onClick = {
            val nextSpeed = when {
              audioState.playbackSpeed < 1.0f -> 1.0f
              audioState.playbackSpeed < 1.25f -> 1.25f
              audioState.playbackSpeed < 1.5f -> 1.5f
              else -> 0.75f
            }
            onSpeedChange(nextSpeed)
          },
          label = { Text("${audioState.playbackSpeed}x") }
        )
        Text(
          text = if (audioState.sleepTimerRemainingMinutes != null) {
            "المؤقت: ${audioState.sleepTimerRemainingMinutes} د"
          } else {
            if (isArabic) audioState.repeatMode.labelAr else audioState.repeatMode.labelEn
          },
          style = MaterialTheme.typography.labelLarge,
          color = ChampagneGold
        )
        OutlinedButton(onClick = {
          onDismiss()
          onOpenCurrentSurahInReader(audioState.currentSurahNumber)
        }) {
          Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (isArabic) "عرض الآيات" else "Open Surah")
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (isArabic) "تضخيم صوت التلاوة العالي" else "Loud Recitation Boost",
            style = MaterialTheme.typography.bodyMedium
          )
        }
        Switch(
          checked = audioState.highVolumeBoostEnabled,
          onCheckedChange = { onAudioBoostChange(it, audioState.audioBoostGainMb) },
          modifier = Modifier.testTag("player_loud_boost_switch")
        )
      }
      if (audioState.highVolumeBoostEnabled) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          listOf(
            1000 to (if (isArabic) "مرتفع +10dB" else "+10dB"),
            1500 to (if (isArabic) "قوي +15dB" else "Strong +15dB"),
            2000 to (if (isArabic) "أقصى +20dB" else "Max +20dB")
          ).forEach { (gain, label) ->
            FilterChip(
              selected = audioState.audioBoostGainMb == gain,
              onClick = { onAudioBoostChange(true, gain) },
              label = { Text(label) }
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = if (isArabic) "مزامنة فتح السورة وتظليل الآيات الموثق" else "Sync Surah Reader",
          style = MaterialTheme.typography.bodyMedium
        )
        Switch(
          checked = audioState.syncWithQuranReader,
          onCheckedChange = onToggleSyncWithQuran
        )
      }
      Spacer(modifier = Modifier.height(20.dp))
    }
  }
}

private fun formatAudioMillis(ms: Long): String {
  val totalSecs = (ms / 1000L).coerceAtLeast(0L)
  val mins = totalSecs / 60L
  val secs = totalSecs % 60L
  return String.format(Locale.US, "%02d:%02d", mins, secs)
}
