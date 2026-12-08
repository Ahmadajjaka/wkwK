package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class MushafPaperTheme(
  val id: String,
  val labelAr: String,
  val labelEn: String,
  val isDarkPaper: Boolean,
  val paperColor: Color,
  val edgeColor: Color,
  val borderPrimary: Color,
  val ornamentGold: Color,
  val defaultInk: Color,
  val ayahHighlight: Color
) {
  FOLLOW_APP_THEME(
    id = "FOLLOW_APP_THEME",
    labelAr = "حسب ثيم التطبيق",
    labelEn = "Follow App Theme",
    isDarkPaper = false,
    paperColor = Color.Unspecified,
    edgeColor = Color.Unspecified,
    borderPrimary = Color.Unspecified,
    ornamentGold = Color.Unspecified,
    defaultInk = Color.Unspecified,
    ayahHighlight = Color.Unspecified
  ),
  MADINAH_CREAM(
    id = "MADINAH_CREAM",
    labelAr = "رقّ المدينة العاجي",
    labelEn = "Madinah Cream",
    isDarkPaper = false,
    paperColor = Color(0xFFF7F2E7),
    edgeColor = Color(0xFFE7DEC9),
    borderPrimary = Color(0xFF073225),
    ornamentGold = Color(0xFFB88A36),
    defaultInk = Color(0xFF1A1E1B),
    ayahHighlight = Color(0x33D4AF37)
  ),
  ROYAL_CHAMOMILE(
    id = "ROYAL_CHAMOMILE",
    labelAr = "المصحف المذهّب الدافئ",
    labelEn = "Royal Warm Gold",
    isDarkPaper = false,
    paperColor = Color(0xFFFDF2D4),
    edgeColor = Color(0xFFE3CEA0),
    borderPrimary = Color(0xFF8C5A14),
    ornamentGold = Color(0xFFB88412),
    defaultInk = Color(0xFF281A0C),
    ayahHighlight = Color(0x3BC98F1E)
  ),
  PURE_WHITE_MASJID(
    id = "PURE_WHITE_MASJID",
    labelAr = "أبيض المسجد الناصع",
    labelEn = "Pure Masjid White",
    isDarkPaper = false,
    paperColor = Color(0xFFFFFFFF),
    edgeColor = Color(0xFFE2E8E5),
    borderPrimary = Color(0xFF0A7D51),
    ornamentGold = Color(0xFFCFA22C),
    defaultInk = Color(0xFF101714),
    ayahHighlight = Color(0x2E0E8859)
  ),
  EYE_COMFORT_SAGE(
    id = "EYE_COMFORT_SAGE",
    labelAr = "أخضر مريح للعين",
    labelEn = "Eye Comfort Sage",
    isDarkPaper = false,
    paperColor = Color(0xFFE9F5ED),
    edgeColor = Color(0xFFC7DFD0),
    borderPrimary = Color(0xFF0B6644),
    ornamentGold = Color(0xFFC09428),
    defaultInk = Color(0xFF0D2419),
    ayahHighlight = Color(0x30148056)
  ),
  NIGHT_OBSIDIAN(
    id = "NIGHT_OBSIDIAN",
    labelAr = "الليلي الفحمي المريح",
    labelEn = "Night Obsidian",
    isDarkPaper = true,
    paperColor = Color(0xFF101916),
    edgeColor = Color(0xFF1B2B24),
    borderPrimary = Color(0xFF39D99A),
    ornamentGold = Color(0xFFF2CC6A),
    defaultInk = Color(0xFFF3EDE0),
    ayahHighlight = Color(0x3D39D99A)
  ),
  NIGHT_SAPPHIRE(
    id = "NIGHT_SAPPHIRE",
    labelAr = "الليلي الكحلي 3D",
    labelEn = "Night Sapphire",
    isDarkPaper = true,
    paperColor = Color(0xFF0E162A),
    edgeColor = Color(0xFF192746),
    borderPrimary = Color(0xFF63ADFF),
    ornamentGold = Color(0xFFF0C95A),
    defaultInk = Color(0xFFEBF1FA),
    ayahHighlight = Color(0x3D63ADFF)
  ),
  ROSE_VELVET_PARCHMENT(
    id = "ROSE_VELVET_PARCHMENT",
    labelAr = "الورق الدمشقي الفاخر",
    labelEn = "Damascus Rose Paper",
    isDarkPaper = false,
    paperColor = Color(0xFFFDF3F5),
    edgeColor = Color(0xFFE9D0D7),
    borderPrimary = Color(0xFF9E2549),
    ornamentGold = Color(0xFFC49726),
    defaultInk = Color(0xFF2B131B),
    ayahHighlight = Color(0x30A6294F)
  );

  companion object {
    fun fromId(id: String?): MushafPaperTheme =
      entries.firstOrNull { it.id == id } ?: FOLLOW_APP_THEME
  }
}

enum class MushafInkColor(
  val id: String,
  val labelAr: String,
  val labelEn: String,
  val color: Color
) {
  AUTO("AUTO", "تلقائي", "Auto", Color.Unspecified),
  CLASSIC_BLACK("CLASSIC_BLACK", "أسود حبر", "Ink Black", Color(0xFF111513)),
  DEEP_EMERALD("DEEP_EMERALD", "أخضر زمردي", "Deep Emerald", Color(0xFF0A4E33)),
  WARM_SEPIA("WARM_SEPIA", "بني مخطوطات", "Warm Sepia", Color(0xFF42271B)),
  ROYAL_NAVY("ROYAL_NAVY", "أزرق ملكي", "Royal Navy", Color(0xFF152C52)),
  NIGHT_IVORY("NIGHT_IVORY", "عاجي ليلي", "Night Ivory", Color(0xFFF5EFE0)),
  NIGHT_MINT("NIGHT_MINT", "نعناعي ليلي", "Night Mint", Color(0xFFAEF3CE));

  companion object {
    fun fromId(id: String?): MushafInkColor =
      entries.firstOrNull { it.id == id } ?: AUTO
  }
}

enum class MushafLineSpacing(
  val id: String,
  val labelAr: String,
  val labelEn: String,
  val multiplier: Float
) {
  COMPACT("COMPACT", "مضغوط", "Compact", 1.66f),
  BALANCED("BALANCED", "متوازن", "Balanced", 1.92f),
  SPACIOUS("SPACIOUS", "واسع مريح", "Spacious", 2.22f);

  companion object {
    fun fromId(id: String?): MushafLineSpacing =
      entries.firstOrNull { it.id == id } ?: BALANCED
  }
}

data class ResolvedMushafPalette(
  val paperColor: Color,
  val edgeColor: Color,
  val borderColor: Color,
  val ornamentGold: Color,
  val inkColor: Color,
  val ayahHighlight: Color,
  val isDarkPaper: Boolean
)

@Composable
fun resolveMushafPalette(
  paperTheme: MushafPaperTheme,
  inkColorChoice: MushafInkColor
): ResolvedMushafPalette {
  val extras = MamoThemeExtras.colors
  val basePaper = if (paperTheme == MushafPaperTheme.FOLLOW_APP_THEME) extras.mushafPaper else paperTheme.paperColor
  val baseEdge = if (paperTheme == MushafPaperTheme.FOLLOW_APP_THEME) extras.mushafPaperEdge else paperTheme.edgeColor
  val baseBorder = if (paperTheme == MushafPaperTheme.FOLLOW_APP_THEME) MaterialTheme.colorScheme.primary else paperTheme.borderPrimary
  val baseGold = if (paperTheme == MushafPaperTheme.FOLLOW_APP_THEME) extras.goldAccent else paperTheme.ornamentGold
  val baseHighlight = if (paperTheme == MushafPaperTheme.FOLLOW_APP_THEME) extras.ayahHighlight else paperTheme.ayahHighlight
  val isDarkPaper = if (paperTheme == MushafPaperTheme.FOLLOW_APP_THEME) {
    extras.themeStyle.isDark
  } else {
    paperTheme.isDarkPaper
  }
  val defaultInk = if (paperTheme == MushafPaperTheme.FOLLOW_APP_THEME) {
    MaterialTheme.colorScheme.onSurface
  } else {
    paperTheme.defaultInk
  }
  val resolvedInk = if (inkColorChoice == MushafInkColor.AUTO) defaultInk else inkColorChoice.color

  return ResolvedMushafPalette(
    paperColor = basePaper,
    edgeColor = baseEdge,
    borderColor = baseBorder,
    ornamentGold = baseGold,
    inkColor = resolvedInk,
    ayahHighlight = baseHighlight,
    isDarkPaper = isDarkPaper
  )
}
