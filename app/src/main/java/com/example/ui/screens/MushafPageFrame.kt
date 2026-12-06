package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AyahItem
import com.example.data.model.BookmarkItem
import com.example.data.model.SurahSummary
import com.example.ui.components.CompactElectronicCounter3D
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.theme.MushafFontStyle
import com.example.ui.theme.MushafInkColor
import com.example.ui.theme.MushafLineSpacing
import com.example.ui.theme.MushafPaperTheme
import com.example.ui.theme.drawRubElHizb
import com.example.ui.theme.resolveMushafPalette
import com.example.ui.viewmodel.AudioPlayerUiState
import com.example.util.QuranIntegrityValidator

private data class MushafAyahSpan(
  val start: Int,
  val end: Int,
  val ayah: AyahItem
)

/**
 * Renders a faithful Mosque-style Madinah Mushaf page (pages 1..604) with ornamental double borders,
 * calligraphic Surah plaques, continuous flowing Uthmani verses with golden verse medallions,
 * real-time audio sync highlight, tap-to-inspect Ayah quick actions, and a built-in Mushaf counter.
 */
@Composable
fun MushafPageView(
  isArabic: Boolean,
  pageNumber: Int,
  pageAyahs: List<AyahItem>,
  surahs: List<SurahSummary>,
  fontSizeSp: Float,
  audioState: AudioPlayerUiState,
  bookmarks: List<BookmarkItem>,
  counterCount: Int,
  counterTarget: Int,
  dailyPagesRead: Int,
  showCounter: Boolean,
  onIncrementCounter: () -> Unit,
  onDecrementCounter: () -> Unit,
  onResetCounter: () -> Unit,
  onSelectCounterTarget: (Int) -> Unit,
  onPrevPage: () -> Unit,
  onNextPage: () -> Unit,
  onMarkPageRead: (Int, Int) -> Unit,
  onSavePosition: (Int, Int, Int) -> Unit,
  onShowCommentary: (AyahItem) -> Unit,
  onToggleBookmark: (Int, Int, String, String) -> Unit,
  onPlayAyah: (Int, Int) -> Unit,
  onToggleRepeatAyah: (Int) -> Unit,
  onOpenReciterPicker: (AyahItem) -> Unit = {},
  mushafFontStyle: MushafFontStyle = MushafFontStyle.AMIRI_QURAN,
  mushafPaperTheme: MushafPaperTheme = MushafPaperTheme.FOLLOW_APP_THEME,
  mushafInkColor: MushafInkColor = MushafInkColor.AUTO,
  mushafLineSpacing: MushafLineSpacing = MushafLineSpacing.BALANCED,
  autoPlayMujawwadOnTap: Boolean = true,
  onAutoPlayAyahMujawwad: (Int, Int) -> Unit = { _, _ -> },
  focusMode: Boolean = false
) {
  val firstAyah = pageAyahs.firstOrNull()
  val leadSurah = surahs.firstOrNull { it.number == (firstAyah?.surahNumber ?: 1) }
  val juzNum = firstAyah?.juz ?: 1
  val hizbNum = (((firstAyah?.hizbQuarter ?: 1) - 1) / 4) + 1
  val hizbQuarter = firstAyah?.hizbQuarter ?: 1

  var selectedAyah by remember(pageNumber) { mutableStateOf<AyahItem?>(null) }

  val resolvedPalette = resolveMushafPalette(mushafPaperTheme, mushafInkColor)
  val goldAccent = resolvedPalette.ornamentGold
  val ayahHighlight = resolvedPalette.ayahHighlight
  val primaryColor = resolvedPalette.borderColor
  val mushafPaperColor = resolvedPalette.paperColor
  val mushafEdgeColor = resolvedPalette.edgeColor
  val borderPrimary = resolvedPalette.borderColor
  val quranTextInk = resolvedPalette.inkColor
  val quranFontFamily = mushafFontStyle.fontFamily

  val surahSegments = remember(pageAyahs) {
    val result = mutableListOf<List<AyahItem>>()
    var current = mutableListOf<AyahItem>()
    pageAyahs.forEach { ayah ->
      if (current.isEmpty() || current.last().surahNumber == ayah.surahNumber) {
        current.add(ayah)
      } else {
        result.add(current)
        current = mutableListOf(ayah)
      }
    }
    if (current.isNotEmpty()) result.add(current)
    result
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .verticalScroll(rememberScrollState())
      .padding(
        horizontal = if (focusMode) 4.dp else 10.dp,
        vertical = if (focusMode) 4.dp else 8.dp
      ),
    verticalArrangement = Arrangement.spacedBy(if (focusMode) 6.dp else 10.dp)
  ) {
    if (showCounter && !focusMode) {
      MushafCounterBar(
        isArabic = isArabic,
        count = counterCount,
        target = counterTarget,
        dailyPagesRead = dailyPagesRead,
        onIncrement = onIncrementCounter,
        onDecrement = onDecrementCounter,
        onReset = onResetCounter,
        onSelectTarget = onSelectCounterTarget
      )
    }

    // Authentic 3D Stacked Mosque Madinah Mushaf Double-Framed Page
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 8.dp)
    ) {
      // Bottom physical Mushaf page stack layers (3D open-book depth)
      Box(
        modifier = Modifier
          .matchParentSize()
          .padding(start = 5.dp, end = 5.dp, top = 8.dp)
          .background(mushafEdgeColor.copy(alpha = 0.72f), RoundedCornerShape(18.dp))
      )
      Box(
        modifier = Modifier
          .matchParentSize()
          .padding(start = 2.dp, end = 2.dp, top = 4.dp)
          .background(mushafEdgeColor, RoundedCornerShape(18.dp))
      )

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 6.dp)
          .shadow(10.dp, RoundedCornerShape(18.dp))
          .clip(RoundedCornerShape(18.dp))
          .testTag("mushaf_page_card_$pageNumber")
          .background(
            Brush.radialGradient(
              colors = listOf(mushafPaperColor, mushafEdgeColor.copy(alpha = 0.35f), mushafPaperColor)
            )
          )
          .drawBehind {
            val outerInset = 6.dp.toPx()
            val innerInset = 13.dp.toPx()
            drawRoundRect(
              color = goldAccent.copy(alpha = 0.90f),
              topLeft = Offset(outerInset, outerInset),
              size = Size(size.width - outerInset * 2, size.height - outerInset * 2),
              cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
              style = Stroke(width = 2.4.dp.toPx())
            )
            drawRoundRect(
              color = borderPrimary.copy(alpha = 0.62f),
              topLeft = Offset(innerInset, innerInset),
              size = Size(size.width - innerInset * 2, size.height - innerInset * 2),
              cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
              style = Stroke(width = 1.1.dp.toPx())
            )
            // Four illuminated octagonal corner Rub-el-Hizb rosettes
            val rosetteRadius = 8.dp.toPx()
            listOf(
              Offset(innerInset, innerInset),
              Offset(size.width - innerInset, innerInset),
              Offset(innerInset, size.height - innerInset),
              Offset(size.width - innerInset, size.height - innerInset)
            ).forEach { corner ->
              drawCircle(color = mushafPaperColor, radius = rosetteRadius, center = corner)
              drawRubElHizb(corner, rosetteRadius, goldAccent, strokeWidth = 1.6.dp.toPx())
              drawCircle(color = primaryColor, radius = 2.5.dp.toPx(), center = corner)
            }
          }
          .padding(horizontal = 22.dp, vertical = 20.dp)
      ) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
        // Running Mosque Mushaf Top Header (Surah on Right, Juz/Hizb on Left)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = leadSurah?.nameAr ?: "سورة ${firstAyah?.surahNumber ?: 1}",
            fontFamily = AmiriQuranFont,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = primaryColor
          )
          Text(
            text = if (isArabic) {
              "الجزء ${QuranIntegrityValidator.toArabicIndicDigits(juzNum)} • الحزب ${QuranIntegrityValidator.toArabicIndicDigits(hizbNum)}"
            } else {
              "Juz $juzNum • Hizb $hizbNum"
            },
            fontFamily = AmiriQuranFont,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.secondary
          )
        }

        HorizontalDivider(color = goldAccent.copy(alpha = 0.5f), thickness = 1.dp)

        // Flowing Verse Prose Segments (Real Mosque Mushaf Layout)
        surahSegments.forEach { segmentAyahs ->
          val segSurahNum = segmentAyahs.first().surahNumber
          val segSurah = surahs.firstOrNull { it.number == segSurahNum }
          val startsAtAyah1 = segmentAyahs.first().numberInSurah == 1

          if (startsAtAyah1) {
            MosqueSurahPlaque(
              surahNameAr = segSurah?.nameAr ?: "سورة $segSurahNum",
              revelationTypeAr = segSurah?.revelationTypeAr ?: "",
              ayahCount = segSurah?.ayahCount ?: segmentAyahs.size,
              goldAccent = goldAccent
            )
            if (segSurahNum != 1 && segSurahNum != 9) {
              Text(
                text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                fontFamily = quranFontFamily,
                fontSize = (fontSizeSp + 1f).sp,
                color = primaryColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
              )
            }
          }

          val spans = remember { mutableListOf<MushafAyahSpan>() }
          val activeAudioAyah = if (audioState.currentSurahNumber == segSurahNum) {
            audioState.currentHighlightedAyah
          } else null

          val proseAnnotated = remember(
            segmentAyahs,
            activeAudioAyah,
            selectedAyah?.globalNumber,
            goldAccent,
            ayahHighlight
          ) {
            spans.clear()
            buildAnnotatedString {
              segmentAyahs.forEachIndexed { idx, ayah ->
                val startIdx = length
                val verseText = QuranIntegrityValidator.displayTextWithoutRepeatedBasmala(
                  surahNumber = ayah.surahNumber,
                  numberInSurah = ayah.numberInSurah,
                  rawUthmaniText = ayah.textUthmani
                )
                val marker = " ﴿${QuranIntegrityValidator.toArabicIndicDigits(ayah.numberInSurah)}﴾"
                val sajdaMark = if (ayah.sajdaType > 0) " ۩" else ""
                val isLit = (activeAudioAyah == ayah.numberInSurah) ||
                  (selectedAyah?.globalNumber == ayah.globalNumber)

                withStyle(
                  SpanStyle(
                    background = if (isLit) ayahHighlight else Color.Transparent
                  )
                ) {
                  append(verseText)
                  withStyle(
                    SpanStyle(
                      color = goldAccent,
                      fontWeight = FontWeight.Bold
                    )
                  ) {
                    append("$marker$sajdaMark")
                  }
                }
                val endIdx = length
                spans.add(MushafAyahSpan(startIdx, endIdx, ayah))
                if (idx < segmentAyahs.lastIndex) {
                  append(" ")
                }
              }
            }
          }

          var layoutResult by remember(segSurahNum, pageNumber) { mutableStateOf<TextLayoutResult?>(null) }

          Text(
            text = proseAnnotated,
            fontFamily = quranFontFamily,
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp * mushafLineSpacing.multiplier).sp,
            textAlign = if (pageNumber <= 2) TextAlign.Center else TextAlign.Justify,
            color = quranTextInk,
            onTextLayout = { layoutResult = it },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("mushaf_prose_${pageNumber}_$segSurahNum")
              .pointerInput(segmentAyahs, pageNumber, autoPlayMujawwadOnTap) {
                detectTapGestures { offset ->
                  val res = layoutResult ?: return@detectTapGestures
                  val charPos = res.getOffsetForPosition(offset)
                  val tapped = spans.firstOrNull { charPos in it.start until it.end }?.ayah
                  if (tapped != null) {
                    selectedAyah = tapped
                    onSavePosition(tapped.surahNumber, tapped.numberInSurah, pageNumber)
                    if (autoPlayMujawwadOnTap) {
                      onAutoPlayAyahMujawwad(tapped.surahNumber, tapped.numberInSurah)
                    }
                  }
                }
              }
          )
        }

        // Quick Ayah Action Strip when user taps a verse inside the Mushaf prose
        val chosen = selectedAyah
        if (chosen != null) {
          val chosenSurahName = surahs.firstOrNull { it.number == chosen.surahNumber }?.nameAr
            ?: "سورة ${chosen.surahNumber}"
          val isBookmarked = bookmarks.any {
            it.refKey == "quran_${chosen.surahNumber}_${chosen.numberInSurah}"
          }
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().testTag("mushaf_selected_ayah_bar")
          ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "$chosenSurahName • آية ${QuranIntegrityValidator.toArabicIndicDigits(chosen.numberInSurah)}" +
                    if (chosen.sajdaType > 0) " ۩ سجدة" else "",
                  style = MaterialTheme.typography.titleSmall,
                  color = primaryColor,
                  fontWeight = FontWeight.Bold
                )
                IconButton(
                  onClick = { onToggleBookmark(chosen.surahNumber, chosen.numberInSurah, chosenSurahName, chosen.textUthmani) },
                  modifier = Modifier.size(48.dp)
                ) {
                  Icon(
                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = "Bookmark",
                    tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else primaryColor
                  )
                }
              }
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                AssistChip(
                  onClick = { onAutoPlayAyahMujawwad(chosen.surahNumber, chosen.numberInSurah) },
                  label = {
                    Text(if (isArabic) "تلاوة المجوّد" else "Recite Mujawwad")
                  },
                  leadingIcon = { Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(16.dp)) },
                  modifier = Modifier.testTag("mushaf_mujawwad_listen")
                )
                AssistChip(
                  onClick = { onOpenReciterPicker(chosen) },
                  label = {
                    Text(if (isArabic) "اختر قارئاً / نطاقاً" else "Choose Reciter")
                  },
                  leadingIcon = { Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(16.dp)) },
                  modifier = Modifier.testTag("mushaf_pick_reciter_listen")
                )
                AssistChip(
                  onClick = { onShowCommentary(chosen) },
                  label = { Text(if (isArabic) "التفسير والترجمة" else "Tafsir & Trans") },
                  leadingIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, null, modifier = Modifier.size(16.dp)) }
                )
                AssistChip(
                  onClick = { onToggleRepeatAyah(chosen.numberInSurah) },
                  label = { Text(if (isArabic) "تكرار الآية" else "Repeat") },
                  leadingIcon = { Icon(Icons.Filled.RepeatOne, null, modifier = Modifier.size(16.dp)) }
                )
                AssistChip(
                  onClick = onIncrementCounter,
                  label = { Text(if (isArabic) "+1 للعدّادة" else "+1 Counter") },
                  leadingIcon = { Icon(Icons.Filled.Add, null, modifier = Modifier.size(16.dp)) }
                )
              }
            }
          }
        }

        HorizontalDivider(color = goldAccent.copy(alpha = 0.5f), thickness = 1.dp)

        // Authentic Mosque Mushaf Bottom Page Medallion
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = if (isArabic) "الربع ${QuranIntegrityValidator.toArabicIndicDigits(hizbQuarter)}" else "Rub $hizbQuarter",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, goldAccent)
          ) {
            Text(
              text = if (isArabic) {
                "﴿ ${QuranIntegrityValidator.toArabicIndicDigits(pageNumber)} ﴾"
              } else {
                "Page $pageNumber / 604"
              },
              fontFamily = AmiriQuranFont,
              fontSize = 17.sp,
              fontWeight = FontWeight.Bold,
              color = primaryColor,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
          }
          Text(
            text = if (isArabic) "٦٠٤ ص" else "604p",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        }
      }
    }

    if (!focusMode) {
      // Bottom Page Turn & Record Reading Bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        OutlinedButton(
          onClick = onPrevPage,
          enabled = pageNumber > 1,
          modifier = Modifier.weight(1f).testTag("mushaf_prev_page_button")
        ) {
          Text(if (isArabic) "الصفحة السابقة" else "Prev")
        }
        Button(
          onClick = { onMarkPageRead(pageNumber, pageAyahs.size) },
          modifier = Modifier.weight(1.25f).testTag("mushaf_mark_page_read_button")
        ) {
          Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (isArabic) "أتممت الصفحة" else "Mark Read")
        }
        OutlinedButton(
          onClick = onNextPage,
          enabled = pageNumber < 604,
          modifier = Modifier.weight(1f).testTag("mushaf_next_page_button")
        ) {
          Text(if (isArabic) "الصفحة التالية" else "Next")
        }
      }
      Spacer(modifier = Modifier.height(76.dp))
    } else {
      Spacer(modifier = Modifier.height(6.dp))
    }
  }
}

@Composable
private fun MosqueSurahPlaque(
  surahNameAr: String,
  revelationTypeAr: String,
  ayahCount: Int,
  goldAccent: Color
) {
  val primaryColor = MaterialTheme.colorScheme.primary
  Surface(
    color = MaterialTheme.colorScheme.primaryContainer,
    shape = RoundedCornerShape(16.dp),
    shadowElevation = 4.dp,
    border = BorderStroke(2.dp, goldAccent),
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.horizontalGradient(
            colors = listOf(
              goldAccent.copy(alpha = 0.16f),
              MaterialTheme.colorScheme.primaryContainer,
              goldAccent.copy(alpha = 0.16f)
            )
          )
        )
        .padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Surface(
        color = goldAccent.copy(alpha = 0.22f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.65f))
      ) {
        Text(
          text = revelationTypeAr,
          style = MaterialTheme.typography.labelMedium,
          color = primaryColor,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
      }
      Text(
        text = "۞ $surahNameAr ۞",
        fontFamily = AmiriQuranFont,
        fontSize = 23.sp,
        fontWeight = FontWeight.Bold,
        color = primaryColor
      )
      Surface(
        color = goldAccent.copy(alpha = 0.22f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.65f))
      ) {
        Text(
          text = "${QuranIntegrityValidator.toArabicIndicDigits(ayahCount)} آية",
          style = MaterialTheme.typography.labelMedium,
          color = primaryColor,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
      }
    }
  }
}

/**
 * Interactive persistent Mushaf Counter ("عدّادة المصحف الإلكترونية 3D") with haptic feedback,
 * configurable repetition targets, decrement/reset controls, and daily page progress.
 */
@Composable
fun MushafCounterBar(
  isArabic: Boolean,
  count: Int,
  target: Int,
  dailyPagesRead: Int,
  onIncrement: () -> Unit,
  onDecrement: () -> Unit,
  onReset: () -> Unit,
  onSelectTarget: (Int) -> Unit
) {
  CompactElectronicCounter3D(
    isArabic = isArabic,
    count = count,
    target = target,
    dailyPagesRead = dailyPagesRead,
    onIncrement = onIncrement,
    onDecrement = onDecrement,
    onReset = onReset,
    onSelectTarget = onSelectTarget
  )
}
