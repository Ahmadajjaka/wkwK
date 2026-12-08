package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val KfgqpcUthmanicHafsFont = FontFamily(
  Font(R.font.kfgqpc_uthmanic_hafs, FontWeight.Normal),
  Font(R.font.kfgqpc_uthmanic_hafs, FontWeight.Bold)
)

val AmiriQuranFont = FontFamily(
  Font(R.font.amiri, FontWeight.Normal),
  Font(R.font.amiri, FontWeight.Bold)
)

val ScheherazadeQuranFont = FontFamily(
  Font(R.font.scheherazade_new, FontWeight.Normal),
  Font(R.font.scheherazade_new, FontWeight.Bold)
)

val NotoNaskhQuranFont = FontFamily(
  Font(R.font.noto_naskh_arabic, FontWeight.Normal),
  Font(R.font.noto_naskh_arabic, FontWeight.Bold)
)

val LateefQuranFont = FontFamily(
  Font(R.font.lateef, FontWeight.Normal),
  Font(R.font.lateef, FontWeight.Bold)
)

val TajawalQuranFont = FontFamily(
  Font(R.font.tajawal, FontWeight.Normal),
  Font(R.font.tajawal, FontWeight.Bold)
)

val ReadexProQuranFont = FontFamily(
  Font(R.font.readex_pro, FontWeight.Normal),
  Font(R.font.readex_pro, FontWeight.Bold)
)

val CairoArabicUiFont = FontFamily(
  Font(R.font.cairo, FontWeight.Normal),
  Font(R.font.cairo, FontWeight.Medium),
  Font(R.font.cairo, FontWeight.SemiBold),
  Font(R.font.cairo, FontWeight.Bold)
)

val PlusJakartaLatinFont = FontFamily(
  Font(R.font.plus_jakarta_sans, FontWeight.Normal),
  Font(R.font.plus_jakarta_sans, FontWeight.Medium),
  Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
  Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

enum class MushafFontStyle(
  val id: String,
  val labelAr: String,
  val labelEn: String,
  val fontFamily: FontFamily
) {
  KFGQPC_UTHMANIC_HAFS("KFGQPC_UTHMANIC_HAFS", "خط مصحف المدينة الأصلي (KFGQPC حفص)", "KFGQPC Uthmanic Script HAFS", KfgqpcUthmanicHafsFont),
  AMIRI_QURAN("AMIRI_QURAN", "الأميري العثماني", "Amiri Quran", KfgqpcUthmanicHafsFont),
  SCHEHERAZADE_MADINAH("SCHEHERAZADE_MADINAH", "خط مصحف المدينة العثماني", "Madinah Uthmani HAFS", KfgqpcUthmanicHafsFont),
  NOTO_NASKH("NOTO_NASKH", "حفص بالرسم العثماني", "Uthmani Hafs Standard", KfgqpcUthmanicHafsFont),
  LATEEF_SCRIPT("LATEEF_SCRIPT", "الرسم العثماني الواضح", "Uthmani Hafs Clear", KfgqpcUthmanicHafsFont),
  TAJAWAL_MODERN("TAJAWAL_MODERN", "تجوّل الواضح", "Tajawal Clean", KfgqpcUthmanicHafsFont),
  CAIRO_READABLE("CAIRO_READABLE", "القاهرة العصري", "Cairo Arabic", KfgqpcUthmanicHafsFont);

  companion object {
    fun fromId(id: String?): MushafFontStyle =
      entries.firstOrNull { it.id == id } ?: KFGQPC_UTHMANIC_HAFS
  }
}

fun buildMamoTypography(isArabic: Boolean): Typography {
  val uiFont = if (isArabic) CairoArabicUiFont else PlusJakartaLatinFont
  return Typography(
    displayLarge = TextStyle(
      fontFamily = uiFont,
      fontWeight = FontWeight.Bold,
      fontSize = 32.sp,
      lineHeight = 44.sp
    ),
    headlineMedium = TextStyle(
      fontFamily = uiFont,
      fontWeight = FontWeight.Bold,
      fontSize = 24.sp,
      lineHeight = 32.sp
    ),
    titleLarge = TextStyle(
      fontFamily = uiFont,
      fontWeight = FontWeight.Bold,
      fontSize = 20.sp,
      lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
      fontFamily = uiFont,
      fontWeight = FontWeight.SemiBold,
      fontSize = 16.sp,
      lineHeight = 24.sp
    ),
    bodyLarge = TextStyle(
      fontFamily = uiFont,
      fontWeight = FontWeight.Normal,
      fontSize = 16.sp,
      lineHeight = 26.sp
    ),
    bodyMedium = TextStyle(
      fontFamily = uiFont,
      fontWeight = FontWeight.Normal,
      fontSize = 14.sp,
      lineHeight = 22.sp
    ),
    labelLarge = TextStyle(
      fontFamily = uiFont,
      fontWeight = FontWeight.SemiBold,
      fontSize = 14.sp,
      lineHeight = 20.sp
    ),
    labelSmall = TextStyle(
      fontFamily = uiFont,
      fontWeight = FontWeight.Medium,
      fontSize = 12.sp,
      lineHeight = 16.sp
    )
  )
}
