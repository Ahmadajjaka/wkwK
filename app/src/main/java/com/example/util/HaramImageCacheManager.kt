package com.example.util

import android.content.Context
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.remote.NetworkClients
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File

data class HaramImageState(
  val localFile: File? = null,
  val isCachedPermanently: Boolean = false,
  val isDownloading: Boolean = false,
  val statusMessageAr: String = "صور المساجد مدمجة وجاهزة",
  val statusMessageEn: String = "Mosque showcase artwork ready",
  val cachedFilesBySlot: Map<String, File> = emptyMap(),
  val syncedMosqueCount: Int = 0,
  val totalMosqueSlots: Int = MasjidShowcaseResolver.curatedMosques.size
) {
  fun cachedFileForSlot(slotKey: String, allowHaramLegacyFallback: Boolean = false): File? {
    val exact = cachedFilesBySlot[slotKey]
    if (exact != null && HaramImageCacheManager.isValidCachedFile(exact)) return exact
    if (allowHaramLegacyFallback || slotKey == "makkah_haram") {
      return localFile?.takeIf { HaramImageCacheManager.isValidCachedFile(it) }
    }
    return null
  }
}

/**
 * Downloads verified photographs of iconic mosques (Makkah, Madinah, Umayyad Damascus, Al-Aqsa,
 * Great Mosque of Aleppo, Quba, Al-Azhar) onto the device whenever internet is available,
 * while preserving `filesDir/offline_media/masjid_al_haram_hero.jpg` and 100% offline playback.
 */
class HaramImageCacheManager(private val appContext: Context) {

  private val mutex = Mutex()
  private val _state = MutableStateFlow(buildInitialState())
  val state: StateFlow<HaramImageState> = _state.asStateFlow()

  private fun buildInitialState(): HaramImageState {
    val cached = cachedImageFile(appContext)
    val slotsMap = loadCachedSlotsMap(appContext)
    val haramReady = isValidCachedFile(cached)
    val total = MasjidShowcaseResolver.curatedMosques.size
    return if (haramReady || slotsMap.isNotEmpty()) {
      HaramImageState(
        localFile = if (haramReady) cached else slotsMap["makkah_haram"],
        isCachedPermanently = haramReady || slotsMap.isNotEmpty(),
        isDownloading = false,
        statusMessageAr = "تم حفظ ${slotsMap.size.coerceAtLeast(if (haramReady) 1 else 0)} من $total صور مساجد للعمل بدون إنترنت ✓",
        statusMessageEn = "Cached ${slotsMap.size.coerceAtLeast(if (haramReady) 1 else 0)}/$total mosque photos offline ✓",
        cachedFilesBySlot = slotsMap,
        syncedMosqueCount = slotsMap.size.coerceAtLeast(if (haramReady) 1 else 0),
        totalMosqueSlots = total
      )
    } else {
      HaramImageState(totalMosqueSlots = total)
    }
  }

  suspend fun ensureCachedOnce(forceRefresh: Boolean = false): HaramImageState = withContext(Dispatchers.IO) {
    mutex.withLock {
      val total = MasjidShowcaseResolver.curatedMosques.size
      val target = cachedImageFile(appContext)
      val haramAlreadyValid = !forceRefresh && isValidCachedFile(target)
      val currentSlots = loadCachedSlotsMap(appContext).toMutableMap()
      if (haramAlreadyValid && !currentSlots.containsKey("makkah_haram")) {
        currentSlots["makkah_haram"] = target
      }

      val allSlotsCached = MasjidShowcaseResolver.curatedMosques.all { spec ->
        val f = cachedMosqueFile(appContext, spec.id)
        isValidCachedFile(f)
      }

      if (!forceRefresh && haramAlreadyValid && allSlotsCached) {
        val ready = HaramImageState(
          localFile = target,
          isCachedPermanently = true,
          isDownloading = false,
          statusMessageAr = "جميع صور المساجد ($total/$total) محفوظة وتعمل بدون إنترنت ✓",
          statusMessageEn = "All $total mosque photos ready offline ✓",
          cachedFilesBySlot = currentSlots,
          syncedMosqueCount = currentSlots.size,
          totalMosqueSlots = total
        )
        _state.value = ready
        return@withLock ready
      }

      if (!isNetworkConnected(appContext)) {
        val count = currentSlots.size.coerceAtLeast(if (haramAlreadyValid) 1 else 0)
        val offlineState = HaramImageState(
          localFile = if (haramAlreadyValid) target else currentSlots["makkah_haram"],
          isCachedPermanently = haramAlreadyValid || currentSlots.isNotEmpty(),
          isDownloading = false,
          statusMessageAr = if (haramAlreadyValid) {
            "المسجد الحرام • مكة المكرمة ✓"
          } else {
            "بانتظار أول اتصال لحفظ صور المساجد عالية الدقة (يعرض التصميم المدمج حالياً)"
          },
          statusMessageEn = if (haramAlreadyValid) {
            "Al-Masjid al-Haram • Makkah ✓"
          } else {
            "Offline • displaying bundled mosque artwork"
          },
          cachedFilesBySlot = currentSlots,
          syncedMosqueCount = count,
          totalMosqueSlots = total
        )
        _state.value = offlineState
        return@withLock offlineState
      }

      _state.value = _state.value.copy(
        isDownloading = true,
        localFile = if (haramAlreadyValid) target else currentSlots["makkah_haram"],
        cachedFilesBySlot = currentSlots,
        syncedMosqueCount = currentSlots.size,
        statusMessageAr = "جاري تحميل صور المساجد اليومية للجهاز...",
        statusMessageEn = "Caching daily mosque photos offline..."
      )

      // 1. Ensure primary Haram file is populated if missing or forceRefresh
      var primaryHaramFile: File? = if (haramAlreadyValid) target else null
      if (primaryHaramFile == null) {
        primaryHaramFile = downloadFirstValidImage(HARAM_IMAGE_URLS, target)
        if (primaryHaramFile != null) {
          currentSlots["makkah_haram"] = primaryHaramFile
        }
      }

      // 2. Download missing mosque showcase slots so each day shows real cached photography
      for (mosque in MasjidShowcaseResolver.curatedMosques) {
        val slotFile = cachedMosqueFile(appContext, mosque.id)
        if (!forceRefresh && isValidCachedFile(slotFile)) {
          currentSlots[mosque.id] = slotFile
          continue
        }
        val downloadedSlot = if (mosque.id == "makkah_haram" && primaryHaramFile != null && isValidCachedFile(primaryHaramFile)) {
          runCatching {
            slotFile.parentFile?.mkdirs()
            primaryHaramFile.copyTo(slotFile, overwrite = true)
            slotFile
          }.getOrNull() ?: primaryHaramFile
        } else {
          downloadFirstValidImage(mosque.remoteUrls, slotFile)
        }
        if (downloadedSlot != null && isValidCachedFile(downloadedSlot)) {
          currentSlots[mosque.id] = downloadedSlot
        }
      }

      val resolvedCount = currentSlots.size
      val readyFile = primaryHaramFile ?: currentSlots["makkah_haram"]
      val doneState = if (readyFile != null || resolvedCount > 0) {
        HaramImageState(
          localFile = readyFile,
          isCachedPermanently = true,
          isDownloading = false,
          statusMessageAr = "تم تحميل صور المساجد ($resolvedCount/$total) وتعمل تلقائياً بدون إنترنت ✓",
          statusMessageEn = "Cached $resolvedCount/$total mosque photos offline ✓",
          cachedFilesBySlot = currentSlots,
          syncedMosqueCount = resolvedCount,
          totalMosqueSlots = total
        )
      } else {
        HaramImageState(
          localFile = null,
          isCachedPermanently = false,
          isDownloading = false,
          statusMessageAr = "تعذر تحميل الصور السحابية الآن (يعرض التصميم المدمج بدون إنترنت)",
          statusMessageEn = "Using bundled mosque artwork offline",
          cachedFilesBySlot = emptyMap(),
          syncedMosqueCount = 0,
          totalMosqueSlots = total
        )
      }
      _state.value = doneState
      doneState
    }
  }

  private fun downloadFirstValidImage(urls: List<String>, target: File): File? {
    for (url in urls) {
      val downloaded = runCatching {
        val request = Request.Builder()
          .url(url)
          .header("User-Agent", "MamoIslamAndroid/1.0 (Islamic Companion App)")
          .build()
        NetworkClients.okHttpClient.newCall(request).execute().use { resp ->
          if (!resp.isSuccessful) return@runCatching null
          val bytes = resp.body?.bytes() ?: return@runCatching null
          if (bytes.size.toLong() < MIN_VALID_IMAGE_BYTES) return@runCatching null

          val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
          BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
          if (bounds.outWidth < 320 || bounds.outHeight < 180) return@runCatching null

          target.parentFile?.mkdirs()
          val tmp = File(target.parentFile, "${target.name}.tmp")
          tmp.writeBytes(bytes)
          if (target.exists()) target.delete()
          if (!tmp.renameTo(target)) {
            target.writeBytes(bytes)
            tmp.delete()
          }
          target
        }
      }.getOrNull()
      if (downloaded != null && isValidCachedFile(downloaded)) {
        return downloaded
      }
    }
    return null
  }

  companion object {
    private const val MEDIA_DIR = "offline_media"
    private const val MOSQUES_SUBDIR = "mosques"
    private const val FILE_NAME = "masjid_al_haram_hero.jpg"
    private const val MIN_VALID_IMAGE_BYTES = 16_384L
    private const val MOSQUE_SYNC_WORK_NAME = "mamo_mosque_gallery_sync"

    val HARAM_IMAGE_URLS = listOf(
      "https://commons.wikimedia.org/wiki/Special:FilePath/Kaaba_Masjid_Haraam_Makkah.jpg?width=1280",
      "https://commons.wikimedia.org/wiki/Special:FilePath/Kaaba-Masjid_al-Haram.JPG?width=1280",
      "https://commons.wikimedia.org/wiki/Special:FilePath/The_Kaaba_during_Hajj.jpg?width=1280"
    )

    fun cachedImageFile(context: Context): File =
      File(File(context.applicationContext.filesDir, MEDIA_DIR), FILE_NAME)

    fun mosqueCacheDir(context: Context): File =
      File(File(context.applicationContext.filesDir, MEDIA_DIR), MOSQUES_SUBDIR)

    fun cachedMosqueFile(context: Context, slotKey: String): File =
      File(mosqueCacheDir(context), "${slotKey}.jpg")

    fun loadCachedSlotsMap(context: Context): Map<String, File> {
      val map = linkedMapOf<String, File>()
      for (mosque in MasjidShowcaseResolver.curatedMosques) {
        val f = cachedMosqueFile(context, mosque.id)
        if (isValidCachedFile(f)) {
          map[mosque.id] = f
        }
      }
      val legacyHaram = cachedImageFile(context)
      if (!map.containsKey("makkah_haram") && isValidCachedFile(legacyHaram)) {
        map["makkah_haram"] = legacyHaram
      }
      return map
    }

    fun isValidCachedFile(file: File): Boolean =
      file.exists() && file.length() >= MIN_VALID_IMAGE_BYTES

    fun isNetworkConnected(context: Context): Boolean {
      val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
      val net = cm.activeNetwork ?: return false
      val caps = cm.getNetworkCapabilities(net) ?: return false
      return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun enqueueAutoSyncWhenConnected(context: Context) {
      runCatching {
        val constraints = Constraints.Builder()
          .setRequiredNetworkType(NetworkType.CONNECTED)
          .build()
        val request = OneTimeWorkRequestBuilder<MosqueGallerySyncWorker>()
          .setConstraints(constraints)
          .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
          MOSQUE_SYNC_WORK_NAME,
          ExistingWorkPolicy.KEEP,
          request
        )
      }
    }
  }
}

class MosqueGallerySyncWorker(
  appContext: Context,
  params: WorkerParameters
) : CoroutineWorker(appContext, params) {
  override suspend fun doWork(): Result {
    val manager = HaramImageCacheManager(applicationContext)
    manager.ensureCachedOnce(forceRefresh = false)
    return Result.success()
  }
}
