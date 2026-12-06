package com.example.data.repository

import android.content.Context
import com.example.data.local.DailyInspirationDao
import com.example.data.local.HadithCacheDao
import com.example.data.local.ShownDailyAdviceHistoryEntity
import com.example.data.local.ShownDailyHadithHistoryEntity
import com.example.util.AuthenticDailySeedData
import com.example.util.MamoTimeZoneHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

data class DailyInspirationSnapshot(
  val dateKey: String = "",
  val dailyAdvice: ShownDailyAdviceHistoryEntity? = null,
  val dailyHadith: ShownDailyHadithHistoryEntity? = null,
  val totalAdvicesInPool: Int = 0,
  val shownAdvicesCount: Int = 0,
  val totalHadithsInPool: Int = 0,
  val shownHadithsCount: Int = 0,
  val isSyncingLargeHadithPool: Boolean = false,
  val hadithPoolSourceLabelAr: String = "صحيح البخاري وصحيح مسلم (بدون تكرار)"
)

/**
 * Provides strictly non-repeating Daily Islamic Advice and Daily Authentic Hadith stored in Room.
 *
 * - Both rotate automatically whenever the calendar date (`yyyy-MM-dd` in the user's city timezone) changes.
 * - Previously shown advices (`shown_daily_advice_history`) and hadiths (`shown_daily_hadith_history`)
 *   are persisted in Room and excluded from subsequent selections so neither repeats.
 * - Backed by `CachedDailyAdviceEntity` (60+ curated advices) and `CachedHadithEntity` (70+ offline
 *   Sahih Bukhari & Muslim seeds expanding up to 10,000+ verified Sahih hadiths via HadithCdnApi).
 */
class DailyInspirationRepository(
  private val dailyDao: DailyInspirationDao,
  private val hadithDao: HadithCacheDao,
  private val hadithRepo: HadithRepository = HadithRepository(hadithDao),
  private val appContext: Context? = null
) {

  private val selectionMutex = Mutex()

  fun currentDateKey(timeZoneId: String, nowMillis: Long = System.currentTimeMillis()): String {
    val tz = MamoTimeZoneHelper.resolveTimeZone(timeZoneId)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      timeZone = tz
    }.format(Date(nowMillis))
  }

  suspend fun ensureAdvicesSeeded(): Int = withContext(Dispatchers.IO) {
    val seeds = AuthenticDailySeedData.dailyAdvices
    if (dailyDao.getAdviceCount() < seeds.size) {
      dailyDao.insertAdvices(seeds)
    }
    dailyDao.getAdviceCount()
  }

  suspend fun getOrSelectForDate(
    dateKey: String,
    expandLargeHadithPoolFromNetwork: Boolean = false
  ): DailyInspirationSnapshot = withContext(Dispatchers.IO) {
    selectionMutex.withLock {
      ensureAdvicesSeeded()
      hadithRepo.ensureOfflineSeedsLoaded()

      if (expandLargeHadithPoolFromNetwork && hadithDao.getHadithCount() < 500) {
        runCatching {
          hadithRepo.syncLargeAuthenticPool(
            collectionIds = listOf("bukhari", "muslim"),
            context = appContext
          )
        }
      }

      val now = System.currentTimeMillis()
      val advice = selectNonRepeatingAdviceForDate(dateKey, now)
      val hadith = selectNonRepeatingHadithForDate(dateKey, now)

      val totalAdvices = dailyDao.getAdviceCount()
      val shownAdvices = dailyDao.getShownAdviceHistoryCount()
      val totalHadiths = hadithDao.getAuthenticDailyCandidates().size
      val shownHadiths = dailyDao.getShownHadithHistoryCount()

      DailyInspirationSnapshot(
        dateKey = dateKey,
        dailyAdvice = advice,
        dailyHadith = hadith,
        totalAdvicesInPool = totalAdvices,
        shownAdvicesCount = shownAdvices,
        totalHadithsInPool = totalHadiths,
        shownHadithsCount = shownHadiths,
        hadithPoolSourceLabelAr = buildSourceLabel(totalHadiths)
      )
    }
  }

  suspend fun syncMassiveHadithDatabaseAndRefresh(dateKey: String): Result<DailyInspirationSnapshot> =
    withContext(Dispatchers.IO) {
      runCatching {
        hadithRepo.syncLargeAuthenticPool(
          collectionIds = listOf("bukhari", "muslim"),
          context = appContext,
          forceRefresh = false
        ).getOrThrow()
        getOrSelectForDate(dateKey = dateKey, expandLargeHadithPoolFromNetwork = false)
      }
    }

  suspend fun toggleAdviceApplied(dateKey: String): DailyInspirationSnapshot? = withContext(Dispatchers.IO) {
    val existing = dailyDao.getShownAdviceForDate(dateKey) ?: return@withContext null
    dailyDao.setAdviceApplied(dateKey, !existing.isApplied)
    getOrSelectForDate(dateKey = dateKey, expandLargeHadithPoolFromNetwork = false)
  }

  private suspend fun selectNonRepeatingAdviceForDate(
    dateKey: String,
    nowMillis: Long
  ): ShownDailyAdviceHistoryEntity {
    dailyDao.getShownAdviceForDate(dateKey)?.let { return it }

    val allAdvices = dailyDao.getAllAdvices()
    val shownIdsOrdered = dailyDao.getShownAdviceIdsOrdered()
    val shownSet = shownIdsOrdered.toSet()

    val unseen = allAdvices.filterNot { it.id in shownSet }
    val chosen = if (unseen.isNotEmpty()) {
      // Deterministic yet varied per new date across unseen entries
      val rng = Random(dateKey.hashCode().toLong() * 31L + shownIdsOrdered.size)
      unseen[rng.nextInt(unseen.size)]
    } else {
      // Only after exhausting every advice in the bank, pick the least-recently shown one
      val recencyMap = shownIdsOrdered.withIndex().associate { it.value to it.index }
      allAdvices.minByOrNull { recencyMap[it.id] ?: -1 } ?: allAdvices.first()
    }

    val entity = ShownDailyAdviceHistoryEntity(
      dateKey = dateKey,
      adviceId = chosen.id,
      categoryAr = chosen.categoryAr,
      categoryEn = chosen.categoryEn,
      titleAr = chosen.titleAr,
      bodyAr = chosen.bodyAr,
      actionTipAr = chosen.actionTipAr,
      sourceRefAr = chosen.sourceRefAr,
      isApplied = false,
      shownAtMillis = nowMillis
    )
    dailyDao.insertShownAdvice(entity)
    return entity
  }

  private suspend fun selectNonRepeatingHadithForDate(
    dateKey: String,
    nowMillis: Long
  ): ShownDailyHadithHistoryEntity {
    dailyDao.getShownHadithForDate(dateKey)?.let { return it }

    val allCandidates = hadithDao.getAuthenticDailyCandidates()
    val readablePool = allCandidates.filter { it.textAr.trim().length in 24..950 }
      .ifEmpty { allCandidates }

    val shownKeysOrdered = dailyDao.getShownHadithCompositeKeysOrdered()
    val shownSet = shownKeysOrdered.toSet()

    val unseen = readablePool.filterNot { "${it.collectionId}:${it.hadithNumber}" in shownSet }
    val chosen = if (unseen.isNotEmpty()) {
      val rng = Random(dateKey.hashCode().toLong() * 131L + shownKeysOrdered.size)
      unseen[rng.nextInt(unseen.size)]
    } else {
      val recencyMap = shownKeysOrdered.withIndex().associate { it.value to it.index }
      readablePool.minByOrNull { recencyMap["${it.collectionId}:${it.hadithNumber}"] ?: -1 }
        ?: readablePool.first()
    }

    val poolCount = allCandidates.size
    val entity = ShownDailyHadithHistoryEntity(
      dateKey = dateKey,
      collectionId = chosen.collectionId,
      hadithNumber = chosen.hadithNumber,
      textAr = chosen.textAr,
      gradeAr = chosen.gradeAr,
      referenceAr = chosen.referenceAr,
      sourcePoolNameAr = buildSourceLabel(poolCount),
      shownAtMillis = nowMillis
    )
    dailyDao.insertShownHadith(entity)
    return entity
  }

  private fun buildSourceLabel(poolCount: Int): String = when {
    poolCount >= 1000 -> "قاعدة الحديث الكبرى (صحيح البخاري ومسلم • $poolCount حديثاً)"
    else -> "صحيح البخاري وصحيح مسلم ($poolCount حديثاً موثقاً بدون تكرار)"
  }
}
