package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MamoDatabase
import com.example.data.local.OfflineDatabasePreloader
import com.example.data.local.UserPreferencesStore
import com.example.data.repository.AdhkarRepository
import com.example.data.repository.PrayerRepository
import com.example.data.repository.QuranRepository
import com.example.util.AuthenticSeedData
import com.example.util.MamoTimeZoneHelper
import com.example.util.QuranIntegrityValidator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OfflineDatabasePreloadTest {

  private lateinit var context: Context
  private lateinit var db: MamoDatabase

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    runCatching {
      androidx.work.WorkManager.initialize(
        context,
        androidx.work.Configuration.Builder()
          .setExecutor(java.util.concurrent.Executors.newSingleThreadExecutor())
          .build()
      )
    }
    db = Room.inMemoryDatabaseBuilder(context, MamoDatabase::class.java)
      .allowMainThreadQueries()
      .build()
  }

  @After
  fun tearDown() {
    runCatching { androidx.work.WorkManager.getInstance(context).cancelAllWork() }
    db.close()
  }

  @Test
  fun `adhkar repository seeds and observes all categories and adhkar entries from Room`() = runBlocking {
    val repo = AdhkarRepository(db.adhkarCacheDao())
    val count = repo.ensureSeeded()
    assertEquals(AuthenticSeedData.adhkarEntries.size, count)

    val categories = repo.observeCategories().first()
    val entries = repo.observeAllAdhkar().first()

    assertEquals(AuthenticSeedData.adhkarCategories.size, categories.size)
    assertEquals(AuthenticSeedData.adhkarEntries.size, entries.size)
    assertTrue(categories.any { it.id == "morning" })
    assertTrue(entries.any { it.categoryId == "morning" && it.textAr.contains("الْقَيُّومُ") })
  }

  @Test
  fun `offline database preloader populates full quran adhkar tafsir hadith and prayer tables in Room`() = runBlocking {
    val preloader = OfflineDatabasePreloader(
      appContext = context,
      db = db,
      prefsStore = UserPreferencesStore(context),
      quranRepo = QuranRepository(db.quranCacheDao(), context),
      adhkarRepo = AdhkarRepository(db.adhkarCacheDao()),
      prayerRepo = PrayerRepository(db.prayerCacheDao())
    )

    val result = preloader.preloadAll(includeAdhanAudio = false).getOrThrow()

    assertTrue(result.isCoreDatabaseReady)
    assertEquals(QuranIntegrityValidator.EXPECTED_SURAH_COUNT, result.surahsInRoom)
    assertEquals(QuranIntegrityValidator.EXPECTED_AYAH_COUNT, result.ayahsInRoom)
    assertEquals(AuthenticSeedData.adhkarCategories.size, result.adhkarCategoriesInRoom)
    assertEquals(AuthenticSeedData.adhkarEntries.size, result.adhkarInRoom)
    assertTrue(result.tafsirsInRoom >= AuthenticSeedData.offlineTafsirMuyassar.size)
    assertTrue(result.hadithsInRoom >= 10)
    assertTrue(result.recitersInRoom >= 10)
    assertEquals(1f, result.progressFraction, 0.001f)

    // Verify FTS/normalized search in Room directly
    val ayahsFromRoom = db.quranCacheDao().getAyahsForSurah(1)
    assertEquals(7, ayahsFromRoom.size)
    assertTrue(ayahsFromRoom.first().normalizedText.isNotBlank())
  }

  @Test
  fun `migration 2 to 3 preserves v2 quran rows and creates adhkar Room tables`() {
    val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
      .name(null)
      .callback(object : SupportSQLiteOpenHelper.Callback(2) {
        override fun onCreate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS cached_surahs (" +
              "number INTEGER NOT NULL PRIMARY KEY, nameAr TEXT NOT NULL, nameEn TEXT NOT NULL, " +
              "revelationTypeAr TEXT NOT NULL, ayahCount INTEGER NOT NULL, " +
              "startPage INTEGER NOT NULL DEFAULT 1, startJuz INTEGER NOT NULL DEFAULT 1)"
          )
          db.execSQL(
            "INSERT INTO cached_surahs (number, nameAr, nameEn, revelationTypeAr, ayahCount) " +
              "VALUES (1, 'سورة الفاتحة', 'Al-Fatihah', 'مكية', 7)"
          )
        }

        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
      })
      .build()

    val sqliteDb = FrameworkSQLiteOpenHelperFactory().create(helperConfig).writableDatabase
    MamoDatabase.MIGRATION_2_3.migrate(sqliteDb)

    sqliteDb.query("SELECT COUNT(*) FROM cached_surahs").use { c ->
      assertTrue(c.moveToFirst())
      assertEquals(1, c.getInt(0))
    }
    sqliteDb.execSQL(
      "INSERT INTO cached_adhkar_categories (id, titleAr, titleEn, subtitleAr, sortOrder) " +
        "VALUES ('morning', 'أذكار الصباح', 'Morning Adhkar', 'يومياً', 0)"
    )
    sqliteDb.query("SELECT titleAr FROM cached_adhkar_categories WHERE id = 'morning'").use { c ->
      assertTrue(c.moveToFirst())
      assertEquals("أذكار الصباح", c.getString(0))
    }
    sqliteDb.close()
  }

  @Test
  fun `prayer repository calculates and caches Damascus Syria prayer times offline in Room`() = runBlocking {
    val repo = PrayerRepository(db.prayerCacheDao())
    val damascus = repo.getTodayPrayerTimes(
      latitude = 33.5138,
      longitude = 36.2765,
      cityLabel = "دمشق - سوريا",
      method = PrayerRepository.METHOD_SYRIA_AWQAF,
      school = 0,
      timeZoneId = MamoTimeZoneHelper.SYRIA_TIMEZONE_ID
    )
    assertEquals("دمشق - سوريا", damascus.cityLabel)
    assertTrue(db.prayerCacheDao().getPrayerCount() >= 1)
  }

  @Test
  fun `deleteAllLocalDatabasesAndReset clears Room tables and restores default settings`() = runBlocking {
    val prefs = UserPreferencesStore(context)
    val preloader = OfflineDatabasePreloader(
      appContext = context,
      db = db,
      prefsStore = prefs,
      quranRepo = QuranRepository(db.quranCacheDao(), context),
      adhkarRepo = AdhkarRepository(db.adhkarCacheDao()),
      prayerRepo = PrayerRepository(db.prayerCacheDao())
    )
    preloader.preloadAll(includeAdhanAudio = false).getOrThrow()
    prefs.updateLanguage("en")
    prefs.updateDarkTheme(true)
    prefs.updateTimeFormat(false)
    prefs.updateLastReadingPosition(18, 10, 294)

    preloader.deleteAllLocalDatabasesAndReset().getOrThrow()

    assertEquals(0, db.quranCacheDao().getSurahs().size)
    assertEquals(0, db.quranCacheDao().getTotalAyahCount())
    assertEquals(0, db.adhkarCacheDao().getAdhkarCount())
    assertEquals(0, db.prayerCacheDao().getPrayerCount())

    val resetSettings = prefs.settingsFlow.first()
    assertEquals("ar", resetSettings.languageCode)
    assertEquals(false, resetSettings.darkTheme)
    assertEquals(true, resetSettings.use12HourTime)
    assertEquals(1, resetSettings.lastSurah)
    assertEquals(true, resetSettings.adhanEnabled)
    assertEquals(false, resetSettings.autoPreloadOfflineDatabases)
  }
}
