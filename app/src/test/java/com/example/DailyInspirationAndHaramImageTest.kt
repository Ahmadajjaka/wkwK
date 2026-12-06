package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MamoDatabase
import com.example.data.repository.DailyInspirationRepository
import com.example.data.repository.HadithRepository
import com.example.util.AuthenticDailySeedData
import com.example.util.HaramImageCacheManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DailyInspirationAndHaramImageTest {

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
    HaramImageCacheManager.cachedImageFile(context).delete()
    HaramImageCacheManager.mosqueCacheDir(context).deleteRecursively()
  }

  @Test
  fun `daily advice and authentic hadith change daily and never repeat across 30 days`() = runBlocking {
    val repo = DailyInspirationRepository(
      dailyDao = db.dailyInspirationDao(),
      hadithDao = db.hadithCacheDao(),
      hadithRepo = HadithRepository(db.hadithCacheDao()),
      appContext = context
    )

    val day1First = repo.getOrSelectForDate("2026-11-01", expandLargeHadithPoolFromNetwork = false)
    val day1Second = repo.getOrSelectForDate("2026-11-01", expandLargeHadithPoolFromNetwork = false)

    assertNotNull(day1First.dailyAdvice)
    assertNotNull(day1First.dailyHadith)
    assertEquals(day1First.dailyAdvice?.adviceId, day1Second.dailyAdvice?.adviceId)
    assertEquals(day1First.dailyHadith?.collectionId, day1Second.dailyHadith?.collectionId)
    assertEquals(day1First.dailyHadith?.hadithNumber, day1Second.dailyHadith?.hadithNumber)
    assertTrue(day1First.totalAdvicesInPool >= AuthenticDailySeedData.dailyAdvices.size)
    assertTrue(day1First.totalHadithsInPool >= 50)

    val seenAdviceIds = mutableSetOf<String>()
    val seenHadithKeys = mutableSetOf<String>()
    for (day in 1..30) {
      val dateKey = "2026-11-${day.toString().padStart(2, '0')}"
      val snap = repo.getOrSelectForDate(dateKey, expandLargeHadithPoolFromNetwork = false)
      val adv = snap.dailyAdvice!!
      val had = snap.dailyHadith!!
      seenAdviceIds.add(adv.adviceId)
      seenHadithKeys.add("${had.collectionId}:${had.hadithNumber}")
    }

    assertEquals(30, seenAdviceIds.size)
    assertEquals(30, seenHadithKeys.size)

    val toggled = repo.toggleAdviceApplied("2026-11-01")
    assertEquals(true, toggled?.dailyAdvice?.isApplied)
  }

  @Test
  fun `migration 3 to 4 creates daily advice and hadith history tables cleanly`() {
    val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
      .name(null)
      .callback(object : SupportSQLiteOpenHelper.Callback(3) {
        override fun onCreate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS cached_hadiths (" +
              "collectionId TEXT NOT NULL, hadithNumber INTEGER NOT NULL, textAr TEXT NOT NULL, " +
              "gradeAr TEXT NOT NULL, referenceAr TEXT NOT NULL, PRIMARY KEY(collectionId, hadithNumber))"
          )
          db.execSQL(
            "INSERT INTO cached_hadiths (collectionId, hadithNumber, textAr, gradeAr, referenceAr) " +
              "VALUES ('bukhari', 1, 'إنما الأعمال بالنيات', 'صحيح', 'صحيح البخاري')"
          )
        }

        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
      })
      .build()

    val sqliteDb = FrameworkSQLiteOpenHelperFactory().create(helperConfig).writableDatabase
    MamoDatabase.MIGRATION_3_4.migrate(sqliteDb)

    sqliteDb.query("SELECT COUNT(*) FROM cached_hadiths").use { c ->
      assertTrue(c.moveToFirst())
      assertEquals(1, c.getInt(0))
    }
    sqliteDb.execSQL(
      "INSERT INTO shown_daily_hadith_history (dateKey, collectionId, hadithNumber, textAr, gradeAr, referenceAr) " +
        "VALUES ('2026-11-23', 'bukhari', 1, 'إنما الأعمال بالنيات', 'صحيح', 'صحيح البخاري')"
    )
    sqliteDb.query("SELECT hadithNumber FROM shown_daily_hadith_history WHERE dateKey = '2026-11-23'").use { c ->
      assertTrue(c.moveToFirst())
      assertEquals(1, c.getInt(0))
    }
    sqliteDb.close()
  }

  @Test
  fun `haram image cache manager reuses permanent local file without redownloading`() = runBlocking {
    val targetFile: File = HaramImageCacheManager.cachedImageFile(context)
    targetFile.parentFile?.mkdirs()
    val fakeJpgPayload = ByteArray(20_000) { 0x42 }
    targetFile.writeBytes(fakeJpgPayload)
    val initialModified = targetFile.lastModified()

    val manager = HaramImageCacheManager(context)
    val state = manager.ensureCachedOnce(forceRefresh = false)

    assertTrue(state.isCachedPermanently)
    assertEquals(targetFile.absolutePath, state.localFile?.absolutePath)
    assertEquals(initialModified, targetFile.lastModified())
    org.junit.Assert.assertFalse(state.statusMessageAr.contains("محفوظة محلي"))
  }

  @Test
  fun `mosque gallery cache manager loads multi-slot offline mosque photos for daily showcase`() {
    val umayyadFile = HaramImageCacheManager.cachedMosqueFile(context, "damascus_umayyad")
    val aqsaFile = HaramImageCacheManager.cachedMosqueFile(context, "jerusalem_aqsa")
    umayyadFile.parentFile?.mkdirs()
    umayyadFile.writeBytes(ByteArray(20_000) { 0x33 })
    aqsaFile.writeBytes(ByteArray(20_000) { 0x55 })

    val manager = HaramImageCacheManager(context)
    val initialState = manager.state.value
    assertEquals(umayyadFile.absolutePath, initialState.cachedFileForSlot("damascus_umayyad")?.absolutePath)
    assertEquals(aqsaFile.absolutePath, initialState.cachedFileForSlot("jerusalem_aqsa")?.absolutePath)
    assertTrue(initialState.syncedMosqueCount >= 2)
  }
}
