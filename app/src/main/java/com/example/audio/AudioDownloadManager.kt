package com.example.audio

import android.content.Context
import android.os.StatFs
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.data.local.AudioDownloadDao
import com.example.data.local.DownloadedAudioEntity
import com.example.data.model.DownloadStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * WorkManager-backed background download manager for full Surahs.
 * Schedules resilient, constraint-aware background download tasks via [SurahDownloadWorker],
 * keeps Room download states synchronized, and provides verified local files directly to
 * Media3 ExoPlayer (`QuranAudioViewModel` & `QuranAudioPlaybackService`).
 */
class AudioDownloadManager(
  private val context: Context,
  private val dao: AudioDownloadDao,
  private val workManagerProvider: () -> WorkManager? = {
    runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull()
  }
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val _storageSummaryBytes = MutableStateFlow(calculateUsedBytes())
  val storageSummaryBytes = _storageSummaryBytes.asStateFlow()

  val allDownloads: Flow<List<DownloadedAudioEntity>> = dao.observeAllDownloads()

  val workInfosFlow: Flow<List<WorkInfo>> = runCatching {
    workManagerProvider()?.getWorkInfosByTagFlow(SurahDownloadWorker.TAG_ALL_DOWNLOADS)
  }.getOrNull()?.catch { emit(emptyList()) } ?: flowOf(emptyList())

  private fun audioDir(): File = SurahDownloadWorker.audioDir(context)

  fun availableStorageBytes(): Long {
    val stat = StatFs(audioDir().absolutePath)
    return stat.availableBlocksLong * stat.blockSizeLong
  }

  fun hasEnoughSpaceForFullMushaf(): Boolean {
    // Require at least 1.5 GB free before full 114-surah offline download
    return availableStorageBytes() >= 1_500_000_000L
  }

  fun calculateUsedBytes(): Long {
    return audioDir().listFiles()?.sumOf { it.length() } ?: 0L
  }

  fun refreshStorageSummary() {
    _storageSummaryBytes.value = calculateUsedBytes()
  }

  suspend fun getLocalAudioFileIfComplete(reciterId: String, surahNumber: Int): File? {
    val entity = dao.getDownload(reciterId, surahNumber) ?: return null
    if (entity.status != DownloadStatus.COMPLETED.name) return null
    val file = File(entity.localPath)
    return if (file.exists() && file.length() > 1024L) file else null
  }

  fun buildWorkRequest(
    reciterId: String,
    reciterNameAr: String,
    surahNumber: Int,
    surahNameAr: String,
    qualityLabel: String,
    remoteUrl: String,
    quranComReciterId: Int? = null,
    wifiOnly: Boolean = false
  ): OneTimeWorkRequest {
    val networkType = if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
    val constraints = Constraints.Builder()
      .setRequiredNetworkType(networkType)
      .setRequiresStorageNotLow(true)
      .build()

    val inputData = Data.Builder()
      .putString(SurahDownloadWorker.KEY_RECITER_ID, reciterId)
      .putString(SurahDownloadWorker.KEY_RECITER_NAME_AR, reciterNameAr)
      .putInt(SurahDownloadWorker.KEY_SURAH_NUMBER, surahNumber)
      .putString(SurahDownloadWorker.KEY_SURAH_NAME_AR, surahNameAr)
      .putString(SurahDownloadWorker.KEY_QUALITY_LABEL, qualityLabel)
      .putString(SurahDownloadWorker.KEY_REMOTE_URL, remoteUrl)
      .putInt(SurahDownloadWorker.KEY_QURAN_COM_RECITER_ID, quranComReciterId ?: -1)
      .build()

    return OneTimeWorkRequestBuilder<SurahDownloadWorker>()
      .setConstraints(constraints)
      .setInputData(inputData)
      .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
      .addTag(SurahDownloadWorker.TAG_ALL_DOWNLOADS)
      .addTag(SurahDownloadWorker.reciterTag(reciterId))
      .build()
  }

  fun startOrResumeDownload(
    reciterId: String,
    reciterNameAr: String,
    surahNumber: Int,
    surahNameAr: String,
    qualityLabel: String,
    remoteUrl: String,
    quranComReciterId: Int? = null,
    wifiOnly: Boolean = false
  ) {
    if (surahNumber !in 1..114) return
    val destFile = SurahDownloadWorker.finalAudioFile(context, reciterId, surahNumber)
    val partFile = SurahDownloadWorker.partAudioFile(context, reciterId, surahNumber)

    scope.launch {
      val existing = dao.getDownload(reciterId, surahNumber)
      if (existing?.status == DownloadStatus.COMPLETED.name && destFile.exists() && destFile.length() > 1024L) {
        return@launch
      }

      val wm = workManagerProvider()
      val uniqueName = SurahDownloadWorker.uniqueWorkName(reciterId, surahNumber)
      val currentWork = wm?.let {
        runCatching { it.getWorkInfosForUniqueWork(uniqueName).get().firstOrNull() }.getOrNull()
      }
      val alreadyRunning = currentWork?.state == WorkInfo.State.RUNNING ||
        currentWork?.state == WorkInfo.State.ENQUEUED

      val partialSize = if (partFile.exists()) partFile.length() else 0L
      if (!alreadyRunning || existing == null) {
        dao.upsert(
          DownloadedAudioEntity(
            reciterId = reciterId,
            reciterNameAr = reciterNameAr,
            surahNumber = surahNumber,
            surahNameAr = surahNameAr,
            qualityLabel = qualityLabel,
            remoteUrl = remoteUrl,
            localPath = destFile.absolutePath,
            fileSizeBytes = existing?.fileSizeBytes ?: partialSize,
            downloadedBytes = partialSize,
            status = DownloadStatus.QUEUED.name,
            updatedAtMillis = System.currentTimeMillis()
          )
        )
      }

      val request = buildWorkRequest(
        reciterId = reciterId,
        reciterNameAr = reciterNameAr,
        surahNumber = surahNumber,
        surahNameAr = surahNameAr,
        qualityLabel = qualityLabel,
        remoteUrl = remoteUrl,
        quranComReciterId = quranComReciterId,
        wifiOnly = wifiOnly
      )
      val policy = if (alreadyRunning) ExistingWorkPolicy.KEEP else ExistingWorkPolicy.REPLACE
      wm?.enqueueUniqueWork(uniqueName, policy, request)
    }
  }

  fun startBatchDownload(
    reciterId: String,
    reciterNameAr: String,
    surahItems: List<Triple<Int, String, String>>,
    qualityLabel: String,
    quranComReciterId: Int? = null,
    wifiOnly: Boolean = false
  ) {
    if (surahItems.isEmpty()) return
    scope.launch {
      val wm = workManagerProvider()
      surahItems.forEach { (surahNumber, surahNameAr, remoteUrl) ->
        if (surahNumber !in 1..114) return@forEach
        val destFile = SurahDownloadWorker.finalAudioFile(context, reciterId, surahNumber)
        val existing = dao.getDownload(reciterId, surahNumber)
        if (existing?.status == DownloadStatus.COMPLETED.name && destFile.exists() && destFile.length() > 1024L) {
          return@forEach
        }
        val partFile = SurahDownloadWorker.partAudioFile(context, reciterId, surahNumber)
        val partialSize = if (partFile.exists()) partFile.length() else 0L
        dao.upsert(
          DownloadedAudioEntity(
            reciterId = reciterId,
            reciterNameAr = reciterNameAr,
            surahNumber = surahNumber,
            surahNameAr = surahNameAr,
            qualityLabel = qualityLabel,
            remoteUrl = remoteUrl,
            localPath = destFile.absolutePath,
            fileSizeBytes = existing?.fileSizeBytes ?: partialSize,
            downloadedBytes = partialSize,
            status = DownloadStatus.QUEUED.name,
            updatedAtMillis = System.currentTimeMillis()
          )
        )
        val request = buildWorkRequest(
          reciterId = reciterId,
          reciterNameAr = reciterNameAr,
          surahNumber = surahNumber,
          surahNameAr = surahNameAr,
          qualityLabel = qualityLabel,
          remoteUrl = remoteUrl,
          quranComReciterId = quranComReciterId,
          wifiOnly = wifiOnly
        )
        wm?.enqueueUniqueWork(
          SurahDownloadWorker.uniqueWorkName(reciterId, surahNumber),
          ExistingWorkPolicy.KEEP,
          request
        )
      }
    }
  }

  fun pauseDownload(reciterId: String, surahNumber: Int) {
    workManagerProvider()?.cancelUniqueWork(SurahDownloadWorker.uniqueWorkName(reciterId, surahNumber))
    scope.launch {
      val existing = dao.getDownload(reciterId, surahNumber) ?: return@launch
      if (existing.status == DownloadStatus.QUEUED.name || existing.status == DownloadStatus.DOWNLOADING.name) {
        val partFile = SurahDownloadWorker.partAudioFile(context, reciterId, surahNumber)
        val partialSize = if (partFile.exists()) partFile.length() else existing.downloadedBytes
        dao.upsert(
          existing.copy(
            downloadedBytes = partialSize,
            status = DownloadStatus.PAUSED.name,
            updatedAtMillis = System.currentTimeMillis()
          )
        )
      }
      refreshStorageSummary()
    }
  }

  fun pauseAllDownloads() {
    workManagerProvider()?.cancelAllWorkByTag(SurahDownloadWorker.TAG_ALL_DOWNLOADS)
    scope.launch {
      val all = allDownloads.firstOrNull().orEmpty()
      all.filter {
        it.status == DownloadStatus.QUEUED.name || it.status == DownloadStatus.DOWNLOADING.name
      }.forEach { item ->
        val partFile = SurahDownloadWorker.partAudioFile(context, item.reciterId, item.surahNumber)
        val partialSize = if (partFile.exists()) partFile.length() else item.downloadedBytes
        dao.upsert(
          item.copy(
            downloadedBytes = partialSize,
            status = DownloadStatus.PAUSED.name,
            updatedAtMillis = System.currentTimeMillis()
          )
        )
      }
      refreshStorageSummary()
    }
  }

  fun resumeAllPausedDownloads(wifiOnly: Boolean = false) {
    scope.launch {
      val all = allDownloads.firstOrNull().orEmpty()
      all.filter {
        it.status == DownloadStatus.PAUSED.name || it.status == DownloadStatus.FAILED.name
      }.forEach { item ->
        startOrResumeDownload(
          reciterId = item.reciterId,
          reciterNameAr = item.reciterNameAr,
          surahNumber = item.surahNumber,
          surahNameAr = item.surahNameAr,
          qualityLabel = item.qualityLabel,
          remoteUrl = item.remoteUrl,
          wifiOnly = wifiOnly
        )
      }
    }
  }

  fun deleteDownload(reciterId: String, surahNumber: Int) {
    workManagerProvider()?.cancelUniqueWork(SurahDownloadWorker.uniqueWorkName(reciterId, surahNumber))
    scope.launch {
      val finalFile = SurahDownloadWorker.finalAudioFile(context, reciterId, surahNumber)
      val partFile = SurahDownloadWorker.partAudioFile(context, reciterId, surahNumber)
      if (finalFile.exists()) finalFile.delete()
      if (partFile.exists()) partFile.delete()
      dao.delete(reciterId, surahNumber)
      refreshStorageSummary()
    }
  }
}
