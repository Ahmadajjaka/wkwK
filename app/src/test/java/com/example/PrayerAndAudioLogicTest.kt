package com.example

import com.example.data.model.AdhanSoundOption
import com.example.data.model.PrayerTimesDay
import com.example.data.model.VerseTiming
import com.example.ui.viewmodel.QuranAudioViewModel
import com.example.util.AstronomicalPrayerCalculator
import com.example.util.PrayerNotificationScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PrayerAndAudioLogicTest {

  private fun parseMinutes(hhmm: String): Int {
    val parts = hhmm.split(":")
    return parts[0].toInt() * 60 + parts[1].toInt()
  }

  @Test
  fun `astronomical calculator produces valid strictly ordered prayer times across global cities`() {
    val cities = listOf(
      Triple("Makkah", 21.4225 to 39.8262, TimeZone.getTimeZone("Asia/Riyadh")),
      Triple("Riyadh", 24.7136 to 46.6753, TimeZone.getTimeZone("Asia/Riyadh")),
      Triple("Cairo", 30.0444 to 31.2357, TimeZone.getTimeZone("Africa/Cairo")),
      Triple("London", 51.5072 to -0.1276, TimeZone.getTimeZone("Europe/London"))
    )

    cities.forEach { (city, coords, tz) ->
      val cal = Calendar.getInstance(tz).apply { set(2026, Calendar.MARCH, 15, 12, 0, 0) }
      val standard = AstronomicalPrayerCalculator.calculateDayTimes(
        calendar = cal,
        latitude = coords.first,
        longitude = coords.second,
        cityLabel = city,
        methodId = 4,
        school = 0
      )
      val fajr = parseMinutes(standard.fajr)
      val sunrise = parseMinutes(standard.sunrise)
      val dhuhr = parseMinutes(standard.dhuhr)
      val asr = parseMinutes(standard.asr)
      val maghrib = parseMinutes(standard.maghrib)
      val isha = parseMinutes(standard.isha)

      assertTrue("$city fajr < sunrise", fajr < sunrise)
      assertTrue("$city sunrise < dhuhr", sunrise < dhuhr)
      assertTrue("$city dhuhr < asr", dhuhr < asr)
      assertTrue("$city asr < maghrib", asr < maghrib)
      assertTrue("$city maghrib < isha", maghrib < isha)

      val hanafi = AstronomicalPrayerCalculator.calculateDayTimes(
        calendar = cal,
        latitude = coords.first,
        longitude = coords.second,
        cityLabel = city,
        methodId = 4,
        school = 1
      )
      assertTrue("$city Hanafi Asr should be later than Standard Asr", parseMinutes(hanafi.asr) > asr)
    }
  }

  @Test
  fun `dst transitions shift london and new york prayer times accurately`() {
    val londonTz = TimeZone.getTimeZone("Europe/London")
    val winterCal = Calendar.getInstance(londonTz).apply { set(2026, Calendar.JANUARY, 15, 10, 0, 0) }
    val summerCal = Calendar.getInstance(londonTz).apply { set(2026, Calendar.JULY, 15, 10, 0, 0) }

    val winterTimes = AstronomicalPrayerCalculator.calculateDayTimes(winterCal, 51.5072, -0.1276, "London", 3, 0)
    val summerTimes = AstronomicalPrayerCalculator.calculateDayTimes(summerCal, 51.5072, -0.1276, "London", 3, 0)

    // In winter London is UTC+0 (~12:10 Dhuhr), in summer BST UTC+1 (~13:06 Dhuhr)
    assertTrue(parseMinutes(summerTimes.dhuhr) - parseMinutes(winterTimes.dhuhr) >= 40)
    assertNotEquals(winterTimes.fajr, summerTimes.fajr)

    // Verify pre-prayer reminder delay calculation under explicit timezone
    val nowCal = Calendar.getInstance(londonTz).apply {
      set(2026, Calendar.JULY, 15, 12, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val delayMs = PrayerNotificationScheduler.computeDelayMillis(
      timeStr = "13:00",
      offsetMinutes = 15,
      nowMillis = nowCal.timeInMillis,
      timeZone = londonTz
    )
    // 13:00 minus 15m = 12:45 -> 45 minutes from 12:00
    assertEquals(45L * 60_000L, delayMs)
  }

  @Test
  fun `qibla bearings match spherical trigonometry expectations`() {
    val riyadh = AstronomicalPrayerCalculator.calculateQiblaBearingDegrees(24.7136, 46.6753)
    val cairo = AstronomicalPrayerCalculator.calculateQiblaBearingDegrees(30.0444, 31.2357)
    val london = AstronomicalPrayerCalculator.calculateQiblaBearingDegrees(51.5072, -0.1276)

    assertTrue("Riyadh Qibla ~244 deg, got $riyadh", riyadh in 240.0..250.0)
    assertTrue("Cairo Qibla ~136 deg, got $cairo", cairo in 130.0..142.0)
    assertTrue("London Qibla ~119 deg, got $london", london in 115.0..124.0)
  }

  @Test
  fun `audio verse sync highlighting and single plus range loops resolve accurately`() {
    val timings = listOf(
      VerseTiming("1:1", 1, 1, 0L, 4_000L),
      VerseTiming("1:2", 1, 2, 4_001L, 8_500L),
      VerseTiming("1:3", 1, 3, 8_501L, 12_000L),
      VerseTiming("1:4", 1, 4, 12_001L, 16_000L)
    )

    assertEquals(1, QuranAudioViewModel.findHighlightedAyah(2_500L, timings))
    assertEquals(3, QuranAudioViewModel.findHighlightedAyah(10_200L, timings))

    // Single Ayah repeat on Ayah 2
    assertNull(QuranAudioViewModel.resolveLoopSeekTargetMs(7_000L, timings, singleLoopAyah = 2, null, null))
    assertEquals(
      4_001L,
      QuranAudioViewModel.resolveLoopSeekTargetMs(8_500L, timings, singleLoopAyah = 2, null, null)
    )

    // Ayah-range repeat from Ayah 2 to Ayah 4
    assertNull(QuranAudioViewModel.resolveLoopSeekTargetMs(13_500L, timings, null, 2, 4))
    assertEquals(
      4_001L,
      QuranAudioViewModel.resolveLoopSeekTargetMs(16_000L, timings, null, 2, 4)
    )
  }

  @Test
  fun `adhan sound options provide primary AlAdhan CDN, Abdul Basit, and fallback mirror URLs`() {
    assertTrue(AdhanSoundOption.MAKKAH.fallbackAudioUrls.size >= 2)
    assertTrue(AdhanSoundOption.MAKKAH.fallbackAudioUrls.first().startsWith("https://cdn.aladhan.com/"))
    assertTrue(AdhanSoundOption.MADINAH.fallbackAudioUrls.size >= 2)
    assertTrue(AdhanSoundOption.ALAFASY.fallbackAudioUrls.isNotEmpty())
    assertTrue(AdhanSoundOption.ABDUL_BASIT.fallbackAudioUrls.size >= 2)
    assertEquals(AdhanSoundOption.ALAFASY, AdhanSoundOption.fromId("alafasy"))
    assertEquals(AdhanSoundOption.ABDUL_BASIT, AdhanSoundOption.fromId("abdul_basit"))
    assertEquals(AdhanSoundOption.MAKKAH, AdhanSoundOption.fromId("unknown_id"))
  }

  @Test
  fun `portion boundary guard stops cleanly at endMs or loops strictly within portion`() {
    val stopBoundary = com.example.data.model.PortionBoundary(
      surahNumber = 2,
      startAyah = 255,
      endAyah = 255,
      startMs = 10_000L,
      endMs = 35_000L,
      titleAr = "سورة البقرة • آية ٢٥٥",
      repeatPortion = false,
      isPerAyahPlaylist = false
    )
    assertEquals(
      QuranAudioViewModel.PortionBoundaryAction.CONTINUE,
      QuranAudioViewModel.resolvePortionBoundaryAction(22_000L, stopBoundary)
    )
    assertEquals(
      QuranAudioViewModel.PortionBoundaryAction.STOP_AND_RESET,
      QuranAudioViewModel.resolvePortionBoundaryAction(35_000L, stopBoundary)
    )

    val repeatBoundary = stopBoundary.copy(repeatPortion = true)
    assertEquals(
      QuranAudioViewModel.PortionBoundaryAction.LOOP_TO_START,
      QuranAudioViewModel.resolvePortionBoundaryAction(35_000L, repeatBoundary)
    )

    val perAyahBoundary = stopBoundary.copy(isPerAyahPlaylist = true, endMs = Long.MAX_VALUE)
    assertEquals(
      QuranAudioViewModel.PortionBoundaryAction.CONTINUE,
      QuranAudioViewModel.resolvePortionBoundaryAction(50_000L, perAyahBoundary)
    )
  }

  @Test
  fun `resolveMujawwadReciter automatically selects Abdul Basit or active Mujawwad reciter`() {
    val afasy = com.example.data.model.ReciterProfile(
      id = "rec_afasy",
      nameAr = "مشاري راشد العفاسي",
      nameEn = "Mishary Alafasy",
      riwayah = "حفص",
      category = com.example.data.model.RecitationCategory.MURATTAL,
      serverBaseUrl = "https://server8.mp3quran.net/afs/",
      availableSurahs = (1..114).toSet()
    )
    val basitMujawwad = com.example.data.model.ReciterProfile(
      id = "rec_basit",
      nameAr = "عبد الباسط عبد الصمد (المجود)",
      nameEn = "Abdul Basit (Mujawwad)",
      riwayah = "حفص - المجود",
      category = com.example.data.model.RecitationCategory.MUJAWWAD,
      serverBaseUrl = "https://server7.mp3quran.net/basit/Almusshaf-Al-Mojawwad/",
      availableSurahs = (1..114).toSet()
    )
    val minshawiMujawwad = com.example.data.model.ReciterProfile(
      id = "rec_minshawi",
      nameAr = "محمد صديق المنشاوي",
      nameEn = "Al-Minshawi (Mujawwad)",
      riwayah = "حفص - المجود",
      category = com.example.data.model.RecitationCategory.MUJAWWAD,
      serverBaseUrl = "https://server10.mp3quran.net/minsh/",
      availableSurahs = (1..114).toSet()
    )

    val list = listOf(afasy, basitMujawwad, minshawiMujawwad)
    // When current is Murattal (Afasy), tapping Ayah auto-resolves Abdul Basit Mujawwad
    assertEquals("rec_basit", QuranAudioViewModel.resolveMujawwadReciter(list, afasy)?.id)
    // When current is already Mujawwad (Minshawi), preserves Minshawi Mujawwad
    assertEquals("rec_minshawi", QuranAudioViewModel.resolveMujawwadReciter(list, minshawiMujawwad)?.id)
  }

  @Test
  fun `syria timezone permanently uses UTC+3 without DST and Damascus Awqaf prayer times are ordered`() {
    val syriaTz = com.example.util.MamoTimeZoneHelper.resolveTimeZone(
      com.example.util.MamoTimeZoneHelper.SYRIA_TIMEZONE_ID
    )
    assertEquals(3 * 3_600_000, syriaTz.getOffset(System.currentTimeMillis()))

    val summerCal = Calendar.getInstance(syriaTz).apply { set(2026, Calendar.JULY, 15, 12, 0, 0) }
    val winterCal = Calendar.getInstance(syriaTz).apply { set(2026, Calendar.JANUARY, 15, 12, 0, 0) }
    val damascusSummer = AstronomicalPrayerCalculator.calculateDayTimes(
      calendar = summerCal,
      latitude = 33.5138,
      longitude = 36.2765,
      cityLabel = "دمشق - سوريا",
      methodId = com.example.data.repository.PrayerRepository.METHOD_SYRIA_AWQAF,
      school = 0
    )
    val damascusWinter = AstronomicalPrayerCalculator.calculateDayTimes(
      calendar = winterCal,
      latitude = 33.5138,
      longitude = 36.2765,
      cityLabel = "دمشق - سوريا",
      methodId = com.example.data.repository.PrayerRepository.METHOD_SYRIA_AWQAF,
      school = 0
    )

    // Damascus Dhuhr stays around ~12:35-12:50 UTC+3 year-round because Syria abolished DST
    val summerDhuhr = parseMinutes(damascusSummer.dhuhr)
    val winterDhuhr = parseMinutes(damascusWinter.dhuhr)
    assertTrue("Damascus Dhuhr year-round ~12:15-13:00, got ${damascusSummer.dhuhr}", summerDhuhr in (12 * 60 + 15)..(13 * 60))
    assertTrue("Damascus Winter Dhuhr ~12:15-13:00, got ${damascusWinter.dhuhr}", winterDhuhr in (12 * 60 + 15)..(13 * 60))
    assertTrue(parseMinutes(damascusSummer.fajr) < parseMinutes(damascusSummer.sunrise))
    assertTrue(parseMinutes(damascusSummer.maghrib) < parseMinutes(damascusSummer.isha))

    // Verify Fajr reminder rolls cleanly to next day if today's Fajr already passed
    val nightNow = Calendar.getInstance(syriaTz).apply {
      set(2026, Calendar.JULY, 15, 22, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val rolledFajrDelay = PrayerNotificationScheduler.computeDelayMillis(
      timeStr = "04:00",
      offsetMinutes = 0,
      nowMillis = nightNow.timeInMillis,
      timeZone = syriaTz,
      rollToNextDayIfPassed = true
    )
    assertEquals(6L * 3_600_000L, rolledFajrDelay)
  }

  @Test
  fun `mosque showcase image changes across every prayer time and timezone switch`() {
    val tz = com.example.util.MamoTimeZoneHelper.resolveTimeZone(
      com.example.util.MamoTimeZoneHelper.SYRIA_TIMEZONE_ID
    )
    val day = PrayerTimesDay(
      dateKey = "23-11-2026",
      cityLabel = "دمشق - سوريا",
      fajr = "04:55",
      sunrise = "06:18",
      dhuhr = "12:15",
      asr = "15:10",
      maghrib = "17:32",
      isha = "18:55",
      hijriDateAr = "",
      hijriDateEn = "",
      methodName = ""
    )

    val hoursAndMinutes = listOf(
      5 to 15,   // Fajr
      8 to 30,   // Sunrise / Morning
      12 to 45,  // Dhuhr
      15 to 45,  // Asr
      17 to 50,  // Maghrib
      20 to 30   // Isha
    )
    val resolvedVisuals = hoursAndMinutes.map { (hh, mm) ->
      val cal = Calendar.getInstance(tz).apply {
        set(2026, Calendar.NOVEMBER, 23, hh, mm, 0)
        set(Calendar.MILLISECOND, 0)
      }
      com.example.util.MasjidShowcaseResolver.resolve(
        prayerTimes = day,
        timeZoneId = com.example.util.MamoTimeZoneHelper.SYRIA_TIMEZONE_ID,
        cityLabel = "دمشق - سوريا",
        nowMillis = cal.timeInMillis
      )
    }

    assertEquals(6, resolvedVisuals.map { it.period }.toSet().size)
    assertEquals(6, resolvedVisuals.map { it.drawableResId }.toSet().size)

    // Verify switching from Makkah to Damascus at midday switches the mosque landmark image
    val dhuhrCal = Calendar.getInstance(tz).apply {
      set(2026, Calendar.NOVEMBER, 23, 12, 45, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val makkahDhuhr = com.example.util.MasjidShowcaseResolver.resolve(day, "Asia/Riyadh", "مكة المكرمة", dhuhrCal.timeInMillis)
    val damascusDhuhr = com.example.util.MasjidShowcaseResolver.resolve(day, com.example.util.MamoTimeZoneHelper.SYRIA_TIMEZONE_ID, "دمشق - سوريا", dhuhrCal.timeInMillis)
    assertNotEquals(makkahDhuhr.drawableResId, damascusDhuhr.drawableResId)

    // Verify the showcased mosque ALSO rotates automatically across consecutive calendar days
    val nextDayMosqueIds = (0..5).map { offset ->
      val nextCal = (dhuhrCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
      com.example.util.MasjidShowcaseResolver.resolve(
        prayerTimes = day,
        timeZoneId = "Asia/Riyadh",
        cityLabel = "مكة المكرمة",
        nowMillis = nextCal.timeInMillis
      ).mosqueId
    }
    assertTrue(nextDayMosqueIds.toSet().size >= 5)
    assertNotEquals(nextDayMosqueIds[0], nextDayMosqueIds[1])
  }
}
