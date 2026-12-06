package com.example.util

import java.util.TimeZone

/**
 * Resolves city timezones consistently across all Android API levels and JVM/Robolectric
 * environments — ensuring Syria (Asia/Damascus) uses permanent UTC+03:00 (+3h) with no DST.
 */
object MamoTimeZoneHelper {

  const val SYRIA_TIMEZONE_ID = "Asia/Damascus"
  private const val THREE_HOURS_MS = 3 * 3_600_000

  fun resolveTimeZone(timeZoneId: String?): TimeZone {
    if (timeZoneId.isNullOrBlank()) return TimeZone.getDefault()
    if (timeZoneId == SYRIA_TIMEZONE_ID) {
      val sysTz = TimeZone.getTimeZone(SYRIA_TIMEZONE_ID)
      return if (sysTz.rawOffset == THREE_HOURS_MS && !sysTz.useDaylightTime()) {
        sysTz
      } else {
        TimeZone.getTimeZone("GMT+03:00")
      }
    }
    return TimeZone.getTimeZone(timeZoneId)
  }

  fun formatUtcOffsetLabel(timeZoneId: String?, isArabic: Boolean = true): String {
    val tz = resolveTimeZone(timeZoneId)
    val totalMinutes = tz.getOffset(System.currentTimeMillis()) / 60_000
    val sign = if (totalMinutes >= 0) "+" else "-"
    val absMinutes = kotlin.math.abs(totalMinutes)
    val hours = absMinutes / 60
    val mins = absMinutes % 60
    val offsetStr = if (mins == 0) "UTC$sign$hours" else String.format(java.util.Locale.US, "UTC%s%d:%02d", sign, hours, mins)
    return if (timeZoneId == SYRIA_TIMEZONE_ID) {
      if (isArabic) "توقيت سوريا ($offsetStr)" else "Syria Time ($offsetStr)"
    } else {
      offsetStr
    }
  }

  /**
   * Formats an internal "HH:mm" 24-hour prayer time string into either 12-hour ("5:32 م" / "5:32 PM")
   * or 24-hour ("17:32") display without changing underlying astronomical calculations.
   */
  fun formatDisplayTime(
    time24Str: String,
    use12Hour: Boolean = true,
    isArabic: Boolean = true
  ): String {
    val clean = time24Str.trim()
    val parts = clean.split(":")
    val hh = parts.getOrNull(0)?.toIntOrNull() ?: return clean
    val mm = parts.getOrNull(1)?.take(2)?.toIntOrNull() ?: return clean
    if (!use12Hour) {
      return String.format(java.util.Locale.US, "%02d:%02d", hh.coerceIn(0, 23), mm.coerceIn(0, 59))
    }
    val isPm = hh >= 12
    val hour12 = when {
      hh == 0 -> 12
      hh > 12 -> hh - 12
      else -> hh
    }
    val period = if (isArabic) {
      if (isPm) "م" else "ص"
    } else {
      if (isPm) "PM" else "AM"
    }
    return String.format(java.util.Locale.US, "%d:%02d %s", hour12, mm.coerceIn(0, 59), period)
  }

  fun formatCityClockNow(
    timeZoneId: String?,
    use12Hour: Boolean = true,
    isArabic: Boolean = true,
    nowMillis: Long = System.currentTimeMillis()
  ): String {
    val cal = java.util.Calendar.getInstance(resolveTimeZone(timeZoneId)).apply {
      timeInMillis = nowMillis
    }
    val hh = cal.get(java.util.Calendar.HOUR_OF_DAY)
    val mm = cal.get(java.util.Calendar.MINUTE)
    val raw = String.format(java.util.Locale.US, "%02d:%02d", hh, mm)
    return formatDisplayTime(raw, use12Hour = use12Hour, isArabic = isArabic)
  }
}
