package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MamoAppThemeStyle
import com.example.ui.theme.MushafFontStyle
import com.example.ui.theme.MushafInkColor
import com.example.ui.theme.MushafLineSpacing
import com.example.ui.theme.MushafPaperTheme
import com.example.ui.theme.resolveMushafPalette

/**
 * Interactive ModalBottomSheet allowing live customization of:
 * - Quranic Font Style (Amiri, Scheherazade Madinah, Noto Naskh, Lateef, Tajawal, Cairo)
 * - Mushaf Page Colors & Ornament Borders (8 palettes)
 * - Verse Text Ink Color (7 ink colors)
 * - Font Size & Line Spacing
 * - Automatic Mujawwad Ayah playback on tap toggle
 * - Global 3D App Themes
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushafAppearanceSettingsSheet(
  isArabic: Boolean,
  fontStyle: MushafFontStyle,
  paperTheme: MushafPaperTheme,
  inkColor: MushafInkColor,
  lineSpacing: MushafLineSpacing,
  fontSizeSp: Float,
  autoPlayMujawwadOnTap: Boolean,
  selectedAppTheme: MamoAppThemeStyle,
  onSelectFontStyle: (MushafFontStyle) -> Unit,
  onSelectPaperTheme: (MushafPaperTheme) -> Unit,
  onSelectInkColor: (MushafInkColor) -> Unit,
  onSelectLineSpacing: (MushafLineSpacing) -> Unit,
  onAdjustFontSize: (Float) -> Unit,
  onToggleAutoPlayMujawwad: (Boolean) -> Unit,
  onSelectAppTheme: (MamoAppThemeStyle) -> Unit,
  onDismiss: () -> Unit
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val resolved = resolveMushafPalette(paperTheme, inkColor)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 18.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (isArabic) "إعدادات ألوان المصحف وشكل الخط" else "Mushaf Colors & Font Settings",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary
        )
      }

      // Live Preview Card reflecting current Font, Paper, Ink, Size & Spacing
      Surface(
        color = resolved.paperColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(2.dp, resolved.ornamentGold),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth().testTag("mushaf_settings_live_preview")
      ) {
        Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ \u06DD١ ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ \u06DD٢",
            fontFamily = fontStyle.fontFamily,
            fontSize = fontSizeSp.coerceIn(18f, 30f).sp,
            lineHeight = (fontSizeSp.coerceIn(18f, 30f) * lineSpacing.multiplier).sp,
            color = resolved.inkColor,
            textAlign = TextAlign.Center
          )
        }
      }

      // Auto-play Mujawwad on tap toggle
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (isArabic) "قراءة الآية تلقائياً بالمجوّد عند الضغط" else "Auto-Recite Ayah with Mujawwad on Tap",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = if (isArabic) "عند لمس أي آية تُتلى فوراً بصوت عبد الباسط المجوّد" else "Tapping any Ayah immediately plays it with a Mujawwad reciter",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Switch(
            checked = autoPlayMujawwadOnTap,
            onCheckedChange = onToggleAutoPlayMujawwad,
            modifier = Modifier.testTag("auto_mujawwad_tap_switch")
          )
        }
      }

      // 1. Font Family Picker
      Text(
        text = if (isArabic) "١. شكل الخط القرآني:" else "1. Quranic Font Style:",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.secondary
      )
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        MushafFontStyle.entries.forEach { style ->
          val chosen = style == fontStyle
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (chosen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
            border = BorderStroke(
              if (chosen) 2.dp else 1.dp,
              if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            ),
            modifier = Modifier
              .clickable { onSelectFontStyle(style) }
              .testTag("mushaf_font_option_${style.id}")
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Text(
                text = "اقْرَأْ بِاسْمِ رَبِّكَ",
                fontFamily = style.fontFamily,
                fontSize = 18.sp,
                color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = if (isArabic) style.labelAr else style.labelEn,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal
              )
            }
          }
        }
      }

      // 2. Font Size & Line Spacing
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = if (isArabic) "حجم الخط: ${fontSizeSp.toInt()}" else "Size: ${fontSizeSp.toInt()}",
          style = MaterialTheme.typography.titleSmall
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = { onAdjustFontSize(-2f) },
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            modifier = Modifier.testTag("mushaf_sheet_font_minus")
          ) { Text("A-") }
          OutlinedButton(
            onClick = { onAdjustFontSize(+2f) },
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            modifier = Modifier.testTag("mushaf_sheet_font_plus")
          ) { Text("A+") }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = if (isArabic) "تباعد الأسطر:" else "Spacing:",
          style = MaterialTheme.typography.labelLarge
        )
        MushafLineSpacing.entries.forEach { sp ->
          FilterChip(
            selected = sp == lineSpacing,
            onClick = { onSelectLineSpacing(sp) },
            label = { Text(if (isArabic) sp.labelAr else sp.labelEn) },
            modifier = Modifier.testTag("mushaf_spacing_${sp.id}")
          )
        }
      }

      // 3. Mushaf Paper Colors & Borders
      Text(
        text = if (isArabic) "٢. ألوان ورق المصحف وزخارفه:" else "2. Mushaf Paper & Ornament Colors:",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.secondary
      )
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        MushafPaperTheme.entries.forEach { paper ->
          val chosen = paper == paperTheme
          val swatchPaper = if (paper == MushafPaperTheme.FOLLOW_APP_THEME) MaterialTheme.colorScheme.surface else paper.paperColor
          val swatchBorder = if (paper == MushafPaperTheme.FOLLOW_APP_THEME) MaterialTheme.colorScheme.primary else paper.ornamentGold
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (chosen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
            border = BorderStroke(if (chosen) 2.dp else 1.dp, swatchBorder),
            modifier = Modifier
              .clickable { onSelectPaperTheme(paper) }
              .testTag("mushaf_paper_option_${paper.id}")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(22.dp)
                  .clip(CircleShape)
                  .background(swatchPaper)
                  .border(2.dp, swatchBorder, CircleShape),
                contentAlignment = Alignment.Center
              ) {
                if (chosen) {
                  Icon(Icons.Filled.Check, contentDescription = null, tint = swatchBorder, modifier = Modifier.size(13.dp))
                }
              }
              Text(
                text = if (isArabic) paper.labelAr else paper.labelEn,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium
              )
            }
          }
        }
      }

      // 4. Verse Ink Colors
      Text(
        text = if (isArabic) "٣. لون خط الآيات:" else "3. Verse Text Color:",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.secondary
      )
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        MushafInkColor.entries.forEach { ink ->
          val chosen = ink == inkColor
          val dot = if (ink == MushafInkColor.AUTO) resolved.inkColor else ink.color
          FilterChip(
            selected = chosen,
            onClick = { onSelectInkColor(ink) },
            label = { Text(if (isArabic) ink.labelAr else ink.labelEn) },
            leadingIcon = {
              Box(
                modifier = Modifier
                  .size(14.dp)
                  .clip(CircleShape)
                  .background(dot)
                  .border(1.dp, Color.Gray.copy(alpha = 0.5f), CircleShape)
              )
            },
            modifier = Modifier.testTag("mushaf_ink_option_${ink.id}")
          )
        }
      }

      // 5. Global 3D App Themes
      Text(
        text = if (isArabic) "٤. ألوان وثيمات التطبيق 3D:" else "4. Global 3D App Theme:",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.secondary
      )
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        MamoAppThemeStyle.entries.forEach { style ->
          val chosen = style == selectedAppTheme
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (chosen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
            border = BorderStroke(if (chosen) 2.dp else 1.dp, if (chosen) style.previewSecondary else Color.Gray.copy(alpha = 0.3f)),
            modifier = Modifier
              .clickable { onSelectAppTheme(style) }
              .testTag("mushaf_app_theme_${style.id}")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(18.dp)
                  .clip(CircleShape)
                  .background(Brush.linearGradient(listOf(style.previewPrimary, style.previewSecondary)))
              )
              Text(
                text = if (isArabic) style.labelAr else style.labelEn,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))
    }
  }
}
