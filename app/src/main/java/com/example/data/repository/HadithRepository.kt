package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.CachedHadithEntity
import com.example.data.local.HadithCacheDao
import com.example.data.model.HadithCollectionInfo
import com.example.data.model.HadithDisplayItem
import com.example.data.remote.HadithCdnApi
import com.example.data.remote.NetworkClients
import com.example.util.AuthenticDailySeedData
import com.example.util.AuthenticSeedData
import com.example.util.QuranIntegrityValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject

class HadithRepository(
  private val dao: HadithCacheDao,
  private val api: HadithCdnApi = NetworkClients.hadithCdnApi
) {

  val collections = listOf(
    HadithCollectionInfo("bukhari", "ara-bukhari", "صحيح البخاري", "Sahih al-Bukhari", "الإمام محمد بن إسماعيل البخاري"),
    HadithCollectionInfo("muslim", "ara-muslim", "صحيح مسلم", "Sahih Muslim", "الإمام مسلم بن الحجاج النيسابوري"),
    HadithCollectionInfo("abudawud", "ara-abudawud", "سنن أبي داود", "Sunan Abi Dawud", "الإمام أبو داود السجستاني"),
    HadithCollectionInfo("tirmidhi", "ara-tirmidhi", "جامع الترمذي", "Jami` at-Tirmidhi", "الإمام محمد بن عيسى الترمذي"),
    HadithCollectionInfo("nasai", "ara-nasai", "سنن النسائي", "Sunan an-Nasa'i", "الإمام أحمد بن شعيب النسائي"),
    HadithCollectionInfo("ibnmajah", "ara-ibnmajah", "سنن ابن ماجه", "Sunan Ibn Majah", "الإمام محمد بن يزيد ابن ماجه")
  )

  suspend fun ensureOfflineSeedsLoaded(): Int = withContext(Dispatchers.IO) {
    val combinedSeeds = buildList {
      AuthenticSeedData.offlineHadithsByCollection.values.flatten().forEach { item ->
        add(
          CachedHadithEntity(
            collectionId = item.collectionId,
            hadithNumber = item.hadithNumber,
            textAr = item.textAr,
            gradeAr = item.gradeAr,
            referenceAr = item.referenceAr
          )
        )
      }
      addAll(AuthenticDailySeedData.extendedSahihHadiths)
    }.distinctBy { it.collectionId to it.hadithNumber }

    val existingCount = dao.getHadithCount()
    if (existingCount < combinedSeeds.size) {
      combinedSeeds.chunked(400).forEach { chunk ->
        dao.insertHadiths(chunk)
      }
    }
    dao.getHadithCount()
  }

  /**
   * Downloads the full authentic editions (e.g., Sahih al-Bukhari ~7,563 hadiths & Sahih Muslim ~3,000+)
   * from the FawazAhmed0 Hadith CDN (with GitHub Raw mirror fallback) and stores them in Room.
   */
  suspend fun syncLargeAuthenticPool(
    collectionIds: List<String> = listOf("bukhari", "muslim"),
    context: Context? = null,
    forceRefresh: Boolean = false
  ): Result<Int> = withContext(Dispatchers.IO) {
    runCatching {
      ensureOfflineSeedsLoaded()
      if (context != null && !isNetworkConnected(context)) {
        return@runCatching dao.getHadithCount()
      }

      for (colId in collectionIds) {
        val collection = collections.firstOrNull { it.id == colId } ?: continue
        val currentColCount = dao.getCountForCollection(collection.id)
        if (!forceRefresh && currentColCount >= 500) continue

        val parsed = fetchCollectionFromCdnOrMirror(collection)
        if (parsed.isNotEmpty()) {
          parsed.chunked(400).forEach { batch ->
            dao.insertHadiths(batch)
          }
        }
      }
      dao.getHadithCount()
    }
  }

  suspend fun loadCollection(collection: HadithCollectionInfo, limit: Int = 250): Result<List<HadithDisplayItem>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val cached = dao.getHadithsForCollection(collection.id)
        if (cached.size >= 40) {
          return@runCatching cached.take(limit).map {
            HadithDisplayItem(it.collectionId, it.hadithNumber, it.textAr, it.gradeAr, it.referenceAr)
          }
        }

        val remoteResult = runCatching { fetchCollectionFromCdnOrMirror(collection) }.getOrNull()
        if (!remoteResult.isNullOrEmpty()) {
          remoteResult.chunked(400).forEach { batch ->
            dao.insertHadiths(batch)
          }
          return@runCatching remoteResult.take(limit).map {
            HadithDisplayItem(it.collectionId, it.hadithNumber, it.textAr, it.gradeAr, it.referenceAr)
          }
        }

        ensureOfflineSeedsLoaded()
        val refreshed = dao.getHadithsForCollection(collection.id)
        if (refreshed.isNotEmpty()) {
          return@runCatching refreshed.take(limit).map {
            HadithDisplayItem(it.collectionId, it.hadithNumber, it.textAr, it.gradeAr, it.referenceAr)
          }
        }

        AuthenticSeedData.offlineHadithsByCollection[collection.id].orEmpty()
      }
    }

  private suspend fun fetchCollectionFromCdnOrMirror(collection: HadithCollectionInfo): List<CachedHadithEntity> {
    val rawJson = runCatching {
      api.getEditionRaw(collection.editionArabic).string()
    }.getOrElse {
      val fallbackUrl = "https://raw.githubusercontent.com/fawazahmed0/hadith-api/1/editions/${collection.editionArabic}.json"
      val req = Request.Builder().url(fallbackUrl).build()
      NetworkClients.okHttpClient.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) error("HTTP ${resp.code} while fetching ${collection.editionArabic}")
        resp.body?.string() ?: error("Empty body for ${collection.editionArabic}")
      }
    }

    val root = JSONObject(rawJson)
    val array = root.optJSONArray("hadiths") ?: error("تنسيق بيانات الحديث غير صالح.")
    val parsed = ArrayList<CachedHadithEntity>(array.length())
    for (i in 0 until array.length()) {
      val obj = array.optJSONObject(i) ?: continue
      val text = obj.optString("text").trim()
      if (text.isBlank()) continue
      val hadithNumber = obj.optInt("hadithnumber", i + 1)
      val gradesArr = obj.optJSONArray("grades")
      val gradeLabel = if (collection.id == "bukhari" || collection.id == "muslim") {
        "صحيح (${collection.titleAr})"
      } else {
        val firstGrade = gradesArr?.optJSONObject(0)?.optString("grade").orEmpty()
        translateGrade(firstGrade)
      }
      val refObj = obj.optJSONObject("reference")
      val bookNum = refObj?.optInt("book", 0) ?: 0
      val hadithInBook = refObj?.optInt("hadith", 0) ?: 0
      val refStr = if (bookNum > 0) {
        "${collection.titleAr} • كتاب $bookNum، حديث $hadithInBook (رقم $hadithNumber)"
      } else {
        "${collection.titleAr} • حديث رقم $hadithNumber"
      }
      parsed.add(
        CachedHadithEntity(
          collectionId = collection.id,
          hadithNumber = hadithNumber,
          textAr = text,
          gradeAr = gradeLabel,
          referenceAr = refStr
        )
      )
    }
    return parsed
  }

  suspend fun searchCollection(collectionId: String, query: String): List<HadithDisplayItem> =
    withContext(Dispatchers.IO) {
      val trimmed = query.trim()
      if (trimmed.isBlank()) return@withContext emptyList()
      val allInCollection = dao.getHadithsForCollection(collectionId)
      allInCollection
        .filter { item ->
          item.textAr.contains(trimmed, ignoreCase = true) ||
            item.referenceAr.contains(trimmed, ignoreCase = true) ||
            QuranIntegrityValidator.matchesArabicSearch(item.textAr, trimmed)
        }
        .take(80)
        .map {
          HadithDisplayItem(it.collectionId, it.hadithNumber, it.textAr, it.gradeAr, it.referenceAr)
        }
    }

  private fun translateGrade(raw: String): String {
    val lower = raw.lowercase()
    return when {
      "sahih" in lower -> "صحيح"
      "hasan" in lower -> "حسن"
      "daif" in lower || "weak" in lower -> "ضعيف"
      "mawdu" in lower -> "موضوع"
      raw.isNotBlank() -> raw
      else -> "انظر تخريج المحقق"
    }
  }

  private fun isNetworkConnected(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    val net = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(net) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
  }
}
