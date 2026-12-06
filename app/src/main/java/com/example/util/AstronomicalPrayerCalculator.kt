package com.example.util

import com.example.data.model.PrayerTimesDay
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Pure astronomical solar calculation for Islamic prayer times (offline fallback)
 * and spherical trigonometry bearing to the Kaaba in Makkah.
 */
object AstronomicalPrayerCalculator {

  private const val KAABA_LAT = 21.422487
  private const val KAABA_LNG = 39.826206

  fun calculateQiblaBearingDegrees(latitude: Double, longitude: Double): Double {
    val latRad = Math.toRadians(latitude)
    val kaabaLatRad = Math.toRadians(KAABA_LAT)
    val deltaLngRad = Math.toRadians(KAABA_LNG - longitude)
    val y = sin(deltaLngRad)
    val x = cos(latRad) * tan(kaabaLatRad) - sin(latRad) * cos(deltaLngRad)
    val bearing = Math.toDegrees(atan2(y, x))
    return (bearing + 360.0) % 360.0
  }

  fun calculateDayTimes(
    calendar: Calendar,
    latitude: Double,
    longitude: Double,
    cityLabel: String,
    methodId: Int,
    school: Int
  ): PrayerTimesDay {
    val year = calendar.get(Calendar.YEAR)
    val month = calendar.get(Calendar.MONTH) + 1
    val day = calendar.get(Calendar.DAY_OF_MONTH)
    val timeZoneHours = calendar.timeZone.getOffset(calendar.timeInMillis) / 3_600_000.0

    val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)
    val (fajrAngle, ishaAngle) = when (methodId) {
      1 -> 18.0 to 18.0 // University of Islamic Sciences, Karachi
      2 -> 15.0 to 15.0 // ISNA
      3 -> 18.0 to 17.0 // Muslim World League
      5 -> 19.5 to 17.5 // Egyptian General Authority
      100 -> 18.0 to 17.5 // Syrian Ministry of Awqaf (Damascus & Levant)
      else -> 18.5 to 18.5 // Umm al-Qura / Gulf default angle approximation
    }

    val dhuhrTime = computeMidDay(jd, 0.5)
    val sunriseTime = computeSunAngleTime(jd, latitude, 0.833, ccw = true, t = 6.0 / 24.0)
    val sunsetTime = computeSunAngleTime(jd, latitude, 0.833, ccw = false, t = 18.0 / 24.0)
    val fajrTime = computeSunAngleTime(jd, latitude, fajrAngle, ccw = true, t = 5.0 / 24.0)
    val ishaTime = computeSunAngleTime(jd, latitude, ishaAngle, ccw = false, t = 19.0 / 24.0)
    val asrFactor = if (school == 1) 2.0 else 1.0
    val asrTime = computeAsrTime(jd, latitude, asrFactor, t = 13.0 / 24.0)

    fun adjustAndFormat(rawHours: Double): String {
      var h = rawHours + timeZoneHours - longitude / 15.0
      h = ((h % 24.0) + 24.0) % 24.0
      val totalMinutes = floor(h * 60.0 + 0.5).toInt()
      val hh = (totalMinutes / 60) % 24
      val mm = totalMinutes % 60
      return String.format(Locale.US, "%02d:%02d", hh, mm)
    }

    val dateKey = String.format(Locale.US, "%02d-%02d-%04d", day, month, year)
    return PrayerTimesDay(
      dateKey = dateKey,
      cityLabel = cityLabel,
      fajr = adjustAndFormat(fajrTime),
      sunrise = adjustAndFormat(sunriseTime),
      dhuhr = adjustAndFormat(dhuhrTime),
      asr = adjustAndFormat(asrTime),
      maghrib = adjustAndFormat(sunsetTime),
      isha = adjustAndFormat(ishaTime),
      hijriDateAr = approxHijriStringAr(calendar),
      hijriDateEn = approxHijriStringEn(calendar),
      methodName = "حساب فلكي محلي (دون إنترنت)",
      isOfflineCalculated = true
    )
  }

  private fun julianDate(year: Int, month: Int, day: Int): Double {
    var y = year
    var m = month
    if (m <= 2) {
      y -= 1
      m += 12
    }
    val a = floor(y / 100.0)
    val b = 2 - a + floor(a / 4.0)
    return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
  }

  private fun sunPosition(jd: Double): Pair<Double, Double> {
    val d = jd - 2451545.0
    val g = fixAngle(357.529 + 0.98560028 * d)
    val q = fixAngle(280.459 + 0.98564736 * d)
    val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2 * g))
    val e = 23.439 - 0.00000036 * d
    val ra = Math.toDegrees(atan2(cosDeg(e) * sinDeg(l), cosDeg(l))) / 15.0
    val eqt = q / 15.0 - fixHour(ra)
    val decl = Math.toDegrees(asin(sinDeg(e) * sinDeg(l)))
    return decl to eqt
  }

  private fun computeMidDay(jd: Double, t: Double): Double {
    val (_, eqt) = sunPosition(jd + t)
    return fixHour(12.0 - eqt)
  }

  private fun computeSunAngleTime(
    jd: Double,
    latitude: Double,
    angle: Double,
    ccw: Boolean,
    t: Double
  ): Double {
    val (decl, _) = sunPosition(jd + t)
    val noon = computeMidDay(jd, t)
    val cosVal = (-sinDeg(angle) - sinDeg(decl) * sinDeg(latitude)) /
      (cosDeg(decl) * cosDeg(latitude))
    val clamped = cosVal.coerceIn(-1.0, 1.0)
    val v = Math.toDegrees(acos(clamped)) / 15.0
    return noon + if (ccw) -v else v
  }

  private fun computeAsrTime(jd: Double, latitude: Double, step: Double, t: Double): Double {
    val (decl, _) = sunPosition(jd + t)
    val angle = -Math.toDegrees(atan2(1.0, step + tan(Math.toRadians(kotlin.math.abs(latitude - decl)))))
    return computeSunAngleTime(jd, latitude, angle, ccw = false, t = t)
  }

  private fun sinDeg(deg: Double) = sin(deg * PI / 180.0)
  private fun cosDeg(deg: Double) = cos(deg * PI / 180.0)
  private fun fixAngle(a: Double): Double = ((a % 360.0) + 360.0) % 360.0
  private fun fixHour(a: Double): Double = ((a % 24.0) + 24.0) % 24.0

  val hijriMonthsAr = listOf(
    "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
    "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
  )

  val hijriMonthsEn = listOf(
    "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani", "Jumada al-Ula", "Jumada al-Akhirah",
    "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
  )

  data class HijriDateParts(
    val year: Int,
    val month: Int,
    val day: Int,
    val monthNameAr: String,
    val monthNameEn: String
  ) {
    fun formatAr(): String = "$day $monthNameAr $year هـ"
    fun formatEn(): String = "$day $monthNameEn $year AH"
  }

  fun gregorianToJdn(year: Int, month: Int, day: Int): Long {
    val a = (14 - month) / 12
    val y = year + 4800 - a
    val m = month + 12 * a - 3
    return day.toLong() + (153L * m + 2L) / 5L + 365L * y + y / 4L - y / 100L + y / 400L - 32045L
  }

  fun jdnToGregorian(jdn: Long): Triple<Int, Int, Int> {
    val l = jdn + 68569L
    val n = (4L * l) / 146097L
    val l2 = l - (146097L * n + 3L) / 4L
    val i = (4000L * (l2 + 1L)) / 1461001L
    val l3 = l2 - (1461L * i) / 4L + 31L
    val j = (80L * l3) / 2447L
    val day = (l3 - (2447L * j) / 80L).toInt()
    val l4 = j / 11L
    val month = (j + 2L - 12L * l4).toInt()
    val year = (100L * (n - 49L) + i + l4).toInt()
    return Triple(year, month, day)
  }

  fun hijriToJdn(hYear: Int, hMonth: Int, hDay: Int): Long {
    val y = hYear.toLong()
    val m = hMonth.toLong().coerceIn(1L, 12L)
    val d = hDay.toLong().coerceIn(1L, 30L)
    return ((11L * y + 3L) / 30L) + 354L * y + 30L * m - ((m - 1L) / 2L) + d + 1948440L - 385L
  }

  fun jdnToHijri(jdn: Long): HijriDateParts {
    val l = jdn - 1948440L + 10632L
    val n = (l - 1L) / 10631L
    val l2 = l - 10631L * n + 354L
    val j = ((10985L - l2) / 5316L) * ((50L * l2) / 17719L) + (l2 / 5670L) * ((43L * l2) / 15238L)
    val l3 = l2 - ((30L - j) / 15L) * ((17719L * j) / 50L) - (j / 16L) * ((15238L * j) / 43L) + 29L
    val month = ((24L * l3) / 709L).toInt().coerceIn(1, 12)
    val day = (l3 - (709L * month) / 24L).toInt().coerceIn(1, 30)
    val year = (30L * n + j - 30L).toInt()
    return HijriDateParts(
      year = year,
      month = month,
      day = day,
      monthNameAr = hijriMonthsAr.getOrElse(month - 1) { "محرم" },
      monthNameEn = hijriMonthsEn.getOrElse(month - 1) { "Muharram" }
    )
  }

  fun gregorianToHijri(year: Int, month: Int, day: Int): HijriDateParts =
    jdnToHijri(gregorianToJdn(year, month, day))

  fun hijriToGregorian(hYear: Int, hMonth: Int, hDay: Int): Triple<Int, Int, Int> =
    jdnToGregorian(hijriToJdn(hYear, hMonth, hDay))

  fun hijriMonthLength(hYear: Int, hMonth: Int): Int {
    val nextMonth = if (hMonth == 12) 1 else hMonth + 1
    val nextYear = if (hMonth == 12) hYear + 1 else hYear
    return (hijriToJdn(nextYear, nextMonth, 1) - hijriToJdn(hYear, hMonth, 1)).toInt().coerceIn(29, 30)
  }

  /** Returns 0 = Sunday, 1 = Monday, ..., 6 = Saturday. */
  fun weekdayIndexOfHijri(hYear: Int, hMonth: Int, hDay: Int): Int =
    (((hijriToJdn(hYear, hMonth, hDay) + 1L) % 7L + 7L) % 7L).toInt()

  fun hijriOccasionAr(month: Int, day: Int): String? = when {
    month == 1 && day == 1 -> "رأس السنة الهجرية وبداية شهر الله المحرم"
    month == 1 && day == 9 -> "تاسوعاء (صيامه مستحب مع عاشوراء)"
    month == 1 && day == 10 -> "يوم عاشوراء (صيامه يكفّر السنة الماضية)"
    month == 3 && day == 12 -> "ذكرى ميلاد النبي ﷺ (ربيع الأول)"
    month == 7 && day == 1 -> "بداية شهر رجب (من الأشهر الحرم)"
    month == 7 && day == 27 -> "شهر رجب الحرام"
    month == 8 && day == 15 -> "النصف من شعبان"
    month == 9 && day == 1 -> "غرة شهر رمضان المبارك"
    month == 9 && day in 21..30 && day % 2 == 1 -> "ليلة وترية في العشر الأواخر (يُتحرى فيها ليلة القدر)"
    month == 10 && day == 1 -> "عيد الفطر المبارك"
    month == 10 && day in 2..7 -> "من أيام الست من شوال المستحبة صيامها"
    month == 11 && day == 1 -> "بداية ذي القعدة (أول الأشهر الحرم المتوالية)"
    month == 12 && day in 1..8 -> "العشر الأوائل من ذي الحجة (أفضل أيام الدنيا)"
    month == 12 && day == 9 -> "يوم عرفة (صيامه يكفر سنتين)"
    month == 12 && day == 10 -> "عيد الأضحى المبارك (يوم النحر)"
    month == 12 && day in 11..13 -> "أيام التشريق المباركة"
    day in 13..15 -> "الأيام البيض (يستحب صيامها كل شهر)"
    else -> null
  }

  fun isSacredHijriMonth(month: Int): Boolean = month == 1 || month == 7 || month == 11 || month == 12

  private fun approxHijriStringAr(cal: Calendar): String {
    val parts = gregorianToHijri(
      cal.get(Calendar.YEAR),
      cal.get(Calendar.MONTH) + 1,
      cal.get(Calendar.DAY_OF_MONTH)
    )
    return parts.formatAr()
  }

  private fun approxHijriStringEn(cal: Calendar): String {
    val parts = gregorianToHijri(
      cal.get(Calendar.YEAR),
      cal.get(Calendar.MONTH) + 1,
      cal.get(Calendar.DAY_OF_MONTH)
    )
    return parts.formatEn()
  }
}
