package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

enum class MamoAppThemeStyle(
  val id: String,
  val labelAr: String,
  val labelEn: String,
  val isDark: Boolean,
  val previewPrimary: Color,
  val previewSecondary: Color,
  val previewSurface: Color
) {
  EMERALD_GOLD_LIGHT(
    id = "EMERALD_GOLD_LIGHT",
    labelAr = "الزمرد الملكي",
    labelEn = "Royal Emerald",
    isDark = false,
    previewPrimary = EmeraldPrimary,
    previewSecondary = ChampagneGold,
    previewSurface = WarmParchmentSurface
  ),
  EMERALD_GOLD_DARK(
    id = "EMERALD_GOLD_DARK",
    labelAr = "الزمرد الليلي 3D",
    labelEn = "Emerald Night",
    isDark = true,
    previewPrimary = EmeraldBright,
    previewSecondary = ChampagneGoldBright,
    previewSurface = ObsidianEmeraldSurface
  ),
  MADINAH_PARCHMENT(
    id = "MADINAH_PARCHMENT",
    labelAr = "رقّ المدينة",
    labelEn = "Madinah Parchment",
    isDark = false,
    previewPrimary = MadinahAmberPrimary,
    previewSecondary = MadinahBronzeGold,
    previewSurface = MadinahParchmentSurface
  ),
  SAPPHIRE_3D_NIGHT(
    id = "SAPPHIRE_3D_NIGHT",
    labelAr = "الياقوت الأزرق 3D",
    labelEn = "Sapphire Night",
    isDark = true,
    previewPrimary = SapphirePrimary,
    previewSecondary = ChampagneGoldBright,
    previewSurface = SapphireSurfaceDark
  ),
  DAMASCUS_ROSE_GOLD(
    id = "DAMASCUS_ROSE_GOLD",
    labelAr = "الوردي الدمشقي",
    labelEn = "Damascus Rose",
    isDark = false,
    previewPrimary = DamascusRosePrimary,
    previewSecondary = ChampagneGold,
    previewSurface = DamascusSurface
  ),
  TEAL_PEARL_LIGHT(
    id = "TEAL_PEARL_LIGHT",
    labelAr = "الفيروز المكي",
    labelEn = "Makkah Turquoise",
    isDark = false,
    previewPrimary = MakkahTealPrimary,
    previewSecondary = ChampagneGoldDeep,
    previewSurface = MakkahPearlSurface
  ),
  OBSIDIAN_AMETHYST_3D(
    id = "OBSIDIAN_AMETHYST_3D",
    labelAr = "الأرجوان الليلي 3D",
    labelEn = "Amethyst 3D",
    isDark = true,
    previewPrimary = AmethystPrimary,
    previewSecondary = ChampagneGoldBright,
    previewSurface = AmethystSurfaceDark
  );

  companion object {
    fun fromId(id: String?): MamoAppThemeStyle =
      entries.firstOrNull { it.id == id } ?: EMERALD_GOLD_LIGHT
  }
}

private val MamoLightColorScheme = lightColorScheme(
  primary = EmeraldPrimary,
  onPrimary = Color.White,
  primaryContainer = EmeraldContainerLight,
  onPrimaryContainer = EmeraldOnContainerLight,
  secondary = ChampagneGoldDeep,
  onSecondary = Color.White,
  secondaryContainer = GoldContainerLight,
  onSecondaryContainer = GoldOnContainerLight,
  tertiary = EmeraldBright,
  onTertiary = Color.White,
  background = WarmIvoryBackground,
  onBackground = OnLightInk,
  surface = WarmParchmentSurface,
  onSurface = OnLightInk,
  surfaceVariant = WarmSurfaceVariant,
  onSurfaceVariant = OnLightMuted,
  outline = OutlineLight,
  error = ErrorCrimson,
  onError = Color.White
)

private val MamoDarkColorScheme = darkColorScheme(
  primary = EmeraldBright,
  onPrimary = Color(0xFF032318),
  primaryContainer = EmeraldContainerDark,
  onPrimaryContainer = EmeraldOnContainerDark,
  secondary = ChampagneGoldBright,
  onSecondary = Color(0xFF281D00),
  secondaryContainer = GoldContainerDark,
  onSecondaryContainer = GoldOnContainerDark,
  tertiary = ChampagneGold,
  onTertiary = Color(0xFF281D00),
  background = ObsidianEmeraldBackground,
  onBackground = OnDarkInk,
  surface = ObsidianEmeraldSurface,
  onSurface = OnDarkInk,
  surfaceVariant = ObsidianEmeraldSurfaceVariant,
  onSurfaceVariant = OnDarkMuted,
  outline = OutlineDark,
  error = ErrorCrimsonDark,
  onError = Color(0xFF601410)
)

private val MadinahParchmentScheme = lightColorScheme(
  primary = MadinahAmberPrimary,
  onPrimary = Color.White,
  primaryContainer = MadinahAmberContainer,
  onPrimaryContainer = Color(0xFF2A1600),
  secondary = MadinahBronzeGold,
  onSecondary = Color.White,
  secondaryContainer = Color(0xFFF8E8C2),
  onSecondaryContainer = Color(0xFF332200),
  tertiary = EmeraldPrimary,
  onTertiary = Color.White,
  background = MadinahParchmentBg,
  onBackground = MadinahInk,
  surface = MadinahParchmentSurface,
  onSurface = MadinahInk,
  surfaceVariant = MadinahParchmentVariant,
  onSurfaceVariant = Color(0xFF5D4832),
  outline = Color(0xFFCBB68E),
  error = ErrorCrimson,
  onError = Color.White
)

private val SapphireNightScheme = darkColorScheme(
  primary = Color(0xFF6FA3FF),
  onPrimary = Color(0xFF001C47),
  primaryContainer = SapphireContainerDark,
  onPrimaryContainer = Color(0xFFD8E6FF),
  secondary = ChampagneGoldBright,
  onSecondary = Color(0xFF2A1E00),
  secondaryContainer = Color(0xFF3D2E05),
  onSecondaryContainer = GoldOnContainerDark,
  tertiary = Color(0xFF8CD3FF),
  onTertiary = Color(0xFF00273B),
  background = SapphireBgDark,
  onBackground = Color(0xFFEEF3FF),
  surface = SapphireSurfaceDark,
  onSurface = Color(0xFFEEF3FF),
  surfaceVariant = SapphireSurfaceVariantDark,
  onSurfaceVariant = Color(0xFFAAB8D4),
  outline = Color(0xFF2A3E68),
  error = ErrorCrimsonDark,
  onError = Color(0xFF601410)
)

private val DamascusRoseScheme = lightColorScheme(
  primary = DamascusRosePrimary,
  onPrimary = Color.White,
  primaryContainer = DamascusRoseContainer,
  onPrimaryContainer = Color(0xFF3B091B),
  secondary = ChampagneGoldDeep,
  onSecondary = Color.White,
  secondaryContainer = GoldContainerLight,
  onSecondaryContainer = GoldOnContainerLight,
  tertiary = Color(0xFFB3536E),
  onTertiary = Color.White,
  background = DamascusCreamBg,
  onBackground = Color(0xFF261419),
  surface = DamascusSurface,
  onSurface = Color(0xFF261419),
  surfaceVariant = DamascusVariant,
  onSurfaceVariant = Color(0xFF61454E),
  outline = Color(0xFFD6B9C1),
  error = ErrorCrimson,
  onError = Color.White
)

private val MakkahTealScheme = lightColorScheme(
  primary = MakkahTealPrimary,
  onPrimary = Color.White,
  primaryContainer = MakkahTealContainer,
  onPrimaryContainer = Color(0xFF00272C),
  secondary = ChampagneGoldDeep,
  onSecondary = Color.White,
  secondaryContainer = GoldContainerLight,
  onSecondaryContainer = GoldOnContainerLight,
  tertiary = EmeraldPrimary,
  onTertiary = Color.White,
  background = MakkahPearlBg,
  onBackground = Color(0xFF0F2022),
  surface = MakkahPearlSurface,
  onSurface = Color(0xFF0F2022),
  surfaceVariant = MakkahPearlVariant,
  onSurfaceVariant = Color(0xFF425E61),
  outline = Color(0xFFB2CECF),
  error = ErrorCrimson,
  onError = Color.White
)

private val AmethystNightScheme = darkColorScheme(
  primary = AmethystPrimary,
  onPrimary = Color(0xFF230A52),
  primaryContainer = AmethystDeep,
  onPrimaryContainer = Color(0xFFEBDCFF),
  secondary = ChampagneGoldBright,
  onSecondary = Color(0xFF281D00),
  secondaryContainer = GoldContainerDark,
  onSecondaryContainer = GoldOnContainerDark,
  tertiary = Color(0xFFDFB8FF),
  onTertiary = Color(0xFF2B0E47),
  background = AmethystBgDark,
  onBackground = Color(0xFFF5EEFF),
  surface = AmethystSurfaceDark,
  onSurface = Color(0xFFF5EEFF),
  surfaceVariant = AmethystSurfaceVariantDark,
  onSurfaceVariant = Color(0xFFC1B4DA),
  outline = Color(0xFF43316B),
  error = ErrorCrimsonDark,
  onError = Color(0xFF601410)
)

private val MamoShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp)
)

data class MamoExtendedColors(
  val goldAccent: Color,
  val ayahHighlight: Color,
  val deepEmeraldBanner: Color,
  val mushafPaper: Color,
  val mushafPaperEdge: Color,
  val bevelHighlight: Color,
  val bevelShadow: Color,
  val isDark: Boolean,
  val themeStyle: MamoAppThemeStyle = MamoAppThemeStyle.EMERALD_GOLD_LIGHT
)

private val LocalMamoExtendedColors = staticCompositionLocalOf {
  MamoExtendedColors(
    goldAccent = ChampagneGold,
    ayahHighlight = AyahHighlightGoldLight,
    deepEmeraldBanner = EmeraldDeep,
    mushafPaper = Color(0xFFFBF4E1),
    mushafPaperEdge = Color(0xFFE7D7B2),
    bevelHighlight = Color.White.copy(alpha = 0.65f),
    bevelShadow = Color.Black.copy(alpha = 0.14f),
    isDark = false,
    themeStyle = MamoAppThemeStyle.EMERALD_GOLD_LIGHT
  )
}

object MamoThemeExtras {
  val colors: MamoExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalMamoExtendedColors.current
}

@Composable
fun MamoIslamTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  isArabic: Boolean = true,
  themeStyle: MamoAppThemeStyle? = null,
  content: @Composable () -> Unit
) {
  val resolvedStyle = when {
    themeStyle != null -> themeStyle
    darkTheme -> MamoAppThemeStyle.EMERALD_GOLD_DARK
    else -> MamoAppThemeStyle.EMERALD_GOLD_LIGHT
  }

  val colorScheme: ColorScheme = when (resolvedStyle) {
    MamoAppThemeStyle.EMERALD_GOLD_LIGHT -> MamoLightColorScheme
    MamoAppThemeStyle.EMERALD_GOLD_DARK -> MamoDarkColorScheme
    MamoAppThemeStyle.MADINAH_PARCHMENT -> MadinahParchmentScheme
    MamoAppThemeStyle.SAPPHIRE_3D_NIGHT -> SapphireNightScheme
    MamoAppThemeStyle.DAMASCUS_ROSE_GOLD -> DamascusRoseScheme
    MamoAppThemeStyle.TEAL_PEARL_LIGHT -> MakkahTealScheme
    MamoAppThemeStyle.OBSIDIAN_AMETHYST_3D -> AmethystNightScheme
  }

  val effectiveDark = resolvedStyle.isDark
  val extended = when (resolvedStyle) {
    MamoAppThemeStyle.EMERALD_GOLD_LIGHT -> MamoExtendedColors(
      goldAccent = ChampagneGold,
      ayahHighlight = AyahHighlightGoldLight,
      deepEmeraldBanner = EmeraldDeep,
      mushafPaper = Color(0xFFFBF4E1),
      mushafPaperEdge = Color(0xFFE7D6AE),
      bevelHighlight = Color.White.copy(alpha = 0.72f),
      bevelShadow = Color(0xFF062E20).copy(alpha = 0.15f),
      isDark = false,
      themeStyle = resolvedStyle
    )
    MamoAppThemeStyle.EMERALD_GOLD_DARK -> MamoExtendedColors(
      goldAccent = ChampagneGoldBright,
      ayahHighlight = AyahHighlightGoldDark,
      deepEmeraldBanner = EmeraldDeep,
      mushafPaper = Color(0xFF0F1F19),
      mushafPaperEdge = Color(0xFF1A342B),
      bevelHighlight = Color.White.copy(alpha = 0.12f),
      bevelShadow = Color.Black.copy(alpha = 0.45f),
      isDark = true,
      themeStyle = resolvedStyle
    )
    MamoAppThemeStyle.MADINAH_PARCHMENT -> MamoExtendedColors(
      goldAccent = MadinahBronzeGold,
      ayahHighlight = Color(0x38D49E32),
      deepEmeraldBanner = Color(0xFF5A3409),
      mushafPaper = Color(0xFFFAF0DA),
      mushafPaperEdge = Color(0xFFDFC89F),
      bevelHighlight = Color.White.copy(alpha = 0.70f),
      bevelShadow = Color(0xFF4A2E07).copy(alpha = 0.16f),
      isDark = false,
      themeStyle = resolvedStyle
    )
    MamoAppThemeStyle.SAPPHIRE_3D_NIGHT -> MamoExtendedColors(
      goldAccent = ChampagneGoldBright,
      ayahHighlight = Color(0x406FA3FF),
      deepEmeraldBanner = SapphireDeep,
      mushafPaper = Color(0xFF0E1B38),
      mushafPaperEdge = Color(0xFF1D3363),
      bevelHighlight = Color(0xFF8EB8FF).copy(alpha = 0.18f),
      bevelShadow = Color.Black.copy(alpha = 0.55f),
      isDark = true,
      themeStyle = resolvedStyle
    )
    MamoAppThemeStyle.DAMASCUS_ROSE_GOLD -> MamoExtendedColors(
      goldAccent = ChampagneGold,
      ayahHighlight = Color(0x2EB8456A),
      deepEmeraldBanner = DamascusRoseDeep,
      mushafPaper = Color(0xFFFCF4F1),
      mushafPaperEdge = Color(0xFFE6CBD1),
      bevelHighlight = Color.White.copy(alpha = 0.74f),
      bevelShadow = DamascusRoseDeep.copy(alpha = 0.15f),
      isDark = false,
      themeStyle = resolvedStyle
    )
    MamoAppThemeStyle.TEAL_PEARL_LIGHT -> MamoExtendedColors(
      goldAccent = ChampagneGold,
      ayahHighlight = Color(0x28006B76),
      deepEmeraldBanner = MakkahTealDeep,
      mushafPaper = Color(0xFFF6FBFB),
      mushafPaperEdge = Color(0xFFC8E2E4),
      bevelHighlight = Color.White.copy(alpha = 0.80f),
      bevelShadow = MakkahTealDeep.copy(alpha = 0.14f),
      isDark = false,
      themeStyle = resolvedStyle
    )
    MamoAppThemeStyle.OBSIDIAN_AMETHYST_3D -> MamoExtendedColors(
      goldAccent = ChampagneGoldBright,
      ayahHighlight = Color(0x3CA77BFF),
      deepEmeraldBanner = AmethystDeep,
      mushafPaper = Color(0xFF161028),
      mushafPaperEdge = Color(0xFF2B204A),
      bevelHighlight = Color(0xFFCBB0FF).copy(alpha = 0.16f),
      bevelShadow = Color.Black.copy(alpha = 0.52f),
      isDark = true,
      themeStyle = resolvedStyle
    )
  }

  val layoutDir = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

  CompositionLocalProvider(
    LocalLayoutDirection provides layoutDir,
    LocalMamoExtendedColors provides extended
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = buildMamoTypography(isArabic),
      shapes = MamoShapes,
      content = content
    )
  }
}
