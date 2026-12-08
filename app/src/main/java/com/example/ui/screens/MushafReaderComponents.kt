package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.LocalAppSettings
import com.example.data.model.AyahItem
import com.example.data.model.HizbIndexEntry
import com.example.data.model.JuzIndexEntry
import com.example.data.model.TafsirEdition
import com.example.data.model.TranslationLanguage
import com.example.ui.theme.KfgqpcUthmanicHafsFont
import com.example.ui.theme.MamoThemeExtras
import com.example.ui.viewmodel.QuranUiState
import com.example.util.QuranIntegrityValidator
import kotlin.math.ceil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AyahCommentaryBottomSheet(
  isArabic: Boolean,
  ayah: AyahItem,
  surahName: String,
  quranState: QuranUiState,
  onDismiss: () -> Unit,
  onSelectTafsirEdition: (TafsirEdition) -> Unit,
  onSelectTranslationLang: (TranslationLanguage) -> Unit
) {
  var transMenuOpen by remember { mutableStateOf(false) }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Strictly isolated Verified Quranic Verse Panel
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Filled.Verified,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (isArabic) {
                "$surahName • الآية ${ayah.numberInSurah} • النص العثماني الموثق"
              } else {
                "$surahName • Ayah ${ayah.numberInSurah} • Verified Uthmani"
              },
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary
            )
          }
          Text(
            text = ayah.textUthmani,
            fontFamily = KfgqpcUthmanicHafsFont,
            fontSize = 22.sp,
            lineHeight = 40.sp,
            color = MaterialTheme.colorScheme.onPrimaryContainer
          )
        }
      }

      // Tafsir Selector & Body (clearly separated from Quranic text)
      Text(
        text = if (isArabic) "التفسير المعتمد" else "Authentic Tafsir",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.secondary
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TafsirEdition.entries.forEach { edition ->
          FilterChip(
            selected = quranState.selectedTafsirEdition == edition,
            onClick = { onSelectTafsirEdition(edition) },
            label = { Text(if (isArabic) edition.labelAr else edition.labelEn) },
            modifier = Modifier.testTag("tafsir_edition_${edition.name}")
          )
        }
      }

      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          if (quranState.isLoadingTafsir) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp))
          } else {
            val body = quranState.tafsirText.ifBlank {
              quranState.tafsirError ?: if (isArabic) "التفسير غير متوفر حالياً." else "Tafsir unavailable."
            }
            Text(text = body, style = MaterialTheme.typography.bodyLarge, lineHeight = 26.sp)
          }
        }
      }

      // Multi-language Translation Panel
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = if (isArabic) "ترجمة معاني الآية" else "Meaning Translation",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary
        )
        Box {
          AssistChip(
            onClick = { transMenuOpen = true },
            label = { Text(quranState.selectedTranslationLang.label.substringBefore(" •")) },
            leadingIcon = { Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(16.dp)) },
            modifier = Modifier.testTag("translation_lang_selector")
          )
          DropdownMenu(expanded = transMenuOpen, onDismissRequest = { transMenuOpen = false }) {
            TranslationLanguage.entries.forEach { lang ->
              DropdownMenuItem(
                text = { Text(lang.label) },
                onClick = {
                  transMenuOpen = false
                  onSelectTranslationLang(lang)
                }
              )
            }
          }
        }
      }

      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          if (quranState.isLoadingTranslation) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp))
          } else {
            val trans = quranState.translationText.ifBlank {
              quranState.translationError ?: if (isArabic) "اضغط لاختيار لغة الترجمة عند الاتصال بالإنترنت." else "Translation unavailable offline."
            }
            Text(text = trans, style = MaterialTheme.typography.bodyLarge)
          }
        }
      }
      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}

@Composable
fun JuzAndHizbIndexList(
  isArabic: Boolean,
  juzList: List<JuzIndexEntry>,
  hizbList: List<HizbIndexEntry>,
  onOpenPage: (Int) -> Unit,
  onPlayJuz: ((Int) -> Unit)? = null
) {
  var showHizb by remember { mutableStateOf(false) }

  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      FilterChip(
        selected = !showHizb,
        onClick = { showHizb = false },
        label = { Text(if (isArabic) "الأجزاء (30)" else "Juz (30)") },
        modifier = Modifier.testTag("index_juz_chip")
      )
      FilterChip(
        selected = showHizb,
        onClick = { showHizb = true },
        label = { Text(if (isArabic) "الأحزاب (60)" else "Hizb (60)") },
        modifier = Modifier.testTag("index_hizb_chip")
      )
    }

    LazyColumn(
      contentPadding = PaddingValues(vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      if (!showHizb) {
        items(juzList, key = { it.juzNumber }) { juz ->
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("juz_card_${juz.juzNumber}")
              .clickable { onOpenPage(juz.startPage) }
          ) {
            Row(
              modifier = Modifier.padding(14.dp).fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(juz.titleAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                  text = "${juz.startSurahNameAr} • آية ${juz.startAyah}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = if (isArabic) "ص ${QuranIntegrityValidator.toArabicIndicDigits(juz.startPage)}" else "P.${juz.startPage}",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary
                )
                if (onPlayJuz != null) {
                  IconButton(
                    onClick = { onPlayJuz(juz.juzNumber) },
                    modifier = Modifier.size(48.dp).testTag("juz_play_${juz.juzNumber}")
                  ) {
                    Icon(
                      imageVector = Icons.Filled.PlayArrow,
                      contentDescription = if (isArabic) "استماع للجزء فقط" else "Play Juz Only",
                      tint = MaterialTheme.colorScheme.secondary
                    )
                  }
                }
              }
            }
          }
        }
      } else {
        items(hizbList, key = { it.hizbNumber }) { hizb ->
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("hizb_card_${hizb.hizbNumber}")
              .clickable { onOpenPage(hizb.startPage) }
          ) {
            Row(
              modifier = Modifier.padding(14.dp).fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Text(
                  text = if (isArabic) {
                    "الحزب ${QuranIntegrityValidator.toArabicIndicDigits(hizb.hizbNumber)} (الجزء ${hizb.juzNumber})"
                  } else {
                    "Hizb ${hizb.hizbNumber} (Juz ${hizb.juzNumber})"
                  },
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "${hizb.startSurahNameAr} • آية ${hizb.startAyah}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Text(
                text = if (isArabic) "ص ${QuranIntegrityValidator.toArabicIndicDigits(hizb.startPage)}" else "P.${hizb.startPage}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
              )
            }
          }
        }
      }
      item { Spacer(modifier = Modifier.height(72.dp)) }
    }
  }
}

@Composable
fun MushafPageJumpIndex(
  isArabic: Boolean,
  currentPage: Int,
  onOpenPage: (Int) -> Unit
) {
  var pageInput by remember(currentPage) { mutableStateOf(currentPage.toString()) }

  Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Spacer(modifier = Modifier.height(8.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      OutlinedTextField(
        value = pageInput,
        onValueChange = { txt -> pageInput = txt.filter { it.isDigit() }.take(3) },
        label = { Text(if (isArabic) "رقم الصفحة (1 - 604)" else "Page (1 - 604)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.weight(1f).testTag("page_jump_input")
      )
      Button(
        onClick = {
          val p = (pageInput.toIntOrNull() ?: 1).coerceIn(1, 604)
          onOpenPage(p)
        },
        modifier = Modifier.heightIn(min = 48.dp).testTag("page_jump_go")
      ) {
        Text(if (isArabic) "انتقال" else "Open")
      }
    }

    LazyColumn(
      contentPadding = PaddingValues(vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      val pageRanges = (1..604 step 10).toList()
      items(pageRanges) { startP ->
        val endP = (startP + 9).coerceAtMost(604)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          (startP..endP).take(5).forEach { p ->
            OutlinedButton(
              onClick = { onOpenPage(p) },
              contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
              modifier = Modifier.weight(1f)
            ) {
              Text("$p")
            }
          }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          (startP..endP).drop(5).forEach { p ->
            OutlinedButton(
              onClick = { onOpenPage(p) },
              contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
              modifier = Modifier.weight(1f)
            ) {
              Text("$p")
            }
          }
        }
      }
      item { Spacer(modifier = Modifier.height(72.dp)) }
    }
  }
}

@Composable
fun AyahRangeLoopDialog(
  isArabic: Boolean,
  totalAyahsInSurah: Int,
  currentStart: Int?,
  currentEnd: Int?,
  onDismiss: () -> Unit,
  onConfirmRange: (Int?, Int?) -> Unit
) {
  var startText by remember { mutableStateOf((currentStart ?: 1).toString()) }
  var endText by remember { mutableStateOf((currentEnd ?: totalAyahsInSurah.coerceAtLeast(1)).toString()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (isArabic) "تكرار نطاق آيات للحفظ" else "Repeat Ayah Range") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = if (isArabic) {
            "حدد بداية ونهاية الآيات المطلوب تكرارها تلقائياً (1 إلى $totalAyahsInSurah)."
          } else {
            "Select start and end ayah range (1 to $totalAyahsInSurah)."
          }
        )
        OutlinedTextField(
          value = startText,
          onValueChange = { startText = it.filter { ch -> ch.isDigit() } },
          label = { Text(if (isArabic) "من الآية" else "From Ayah") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true
        )
        OutlinedTextField(
          value = endText,
          onValueChange = { endText = it.filter { ch -> ch.isDigit() } },
          label = { Text(if (isArabic) "إلى الآية" else "To Ayah") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true
        )
      }
    },
    confirmButton = {
      Button(onClick = {
        val s = (startText.toIntOrNull() ?: 1).coerceIn(1, totalAyahsInSurah.coerceAtLeast(1))
        val e = (endText.toIntOrNull() ?: s).coerceIn(1, totalAyahsInSurah.coerceAtLeast(1))
        onConfirmRange(s, e)
        onDismiss()
      }) {
        Text(if (isArabic) "تفعيل التكرار" else "Apply Loop")
      }
    },
    dismissButton = {
      TextButton(onClick = {
        onConfirmRange(null, null)
        onDismiss()
      }) {
        Text(if (isArabic) "إيقاف التكرار" else "Clear")
      }
    }
  )
}

@Composable
fun KhatmahTrackerCard(
  isArabic: Boolean,
  settings: LocalAppSettings,
  onOpenMushafPage: (Int) -> Unit,
  onSelectTargetDays: (Int) -> Unit,
  onCompleteKhatmah: () -> Unit,
  onToggleDailyReminder: (Boolean) -> Unit
) {
  val dailyGoalPages = ceil(604.0 / settings.khatmahTargetDays.coerceAtLeast(1)).toInt()
  val progress = (settings.khatmahCurrentPage / 604f).coerceIn(0f, 1f)
  val percent = (progress * 100).toInt()

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MamoThemeExtras.colors.goldAccent.copy(alpha = 0.45f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth().testTag("home_khatmah_card")
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = if (isArabic) "الختمة والورد اليومي" else "Khatmah & Daily Reading",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
          Text(
            text = if (isArabic) {
              "الورد المقترح: $dailyGoalPages صفحات يومياً • ختمات سابقة: ${settings.khatmahCompletedCount}"
            } else {
              "Daily goal: $dailyGoalPages pages/day • Completed: ${settings.khatmahCompletedCount}"
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Text(
          text = "$percent%",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.secondary,
          fontWeight = FontWeight.Bold
        )
      }

      LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier.fillMaxWidth().height(8.dp)
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = if (isArabic) {
            "صفحة ${settings.khatmahCurrentPage} / 604 • اليوم: ${settings.dailyPagesRead} ص"
          } else {
            "Page ${settings.khatmahCurrentPage}/604 • Today: ${settings.dailyPagesRead}p"
          },
          style = MaterialTheme.typography.bodyMedium
        )
        Text(
          text = if (isArabic) "التتابع: ${settings.readingStreakDays} يوم" else "Streak: ${settings.readingStreakDays}d",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(15, 30, 60).forEach { days ->
          FilterChip(
            selected = settings.khatmahTargetDays == days,
            onClick = { onSelectTargetDays(days) },
            label = { Text(if (isArabic) "$days يوم" else "${days}d") }
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            Icons.Filled.NotificationsActive,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (isArabic) "تذكير القراءة اليومي (8:00 م)" else "Daily Reading Reminder (8 PM)",
            style = MaterialTheme.typography.bodyMedium
          )
        }
        Switch(
          checked = settings.dailyReminderEnabled,
          onCheckedChange = onToggleDailyReminder,
          modifier = Modifier.testTag("khatmah_daily_reminder_switch")
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Button(
          onClick = { onOpenMushafPage(settings.khatmahCurrentPage) },
          modifier = Modifier.weight(1f).testTag("khatmah_continue_button")
        ) {
          Text(if (isArabic) "متابعة الورد (ص ${settings.khatmahCurrentPage})" else "Continue (P.${settings.khatmahCurrentPage})")
        }
        if (settings.khatmahCurrentPage >= 600) {
          OutlinedButton(onClick = onCompleteKhatmah) {
            Text(if (isArabic) "إتمام الختمة ✓" else "Complete ✓")
          }
        }
      }
    }
  }
}
