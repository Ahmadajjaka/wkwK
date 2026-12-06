package com.example.audio

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.StatFs
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.local.AudioDownloadDao
import com.example.data.local.DownloadedAudioEntity
import com.example.data.local.MamoDatabase
import com.example.data.model.DownloadStatus
import com.example.data.remote.NetworkClients
import com.example.data.repository.QuranRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * Background WorkManager worker for downloading full Surahs (with HTTP Range resume support,
 * atomic .part -> .mp3 commit, foreground progress notification, and optional offline
 * verse-timing prefetching for ExoPlayer synchronization).
 */
class SurahDownloadWorker(
  appContext: Context,
  params: WorkerParameters
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val reciterId = inputData.getString(KEY_RECITER_ID)?.takeIf { it.isNotBlank() }
      ?: return Result.failure()
    val reciterNameAr = inputData.getString(KEY_RECITER_NAME_AR).orEmpty().ifBlank { reciterId }
    val surahNumber = inputData.getInt(KEY_SURAH_NUMBER, -1)
    if (surahNumber !in 1..114) return Result.failure()
    val surahNameAr = inputData.getString(KEY_SURAH_NAME_AR).orEmpty().ifBlank { "سورة $surahNumber" }
    val qualityLabel = inputData.getString(KEY_QUALITY_LABEL).orEmpty().ifBlank { "128 kbps" }
    val remoteUrl = inputData.getString(KEY_REMOTE_URL)?.trim().orEmpty()
    val quranComReciterId = inputData.getInt(KEY_QURAN_COM_RECITER_ID, -1).takeIf { it > 0 }

    val db = MamoDatabase.getInstance(applicationContext)
    val dao = db.audioDownloadDao()

    ensureDownloadChannel(applicationContext)
    tryPromoteForeground(
      surahNameAr = surahNameAr,
      reciterNameAr = reciterNameAr,
      surahNumber = surahNumber,
      reciterId = reciterId,
      percent = 0,
      indeterminate = true
    )

    val outcome = executeSurahDownload(
      context = applicationContext,
      dao = dao,
      httpClient = NetworkClients.okHttpClient,
      reciterId = reciterId,
      reciterNameAr = reciterNameAr,
      surahNumber = surahNumber,
      surahNameAr = surahNameAr,
      qualityLabel = qualityLabel,
      remoteUrl = remoteUrl,
      isStoppedCheck = { isStopped },
      onProgressUpdate = { downloaded, total, percent ->
        setProgressAsync(
          Data.Builder()
            .putLong(KEY_DOWNLOADED_BYTES, downloaded)
            .putLong(KEY_TOTAL_BYTES, total)
            .putInt(KEY_PROGRESS_PERCENT, percent)
            .build()
        )
        runCatching {
          setForegroundAsync(
            createForegroundInfo(
              surahNameAr = surahNameAr,
              reciterNameAr = reciterNameAr,
              surahNumber = surahNumber,
              reciterId = reciterId,
              percent = percent,
              indeterminate = total <= 0L
            )
          )
        }
      }
    )

    return when (outcome) {
      DownloadOutcome.SUCCESS -> {
        if (quranComReciterId != null) {
          runCatching {
            QuranRepository(db.quranCacheDao(), applicationContext)
              .getVerifiedVerseTimings(quranComReciterId, surahNumber)
          }
        }
        Result.success(
          Data.Builder()
            .putString(KEY_RECITER_ID, reciterId)
            .putInt(KEY_SURAH_NUMBER, surahNumber)
            .putInt(KEY_PROGRESS_PERCENT, 100)
            .build()
        )
      }
      DownloadOutcome.RETRYABLE_ERROR -> {
        if (runAttemptCount < 3) Result.retry() else Result.failure()
      }
      DownloadOutcome.PERMANENT_ERROR -> Result.failure()
      DownloadOutcome.PAUSED_OR_CANCELLED -> Result.failure()
    }
  }

  private suspend fun tryPromoteForeground(
    surahNameAr: String,
    reciterNameAr: String,
    surahNumber: Int,
    reciterId: String,
    percent: Int,
    indeterminate: Boolean
  ) {
    runCatching {
      setForeground(
        createForegroundInfo(
          surahNameAr = surahNameAr,
          reciterNameAr = reciterNameAr,
          surahNumber = surahNumber,
          reciterId = reciterId,
          percent = percent,
          indeterminate = indeterminate
        )
      )
    }.onFailure { err ->
      Log.d(TAG, "Foreground promotion skipped (${err.javaClass.simpleName}): ${err.message}")
    }
  }

  private fun createForegroundInfo(
    surahNameAr: String,
    reciterNameAr: String,
    surahNumber: Int,
    reciterId: String,
    percent: Int,
    indeterminate: Boolean
  ): ForegroundInfo {
    val cancelIntent = WorkManager.getInstance(applicationContext).createCancelPendingIntent(id)
    val notification = NotificationCompat.Builder(applicationContext, DOWNLOAD_CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_mamo_notification)
      .setContentTitle("جاري تحميل $surahNameAr")
      .setContentText(
        if (indeterminate) "$reciterNameAr • جاري التجهيز..." else "$reciterNameAr • $percent%"
      )
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setSilent(true)
      .setProgress(100, percent.coerceIn(0, 100), indeterminate)
      .addAction(0, "إيقاف مؤقت", cancelIntent)
      .build()

    val notifId = notificationIdFor(reciterId, surahNumber)
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      ForegroundInfo(notifId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
    } else {
      ForegroundInfo(notifId, notification)
    }
  }

  enum class DownloadOutcome {
    SUCCESS,
    PAUSED_OR_CANCELLED,
    RETRYABLE_ERROR,
    PERMANENT_ERROR
  }

  companion object {
    private const val TAG = "SurahDownloadWorker"
    const val DOWNLOAD_CHANNEL_ID = "mamo_surah_downloads_channel"
    const val TAG_ALL_DOWNLOADS = "mamo_surah_downloads"

    const val KEY_RECITER_ID = "reciter_id"
    const val KEY_RECITER_NAME_AR = "reciter_name_ar"
    const val KEY_SURAH_NUMBER = "surah_number"
    const val KEY_SURAH_NAME_AR = "surah_name_ar"
    const val KEY_QUALITY_LABEL = "quality_label"
    const val KEY_REMOTE_URL = "remote_url"
    const val KEY_QURAN_COM_RECITER_ID = "quran_com_reciter_id"
    const val KEY_PROGRESS_PERCENT = "progress_percent"
    const val KEY_DOWNLOADED_BYTES = "downloaded_bytes"
    const val KEY_TOTAL_BYTES = "total_bytes"

    fun sanitizeId(raw: String): String =
      raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "reciter" }

    fun uniqueWorkName(reciterId: String, surahNumber: Int): String =
      "surah_dl_${sanitizeId(reciterId)}_${surahNumber.coerceIn(1, 114)}"

    fun reciterTag(reciterId: String): String =
      "surah_dl_reciter_${sanitizeId(reciterId)}"

    fun notificationIdFor(reciterId: String, surahNumber: Int): Int =
      51000 + ((sanitizeId(reciterId).hashCode() * 131 + surahNumber) and 0x3FFF)

    fun audioDir(context: Context): File {
      val dir = File(context.filesDir, "quran_audio")
      if (!dir.exists()) dir.mkdirs()
      return dir
    }

    fun finalAudioFile(context: Context, reciterId: String, surahNumber: Int): File {
      val dir = audioDir(context)
      val candidate = File(dir, "${sanitizeId(reciterId)}_${surahNumber.coerceIn(1, 114)}.mp3")
      require(candidate.canonicalPath.startsWith(dir.canonicalPath)) { "Invalid audio path" }
      return candidate
    }

    fun partAudioFile(context: Context, reciterId: String, surahNumber: Int): File {
      val dir = audioDir(context)
      val candidate = File(dir, "${sanitizeId(reciterId)}_${surahNumber.coerceIn(1, 114)}.mp3.part")
      require(candidate.canonicalPath.startsWith(dir.canonicalPath)) { "Invalid part path" }
      return candidate
    }

    fun availableStorageBytes(context: Context): Long {
      val dir = audioDir(context)
      val stat = StatFs(dir.absolutePath)
      return stat.availableBlocksLong * stat.blockSizeLong
    }

    fun ensureDownloadChannel(context: Context) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (mgr.getNotificationChannel(DOWNLOAD_CHANNEL_ID) == null) {
          val ch = NotificationChannel(
            DOWNLOAD_CHANNEL_ID,
            context.getString(R.string.download_channel_name),
            NotificationManager.IMPORTANCE_LOW
          ).apply {
            description = context.getString(R.string.download_channel_desc)
            setShowBadge(false)
          }
          mgr.createNotificationChannel(ch)
        }
      }
    }

    suspend fun executeSurahDownload(
      context: Context,
      dao: AudioDownloadDao,
      httpClient: OkHttpClient,
      reciterId: String,
      reciterNameAr: String,
      surahNumber: Int,
      surahNameAr: String,
      qualityLabel: String,
      remoteUrl: String,
      isStoppedCheck: () -> Boolean = { false },
      onProgressUpdate: (downloaded: Long, total: Long, percent: Int) -> Unit = { _, _, _ -> }
    ): DownloadOutcome = withContext(Dispatchers.IO) {
      if (surahNumber !in 1..114 || !remoteUrl.startsWith("https://", ignoreCase = true) &&
        !remoteUrl.startsWith("http://127.0.0.1") &&
        !remoteUrl.startsWith("http://localhost")
      ) {
        dao.upsert(
          DownloadedAudioEntity(
            reciterId = reciterId,
            reciterNameAr = reciterNameAr,
            surahNumber = surahNumber,
            surahNameAr = surahNameAr,
            qualityLabel = qualityLabel,
            remoteUrl = remoteUrl,
            localPath = finalAudioFile(context, reciterId, surahNumber).absolutePath,
            fileSizeBytes = 0L,
            downloadedBytes = 0L,
            status = DownloadStatus.FAILED.name,
            updatedAtMillis = System.currentTimeMillis()
          )
        )
        return@withContext DownloadOutcome.PERMANENT_ERROR
      }

      val destFile = finalAudioFile(context, reciterId, surahNumber)
      val partFile = partAudioFile(context, reciterId, surahNumber)

      // Migrate any legacy partial .mp3 cleanly if present and incomplete
      if (destFile.exists() && destFile.length() > 1024L &&
        dao.getDownload(reciterId, surahNumber)?.status == DownloadStatus.COMPLETED.name
      ) {
        return@withContext DownloadOutcome.SUCCESS
      }

      val existingBytes = if (partFile.exists()) partFile.length() else 0L
      dao.upsert(
        DownloadedAudioEntity(
          reciterId = reciterId,
          reciterNameAr = reciterNameAr,
          surahNumber = surahNumber,
          surahNameAr = surahNameAr,
          qualityLabel = qualityLabel,
          remoteUrl = remoteUrl,
          localPath = destFile.absolutePath,
          fileSizeBytes = existingBytes,
          downloadedBytes = existingBytes,
          status = DownloadStatus.DOWNLOADING.name,
          updatedAtMillis = System.currentTimeMillis()
        )
      )

      try {
        val reqBuilder = Request.Builder()
          .url(remoteUrl)
          .header("User-Agent", "MamoIslamAndroid/1.0")
        if (existingBytes > 0L) {
          reqBuilder.header("Range", "bytes=$existingBytes-")
        }

        httpClient.newCall(reqBuilder.build()).execute().use { response ->
          if (response.code == 416 && existingBytes > 1024L) {
            // Server indicates range is already satisfied; finalize .part file if valid
            if (partFile.renameTo(destFile) || partFile.copyTo(destFile, overwrite = true).let {
                partFile.delete()
                destFile.exists()
              }
            ) {
              val len = destFile.length()
              dao.upsert(
                DownloadedAudioEntity(
                  reciterId = reciterId,
                  reciterNameAr = reciterNameAr,
                  surahNumber = surahNumber,
                  surahNameAr = surahNameAr,
                  qualityLabel = qualityLabel,
                  remoteUrl = remoteUrl,
                  localPath = destFile.absolutePath,
                  fileSizeBytes = len,
                  downloadedBytes = len,
                  status = DownloadStatus.COMPLETED.name,
                  updatedAtMillis = System.currentTimeMillis()
                )
              )
              return@withContext DownloadOutcome.SUCCESS
            }
          }

          if (!response.isSuccessful && response.code != 206) {
            val isClientError = response.code in 400..499 && response.code != 408 && response.code != 429
            val curr = if (partFile.exists()) partFile.length() else 0L
            dao.upsert(
              DownloadedAudioEntity(
                reciterId = reciterId,
                reciterNameAr = reciterNameAr,
                surahNumber = surahNumber,
                surahNameAr = surahNameAr,
                qualityLabel = qualityLabel,
                remoteUrl = remoteUrl,
                localPath = destFile.absolutePath,
                fileSizeBytes = curr,
                downloadedBytes = curr,
                status = DownloadStatus.FAILED.name,
                updatedAtMillis = System.currentTimeMillis()
              )
            )
            return@withContext if (isClientError) DownloadOutcome.PERMANENT_ERROR else DownloadOutcome.RETRYABLE_ERROR
          }

          val isAppend = response.code == 206 && existingBytes > 0L
          val body = response.body ?: throw IOException("ملف الصوت فارغ.")
          val contentLen = body.contentLength()
          val totalBytes = if (contentLen > 0L) {
            if (isAppend) existingBytes + contentLen else contentLen
          } else {
            0L
          }

          if (totalBytes > 0L && availableStorageBytes(context) < (totalBytes - existingBytes + 8_000_000L)) {
            dao.upsert(
              DownloadedAudioEntity(
                reciterId = reciterId,
                reciterNameAr = reciterNameAr,
                surahNumber = surahNumber,
                surahNameAr = surahNameAr,
                qualityLabel = qualityLabel,
                remoteUrl = remoteUrl,
                localPath = destFile.absolutePath,
                fileSizeBytes = totalBytes,
                downloadedBytes = existingBytes,
                status = DownloadStatus.FAILED.name,
                updatedAtMillis = System.currentTimeMillis()
              )
            )
            return@withContext DownloadOutcome.PERMANENT_ERROR
          }

          var downloaded = if (isAppend) existingBytes else 0L
          var lastEmitTime = 0L

          body.byteStream().use { input ->
            FileOutputStream(partFile, isAppend).use { output ->
              val buffer = ByteArray(16 * 1024)
              while (true) {
                if (isStoppedCheck()) {
                  throw CancellationException("Download paused or cancelled")
                }
                val read = input.read(buffer)
                if (read == -1) break
                output.write(buffer, 0, read)
                downloaded += read
                val now = System.currentTimeMillis()
                if (now - lastEmitTime >= 350L) {
                  lastEmitTime = now
                  val pct = if (totalBytes > 0L) ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 99) else 0
                  dao.upsert(
                    DownloadedAudioEntity(
                      reciterId = reciterId,
                      reciterNameAr = reciterNameAr,
                      surahNumber = surahNumber,
                      surahNameAr = surahNameAr,
                      qualityLabel = qualityLabel,
                      remoteUrl = remoteUrl,
                      localPath = destFile.absolutePath,
                      fileSizeBytes = totalBytes,
                      downloadedBytes = downloaded,
                      status = DownloadStatus.DOWNLOADING.name,
                      updatedAtMillis = now
                    )
                  )
                  onProgressUpdate(downloaded, totalBytes, pct)
                }
              }
              output.flush()
            }
          }

          if (!partFile.exists() || partFile.length() < 1024L) {
            partFile.delete()
            dao.upsert(
              DownloadedAudioEntity(
                reciterId = reciterId,
                reciterNameAr = reciterNameAr,
                surahNumber = surahNumber,
                surahNameAr = surahNameAr,
                qualityLabel = qualityLabel,
                remoteUrl = remoteUrl,
                localPath = destFile.absolutePath,
                fileSizeBytes = 0L,
                downloadedBytes = 0L,
                status = DownloadStatus.FAILED.name,
                updatedAtMillis = System.currentTimeMillis()
              )
            )
            return@withContext DownloadOutcome.RETRYABLE_ERROR
          }

          if (destFile.exists()) destFile.delete()
          val renamed = partFile.renameTo(destFile)
          if (!renamed) {
            partFile.copyTo(destFile, overwrite = true)
            partFile.delete()
          }

          val finalLen = destFile.length()
          dao.upsert(
            DownloadedAudioEntity(
              reciterId = reciterId,
              reciterNameAr = reciterNameAr,
              surahNumber = surahNumber,
              surahNameAr = surahNameAr,
              qualityLabel = qualityLabel,
              remoteUrl = remoteUrl,
              localPath = destFile.absolutePath,
              fileSizeBytes = finalLen,
              downloadedBytes = finalLen,
              status = DownloadStatus.COMPLETED.name,
              updatedAtMillis = System.currentTimeMillis()
            )
          )
          onProgressUpdate(finalLen, finalLen, 100)
          DownloadOutcome.SUCCESS
        }
      } catch (ce: kotlinx.coroutines.CancellationException) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
          val currentSize = if (partFile.exists()) partFile.length() else 0L
          dao.upsert(
            DownloadedAudioEntity(
              reciterId = reciterId,
              reciterNameAr = reciterNameAr,
              surahNumber = surahNumber,
              surahNameAr = surahNameAr,
              qualityLabel = qualityLabel,
              remoteUrl = remoteUrl,
              localPath = destFile.absolutePath,
              fileSizeBytes = currentSize,
              downloadedBytes = currentSize,
              status = DownloadStatus.PAUSED.name,
              updatedAtMillis = System.currentTimeMillis()
            )
          )
        }
        DownloadOutcome.PAUSED_OR_CANCELLED
      } catch (e: Exception) {
        val currentSize = if (partFile.exists()) partFile.length() else 0L
        dao.upsert(
          DownloadedAudioEntity(
            reciterId = reciterId,
            reciterNameAr = reciterNameAr,
            surahNumber = surahNumber,
            surahNameAr = surahNameAr,
            qualityLabel = qualityLabel,
            remoteUrl = remoteUrl,
            localPath = destFile.absolutePath,
            fileSizeBytes = currentSize,
            downloadedBytes = currentSize,
            status = DownloadStatus.FAILED.name,
            updatedAtMillis = System.currentTimeMillis()
          )
        )
        DownloadOutcome.RETRYABLE_ERROR
      }
    }
  }
}
