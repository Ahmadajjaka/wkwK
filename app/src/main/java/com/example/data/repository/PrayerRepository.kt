package com.example.data.repository

import com.example.data.local.CachedPrayerEntity
import com.example.data.local.PrayerCacheDao
import com.example.data.model.PrayerTimesDay
import com.example.data.remote.AlAdhanApi
import com.example.data.remote.NetworkClients
import com.example.util.AstronomicalPrayerCalculator
import com.example.util.MamoTimeZoneHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class PrayerRepository(
  private val dao: PrayerCacheDao,
  private val api: AlAdhanApi = NetworkClients.alAdhanApi
) {

  suspend fun getTodayPrayerTimes(
    latitude: Double,
    longitude: Double,
    cityLabel: String,
    method: Int,
    school: Int,
    timeZoneId: String = TimeZone.getDefault().id
  ): PrayerTimesDay = getPrayerTimesForDayOffset(
    latitude = latitude,
    longitude = longitude,
    cityLabel = cityLabel,
    method = method,
    school = school,
    timeZoneId = timeZoneId,
    dayOffset = 0
  )

  suspend fun getPrayerTimesForDayOffset(
    latitude: Double,
    longitude: Double,
    cityLabel: String,
    method: Int,
    school: Int,
    timeZoneId: String = TimeZone.getDefault().id,
    dayOffset: Int = 0
  ): PrayerTimesDay = withContext(Dispatchers.IO) {
    val resolvedTz = MamoTimeZoneHelper.resolveTimeZone(timeZoneId)
    val cal = Calendar.getInstance(resolvedTz).apply {
      if (dayOffset != 0) add(Calendar.DAY_OF_YEAR, dayOffset)
    }
    val dateKey = String.format(
      Locale.US,
      "%02d-%02d-%04d",
      cal.get(Calendar.DAY_OF_MONTH),
      cal.get(Calendar.MONTH) + 1,
      cal.get(Calendar.YEAR)
    )
    val coordSlug = String.format(Locale.US, "%.2f_%.2f", latitude, longitude)
    val citySlug = cityLabel.trim().lowercase(Locale.US).replace("\\s+".toRegex(), "_")
    val cacheKey = "${dateKey}_${citySlug}_${coordSlug}_${method}_${school}"
    val apiMethod = if (method == METHOD_SYRIA_AWQAF) 3 else method
    val canonicalTzId = if (timeZoneId == MamoTimeZoneHelper.SYRIA_TIMEZONE_ID) {
      MamoTimeZoneHelper.SYRIA_TIMEZONE_ID
    } else {
      resolvedTz.id
    }

    val remoteResult = if (dayOffset == 0) {
      runCatching {
        val resp = api.getTimingsByCoordinates(dateKey, latitude, longitude, apiMethod, school, canonicalTzId)
        val data = resp.data ?: error("Empty AlAdhan response")
        val hijri = data.date.hijri
        val hijriAr = if (hijri != null) {
          "${hijri.day} ${hijri.month?.ar.orEmpty()} ${hijri.year} هـ"
        } else {
          AstronomicalPrayerCalculator.calculateDayTimes(cal, latitude, longitude, cityLabel, method, school).hijriDateAr
        }
        val hijriEn = if (hijri != null) {
          "${hijri.day} ${hijri.month?.en.orEmpty()} ${hijri.year} AH"
        } else {
          AstronomicalPrayerCalculator.calculateDayTimes(cal, latitude, longitude, cityLabel, method, school).hijriDateEn
        }
        val cleanTime: (String) -> String = { raw -> raw.substringBefore(" ").trim() }
        PrayerTimesDay(
          dateKey = cacheKey,
          cityLabel = cityLabel,
          fajr = cleanTime(data.timings.fajr),
          sunrise = cleanTime(data.timings.sunrise),
          dhuhr = cleanTime(data.timings.dhuhr),
          asr = cleanTime(data.timings.asr),
          maghrib = cleanTime(data.timings.maghrib),
          isha = cleanTime(data.timings.isha),
          hijriDateAr = hijriAr,
          hijriDateEn = hijriEn,
          methodName = calculationMethodName(method),
          isOfflineCalculated = false
        )
      }.getOrNull()
    } else null

    if (remoteResult != null) {
      dao.insertPrayer(
        CachedPrayerEntity(
          dateKey = remoteResult.dateKey,
          cityLabel = remoteResult.cityLabel,
          fajr = remoteResult.fajr,
          sunrise = remoteResult.sunrise,
          dhuhr = remoteResult.dhuhr,
          asr = remoteResult.asr,
          maghrib = remoteResult.maghrib,
          isha = remoteResult.isha,
          hijriDateAr = remoteResult.hijriDateAr,
          hijriDateEn = remoteResult.hijriDateEn,
          methodName = remoteResult.methodName
        )
      )
      return@withContext remoteResult
    }

    val cached = dao.getPrayerForDate(cacheKey)
    if (cached != null) {
      return@withContext PrayerTimesDay(
        dateKey = cached.dateKey,
        cityLabel = cached.cityLabel,
        fajr = cached.fajr,
        sunrise = cached.sunrise,
        dhuhr = cached.dhuhr,
        asr = cached.asr,
        maghrib = cached.maghrib,
        isha = cached.isha,
        hijriDateAr = cached.hijriDateAr,
        hijriDateEn = cached.hijriDateEn,
        methodName = cached.methodName,
        isOfflineCalculated = false
      )
    }

    val offlineComputed = AstronomicalPrayerCalculator.calculateDayTimes(cal, latitude, longitude, cityLabel, method, school)
      .copy(dateKey = cacheKey, methodName = "${calculationMethodName(method)} (فلكياً)")
    dao.insertPrayer(
      CachedPrayerEntity(
        dateKey = offlineComputed.dateKey,
        cityLabel = offlineComputed.cityLabel,
        fajr = offlineComputed.fajr,
        sunrise = offlineComputed.sunrise,
        dhuhr = offlineComputed.dhuhr,
        asr = offlineComputed.asr,
        maghrib = offlineComputed.maghrib,
        isha = offlineComputed.isha,
        hijriDateAr = offlineComputed.hijriDateAr,
        hijriDateEn = offlineComputed.hijriDateEn,
        methodName = offlineComputed.methodName
      )
    )
    offlineComputed
  }

  fun calculateQiblaBearing(latitude: Double, longitude: Double): Double =
    AstronomicalPrayerCalculator.calculateQiblaBearingDegrees(latitude, longitude)

  companion object {
    const val METHOD_SYRIA_AWQAF = 100

    val CALCULATION_METHODS = listOf(
      METHOD_SYRIA_AWQAF to "توقيت سوريا (وزارة الأوقاف السورية – دمشق)",
      4 to "أم القرى – مكة المكرمة",
      3 to "رابطة العالم الإسلامي",
      5 to "الهيئة المصرية العامة للمساحة",
      2 to "الجمعية الإسلامية لأمريكا الشمالية (ISNA)",
      1 to "جامعة العلوم الإسلامية بكراتشي"
    )

    fun calculationMethodName(method: Int): String =
      CALCULATION_METHODS.firstOrNull { it.first == method }?.second ?: "أم القرى – مكة المكرمة"
  }
}
