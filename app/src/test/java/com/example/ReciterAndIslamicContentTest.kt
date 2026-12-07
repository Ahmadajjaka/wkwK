package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CachedReciterEntity
import com.example.data.local.MamoDatabase
import com.example.data.remote.AlQuranCloudApi
import com.example.data.remote.Mp3QuranApi
import com.example.data.remote.Mp3QuranMoshafDto
import com.example.data.remote.Mp3QuranReciterDto
import com.example.data.remote.Mp3QuranRecitersResponse
import com.example.data.remote.NetworkClients
import com.example.data.remote.QuranComApi
import com.example.data.repository.QuranRepository
import com.example.util.AstronomicalPrayerCalculator
import com.example.util.AuthenticSeedData
import com.example.util.MamoTimeZoneHelper
import com.example.util.ProphetsStoriesData
import com.example.util.SeerahAndRuqyahData
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReciterAndIslamicContentTest {

  private lateinit var context: Context
  private lateinit var db: MamoDatabase

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(context, MamoDatabase::class.java)
      .allowMainThreadQueries()
      .build()
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `yasser al dosari resolves to exact yasser server instead of ibrahim al dosari and auto heals Room cache`() = runBlocking {
    val fakeMp3Api = object : Mp3QuranApi {
      override suspend fun getReciters(language: String): Mp3QuranRecitersResponse =
        Mp3QuranRecitersResponse(
          reciters = listOf(
            Mp3QuranReciterDto(
              id = 1,
              name = "إبراهيم الدوسري",
              moshaf = listOf(
                Mp3QuranMoshafDto(
                  id = 10,
                  name = "المصحف المرتل",
                  server = "https://server10.mp3quran.net/ibrahim_dosari/",
                  surahTotal = 114,
                  surahList = (1..114).joinToString(",")
                )
              )
            ),
            Mp3QuranReciterDto(
              id = 92,
              name = "ياسر الدوسري",
              moshaf = listOf(
                Mp3QuranMoshafDto(
                  id = 92,
                  name = "المصحف المرتل",
                  server = "https://server11.mp3quran.net/yasser/",
                  surahTotal = 114,
                  surahList = (1..114).joinToString(",")
                )
              )
            )
          )
        )
    }

    val repoWithFake = QuranRepository(
      dao = db.quranCacheDao(),
      appContext = context,
      alQuranApi = NetworkClients.alQuranCloudApi,
      quranComApi = NetworkClients.quranComApi,
      mp3QuranApi = fakeMp3Api
    )
    val fetched = repoWithFake.loadVerifiedReciters(emptyList()).getOrThrow()
    val dosari = fetched.firstOrNull { it.id == "rec_dosari" }
    assertNotNull(dosari)
    assertTrue(dosari!!.serverBaseUrl.contains("/yasser/"))
    assertFalse(dosari.serverBaseUrl.contains("ibrahim_dosari"))
    assertEquals(20, dosari.quranComReciterId)

    // Now test auto-healing when Room already held the wrong Ibrahim Dosari URL
    db.quranCacheDao().insertReciters(
      listOf(
        CachedReciterEntity(
          id = "rec_dosari",
          nameAr = "ياسر الدوسري",
          nameEn = "Yasser Al-Dosari",
          riwayah = "حفص عن عاصم",
          categoryName = "KHASHIAH",
          serverBaseUrl = "https://server10.mp3quran.net/ibrahim_dosari/",
          availableSurahsCsv = (1..114).joinToString(","),
          quranComReciterId = 12,
          sourceLabel = "MP3Quran.net"
        )
      )
    )
    val offlineFallbackRepo = QuranRepository(
      dao = db.quranCacheDao(),
      appContext = context,
      alQuranApi = NetworkClients.alQuranCloudApi,
      quranComApi = NetworkClients.quranComApi,
      mp3QuranApi = object : Mp3QuranApi {
        override suspend fun getReciters(language: String): Mp3QuranRecitersResponse =
          Mp3QuranRecitersResponse(reciters = emptyList())
      }
    )
    val healed = offlineFallbackRepo.loadVerifiedReciters(emptyList()).getOrThrow()
    val healedDosari = healed.first { it.id == "rec_dosari" }
    assertTrue(healedDosari.serverBaseUrl.contains("server11.mp3quran.net/yasser/"))
  }

  @Test
  fun `12 hour time formatter formats Arabic and English AM PM and 24h accurately`() {
    assertEquals("4:52 ص", MamoTimeZoneHelper.formatDisplayTime("04:52", use12Hour = true, isArabic = true))
    assertEquals("12:15 م", MamoTimeZoneHelper.formatDisplayTime("12:15", use12Hour = true, isArabic = true))
    assertEquals("5:27 م", MamoTimeZoneHelper.formatDisplayTime("17:27", use12Hour = true, isArabic = true))
    assertEquals("12:05 ص", MamoTimeZoneHelper.formatDisplayTime("00:05", use12Hour = true, isArabic = true))
    assertEquals("5:27 PM", MamoTimeZoneHelper.formatDisplayTime("17:27", use12Hour = true, isArabic = false))
    assertEquals("17:27", MamoTimeZoneHelper.formatDisplayTime("17:27", use12Hour = false, isArabic = true))
  }

  @Test
  fun `aleppo syria time zone stays UTC+3 regardless of device default timezone`() {
    val prev = TimeZone.getDefault()
    try {
      TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"))
      val aleppoTz = MamoTimeZoneHelper.resolveTimeZone(MamoTimeZoneHelper.SYRIA_TIMEZONE_ID)
      assertEquals(3 * 3_600_000, aleppoTz.rawOffset)
      assertEquals("توقيت سوريا (UTC+3)", MamoTimeZoneHelper.formatUtcOffsetLabel(MamoTimeZoneHelper.SYRIA_TIMEZONE_ID, isArabic = true))
    } finally {
      TimeZone.setDefault(prev)
    }
  }

  @Test
  fun `hijri calendar conversion round trips accurately and computes 12 month lengths`() {
    val hijri = AstronomicalPrayerCalculator.gregorianToHijri(2026, 6, 16)
    val (gY, gM, gD) = AstronomicalPrayerCalculator.hijriToGregorian(hijri.year, hijri.month, hijri.day)
    assertEquals(2026, gY)
    assertEquals(6, gM)
    assertEquals(16, gD)

    (1..12).forEach { month ->
      val len = AstronomicalPrayerCalculator.hijriMonthLength(1448, month)
      assertTrue("Month $month length=$len", len == 29 || len == 30)
    }
    assertNotNull(AstronomicalPrayerCalculator.hijriOccasionAr(12, 9))
    assertNotNull(AstronomicalPrayerCalculator.hijriOccasionAr(1, 10))
  }

  @Test
  fun `authentic islamic encyclopedia includes all 99 names, 25 prophets, 16 seerah chapters, full ruqyah, and ramadan`() {
    assertEquals(99, AuthenticSeedData.namesOfAllah.size)
    assertEquals((1..99).toList(), AuthenticSeedData.namesOfAllah.map { it.number })
    assertTrue(AuthenticSeedData.namesOfAllah.all { it.nameAr.isNotBlank() && it.meaningAr.isNotBlank() })

    assertEquals(25, ProphetsStoriesData.prophets.size)
    assertTrue(ProphetsStoriesData.prophets.all {
      it.illustrationRes != 0 &&
        it.fullStoryAr.length > 80 &&
        it.pages.size == 10 &&
        it.pages.map { pg -> pg.pageNumber } == (1..10).toList() &&
        it.pages.all { pg ->
          pg.chapterTitleAr.isNotBlank() && pg.bodyAr.length > 80 && pg.classicalSourceAr.isNotBlank()
        }
    })

    assertEquals(16, SeerahAndRuqyahData.seerahChapters.size)
    assertTrue(SeerahAndRuqyahData.seerahChapters.all { it.illustrationRes != 0 && it.fullStoryAr.length > 80 })

    assertTrue(SeerahAndRuqyahData.ruqyahEntries.size >= 12)
    assertTrue(SeerahAndRuqyahData.ruqyahEntries.none { it.textAr.contains("...") })

    assertEquals(6, SeerahAndRuqyahData.ramadanDetailedEntries.size)
    assertTrue(SeerahAndRuqyahData.ramadanChecklistItems.size >= 6)

    // Prophetic Sunnah comprehensive coverage (Daily Sunan + 12 Rakah Rawatib + Prophetic Ethics)
    assertTrue(com.example.util.PropheticSunnahData.dailySunan.size >= 10)
    assertTrue(com.example.util.PropheticSunnahData.rawatibEntries.size >= 7)
    assertTrue(com.example.util.PropheticSunnahData.ethicsEntries.size >= 10)
    val coreRawatibRakahs = com.example.util.PropheticSunnahData.rawatibEntries
      .filter { it.rakahCount > 0 }
      .sumOf { it.rakahCount }
    assertEquals(12, coreRawatibRakahs)
    assertTrue(com.example.util.PropheticSunnahData.allEntries.all { it.hadithTextAr.isNotBlank() && it.sourceRef.isNotBlank() })
  }
}
