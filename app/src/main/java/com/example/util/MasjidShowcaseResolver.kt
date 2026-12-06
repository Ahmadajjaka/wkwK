package com.example.util

import androidx.annotation.DrawableRes
import com.example.R
import com.example.data.model.PrayerTimesDay
import java.util.Calendar
import java.util.Locale

enum class PrayerTimePeriod(
  val key: String,
  val labelAr: String,
  val labelEn: String
) {
  FAJR("fajr", "توقيت الفجر", "Fajr Dawn"),
  SUNRISE("sunrise", "توقيت الشروق والضحى", "Morning Duha"),
  DHUHR("dhuhr", "توقيت الظهر", "Dhuhr Noon"),
  ASR("asr", "توقيت العصر", "Asr Afternoon"),
  MAGHRIB("maghrib", "توقيت المغرب", "Maghrib Sunset"),
  ISHA("isha", "توقيت العشاء والقيام", "Isha Night")
}

data class MosqueLandmarkSpec(
  val id: String,
  val nameAr: String,
  val nameEn: String,
  val locationAr: String,
  val remoteUrls: List<String>,
  @param:DrawableRes val preferredDrawableResId: Int
)

data class MasjidTimingVisual(
  val period: PrayerTimePeriod,
  @param:DrawableRes val drawableResId: Int,
  val titleAr: String,
  val titleEn: String,
  val subtitleAr: String,
  val subtitleEn: String,
  val allowDownloadedHaramPhoto: Boolean = false,
  val slotKey: String = "makkah_haram_${period.key}",
  val mosqueId: String = "makkah_haram",
  val mosqueNameAr: String = "المسجد الحرام",
  val mosqueNameEn: String = "Al-Masjid al-Haram",
  val remoteUrl: String = ""
)

/**
 * Resolves a daily-rotating AND prayer-time-reactive mosque visual & downloadable photograph slot
 * so the home mosque card changes both every calendar day and across every prayer period.
 */
object MasjidShowcaseResolver {

  val curatedMosques: List<MosqueLandmarkSpec> = listOf(
    MosqueLandmarkSpec(
      id = "makkah_haram",
      nameAr = "المسجد الحرام بمكة المكرمة",
      nameEn = "Al-Masjid al-Haram",
      locationAr = "مكة المكرمة",
      remoteUrls = listOf(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Kaaba_Masjid_Haraam_Makkah.jpg?width=1280",
        "https://commons.wikimedia.org/wiki/Special:FilePath/Kaaba-Masjid_al-Haram.JPG?width=1280"
      ),
      preferredDrawableResId = R.drawable.img_masjid_al_haram_fallback
    ),
    MosqueLandmarkSpec(
      id = "madinah_nabawi",
      nameAr = "المسجد النبوي الشريف",
      nameEn = "Al-Masjid an-Nabawi",
      locationAr = "المدينة المنورة",
      remoteUrls = listOf(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Al-Masjid_al-Nabawi_in_Medina.jpg?width=1280",
        "https://commons.wikimedia.org/wiki/Special:FilePath/The_Green_Dome_of_Al-Masjid_an-Nabawi.jpg?width=1280"
      ),
      preferredDrawableResId = R.drawable.img_masjid_nabawi_dhuhr
    ),
    MosqueLandmarkSpec(
      id = "damascus_umayyad",
      nameAr = "الجامع الأموي الكبير بدمشق",
      nameEn = "Umayyad Mosque Damascus",
      locationAr = "دمشق - الشام",
      remoteUrls = listOf(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Umayyad_Mosque_Damascus.jpg?width=1280",
        "https://commons.wikimedia.org/wiki/Special:FilePath/Damascus_Umayyad_Mosque_Courtyard.jpg?width=1280"
      ),
      preferredDrawableResId = R.drawable.img_masjid_umayyad_asr
    ),
    MosqueLandmarkSpec(
      id = "jerusalem_aqsa",
      nameAr = "المسجد الأقصى المبارك",
      nameEn = "Al-Aqsa Mosque",
      locationAr = "القدس الشريف",
      remoteUrls = listOf(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Al-Aqsa_Mosque_by_Mustafa_Kharouf.jpg?width=1280",
        "https://commons.wikimedia.org/wiki/Special:FilePath/Dome_of_the_Rock_Jerusalem_2018.jpg?width=1280"
      ),
      preferredDrawableResId = R.drawable.img_masjid_maghrib_sunset
    ),
    MosqueLandmarkSpec(
      id = "aleppo_great",
      nameAr = "الجامع الأموي الكبير بحلب",
      nameEn = "Great Mosque of Aleppo",
      locationAr = "حلب - الشام",
      remoteUrls = listOf(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Great_Mosque_of_Aleppo.jpg?width=1280",
        "https://commons.wikimedia.org/wiki/Special:FilePath/Aleppo_Great_Mosque_courtyard.jpg?width=1280"
      ),
      preferredDrawableResId = R.drawable.img_masjid_fajr_dawn
    ),
    MosqueLandmarkSpec(
      id = "madinah_quba",
      nameAr = "مسجد قباء المبارك",
      nameEn = "Quba Mosque",
      locationAr = "المدينة المنورة",
      remoteUrls = listOf(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Masjid_Quba_Medina.jpg?width=1280",
        "https://commons.wikimedia.org/wiki/Special:FilePath/Quba_Mosque.jpg?width=1280"
      ),
      preferredDrawableResId = R.drawable.img_masjid_isha_night
    ),
    MosqueLandmarkSpec(
      id = "cairo_azhar",
      nameAr = "الجامع الأزهر الشريف",
      nameEn = "Al-Azhar Mosque",
      locationAr = "القاهرة",
      remoteUrls = listOf(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Al-Azhar_Mosque_Cairo.jpg?width=1280",
        "https://commons.wikimedia.org/wiki/Special:FilePath/Al-Azhar_Mosque.jpg?width=1280"
      ),
      preferredDrawableResId = R.drawable.img_masjid_umayyad_asr
    )
  )

  private val PERIOD_DRAWABLES: List<Int> = listOf(
    R.drawable.img_masjid_fajr_dawn,
    R.drawable.img_masjid_al_haram_fallback,
    R.drawable.img_masjid_nabawi_dhuhr,
    R.drawable.img_masjid_umayyad_asr,
    R.drawable.img_masjid_maghrib_sunset,
    R.drawable.img_masjid_isha_night
  )

  private fun parseMinutesOfDay(hhmm: String?): Int? {
    val parts = hhmm?.trim()?.split(":") ?: return null
    val h = parts.getOrNull(0)?.toIntOrNull() ?: return null
    val m = parts.getOrNull(1)?.toIntOrNull() ?: return null
    return h.coerceIn(0, 23) * 60 + m.coerceIn(0, 59)
  }

  fun determinePeriod(
    prayerTimes: PrayerTimesDay?,
    timeZoneId: String,
    nowMillis: Long = System.currentTimeMillis()
  ): PrayerTimePeriod {
    val tz = MamoTimeZoneHelper.resolveTimeZone(timeZoneId)
    val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
    val nowMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

    val fajr = parseMinutesOfDay(prayerTimes?.fajr)
    val sunrise = parseMinutesOfDay(prayerTimes?.sunrise)
    val dhuhr = parseMinutesOfDay(prayerTimes?.dhuhr)
    val asr = parseMinutesOfDay(prayerTimes?.asr)
    val maghrib = parseMinutesOfDay(prayerTimes?.maghrib)
    val isha = parseMinutesOfDay(prayerTimes?.isha)

    if (fajr != null && sunrise != null && dhuhr != null && asr != null && maghrib != null && isha != null) {
      return when {
        nowMins < fajr -> PrayerTimePeriod.ISHA
        nowMins < sunrise -> PrayerTimePeriod.FAJR
        nowMins < dhuhr -> PrayerTimePeriod.SUNRISE
        nowMins < asr -> PrayerTimePeriod.DHUHR
        nowMins < maghrib -> PrayerTimePeriod.ASR
        nowMins < isha -> PrayerTimePeriod.MAGHRIB
        else -> PrayerTimePeriod.ISHA
      }
    }

    val hour = cal.get(Calendar.HOUR_OF_DAY)
    return when (hour) {
      in 4..5 -> PrayerTimePeriod.FAJR
      in 6..11 -> PrayerTimePeriod.SUNRISE
      in 12..14 -> PrayerTimePeriod.DHUHR
      in 15..16 -> PrayerTimePeriod.ASR
      in 17..18 -> PrayerTimePeriod.MAGHRIB
      else -> PrayerTimePeriod.ISHA
    }
  }

  fun computeLocalDayIndex(timeZoneId: String, nowMillis: Long = System.currentTimeMillis()): Int {
    val tz = MamoTimeZoneHelper.resolveTimeZone(timeZoneId)
    val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
    return (cal.get(Calendar.YEAR) * 366) + cal.get(Calendar.DAY_OF_YEAR)
  }

  fun resolve(
    prayerTimes: PrayerTimesDay?,
    timeZoneId: String,
    cityLabel: String,
    nowMillis: Long = System.currentTimeMillis()
  ): MasjidTimingVisual {
    val period = determinePeriod(prayerTimes, timeZoneId, nowMillis)
    val dayIndex = computeLocalDayIndex(timeZoneId, nowMillis)
    val normalizedCity = cityLabel.lowercase(Locale.ROOT)
    val isSyria = timeZoneId == MamoTimeZoneHelper.SYRIA_TIMEZONE_ID ||
      "دمشق" in cityLabel || "حلب" in cityLabel || "حمص" in cityLabel ||
      "اللاذقية" in cityLabel || "حماة" in cityLabel || "سوريا" in cityLabel ||
      "damascus" in normalizedCity || "syria" in normalizedCity || "aleppo" in normalizedCity
    val isMadinah = "المدينة" in cityLabel || "madinah" in normalizedCity

    val regionOffset = when {
      isSyria -> 2
      isMadinah -> 1
      else -> 0
    }

    // Mosque rotates every calendar day AND shifts with each prayer window across curated mosques,
    // ensuring both day-to-day changes and all 6 prayer periods within the same day remain distinct.
    val mosqueIdx = Math.floorMod(dayIndex + period.ordinal + regionOffset, curatedMosques.size)
    val mosque = curatedMosques[mosqueIdx]

    // Period drawable covers 6 distinct scenes per day and differs between regions (Makkah vs Damascus).
    val drawableIdx = Math.floorMod(dayIndex + period.ordinal + regionOffset, PERIOD_DRAWABLES.size)
    val drawableRes = PERIOD_DRAWABLES[drawableIdx]

    val cityDisplay = cityLabel.ifBlank { mosque.locationAr }
    val (titleAr, titleEn, moodAr, moodEn) = when (period) {
      PrayerTimePeriod.FAJR -> listOf(
        "${mosque.nameAr} • فجر السكينة",
        "${mosque.nameEn} • Fajr Dawn",
        "إطلالة الفجر تتبدل يومياً ومع كل صلاة • $cityDisplay",
        "Fajr mosque view • Updates daily & per prayer • $cityDisplay"
      )
      PrayerTimePeriod.SUNRISE -> listOf(
        "${mosque.nameAr} • إشراقة الضحى",
        "${mosque.nameEn} • Morning Light",
        "صورة المسجد لليوم (${mosque.locationAr}) • $cityDisplay",
        "Morning sanctuary (${mosque.nameEn}) • $cityDisplay"
      )
      PrayerTimePeriod.DHUHR -> listOf(
        "${mosque.nameAr} • توقيت الظهر",
        "${mosque.nameEn} • Dhuhr Noon",
        "مشهد الظهر يتجدد تلقائياً • $cityDisplay",
        "Midday mosque view • $cityDisplay"
      )
      PrayerTimePeriod.ASR -> listOf(
        "${mosque.nameAr} • أصيل العصر",
        "${mosque.nameEn} • Asr Afternoon",
        "نسمات العصر (${mosque.locationAr}) • $cityDisplay",
        "Asr golden light • $cityDisplay"
      )
      PrayerTimePeriod.MAGHRIB -> listOf(
        "${mosque.nameAr} • شفق المغرب",
        "${mosque.nameEn} • Maghrib Sunset",
        "غروب الشمس ودعاء المغرب • $cityDisplay",
        "Sunset twilight view • $cityDisplay"
      )
      PrayerTimePeriod.ISHA -> listOf(
        "${mosque.nameAr} • سكون العشاء والقيام",
        "${mosque.nameEn} • Isha Night",
        "أنوار المساجد في الليل • $cityDisplay",
        "Illuminated night sanctuary • $cityDisplay"
      )
    }

    return MasjidTimingVisual(
      period = period,
      drawableResId = drawableRes,
      titleAr = titleAr,
      titleEn = titleEn,
      subtitleAr = moodAr,
      subtitleEn = moodEn,
      allowDownloadedHaramPhoto = mosque.id == "makkah_haram",
      slotKey = mosque.id,
      mosqueId = mosque.id,
      mosqueNameAr = mosque.nameAr,
      mosqueNameEn = mosque.nameEn,
      remoteUrl = mosque.remoteUrls.firstOrNull().orEmpty()
    )
  }
}
