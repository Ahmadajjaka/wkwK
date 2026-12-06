package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.sp
import com.example.data.model.AyahItem
import com.example.data.model.RecitationPortionScope
import com.example.data.model.ReciterProfile
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.theme.MamoThemeExtras
import com.example.util.QuranIntegrityValidator

/**
 * Interactive ModalBottomSheet allowing the user to pick ANY reciter and play STRICTLY the
 * selected Ayah, Ayah range, Mushaf Page, or Juz without automatically continuing past it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AyahRecitationPickerSheet(
  isArabic: Boolean,
  anchorAyah: AyahItem?,
  surahNumber: Int,
  surahNameAr: String,
  maxAyahInSurah: Int,
  pageNumber: Int,
  initialJuzNumber: Int,
  initialScope: RecitationPortionScope = RecitationPortionScope.SINGLE_AYAH,
  reciters: List<ReciterProfile>,
  activeReciter: ReciterProfile?,
  onDismiss: () -> Unit,
  onStartAyahOrRangePortion: (reciter: ReciterProfile, surahNumber: Int, startAyah: Int, endAyah: Int, repeatPortion: Boolean) -> Unit,
  onStartPagePortion: (reciter: ReciterProfile, pageNumber: Int, repeatPortion: Boolean) -> Unit,
  onStartJuzPortion: (reciter: ReciterProfile, juzNumber: Int, repeatPortion: Boolean) -> Unit
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedReciter by remember(activeReciter, reciters) {
    mutableStateOf(activeReciter ?: reciters.firstOrNull())
  }
  var selectedScope by remember(initialScope) { mutableStateOf(initialScope) }
  var startAyah by remember(anchorAyah, surahNumber) {
    mutableIntStateOf((anchorAyah?.numberInSurah ?: 1).coerceIn(1, maxAyahInSurah.coerceAtLeast(1)))
  }
  var endAyah by remember(anchorAyah, surahNumber, maxAyahInSurah) {
    mutableIntStateOf(((anchorAyah?.numberInSurah ?: 1) + 2).coerceIn(1, maxAyahInSurah.coerceAtLeast(1)))
  }
  var selectedJuz by remember(initialJuzNumber) {
    mutableIntStateOf(initialJuzNumber.coerceIn(1, 30))
  }
  var repeatPortion by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          Icons.Filled.RecordVoiceOver,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = if (isArabic) "اختر القارئ والجزء المحدد فقط" else "Choose Reciter & Exact Portion",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
          Text(
            text = if (isArabic) {
              "سيقرأ القارئ الجزء الذي تحدده فقط ويتوقف تلقائياً عند نهايته"
            } else {
              "Plays strictly the selected portion and stops at its boundary"
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      if (anchorAyah != null) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, MamoThemeExtras.colors.goldAccent.copy(alpha = 0.65f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(
              text = "$surahNameAr • آية ${QuranIntegrityValidator.toArabicIndicDigits(anchorAyah.numberInSurah)}",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = anchorAyah.textUthmani,
              fontFamily = AmiriQuranFont,
              fontSize = 18.sp,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }

      // 1. Portion Scope Selection
      Text(
        text = if (isArabic) "١. حدد الجزء المطلوب تلاوته:" else "1. Select Portion:",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.secondary
      )
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        RecitationPortionScope.entries.forEach { scope ->
          if (anchorAyah == null && (scope == RecitationPortionScope.SINGLE_AYAH || scope == RecitationPortionScope.AYAH_RANGE)) {
            return@forEach
          }
          FilterChip(
            selected = selectedScope == scope,
            onClick = { selectedScope = scope },
            label = { Text(if (isArabic) scope.labelAr else scope.labelEn) },
            modifier = Modifier.testTag("portion_scope_${scope.name}")
          )
        }
      }

      // Scope-specific controls
      when (selectedScope) {
        RecitationPortionScope.AYAH_RANGE -> {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(if (isArabic) "من الآية:" else "From Ayah:", fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                  IconButton(
                    onClick = {
                      startAyah = (startAyah - 1).coerceAtLeast(1)
                      if (endAyah < startAyah) endAyah = startAyah
                    },
                    modifier = Modifier.size(48.dp)
                  ) { Icon(Icons.Filled.Remove, contentDescription = "Dec start") }
                  Text("$startAyah", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  IconButton(
                    onClick = {
                      startAyah = (startAyah + 1).coerceAtMost(maxAyahInSurah.coerceAtLeast(1))
                      if (endAyah < startAyah) endAyah = startAyah
                    },
                    modifier = Modifier.size(48.dp)
                  ) { Icon(Icons.Filled.Add, contentDescription = "Inc start") }
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(if (isArabic) "إلى الآية:" else "To Ayah:", fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                  IconButton(
                    onClick = { endAyah = (endAyah - 1).coerceAtLeast(startAyah) },
                    modifier = Modifier.size(48.dp)
                  ) { Icon(Icons.Filled.Remove, contentDescription = "Dec end") }
                  Text("$endAyah", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  IconButton(
                    onClick = { endAyah = (endAyah + 1).coerceAtMost(maxAyahInSurah.coerceAtLeast(1)) },
                    modifier = Modifier.size(48.dp)
                  ) { Icon(Icons.Filled.Add, contentDescription = "Inc end") }
                }
              }
            }
          }
        }
        RecitationPortionScope.SELECTED_JUZ -> {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = if (isArabic) "الجزء المختار: $selectedJuz / 30" else "Selected Juz: $selectedJuz / 30",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                  onClick = { selectedJuz = (selectedJuz - 1).coerceAtLeast(1) },
                  modifier = Modifier.size(48.dp)
                ) { Icon(Icons.Filled.Remove, contentDescription = "Prev Juz") }
                IconButton(
                  onClick = { selectedJuz = (selectedJuz + 1).coerceAtMost(30) },
                  modifier = Modifier.size(48.dp)
                ) { Icon(Icons.Filled.Add, contentDescription = "Next Juz") }
              }
            }
          }
        }
        else -> Unit
      }

      // Repeat Toggle
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = if (isArabic) "تكرار هذا الجزء المحدد للحفظ (بدلاً من التوقف)" else "Repeat selected portion (instead of stopping)",
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.weight(1f)
        )
        Switch(
          checked = repeatPortion,
          onCheckedChange = { repeatPortion = it },
          modifier = Modifier.testTag("portion_repeat_switch")
        )
      }

      // 2. Reciter Selection
      Text(
        text = if (isArabic) "٢. اختر القارئ (${reciters.size}):" else "2. Choose Reciter:",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.secondary
      )

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        reciters.forEach { reciter ->
          val isChosen = selectedReciter?.id == reciter.id
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { selectedReciter = reciter }
              .testTag("picker_reciter_${reciter.id}"),
            colors = CardDefaults.cardColors(
              containerColor = if (isChosen) {
                MaterialTheme.colorScheme.primaryContainer
              } else {
                MaterialTheme.colorScheme.surface
              }
            ),
            border = if (isChosen) {
              BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            } else {
              BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            }
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = reciter.nameAr,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "${reciter.riwayah} • ${reciter.category.labelAr}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              if (isChosen) {
                Icon(
                  Icons.Filled.CheckCircle,
                  contentDescription = "Selected",
                  tint = MaterialTheme.colorScheme.primary
                )
              }
            }
          }
        }
      }

      // Action Button
      Button(
        onClick = {
          val rec = selectedReciter ?: reciters.firstOrNull()
          if (rec != null) {
            when (selectedScope) {
              RecitationPortionScope.SINGLE_AYAH -> {
                val targetA = anchorAyah?.numberInSurah ?: startAyah
                onStartAyahOrRangePortion(rec, surahNumber, targetA, targetA, repeatPortion)
              }
              RecitationPortionScope.AYAH_RANGE -> {
                onStartAyahOrRangePortion(rec, surahNumber, startAyah, endAyah, repeatPortion)
              }
              RecitationPortionScope.CURRENT_PAGE -> {
                onStartPagePortion(rec, pageNumber, repeatPortion)
              }
              RecitationPortionScope.SELECTED_JUZ -> {
                onStartJuzPortion(rec, selectedJuz, repeatPortion)
              }
            }
            onDismiss()
          }
        },
        enabled = (selectedReciter ?: reciters.firstOrNull()) != null,
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("picker_start_portion_play")
      ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (isArabic) "استماع للجزء المحدد فقط" else "Play Selected Portion Only",
          fontWeight = FontWeight.Bold
        )
      }
      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}
