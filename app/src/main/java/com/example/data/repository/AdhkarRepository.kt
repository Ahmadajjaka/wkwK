package com.example.data.repository

import com.example.data.local.AdhkarCacheDao
import com.example.data.local.CachedAdhkarCategoryEntity
import com.example.data.local.CachedAdhkarEntity
import com.example.data.model.DhikrEntry
import com.example.util.AdhkarCategoryInfo
import com.example.util.AuthenticSeedData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Single source of truth for offline Adhkar categories and entries, backed by Room.
 */
class AdhkarRepository(
  private val dao: AdhkarCacheDao
) {

  fun observeCategories(): Flow<List<AdhkarCategoryInfo>> =
    dao.observeCategories().map { list ->
      list.map {
        AdhkarCategoryInfo(
          id = it.id,
          titleAr = it.titleAr,
          titleEn = it.titleEn,
          subtitleAr = it.subtitleAr
        )
      }
    }

  fun observeAllAdhkar(): Flow<List<DhikrEntry>> =
    dao.observeAllAdhkar().map { list ->
      list.map {
        DhikrEntry(
          id = it.id,
          categoryId = it.categoryId,
          textAr = it.textAr,
          sourceAr = it.sourceAr,
          targetCount = it.targetCount,
          benefitAr = it.benefitAr
        )
      }
    }

  fun observeAdhkarByCategory(categoryId: String): Flow<List<DhikrEntry>> =
    dao.observeAdhkarByCategory(categoryId).map { list ->
      list.map {
        DhikrEntry(
          id = it.id,
          categoryId = it.categoryId,
          textAr = it.textAr,
          sourceAr = it.sourceAr,
          targetCount = it.targetCount,
          benefitAr = it.benefitAr
        )
      }
    }

  suspend fun ensureSeeded(): Int = withContext(Dispatchers.IO) {
    val existingCatCount = dao.getCategoryCount()
    val existingAdhkarCount = dao.getAdhkarCount()
    val seedCats = AuthenticSeedData.adhkarCategories
    val seedEntries = AuthenticSeedData.adhkarEntries

    if (existingCatCount < seedCats.size) {
      dao.insertCategories(
        seedCats.mapIndexed { idx, c ->
          CachedAdhkarCategoryEntity(
            id = c.id,
            titleAr = c.titleAr,
            titleEn = c.titleEn,
            subtitleAr = c.subtitleAr,
            sortOrder = idx
          )
        }
      )
    }

    if (existingAdhkarCount < seedEntries.size) {
      dao.insertAdhkar(
        seedEntries.mapIndexed { idx, d ->
          CachedAdhkarEntity(
            id = d.id,
            categoryId = d.categoryId,
            textAr = d.textAr,
            sourceAr = d.sourceAr,
            targetCount = d.targetCount,
            benefitAr = d.benefitAr,
            sortOrder = idx
          )
        }
      )
    }
    dao.getAdhkarCount()
  }
}
