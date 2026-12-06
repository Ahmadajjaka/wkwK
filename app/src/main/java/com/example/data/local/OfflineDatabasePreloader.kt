package com.example.data.local

import android.content.Context
import com.example.data.model.AdhanSoundOption
import com.example.data.repository.AdhkarRepository
import com.example.data.repository.DailyInspirationRepository
import com.example.data.repository.HadithRepository
import com.example.data.repository.PrayerRepository
import com.example.data.repository.QuranRepository
import com.example.util.AdhanAudioPlayer
import com.example.util.AuthenticDailySeedData
import com.example.util.AuthenticSeedData
import com.example.util.HaramImageCacheManager
import com.example.util.QuranIntegrityValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class OfflinePreloadState(
  val isPreloading: Boolean = false,
  val progressFraction: Float = 0f,
  val currentStageAr: String = "جاهز للتحقق والتهيئة",
  val currentStageEn: String = "Ready to initialize",
  val surahsInRoom: Int = 0,
  val ayahsInRoom: Int = 0,
  val adhkarCategoriesInRoom: Int = 0,
  val adhkarInRoom: Int = 0,
  val tafsirsInRoom: Int = 0,
  val hadithsInRoom: Int = 0,
  val recitersInRoom: Int = 0,
  val dailyAdvicesInRoom: Int = 0,
  val haramImageCachedOffline: Boolean = false,
  val cachedAdhansCount: Int = 0,
  val totalRemoteAdhansCount: Int = AdhanSoundOption.entries.count { it.fallbackAudioUrls.isNotEmpty() },
  val isCoreDatabaseReady: Boolean = false,
  val lastStatusMessage: String? = null
)

/**
 * Coordinates one-tap and automatic startup initialization of all Room databases
 * (114 Surahs / 6,236 Ayahs + search index, Adhkar, Daily Advice & Hadith bank, Offline Tafsir,
 * Reciters, large authentic Hadith collections, Prayer cache), one-time Masjid al-Haram photo cache,
 * and offline Adhan audio files.
 */
class OfflineDatabasePreloader(
  private val appContext: Context,
  private val db: MamoDatabase = MamoDatabase.getInstance(appContext),
  private val prefsStore: UserPreferencesStore = UserPreferencesStore(appContext),
  private val quranRepo: QuranRepository = QuranRepository(db.quranCacheDao(), appContext),
  private val adhkarRepo: AdhkarRepository = AdhkarRepository(db.adhkarCacheDao()),
  private val prayerRepo: PrayerRepository = PrayerRepository(db.prayerCacheDao()),
  private val hadithRepo: HadithRepository = HadithRepository(db.hadithCacheDao()),
  private val dailyRepo: DailyInspirationRepository = DailyInspirationRepository(
    dailyDao = db.dailyInspirationDao(),
    hadithDao = db.hadithCacheDao(),
    hadithRepo = hadithRepo,
    appContext = appContext
  ),
  private val haramImageCacheManager: HaramImageCacheManager = HaramImageCacheManager(appContext)
) {

  private val mutex = Mutex()
  private val _state = MutableStateFlow(OfflinePreloadState())
  val state: StateFlow<OfflinePreloadState> = _state.asStateFlow()

  suspend fun refreshCounts(): OfflinePreloadState = withContext(Dispatchers.IO) {
    val qDao = db.quranCacheDao()
    val aDao = db.adhkarCacheDao()
    val hDao = db.hadithCacheDao()
    val dDao = db.dailyInspirationDao()

    val surahs = qDao.getSurahCount()
    val ayahs = qDao.getTotalAyahCount()
    val adCats = aDao.getCategoryCount()
    val adCount = aDao.getAdhkarCount()
    val tafsirs = qDao.getTafsirCount()
    val hadiths = hDao.getHadithCount()
    val reciters = qDao.getReciterCount()
    val advices = dDao.getAdviceCount()
    val haramCached = HaramImageCacheManager.isValidCachedFile(
      HaramImageCacheManager.cachedImageFile(appContext)
    )
    val cachedAdhans = AdhanAudioPlayer.cachedRemoteAdhanCount(appContext)
    val coreReady = surahs == QuranIntegrityValidator.EXPECTED_SURAH_COUNT &&
      ayahs == QuranIntegrityValidator.EXPECTED_AYAH_COUNT &&
      adCount >= AuthenticSeedData.adhkarEntries.size &&
      advices >= AuthenticDailySeedData.dailyAdvices.size

    val updated = _state.value.copy(
      surahsInRoom = surahs,
      ayahsInRoom = ayahs,
      adhkarCategoriesInRoom = adCats,
      adhkarInRoom = adCount,
      tafsirsInRoom = tafsirs,
      hadithsInRoom = hadiths,
      recitersInRoom = reciters,
      dailyAdvicesInRoom = advices,
      haramImageCachedOffline = haramCached,
      cachedAdhansCount = cachedAdhans,
      isCoreDatabaseReady = coreReady,
      progressFraction = if (coreReady && !_state.value.isPreloading) 1f else _state.value.progressFraction
    )
    _state.value = updated
    updated
  }

  /**
   * Seeds Room databases sequentially and reports fine-grained progress so the UI
   * reflects exact Room storage counts, and optionally prefetches Adhan MP3 files and
   * expands the large Hadith database & one-time Masjid al-Haram image when online.
   */
  suspend fun preloadAll(
    includeAdhanAudio: Boolean = true,
    priorityAdhan: AdhanSoundOption? = null
  ): Result<OfflinePreloadState> = withContext(Dispatchers.IO) {
    mutex.withLock {
      runCatching {
        _state.value = _state.value.copy(
          isPreloading = true,
          progressFraction = 0.08f,
          currentStageAr = "جاري تهيئة القرآن الكريم (114 سورة / 6,236 آية) في Room...",
          currentStageEn = "Initializing Quran (114 Surahs / 6,236 Ayahs) in Room...",
          lastStatusMessage = null
        )

        // 1. Seed full Uthmani Quran + search index into Room
        quranRepo.ensureVerifiedCorpusLoaded().getOrThrow()
        _state.value = refreshCounts().copy(
          isPreloading = true,
          progressFraction = 0.30f,
          currentStageAr = "جاري تهيئة الأذكار والنصائح اليومية في Room...",
          currentStageEn = "Seeding Daily Adhkar & Advices in Room..."
        )

        // 2. Seed Adhkar & Daily Advice banks into Room
        adhkarRepo.ensureSeeded()
        dailyRepo.ensureAdvicesSeeded()
        _state.value = refreshCounts().copy(
          isPreloading = true,
          progressFraction = 0.50f,
          currentStageAr = "جاري حفظ التفسير والقراء وقاعدة الأحاديث الصحيحة...",
          currentStageEn = "Caching Tafsir, Reciters & Sahih Hadiths in Room..."
        )

        // 3. Seed offline Tafsir Muyassar, Reciters, and Sahih Hadith seeds
        quranRepo.ensureOfflineTafsirSeeded()
        quranRepo.ensureOfflineRecitersSeeded()
        hadithRepo.ensureOfflineSeedsLoaded()

        // If online and Hadith DB is still small, expand authentic Bukhari/Muslim pool into Room
        if (HaramImageCacheManager.isNetworkConnected(appContext) && db.hadithCacheDao().getHadithCount() < 500) {
          _state.value = refreshCounts().copy(
            isPreloading = true,
            progressFraction = 0.62f,
            currentStageAr = "جاري تنزيل قاعدة صحيح البخاري ومسلم الكبرى في Room...",
            currentStageEn = "Syncing full Sahih Bukhari & Muslim DB to Room..."
          )
          runCatching {
            hadithRepo.syncLargeAuthenticPool(listOf("bukhari", "muslim"), appContext)
          }
        }

        _state.value = refreshCounts().copy(
          isPreloading = true,
          progressFraction = 0.75f,
          currentStageAr = "جاري تهيئة مواقيت الصلاة وحفظ صورة المسجد الحرام...",
          currentStageEn = "Caching prayer times & Masjid al-Haram photo..."
        )

        // 4. Pre-cache prayer timetable for current saved location/timezone
        val prefs = runCatching { prefsStore.settingsFlow.first() }.getOrNull()
        if (prefs != null) {
          runCatching {
            prayerRepo.getTodayPrayerTimes(
              latitude = prefs.latitude,
              longitude = prefs.longitude,
              cityLabel = prefs.cityName,
              method = prefs.prayerMethod,
              school = prefs.prayerSchool,
              timeZoneId = prefs.cityTimeZoneId
            )
          }
        }

        // 5. One-time Masjid al-Haram image download (skipped instantaneously if already cached)
        runCatching {
          haramImageCacheManager.ensureCachedOnce()
        }

        // 6. Prefetch Adhan audio files (if requested)
        if (includeAdhanAudio) {
          _state.value = refreshCounts().copy(
            isPreloading = true,
            progressFraction = 0.88f,
            currentStageAr = "جاري تجهيز وحفظ أصوات الأذان (مكة، المدينة، العفاسي، عبد الباسط)...",
            currentStageEn = "Preloading Adhan voices offline..."
          )
          val targetAdhan = priorityAdhan ?: prefs?.let { AdhanSoundOption.fromId(it.adhanReciterKey) }
          runCatching {
            AdhanAudioPlayer.prefetchAdhansForOffline(appContext, targetAdhan)
          }
        }

        prefsStore.updateOfflinePreloadPrefs(completedVersion = CURRENT_PRELOAD_VERSION)
        val after = refreshCounts()
        val finalState = after.copy(
          isPreloading = false,
          progressFraction = 1f,
          currentStageAr = "اكتملت التهيئة المسبقة للعمل بدون إنترنت ✓",
          currentStageEn = "Offline preloading complete ✓",
          lastStatusMessage = buildCompletionMessage(after)
        )
        _state.value = finalState
        finalState
      }.onFailure { err ->
        val after = refreshCounts()
        _state.value = after.copy(
          isPreloading = false,
          currentStageAr = "تعذر إكمال بعض الخطوات",
          currentStageEn = "Preload error",
          lastStatusMessage = err.localizedMessage ?: "حدث خطأ أثناء تهيئة قاعدة البيانات المحلية."
        )
      }
    }
  }

  private fun buildCompletionMessage(st: OfflinePreloadState): String =
    "تم حفظ ${st.surahsInRoom} سورة (${st.ayahsInRoom} آية) و${st.adhkarInRoom} ذِكراً و${st.dailyAdvicesInRoom} نصيحة يومية " +
      "و${st.hadithsInRoom} حديثاً في Room، مع ${st.cachedAdhansCount} أصوات أذان + نغمة التنبيه المحلية للعمل 100% بدون إنترنت."

  /**
   * Deletes all local Room database tables, cached Adhan/Quran audio files, and cached Masjid image,
   * resets all user preferences & UI settings to clean defaults, and keeps default background Adhan
   * alarms scheduled automatically.
   */
  suspend fun deleteAllLocalDatabasesAndReset(): Result<OfflinePreloadState> = withContext(Dispatchers.IO) {
    mutex.withLock {
      runCatching {
        db.clearAllTables()
        runCatching { java.io.File(appContext.filesDir, "adhan_cache").deleteRecursively() }
        runCatching { java.io.File(appContext.filesDir, "quran_audio").deleteRecursively() }
        runCatching { HaramImageCacheManager.cachedImageFile(appContext).delete() }
        runCatching { HaramImageCacheManager.mosqueCacheDir(appContext).deleteRecursively() }
        runCatching { com.example.audio.SplashQuranAudioController.splashAudioDir(appContext).deleteRecursively() }

        prefsStore.resetPreferencesForDatabaseDelete()
        com.example.util.PrayerNotificationScheduler.cancelAllPrayerReminders(appContext)
        com.example.util.PrayerNotificationScheduler.scheduleDailyQuranReminder(appContext, enabled = false)
        com.example.util.PrayerNotificationScheduler.ensureAlwaysOnDefaultSchedule(appContext)

        val resetState = OfflinePreloadState(
          isPreloading = false,
          progressFraction = 0f,
          currentStageAr = "تم حذف قاعدة البيانات وإعادة ضبط الإعدادات والواجهة ✓",
          currentStageEn = "Database deleted and settings reset to defaults ✓",
          isCoreDatabaseReady = false,
          lastStatusMessage = "تم حذف البيانات المحلية وإعادة التطبيق للوضع الافتراضي بنجاح."
        )
        _state.value = resetState
        resetState
      }
    }
  }

  companion object {
    const val CURRENT_PRELOAD_VERSION = 4

    @Volatile
    private var INSTANCE: OfflineDatabasePreloader? = null

    fun getInstance(context: Context): OfflineDatabasePreloader {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: OfflineDatabasePreloader(context.applicationContext).also { INSTANCE = it }
      }
    }
  }
}
