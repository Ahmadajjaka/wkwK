package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.DownloadedAudioEntity
import com.example.data.model.AudioQuality
import com.example.data.model.DownloadStatus
import com.example.data.model.RecitationCategory
import com.example.data.model.ReciterProfile
import com.example.data.model.SurahSummary
import com.example.ui.components.InlineVoiceMicButton
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.theme.AnimatedAudioWaveform
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MamoThemeExtras
import com.example.ui.theme.SakinaOctagonMedallion
import com.example.ui.theme.WarmIvoryBackground
import com.example.ui.viewmodel.AudioPlayerUiState
import com.example.util.QuranIntegrityValidator
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioLibraryScreen(
  isArabic: Boolean,
  audioState: AudioPlayerUiState,
  surahs: List<SurahSummary>,
  downloads: List<DownloadedAudioEntity>,
  usedStorageBytes: Long,
  availableStorageMb: Long,
  onSelectCategory: (RecitationCategory) -> Unit,
  onSelectQuality: (AudioQuality) -> Unit,
  onSelectReciter: (ReciterProfile) -> Unit,
  onPlaySurah: (ReciterProfile, Int) -> Unit,
  onPlayQueueFrom: (ReciterProfile, Int) -> Unit,
  onEnqueueSurah: (ReciterProfile, Int) -> Unit,
  onDownloadSurah: (ReciterProfile, Int) -> Unit,
  onPauseDownload: (String, Int) -> Unit,
  onDeleteDownload: (String, Int) -> Unit,
  onDownloadJuzAmma: (ReciterProfile) -> Unit,
  onDownloadFullMushaf: (ReciterProfile) -> Unit,
  onClearStorageWarning: () -> Unit,
  onOpenFullPlayer: () -> Unit,
  onClearAudioError: () -> Unit = {},
  onPauseAllDownloads: () -> Unit = {},
  onResumeAllDownloads: () -> Unit = {},
  onToggleWifiOnlyDownloads: (Boolean) -> Unit = {},
  onVoiceMicClick: () -> Unit = {},
  isVoiceListeningHere: Boolean = false
) {
  var showStorageManager by remember { mutableStateOf(false) }
  var qualityMenuOpen by remember { mutableStateOf(false) }
  var audioSearchQuery by remember { mutableStateOf("") }
  val goldAccent = MamoThemeExtras.colors.goldAccent

  val filteredReciters = remember(audioState.reciters, audioState.selectedCategory, audioSearchQuery) {
    val byCat = if (audioState.selectedCategory == RecitationCategory.ALL) {
      audioState.reciters
    } else {
      val exact = audioState.reciters.filter { it.category == audioState.selectedCategory }
      exact.ifEmpty { audioState.reciters }
    }
    val q = audioSearchQuery.trim()
    if (q.isBlank()) byCat
    else {
      val matches = byCat.filter {
        it.nameAr.contains(q, ignoreCase = true) || it.nameEn.contains(q, ignoreCase = true)
      }
      matches.ifEmpty { byCat }
    }
  }
  val activeReciter = audioState.currentReciter ?: filteredReciters.firstOrNull()

  Column(modifier = Modifier.fillMaxSize()) {
    // Top Header matching Mockup 3 ("التلاوات")
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      IconButton(
        onClick = { showStorageManager = true },
        modifier = Modifier.size(48.dp).testTag("audio_storage_manager_button")
      ) {
        Icon(
          Icons.Filled.Storage,
          contentDescription = "Storage Manager",
          tint = MaterialTheme.colorScheme.primary
        )
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
        Text(
          text = if (isArabic) "التلاوات" else "Recitations",
          fontFamily = AmiriQuranFont,
          fontSize = 26.sp,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary
        )
        Text(
          text = if (isArabic) "${audioState.reciters.size} قارئاً معتمداً" else "${audioState.reciters.size} Verified Reciters",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        InlineVoiceMicButton(
          tagSuffix = "audio",
          isListeningHere = isVoiceListeningHere,
          onClick = onVoiceMicClick,
          contentDescriptionText = if (isArabic) "أمر صوتي للتلاوات" else "Audio Voice Command"
        )
        Box {
          OutlinedButton(
            onClick = { qualityMenuOpen = true },
            shape = RoundedCornerShape(50),
            modifier = Modifier.testTag("audio_quality_button")
          ) {
            Text(audioState.selectedQuality.bitrateLabel, fontSize = 11.sp)
          }
          DropdownMenu(expanded = qualityMenuOpen, onDismissRequest = { qualityMenuOpen = false }) {
            AudioQuality.entries.forEach { q ->
              DropdownMenuItem(
                text = { Text(if (isArabic) q.labelAr else q.labelEn) },
                onClick = {
                  qualityMenuOpen = false
                  onSelectQuality(q)
                }
              )
            }
          }
        }
      }
    }

    // Rounded Search Input (Mockup 3)
    OutlinedTextField(
      value = audioSearchQuery,
      onValueChange = { audioSearchQuery = it },
      placeholder = { Text(if (isArabic) "ابحث عن قارئ أو سورة" else "Search reciter or surah") },
      leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
      trailingIcon = {
        SakinaOctagonMedallion(
          text = "۞",
          size = 26.dp,
          fillColor = MaterialTheme.colorScheme.primaryContainer,
          borderColor = goldAccent,
          textColor = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(end = 6.dp)
        )
      },
      singleLine = true,
      shape = RoundedCornerShape(50),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .testTag("audio_search_field")
    )

    Spacer(modifier = Modifier.height(8.dp))

    // Category Chips
    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      items(RecitationCategory.entries) { cat ->
        FilterChip(
          selected = audioState.selectedCategory == cat,
          onClick = { onSelectCategory(cat) },
          label = { Text(if (isArabic) cat.labelAr else cat.labelEn) }
        )
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    if (!audioState.audioPlaybackError.isNullOrBlank()) {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 4.dp)
          .testTag("audio_playback_error_card")
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = audioState.audioPlaybackError,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.weight(1f)
          )
          TextButton(onClick = onClearAudioError) {
            Text(if (isArabic) "إغلاق" else "Dismiss")
          }
        }
      }
    }

    if (audioState.isLoadingReciters) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    } else if (!audioState.reciterError.isNullOrBlank()) {
      Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(audioState.reciterError)
      }
    } else {
      LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag("audio_lazy_column")
      ) {
        // Emerald Hero Card: "استمع للقرآن الكريم" with golden waveform & play circle (Mockup 3)
        if (activeReciter != null) {
          item {
            Card(
              shape = RoundedCornerShape(22.dp),
              border = BorderStroke(1.2.dp, goldAccent.copy(alpha = 0.7f)),
              elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  if (audioState.hasActivePlaybackSession) {
                    onOpenFullPlayer()
                  } else {
                    onPlaySurah(activeReciter, 1)
                  }
                }
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(
                    Brush.horizontalGradient(listOf(EmeraldDeep, EmeraldPrimary))
                  )
                  .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                AnimatedAudioWaveform(
                  isPlaying = audioState.isPlaying,
                  modifier = Modifier
                    .weight(0.9f)
                    .height(44.dp),
                  barColor = ChampagneGoldBright
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                  modifier = Modifier.weight(1.2f),
                  horizontalAlignment = Alignment.CenterHorizontally
                ) {
                  Text(
                    text = if (isArabic) "استمع للقرآن الكريم" else "Listen to the Quran",
                    fontFamily = AmiriQuranFont,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmIvoryBackground,
                    textAlign = TextAlign.Center
                  )
                  Spacer(modifier = Modifier.height(8.dp))
                  Surface(
                    shape = CircleShape,
                    color = ChampagneGoldBright,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                      .size(44.dp)
                      .clickable { onPlaySurah(activeReciter, audioState.currentSurahNumber.coerceAtLeast(1)) }
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isArabic) "تشغيل التلاوة" else "Play Recitation",
                        tint = EmeraldDeep,
                        modifier = Modifier.size(26.dp)
                      )
                    }
                  }
                }
              }
            }
          }
        }

        // Horizontal Reciter Selector (Mockup 3: "القراء")
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              SakinaOctagonMedallion(
                text = "۞",
                size = 24.dp,
                fillColor = EmeraldPrimary,
                borderColor = goldAccent,
                textColor = ChampagneGoldBright
              )
              Text(
                text = if (isArabic) "القراء" else "Reciters",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
              )
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filteredReciters, key = { it.id }) { reciter ->
              val isSelected = activeReciter?.id == reciter.id
              Card(
                modifier = Modifier
                  .width(136.dp)
                  .testTag("reciter_card_${reciter.id}")
                  .border(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) goldAccent else goldAccent.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(18.dp)
                  )
                  .clickable { onSelectReciter(reciter) },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                  containerColor = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                  } else MaterialTheme.colorScheme.surface
                )
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  if (!reciter.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                      model = reciter.imageUrl,
                      contentDescription = reciter.nameAr,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.size(54.dp).clip(CircleShape)
                    )
                  } else {
                    Box(
                      modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(EmeraldDeep)
                        .border(1.5.dp, ChampagneGold, CircleShape),
                      contentAlignment = Alignment.Center
                    ) {
                      Text(
                        text = reciter.nameAr.take(2),
                        fontFamily = AmiriQuranFont,
                        color = ChampagneGoldBright,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                      )
                    }
                  }
                  Text(
                    text = reciter.nameAr,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                  )
                  Text(
                    text = reciter.riwayah,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                  )
                  Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(30.dp)
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                      )
                    }
                  }
                }
              }
            }
          }
        }

        // Batch Actions for Selected Reciter
        if (activeReciter != null) {
          item {
            Card(
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.35f)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = activeReciter.nameAr,
                      style = MaterialTheme.typography.titleLarge,
                      color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                      text = "${activeReciter.riwayah} • ${activeReciter.availableSurahs.size} سورة متاحة",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                  Button(onClick = { onOpenFullPlayer() }) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isArabic) "المشغل" else "Player")
                  }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedButton(
                    onClick = { onPlayQueueFrom(activeReciter, 1) },
                    modifier = Modifier.weight(1f)
                  ) {
                    Text(if (isArabic) "تشغيل المصحف متتالياً" else "Play Queue")
                  }
                  OutlinedButton(
                    onClick = { onDownloadJuzAmma(activeReciter) },
                    modifier = Modifier.weight(1f)
                  ) {
                    Text(if (isArabic) "تنزيل جزء عمّ" else "DL Juz Amma")
                  }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                  onClick = { onDownloadFullMushaf(activeReciter) },
                  modifier = Modifier.fillMaxWidth().testTag("download_full_mushaf_button")
                ) {
                  Icon(Icons.Filled.CloudDownload, contentDescription = null)
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(if (isArabic) "تنزيل المصحف الكامل دون إنترنت (114 سورة)" else "Download Full Mushaf (114)")
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                      Icons.Filled.Wifi,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                      tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = if (isArabic) "التنزيل عبر Wi-Fi فقط في الخلفية" else "Download on Wi-Fi only",
                      style = MaterialTheme.typography.bodySmall
                    )
                  }
                  Switch(
                    checked = audioState.wifiOnlyDownloads,
                    onCheckedChange = onToggleWifiOnlyDownloads,
                    modifier = Modifier.testTag("wifi_only_download_switch")
                  )
                }
              }
            }
          }

          val activeOrQueuedDownloads = downloads.count {
            it.status == DownloadStatus.DOWNLOADING.name || it.status == DownloadStatus.QUEUED.name
          }
          val pausedOrFailedDownloads = downloads.count {
            it.status == DownloadStatus.PAUSED.name || it.status == DownloadStatus.FAILED.name
          }
          val completedDownloadsCount = downloads.count { it.status == DownloadStatus.COMPLETED.name }

          if (activeOrQueuedDownloads > 0 || pausedOrFailedDownloads > 0 || audioState.activeWorkCount > 0 || audioState.queuedWorkCount > 0) {
            item {
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth().testTag("workmanager_queue_banner")
              ) {
                Column(modifier = Modifier.padding(14.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = if (isArabic) "مدير التنزيل في الخلفية (WorkManager)" else "Background Download Queue (WorkManager)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                      )
                      Text(
                        text = if (isArabic) {
                          "نشط: ${maxOf(audioState.activeWorkCount, downloads.count { it.status == DownloadStatus.DOWNLOADING.name })} • بالانتظار: ${maxOf(audioState.queuedWorkCount, downloads.count { it.status == DownloadStatus.QUEUED.name })} • متوقف: $pausedOrFailedDownloads • مكتمل: $completedDownloadsCount"
                        } else {
                          "Active: ${maxOf(audioState.activeWorkCount, downloads.count { it.status == DownloadStatus.DOWNLOADING.name })} • Queued: ${maxOf(audioState.queuedWorkCount, downloads.count { it.status == DownloadStatus.QUEUED.name })} • Paused: $pausedOrFailedDownloads • Ready: $completedDownloadsCount"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                      )
                    }
                  }
                  Spacer(modifier = Modifier.height(8.dp))
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (activeOrQueuedDownloads > 0) {
                      OutlinedButton(
                        onClick = onPauseAllDownloads,
                        modifier = Modifier.weight(1f).testTag("pause_all_downloads_button")
                      ) {
                        Icon(Icons.Filled.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isArabic) "إيقاف الكل مؤقتاً" else "Pause All")
                      }
                    }
                    if (pausedOrFailedDownloads > 0) {
                      Button(
                        onClick = onResumeAllDownloads,
                        modifier = Modifier.weight(1f).testTag("resume_all_downloads_button")
                      ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isArabic) "استكمال المتوقف" else "Resume All")
                      }
                    }
                  }
                }
              }
            }
          }

          val rawListToShow = if (surahs.isNotEmpty()) surahs else (1..114).map {
            SurahSummary(it, "سورة رقم $it", "Surah $it", "", 0)
          }
          val qSurah = audioSearchQuery.trim()
          val listToShow = rawListToShow.filter {
            it.number in activeReciter.availableSurahs &&
              (qSurah.isBlank() || it.nameAr.contains(qSurah, ignoreCase = true) ||
                it.nameEn.contains(qSurah, ignoreCase = true) ||
                it.number.toString() == qSurah)
          }.ifEmpty { rawListToShow.filter { it.number in activeReciter.availableSurahs } }

          item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              SakinaOctagonMedallion(
                text = "۞",
                size = 24.dp,
                fillColor = EmeraldPrimary,
                borderColor = goldAccent,
                textColor = ChampagneGoldBright
              )
              Text(
                text = if (isArabic) "السور" else "Surahs",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
              )
            }
          }

          items(listToShow, key = { "${activeReciter.id}_${it.number}" }) { surah ->
            val dl = downloads.firstOrNull {
              it.reciterId == activeReciter.id && it.surahNumber == surah.number
            }
            val isCurrent = audioState.currentReciter?.id == activeReciter.id &&
              audioState.currentSurahNumber == surah.number

            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(16.dp),
              border = BorderStroke(
                width = if (isCurrent) 1.5.dp else 1.dp,
                color = if (isCurrent) goldAccent else goldAccent.copy(alpha = 0.30f)
              ),
              colors = CardDefaults.cardColors(
                containerColor = if (isCurrent) {
                  MaterialTheme.colorScheme.primaryContainer
                } else MaterialTheme.colorScheme.surface
              )
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  SakinaOctagonMedallion(
                    text = if (isArabic) QuranIntegrityValidator.toArabicIndicDigits(surah.number) else "${surah.number}",
                    size = 40.dp,
                    fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    borderColor = goldAccent,
                    textColor = MaterialTheme.colorScheme.primary
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = surah.nameAr,
                      fontFamily = AmiriQuranFont,
                      fontSize = 20.sp,
                      fontWeight = FontWeight.Bold
                    )
                    val subtitleText = when (dl?.status) {
                      DownloadStatus.COMPLETED.name -> {
                        val mb = String.format(Locale.US, "%.1f", dl.fileSizeBytes / (1024f * 1024f))
                        if (isArabic) "${activeReciter.nameAr} • متاح بدون إنترنت ($mb م.ب)" else "${activeReciter.nameEn} • Offline Ready ($mb MB)"
                      }
                      DownloadStatus.DOWNLOADING.name -> {
                        val pct = if (dl.fileSizeBytes > 0L) ((dl.downloadedBytes * 100L) / dl.fileSizeBytes).toInt().coerceIn(0, 99) else 0
                        if (isArabic) "جاري التحميل في الخلفية $pct%..." else "Downloading in background $pct%..."
                      }
                      DownloadStatus.QUEUED.name -> {
                        if (isArabic) "في قائمة الانتظار بالخلفية..." else "Queued for background download..."
                      }
                      DownloadStatus.PAUSED.name -> {
                        if (isArabic) "متوقف مؤقتاً (${dl.downloadedBytes / 1024} ك.ب محفوظة)" else "Paused (${dl.downloadedBytes / 1024} KB saved)"
                      }
                      DownloadStatus.FAILED.name -> {
                        if (isArabic) "تعذر التحميل • اضغط لإعادة المحاولة" else "Download failed • Tap to retry"
                      }
                      else -> activeReciter.nameAr
                    }
                    Text(
                      text = subtitleText,
                      style = MaterialTheme.typography.bodySmall,
                      color = when (dl?.status) {
                        DownloadStatus.COMPLETED.name -> MaterialTheme.colorScheme.primary
                        DownloadStatus.FAILED.name -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                      },
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                  IconButton(onClick = { onPlaySurah(activeReciter, surah.number) }) {
                    Icon(
                      imageVector = if (isCurrent && audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                      contentDescription = "Play Surah",
                      tint = MaterialTheme.colorScheme.primary
                    )
                  }
                  IconButton(onClick = { onEnqueueSurah(activeReciter, surah.number) }) {
                    Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = "Add to Queue")
                  }
                  when (dl?.status) {
                    DownloadStatus.DOWNLOADING.name -> {
                      IconButton(
                        onClick = { onPauseDownload(activeReciter.id, surah.number) },
                        modifier = Modifier.testTag("surah_download_pause_${surah.number}")
                      ) {
                        Icon(Icons.Filled.Pause, contentDescription = "Pause Download", tint = MaterialTheme.colorScheme.secondary)
                      }
                    }
                    DownloadStatus.QUEUED.name -> {
                      IconButton(
                        onClick = { onPauseDownload(activeReciter.id, surah.number) },
                        modifier = Modifier.testTag("surah_download_pause_${surah.number}")
                      ) {
                        Icon(Icons.Filled.HourglassTop, contentDescription = "Queued (Tap to Pause)", tint = MaterialTheme.colorScheme.secondary)
                      }
                    }
                    DownloadStatus.PAUSED.name -> {
                      IconButton(
                        onClick = { onDownloadSurah(activeReciter, surah.number) },
                        modifier = Modifier.testTag("surah_download_resume_${surah.number}")
                      ) {
                        Icon(Icons.Filled.Download, contentDescription = "Resume Download", tint = MaterialTheme.colorScheme.primary)
                      }
                    }
                    DownloadStatus.FAILED.name -> {
                      IconButton(
                        onClick = { onDownloadSurah(activeReciter, surah.number) },
                        modifier = Modifier.testTag("surah_download_retry_${surah.number}")
                      ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Retry Download", tint = MaterialTheme.colorScheme.error)
                      }
                    }
                    DownloadStatus.COMPLETED.name -> {
                      IconButton(
                        onClick = { onDeleteDownload(activeReciter.id, surah.number) },
                        modifier = Modifier.testTag("surah_download_delete_${surah.number}")
                      ) {
                        Icon(Icons.Filled.OfflinePin, contentDescription = "Downloaded (Tap to Delete)", tint = MaterialTheme.colorScheme.primary)
                      }
                    }
                    else -> {
                      IconButton(
                        onClick = { onDownloadSurah(activeReciter, surah.number) },
                        modifier = Modifier.testTag("surah_download_start_${surah.number}")
                      ) {
                        Icon(Icons.Filled.Download, contentDescription = "Download Surah")
                      }
                    }
                  }
                }
                when (dl?.status) {
                  DownloadStatus.DOWNLOADING.name -> {
                    if (dl.fileSizeBytes > 0L) {
                      LinearProgressIndicator(
                        progress = { (dl.downloadedBytes.toFloat() / dl.fileSizeBytes).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                      )
                    } else {
                      LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                    }
                  }
                  DownloadStatus.QUEUED.name -> {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                  }
                  DownloadStatus.PAUSED.name -> {
                    if (dl.fileSizeBytes > 0L) {
                      LinearProgressIndicator(
                        progress = { (dl.downloadedBytes.toFloat() / dl.fileSizeBytes).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        color = MaterialTheme.colorScheme.secondary
                      )
                    }
                  }
                }
              }
            }
          }
        }
        item { Spacer(modifier = Modifier.height(84.dp)) }
      }
    }
  }

  if (!audioState.storageWarning.isNullOrBlank()) {
    AlertDialog(
      onDismissRequest = onClearStorageWarning,
      title = { Text(if (isArabic) "تنبيه مساحة التخزين" else "Storage Warning") },
      text = { Text(audioState.storageWarning) },
      confirmButton = {
        TextButton(onClick = onClearStorageWarning) {
          Text(if (isArabic) "حسناً" else "OK")
        }
      }
    )
  }

  if (showStorageManager) {
    ModalBottomSheet(onDismissRequest = { showStorageManager = false }) {
      Column(modifier = Modifier.padding(20.dp)) {
        Text(
          text = if (isArabic) "إدارة تنزيلات التلاوات دون إنترنت" else "Offline Audio Storage",
          style = MaterialTheme.typography.titleLarge
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = if (isArabic) {
            "المستخدم: ${usedStorageBytes / (1024 * 1024)} ميجابايت • المتاح بالجهاز: $availableStorageMb ميجابايت"
          } else {
            "Used: ${usedStorageBytes / (1024 * 1024)} MB • Free: $availableStorageMb MB"
          },
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        if (downloads.isEmpty()) {
          Text(if (isArabic) "لا توجد تلاوات محمّلة حالياً." else "No offline audio downloaded yet.")
        } else {
          LazyColumn(
            modifier = Modifier.height(280.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            items(downloads, key = { "${it.reciterId}_${it.surahNumber}" }) { item ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("${item.surahNameAr} • ${item.reciterNameAr}", style = MaterialTheme.typography.titleMedium)
                  val statusAr = when (item.status) {
                    DownloadStatus.COMPLETED.name -> "مكتمل بدون إنترنت"
                    DownloadStatus.DOWNLOADING.name -> "جاري التنزيل"
                    DownloadStatus.QUEUED.name -> "في الانتظار"
                    DownloadStatus.PAUSED.name -> "متوقف مؤقتاً"
                    DownloadStatus.FAILED.name -> "فشل التنزيل"
                    else -> item.status
                  }
                  Text(
                    "${if (isArabic) statusAr else item.status} • ${item.downloadedBytes / 1024} KB",
                    style = MaterialTheme.typography.labelSmall
                  )
                }
                IconButton(onClick = { onDeleteDownload(item.reciterId, item.surahNumber) }) {
                  Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(20.dp))
      }
    }
  }
}
