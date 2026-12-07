package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_surahs")
data class CachedSurahEntity(
  @PrimaryKey val number: Int,
  val nameAr: String,
  val nameEn: String,
  val revelationTypeAr: String,
  val ayahCount: Int,
  val startPage: Int = 1,
  val startJuz: Int = 1
)

@Entity(tableName = "cached_ayahs", primaryKeys = ["surahNumber", "numberInSurah"])
data class CachedAyahEntity(
  val surahNumber: Int,
  val numberInSurah: Int,
  val globalNumber: Int,
  val textUthmani: String,
  val tafsirText: String,
  val juz: Int,
  val page: Int,
  val hizbQuarter: Int = 1,
  val ruku: Int = 1,
  val sajdaType: Int = 0,
  val normalizedText: String = ""
)

@Entity(tableName = "cached_tafsirs", primaryKeys = ["editionKey", "surahNumber", "ayahNumber"])
data class CachedTafsirEntity(
  val editionKey: String,
  val surahNumber: Int,
  val ayahNumber: Int,
  val textAr: String
)

@Entity(tableName = "cached_translations", primaryKeys = ["editionKey", "surahNumber", "ayahNumber"])
data class CachedTranslationEntity(
  val editionKey: String,
  val surahNumber: Int,
  val ayahNumber: Int,
  val text: String
)

@Entity(tableName = "cached_verse_timings", primaryKeys = ["quranComReciterId", "surahNumber", "ayahNumber"])
data class CachedVerseTimingEntity(
  val quranComReciterId: Int,
  val surahNumber: Int,
  val ayahNumber: Int,
  val startMs: Long,
  val endMs: Long
)

@Entity(tableName = "downloaded_audio", primaryKeys = ["reciterId", "surahNumber"])
data class DownloadedAudioEntity(
  val reciterId: String,
  val reciterNameAr: String,
  val surahNumber: Int,
  val surahNameAr: String,
  val qualityLabel: String,
  val remoteUrl: String,
  val localPath: String,
  val fileSizeBytes: Long,
  val downloadedBytes: Long,
  val status: String,
  val updatedAtMillis: Long
)

@Entity(tableName = "cached_reciters")
data class CachedReciterEntity(
  @PrimaryKey val id: String,
  val nameAr: String,
  val nameEn: String,
  val riwayah: String,
  val categoryName: String,
  val serverBaseUrl: String,
  val availableSurahsCsv: String,
  val quranComReciterId: Int?,
  val sourceLabel: String
)

@Entity(tableName = "cached_prayers")
data class CachedPrayerEntity(
  @PrimaryKey val dateKey: String,
  val cityLabel: String,
  val fajr: String,
  val sunrise: String,
  val dhuhr: String,
  val asr: String,
  val maghrib: String,
  val isha: String,
  val hijriDateAr: String,
  val hijriDateEn: String,
  val methodName: String
)

@Entity(tableName = "cached_hadiths", primaryKeys = ["collectionId", "hadithNumber"])
data class CachedHadithEntity(
  val collectionId: String,
  val hadithNumber: Int,
  val textAr: String,
  val gradeAr: String,
  val referenceAr: String
)

@Entity(tableName = "cached_adhkar_categories")
data class CachedAdhkarCategoryEntity(
  @PrimaryKey val id: String,
  val titleAr: String,
  val titleEn: String,
  val subtitleAr: String,
  val sortOrder: Int = 0
)

@Entity(tableName = "cached_adhkar")
data class CachedAdhkarEntity(
  @PrimaryKey val id: String,
  val categoryId: String,
  val textAr: String,
  val sourceAr: String,
  val targetCount: Int,
  val benefitAr: String = "",
  val sortOrder: Int = 0
)

@Entity(tableName = "cached_daily_advices")
data class CachedDailyAdviceEntity(
  @PrimaryKey val id: String,
  val categoryAr: String,
  val categoryEn: String,
  val titleAr: String,
  val bodyAr: String,
  val actionTipAr: String,
  val sourceRefAr: String,
  val sortOrder: Int = 0
)

@Entity(tableName = "shown_daily_advice_history")
data class ShownDailyAdviceHistoryEntity(
  @PrimaryKey val dateKey: String,
  val adviceId: String,
  val categoryAr: String,
  val categoryEn: String,
  val titleAr: String,
  val bodyAr: String,
  val actionTipAr: String,
  val sourceRefAr: String,
  val isApplied: Boolean = false,
  val shownAtMillis: Long = 0L
)

@Entity(tableName = "shown_daily_hadith_history")
data class ShownDailyHadithHistoryEntity(
  @PrimaryKey val dateKey: String,
  val collectionId: String,
  val hadithNumber: Int,
  val textAr: String,
  val gradeAr: String,
  val referenceAr: String,
  val sourcePoolNameAr: String = "صحيح البخاري وصحيح مسلم",
  val shownAtMillis: Long = 0L
)

@Dao
interface QuranCacheDao {
  @Query("SELECT * FROM cached_surahs ORDER BY number ASC")
  fun observeSurahs(): Flow<List<CachedSurahEntity>>

  @Query("SELECT * FROM cached_surahs ORDER BY number ASC")
  suspend fun getSurahs(): List<CachedSurahEntity>

  @Query("SELECT COUNT(*) FROM cached_surahs")
  suspend fun getSurahCount(): Int

  @Query("SELECT COUNT(*) FROM cached_surahs")
  fun observeSurahCount(): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSurahs(items: List<CachedSurahEntity>)

  @Query("SELECT COUNT(*) FROM cached_ayahs")
  suspend fun getTotalAyahCount(): Int

  @Query("SELECT COUNT(*) FROM cached_ayahs")
  fun observeTotalAyahCount(): Flow<Int>

  @Query("SELECT * FROM cached_ayahs WHERE surahNumber = :surahNumber ORDER BY numberInSurah ASC")
  suspend fun getAyahsForSurah(surahNumber: Int): List<CachedAyahEntity>

  @Query("SELECT * FROM cached_ayahs WHERE page = :pageNumber ORDER BY globalNumber ASC")
  suspend fun getAyahsForPage(pageNumber: Int): List<CachedAyahEntity>

  @Query("SELECT * FROM cached_ayahs WHERE juz = :juzNumber ORDER BY globalNumber ASC")
  suspend fun getAyahsForJuz(juzNumber: Int): List<CachedAyahEntity>

  @Query("SELECT * FROM cached_ayahs ORDER BY globalNumber ASC")
  suspend fun getAllAyahs(): List<CachedAyahEntity>

  @Query(
    "SELECT * FROM cached_ayahs WHERE normalizedText LIKE '%' || :normalizedQuery || '%' " +
      "OR textUthmani LIKE '%' || :rawQuery || '%' ORDER BY globalNumber ASC LIMIT 80"
  )
  suspend fun searchAyahs(rawQuery: String, normalizedQuery: String): List<CachedAyahEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAyahs(items: List<CachedAyahEntity>)

  @Query("SELECT * FROM cached_tafsirs WHERE editionKey = :editionKey AND surahNumber = :surahNumber AND ayahNumber = :ayahNumber LIMIT 1")
  suspend fun getTafsir(editionKey: String, surahNumber: Int, ayahNumber: Int): CachedTafsirEntity?

  @Query("SELECT COUNT(*) FROM cached_tafsirs")
  suspend fun getTafsirCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTafsir(entity: CachedTafsirEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTafsirs(items: List<CachedTafsirEntity>)

  @Query("SELECT * FROM cached_translations WHERE editionKey = :editionKey AND surahNumber = :surahNumber AND ayahNumber = :ayahNumber LIMIT 1")
  suspend fun getTranslation(editionKey: String, surahNumber: Int, ayahNumber: Int): CachedTranslationEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTranslation(entity: CachedTranslationEntity)

  @Query("SELECT * FROM cached_verse_timings WHERE quranComReciterId = :reciterId AND surahNumber = :surahNumber ORDER BY ayahNumber ASC")
  suspend fun getTimings(reciterId: Int, surahNumber: Int): List<CachedVerseTimingEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTimings(items: List<CachedVerseTimingEntity>)

  @Query("SELECT * FROM cached_reciters")
  suspend fun getCachedReciters(): List<CachedReciterEntity>

  @Query("SELECT COUNT(*) FROM cached_reciters")
  suspend fun getReciterCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertReciters(items: List<CachedReciterEntity>)
}

@Dao
interface AudioDownloadDao {
  @Query("SELECT * FROM downloaded_audio ORDER BY updatedAtMillis DESC")
  fun observeAllDownloads(): Flow<List<DownloadedAudioEntity>>

  @Query("SELECT * FROM downloaded_audio WHERE reciterId = :reciterId AND surahNumber = :surahNumber LIMIT 1")
  suspend fun getDownload(reciterId: String, surahNumber: Int): DownloadedAudioEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: DownloadedAudioEntity)

  @Query("DELETE FROM downloaded_audio WHERE reciterId = :reciterId AND surahNumber = :surahNumber")
  suspend fun delete(reciterId: String, surahNumber: Int)
}

@Dao
interface PrayerCacheDao {
  @Query("SELECT * FROM cached_prayers WHERE dateKey = :dateKey LIMIT 1")
  suspend fun getPrayerForDate(dateKey: String): CachedPrayerEntity?

  @Query("SELECT COUNT(*) FROM cached_prayers")
  suspend fun getPrayerCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPrayer(entity: CachedPrayerEntity)
}

@Dao
interface HadithCacheDao {
  @Query("SELECT * FROM cached_hadiths WHERE collectionId = :collectionId ORDER BY hadithNumber ASC")
  suspend fun getHadithsForCollection(collectionId: String): List<CachedHadithEntity>

  @Query("SELECT COUNT(*) FROM cached_hadiths")
  suspend fun getHadithCount(): Int

  @Query("SELECT COUNT(*) FROM cached_hadiths")
  fun observeHadithCount(): Flow<Int>

  @Query("SELECT COUNT(*) FROM cached_hadiths WHERE collectionId = :collectionId")
  suspend fun getCountForCollection(collectionId: String): Int

  @Query(
    "SELECT * FROM cached_hadiths " +
      "WHERE collectionId IN ('bukhari', 'muslim', 'nawawi40', 'qudsi40') " +
      "OR gradeAr LIKE 'صحيح%' " +
      "ORDER BY collectionId ASC, hadithNumber ASC"
  )
  suspend fun getAuthenticDailyCandidates(): List<CachedHadithEntity>

  @Query("SELECT * FROM cached_hadiths WHERE collectionId = :collectionId AND textAr LIKE '%' || :query || '%' LIMIT 80")
  suspend fun searchHadiths(collectionId: String, query: String): List<CachedHadithEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertHadiths(items: List<CachedHadithEntity>)
}

@Dao
interface AdhkarCacheDao {
  @Query("SELECT * FROM cached_adhkar_categories ORDER BY sortOrder ASC")
  fun observeCategories(): Flow<List<CachedAdhkarCategoryEntity>>

  @Query("SELECT * FROM cached_adhkar_categories ORDER BY sortOrder ASC")
  suspend fun getCategories(): List<CachedAdhkarCategoryEntity>

  @Query("SELECT COUNT(*) FROM cached_adhkar_categories")
  suspend fun getCategoryCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCategories(items: List<CachedAdhkarCategoryEntity>)

  @Query("SELECT * FROM cached_adhkar ORDER BY sortOrder ASC")
  fun observeAllAdhkar(): Flow<List<CachedAdhkarEntity>>

  @Query("SELECT * FROM cached_adhkar WHERE categoryId = :categoryId ORDER BY sortOrder ASC")
  fun observeAdhkarByCategory(categoryId: String): Flow<List<CachedAdhkarEntity>>

  @Query("SELECT * FROM cached_adhkar ORDER BY sortOrder ASC")
  suspend fun getAllAdhkar(): List<CachedAdhkarEntity>

  @Query("SELECT COUNT(*) FROM cached_adhkar")
  suspend fun getAdhkarCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAdhkar(items: List<CachedAdhkarEntity>)
}

@Dao
interface DailyInspirationDao {
  @Query("SELECT * FROM cached_daily_advices ORDER BY sortOrder ASC")
  suspend fun getAllAdvices(): List<CachedDailyAdviceEntity>

  @Query("SELECT COUNT(*) FROM cached_daily_advices")
  suspend fun getAdviceCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAdvices(items: List<CachedDailyAdviceEntity>)

  @Query("SELECT * FROM shown_daily_advice_history WHERE dateKey = :dateKey LIMIT 1")
  fun observeShownAdviceForDate(dateKey: String): Flow<ShownDailyAdviceHistoryEntity?>

  @Query("SELECT * FROM shown_daily_advice_history WHERE dateKey = :dateKey LIMIT 1")
  suspend fun getShownAdviceForDate(dateKey: String): ShownDailyAdviceHistoryEntity?

  @Query("SELECT adviceId FROM shown_daily_advice_history ORDER BY shownAtMillis ASC")
  suspend fun getShownAdviceIdsOrdered(): List<String>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertShownAdvice(entity: ShownDailyAdviceHistoryEntity)

  @Query("UPDATE shown_daily_advice_history SET isApplied = :applied WHERE dateKey = :dateKey")
  suspend fun setAdviceApplied(dateKey: String, applied: Boolean)

  @Query("SELECT COUNT(*) FROM shown_daily_advice_history")
  suspend fun getShownAdviceHistoryCount(): Int

  @Query("SELECT * FROM shown_daily_hadith_history WHERE dateKey = :dateKey LIMIT 1")
  fun observeShownHadithForDate(dateKey: String): Flow<ShownDailyHadithHistoryEntity?>

  @Query("SELECT * FROM shown_daily_hadith_history WHERE dateKey = :dateKey LIMIT 1")
  suspend fun getShownHadithForDate(dateKey: String): ShownDailyHadithHistoryEntity?

  @Query("SELECT collectionId || ':' || hadithNumber FROM shown_daily_hadith_history ORDER BY shownAtMillis ASC")
  suspend fun getShownHadithCompositeKeysOrdered(): List<String>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertShownHadith(entity: ShownDailyHadithHistoryEntity)

  @Query("SELECT COUNT(*) FROM shown_daily_hadith_history")
  suspend fun getShownHadithHistoryCount(): Int
}

@Database(
  entities = [
    CachedSurahEntity::class,
    CachedAyahEntity::class,
    CachedTafsirEntity::class,
    CachedTranslationEntity::class,
    CachedVerseTimingEntity::class,
    DownloadedAudioEntity::class,
    CachedReciterEntity::class,
    CachedPrayerEntity::class,
    CachedHadithEntity::class,
    CachedAdhkarCategoryEntity::class,
    CachedAdhkarEntity::class,
    CachedDailyAdviceEntity::class,
    ShownDailyAdviceHistoryEntity::class,
    ShownDailyHadithHistoryEntity::class,
    VoiceModelRegistryEntity::class,
    VoiceConversationHistoryEntity::class,
    VoiceActivityLogEntity::class,
    AiChatMessageEntity::class
  ],
  version = 6,
  exportSchema = false
)
abstract class MamoDatabase : RoomDatabase() {
  abstract fun quranCacheDao(): QuranCacheDao
  abstract fun audioDownloadDao(): AudioDownloadDao
  abstract fun prayerCacheDao(): PrayerCacheDao
  abstract fun hadithCacheDao(): HadithCacheDao
  abstract fun adhkarCacheDao(): AdhkarCacheDao
  abstract fun dailyInspirationDao(): DailyInspirationDao
  abstract fun voiceAssistantDao(): VoiceAssistantDao
  abstract fun aiChatDao(): AiChatDao

  companion object {
    @Volatile
    private var INSTANCE: MamoDatabase? = null

    val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE cached_surahs ADD COLUMN startPage INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE cached_surahs ADD COLUMN startJuz INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE cached_ayahs ADD COLUMN hizbQuarter INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE cached_ayahs ADD COLUMN ruku INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE cached_ayahs ADD COLUMN sajdaType INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE cached_ayahs ADD COLUMN normalizedText TEXT NOT NULL DEFAULT ''")
        db.execSQL(
          "CREATE TABLE IF NOT EXISTS cached_tafsirs (" +
            "editionKey TEXT NOT NULL, surahNumber INTEGER NOT NULL, ayahNumber INTEGER NOT NULL, " +
            "textAr TEXT NOT NULL, PRIMARY KEY(editionKey, surahNumber, ayahNumber))"
        )
        db.execSQL(
          "CREATE TABLE IF NOT EXISTS cached_translations (" +
            "editionKey TEXT NOT NULL, surahNumber INTEGER NOT NULL, ayahNumber INTEGER NOT NULL, " +
            "text TEXT NOT NULL, PRIMARY KEY(editionKey, surahNumber, ayahNumber))"
        )
      }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          "CREATE TABLE IF NOT EXISTS cached_adhkar_categories (" +
            "id TEXT NOT NULL, titleAr TEXT NOT NULL, titleEn TEXT NOT NULL, " +
            "subtitleAr TEXT NOT NULL, sortOrder INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(id))"
        )
        db.execSQL(
          "CREATE TABLE IF NOT EXISTS cached_adhkar (" +
            "id TEXT NOT NULL, categoryId TEXT NOT NULL, textAr TEXT NOT NULL, " +
            "sourceAr TEXT NOT NULL, targetCount INTEGER NOT NULL, " +
            "benefitAr TEXT NOT NULL DEFAULT '', sortOrder INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(id))"
        )
      }
    }

    val MIGRATION_3_4 = object : Migration(3, 4) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          "CREATE TABLE IF NOT EXISTS cached_daily_advices (" +
            "id TEXT NOT NULL, categoryAr TEXT NOT NULL, categoryEn TEXT NOT NULL, " +
            "titleAr TEXT NOT NULL, bodyAr TEXT NOT NULL, actionTipAr TEXT NOT NULL, " +
            "sourceRefAr TEXT NOT NULL, sortOrder INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(id))"
        )
        db.execSQL(
          "CREATE TABLE IF NOT EXISTS shown_daily_advice_history (" +
            "dateKey TEXT NOT NULL, adviceId TEXT NOT NULL, categoryAr TEXT NOT NULL, " +
            "categoryEn TEXT NOT NULL, titleAr TEXT NOT NULL, bodyAr TEXT NOT NULL, " +
            "actionTipAr TEXT NOT NULL, sourceRefAr TEXT NOT NULL, " +
            "isApplied INTEGER NOT NULL DEFAULT 0, shownAtMillis INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(dateKey))"
        )
        db.execSQL(
          "CREATE TABLE IF NOT EXISTS shown_daily_hadith_history (" +
            "dateKey TEXT NOT NULL, collectionId TEXT NOT NULL, hadithNumber INTEGER NOT NULL, " +
            "textAr TEXT NOT NULL, gradeAr TEXT NOT NULL, referenceAr TEXT NOT NULL, " +
            "sourcePoolNameAr TEXT NOT NULL DEFAULT 'صحيح البخاري وصحيح مسلم', " +
            "shownAtMillis INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(dateKey))"
        )
      }
    }

    val MIGRATION_4_5 = object : Migration(4, 5) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          "CREATE TABLE IF NOT EXISTS voice_model_registry (" +
            "modelId TEXT NOT NULL, kind TEXT NOT NULL, displayNameAr TEXT NOT NULL, " +
            "displayNameEn TEXT NOT NULL, versionTag TEXT NOT NULL, downloadUrl TEXT NOT NULL, " +
            "sizeBytes INTEGER NOT NULL, requiredRamMb INTEGER NOT NULL, " +
            "localPath TEXT NOT NULL, sha256 TEXT NOT NULL, " +
            "isDownloaded INTEGER NOT NULL, isActive INTEGER NOT NULL, " +
            "updatedAtMillis INTEGER NOT NULL, PRIMARY KEY(modelId))"
        )
        db.execSQL(
          "CREATE TABLE IF NOT EXISTS voice_conversation_history (" +
            "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, sessionId TEXT NOT NULL, " +
            "role TEXT NOT NULL, text TEXT NOT NULL, screenContext TEXT NOT NULL, " +
            "intentJson TEXT NOT NULL, executionStatus TEXT NOT NULL, " +
            "createdAtMillis INTEGER NOT NULL)"
        )
        db.execSQL(
          "CREATE TABLE IF NOT EXISTS voice_activity_logs (" +
            "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, timestampMillis INTEGER NOT NULL, " +
            "screenContext TEXT NOT NULL, actionType TEXT NOT NULL, " +
            "summaryAr TEXT NOT NULL, executionStatus TEXT NOT NULL, " +
            "confirmedByUser INTEGER NOT NULL)"
        )
      }
    }

    val MIGRATION_5_6 = object : Migration(5, 6) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          "CREATE TABLE IF NOT EXISTS ai_chat_messages (" +
            "id TEXT NOT NULL, role TEXT NOT NULL, content TEXT NOT NULL, " +
            "isError INTEGER NOT NULL DEFAULT 0, retryQuestion TEXT, " +
            "createdAtMillis INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(id))"
        )
      }
    }

    fun getInstance(context: Context): MamoDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          MamoDatabase::class.java,
          "mamo_islam_offline.db"
        )
          .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}
