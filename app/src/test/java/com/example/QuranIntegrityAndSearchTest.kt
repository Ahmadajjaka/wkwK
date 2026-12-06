package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CachedTafsirEntity
import com.example.data.local.CachedTranslationEntity
import com.example.data.local.MamoDatabase
import com.example.data.local.QuranAssetLoader
import com.example.data.model.TafsirEdition
import com.example.data.model.TranslationLanguage
import com.example.data.repository.QuranRepository
import com.example.util.QuranIntegrityException
import com.example.util.QuranIntegrityValidator
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuranIntegrityAndSearchTest {

  private lateinit var context: Context
  private lateinit var db: MamoDatabase
  private lateinit var repo: QuranRepository

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(context, MamoDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    repo = QuranRepository(dao = db.quranCacheDao(), appContext = context)
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `bundled asset passes SHA256 verification and contains exact 114 surahs and 6236 ayahs`() {
    val corpus = QuranAssetLoader.loadAndVerify(context)
    assertTrue(corpus.provenance.isVerified)
    assertEquals(114, corpus.surahs.size)
    assertEquals(6236, corpus.ayahs.size)

    // Exact Surah order 1..114 and canonical ayah count per Surah
    corpus.surahs.forEachIndexed { idx, surah ->
      assertEquals(idx + 1, surah.number)
      assertEquals(QuranIntegrityValidator.CANONICAL_AYAH_COUNTS[idx], surah.ayahCount)
    }

    // Sequential global ayah numbering 1..6236
    corpus.ayahs.forEachIndexed { idx, ayah ->
      assertEquals(idx + 1, ayah.globalNumber)
    }
  }

  @Test
  fun `tampered asset bytes or altered corpus fails closed`() {
    val tamperedBytes = context.assets.open("quran_uthmani_hafs.json").use { it.readBytes() }
    tamperedBytes[120] = (tamperedBytes[120].toInt() xor 0x01).toByte()
    assertFalse(QuranIntegrityValidator.verifyAssetSha256(tamperedBytes))

    val corpus = QuranAssetLoader.loadAndVerify(context)
    val droppedLastAyah = corpus.ayahs.dropLast(1)
    val droppedReport = QuranIntegrityValidator.verifyCorpus(corpus.surahs, droppedLastAyah)
    assertFalse(droppedReport.isValid)

    val corruptedTextAyahs = corpus.ayahs.mapIndexed { idx, item ->
      if (idx == 0) item.copy(textUthmani = "<b>Altered</b>") else item
    }
    val htmlReport = QuranIntegrityValidator.verifyCorpus(corpus.surahs, corruptedTextAyahs)
    assertFalse(htmlReport.isValid)

    // Verify QuranIntegrityException is thrown if an invalid Surah is requested
    var threw = false
    runTest {
      val result = repo.getSurahAyahs(999)
      if (result.isFailure && result.exceptionOrNull() is QuranIntegrityException) {
        threw = true
      }
    }
    assertTrue(threw)
  }

  @Test
  fun `basmala rules diacritics pause marks and all 15 sajdah positions are verified`() {
    val corpus = QuranAssetLoader.loadAndVerify(context)

    // Surah 1: Ayah 1 IS Basmala
    val fatiha1 = corpus.ayahs.first { it.surahNumber == 1 && it.numberInSurah == 1 }
    assertTrue(QuranIntegrityValidator.normalizeArabicForSearch(fatiha1.textUthmani).startsWith("بسم الله الرحمن الرحيم"))
    assertEquals(
      fatiha1.textUthmani,
      QuranIntegrityValidator.displayTextWithoutRepeatedBasmala(1, 1, fatiha1.textUthmani)
    )

    // Surah 9 (At-Tawbah): must NOT start with Basmala
    val tawbah1 = corpus.ayahs.first { it.surahNumber == 9 && it.numberInSurah == 1 }
    assertFalse(QuranIntegrityValidator.normalizeArabicForSearch(tawbah1.textUthmani).startsWith("بسم الله الرحمن الرحيم"))

    // Surah 95 (At-Tin) & 97 (Al-Qadr) start with Idgham Basmala; display split keeps Ayah body intact
    val tin1 = corpus.ayahs.first { it.surahNumber == 95 && it.numberInSurah == 1 }
    val tinDisplay = QuranIntegrityValidator.displayTextWithoutRepeatedBasmala(95, 1, tin1.textUthmani)
    assertTrue(QuranIntegrityValidator.normalizeArabicForSearch(tinDisplay).startsWith("والتين والزيتون"))
    assertTrue(QuranIntegrityValidator.normalizeArabicForSearch(tin1.textUthmani).startsWith("بسم الله الرحمن الرحيم والتين"))

    // Surah 2 Ayah 2 (Alif Lam Meem Dhalika...) contains Quranic pause/stop marks (\u06D6..\u06ED)
    val baqarah2 = corpus.ayahs.first { it.surahNumber == 2 && it.numberInSurah == 2 }
    assertTrue(baqarah2.textUthmani.any { it in '\u06D6'..'\u06ED' })
    assertTrue(baqarah2.textUthmani.any { it in '\u064B'..'\u065F' })

    // Verify all 15 exact Sajdah locations in Hafs Madinah Mushaf
    val actualSajdahs = corpus.ayahs.filter { it.sajdaType > 0 }.map { it.surahNumber to it.numberInSurah }
    val expectedSajdahs = listOf(
      7 to 206, 13 to 15, 16 to 50, 17 to 109, 19 to 58,
      22 to 18, 22 to 77, 25 to 60, 27 to 26, 32 to 15,
      38 to 24, 41 to 38, 53 to 62, 84 to 21, 96 to 19
    )
    assertEquals(15, actualSajdahs.size)
    assertEquals(expectedSajdahs, actualSajdahs)
  }

  @Test
  fun `mushaf 604 pages 30 juz and 60 hizb indices cover the entire quran`() = runTest {
    val loadRes = repo.ensureVerifiedCorpusLoaded()
    assertTrue(loadRes.isSuccess)

    // All 604 pages non-empty and together contain 6236 ayahs
    var sumAyahsAcrossPages = 0
    for (p in 1..604) {
      val pageAyahs = repo.getPageAyahs(p).getOrThrow()
      assertTrue("Page $p should not be empty", pageAyahs.isNotEmpty())
      assertTrue(pageAyahs.all { it.page == p })
      sumAyahsAcrossPages += pageAyahs.size
    }
    assertEquals(6236, sumAyahsAcrossPages)

    val juzIndex = repo.getJuzIndex()
    assertEquals(30, juzIndex.size)
    assertEquals(1, juzIndex.first().juzNumber)
    assertEquals(1, juzIndex.first().startPage)
    assertEquals(30, juzIndex.last().juzNumber)
    assertEquals(78, juzIndex.last().startSurah)

    val hizbIndex = repo.getHizbIndex()
    assertEquals(60, hizbIndex.size)
    assertEquals(1, hizbIndex.first().hizbNumber)
    assertEquals(60, hizbIndex.last().hizbNumber)
  }

  @Test
  fun `diacritic insensitive full quran search and offline tafsir translation caching work offline`() = runTest {
    repo.ensureVerifiedCorpusLoaded().getOrThrow()

    val matchesFatiha = repo.searchCachedAyahs("الحمد لله رب العالمين")
    assertTrue(matchesFatiha.any { it.surahNumber == 1 && it.numberInSurah == 2 })

    val matchesNoor = repo.searchCachedAyahs("الله نور السماوات")
    assertTrue(matchesNoor.any { it.surahNumber == 24 && it.numberInSurah == 35 })

    val matchesIkhlas = repo.searchCachedAyahs("قل هو الله احد")
    assertTrue(matchesIkhlas.any { it.surahNumber == 112 && it.numberInSurah == 1 })

    // Offline cache verification for Ibn Kathir Tafsir & English Translation
    db.quranCacheDao().insertTafsir(
      CachedTafsirEntity(
        editionKey = TafsirEdition.IBN_KATHIR.cacheKey,
        surahNumber = 1,
        ayahNumber = 1,
        textAr = "تفسير البسملة الموثق من ابن كثير"
      )
    )
    db.quranCacheDao().insertTranslation(
      CachedTranslationEntity(
        editionKey = TranslationLanguage.EN.editionKey,
        surahNumber = 1,
        ayahNumber = 1,
        text = "In the name of Allah, the Entirely Merciful, the Especially Merciful."
      )
    )

    val offlineTafsir = repo.getAyahTafsir(1, 1, TafsirEdition.IBN_KATHIR).getOrThrow()
    assertEquals("تفسير البسملة الموثق من ابن كثير", offlineTafsir)

    val offlineTranslation = repo.getAyahTranslation(1, 1, TranslationLanguage.EN).getOrThrow()
    assertTrue(offlineTranslation.contains("Merciful"))
  }

  @Test
  fun `reciter catalog with Abdul Basit, Tafsir Muyassar, and all 6 Hadith books work offline`() = runTest {
    val offlineRepo = QuranRepository(
      dao = db.quranCacheDao(),
      appContext = context,
      alQuranApi = object : com.example.data.remote.AlQuranCloudApi {
        override suspend fun getSurahs() = throw java.io.IOException("Offline")
        override suspend fun getSurahWithTafsir(surahNumber: Int) = throw java.io.IOException("Offline")
        override suspend fun getAyahEditions(verseKey: String, editionsCsv: String) = throw java.io.IOException("Offline")
      },
      quranComApi = object : com.example.data.remote.QuranComApi {
        override suspend fun getChapterReciters() = throw java.io.IOException("Offline")
        override suspend fun getChapterAudioWithSegments(reciterId: Int, chapterNumber: Int) = throw java.io.IOException("Offline")
        override suspend fun getTafsirByAyah(tafsirId: Int, verseKey: String) = throw java.io.IOException("Offline")
      },
      mp3QuranApi = object : com.example.data.remote.Mp3QuranApi {
        override suspend fun getReciters(language: String) = throw java.io.IOException("Offline")
      }
    )

    val reciters = offlineRepo.loadVerifiedReciters(emptyList()).getOrThrow()
    assertTrue(reciters.size >= 15)
    assertTrue(reciters.any { it.id == "rec_basit_murattal" && it.serverBaseUrl.startsWith("https://server7.mp3quran.net/basit/") })
    assertTrue(reciters.any { it.id == "rec_basit" && it.nameAr.contains("عبد الباسط") })

    val offlineAyatKursiTafsir = offlineRepo.getAyahTafsir(2, 255, TafsirEdition.MUYASSAR).getOrThrow()
    assertTrue(offlineAyatKursiTafsir.contains("آية الكرسي"))

    val offlineHadithRepo = com.example.data.repository.HadithRepository(
      dao = db.hadithCacheDao(),
      api = object : com.example.data.remote.HadithCdnApi {
        override suspend fun getEditionRaw(edition: String) = throw java.io.IOException("Offline")
      }
    )
    assertEquals(6, offlineHadithRepo.collections.size)
    offlineHadithRepo.collections.forEach { col ->
      val loaded = offlineHadithRepo.loadCollection(col).getOrThrow()
      assertTrue("Offline hadith seed missing for ${col.id}", loaded.isNotEmpty())
    }
    val searched = offlineHadithRepo.searchCollection("bukhari", "النيات")
    assertTrue(searched.any { it.hadithNumber == 1 })
  }

  @Test
  fun `juz and page segment builders respect exact verified mushaf boundaries and ayah urls`() = runTest {
    repo.ensureVerifiedCorpusLoaded().getOrThrow()

    val page1Segments = repo.getPageSurahSegments(1)
    assertEquals(listOf(Triple(1, 1, 7)), page1Segments)

    val juz1Segments = repo.getJuzSurahSegments(1)
    assertEquals(2, juz1Segments.size)
    assertEquals(Triple(1, 1, 7), juz1Segments[0])
    assertEquals(Triple(2, 1, 141), juz1Segments[1])

    val juz30Segments = repo.getJuzSurahSegments(30)
    assertEquals(78, juz30Segments.first().first)
    assertEquals(114, juz30Segments.last().first)

    val reciters = repo.loadVerifiedReciters(emptyList()).getOrThrow()
    val basit = reciters.first { it.id == "rec_basit_murattal" }
    val afasy = reciters.first { it.id == "rec_afasy" }
    assertEquals(
      "https://everyayah.com/data/Abdul_Basit_Murattal_192kbps/002255.mp3",
      repo.buildAyahMp3Url(basit, 2, 255)
    )
    assertEquals(
      "https://everyayah.com/data/Alafasy_128kbps/112001.mp3",
      repo.buildAyahMp3Url(afasy, 112, 1)
    )
  }
}
