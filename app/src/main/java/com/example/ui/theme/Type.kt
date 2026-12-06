package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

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
  AMIRI_QURAN("AMIRI_QURAN", "الأميري العثماني", "Amiri Quran", AmiriQuranFont),
  SCHEHERAZADE_MADINAH("SCHEHERAZADE_MADINAH", "شهرزاد (مصحف المدينة)", "Scheherazade Madinah", ScheherazadeQuranFont),
  NOTO_NASKH("NOTO_NASKH", "النسخ العربي الأصيل", "Noto Naskh Arabic", NotoNaskhQuranFont),
  LATEEF_SCRIPT("LATEEF_SCRIPT", "الخط اللطيف التراثي", "Lateef Script", LateefQuranFont),
  TAJAWAL_MODERN("TAJAWAL_MODERN", "تجوّل الواضح", "Tajawal Clean", TajawalQuranFont),
  CAIRO_READABLE("CAIRO_READABLE", "القاهرة العصري", "Cairo Arabic", CairoArabicUiFont);

  companion object {
    fun fromId(id: String?): MushafFontStyle =
      entries.firstOrNull { it.id == id } ?: AMIRI_QURAN
  }
}

fun buildMamoTypography(isArabic: Boolean): Typography {
  val uiFont = if (isArabic) CairoArabicUiFont else PlusJakartaLatinFont
  return Typography(
    displayLarge = TextStyle(
      fontFamily = AmiriQuranFont,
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
