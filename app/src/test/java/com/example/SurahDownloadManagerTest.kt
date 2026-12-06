package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.audio.AudioDownloadManager
import com.example.audio.SurahDownloadWorker
import com.example.data.local.MamoDatabase
import com.example.data.model.DownloadStatus
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import android.os.Looper
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowStatFs
import java.io.File
import java.util.concurrent.Executors

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SurahDownloadManagerTest {

  private lateinit var context: Context
  private lateinit var db: MamoDatabase
  private lateinit var workManager: WorkManager

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(context, MamoDatabase::class.java)
      .allowMainThreadQueries()
      .build()

    runCatching {
      WorkManager.initialize(
        context,
        Configuration.Builder()
          .setExecutor(Executors.newSingleThreadExecutor())
          .build()
      )
    }
    workManager = WorkManager.getInstance(context)
    workManager.cancelAllWork()
    val audioDir = SurahDownloadWorker.audioDir(context)
    audioDir.listFiles()?.forEach { it.delete() }
    ShadowStatFs.registerStats(audioDir.absolutePath, 1_000_000, 500_000, 500_000)
  }

  @After
  fun tearDown() {
    workManager.cancelAllWork()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    SurahDownloadWorker.audioDir(context).listFiles()?.forEach { it.delete() }
    db.close()
  }

  @Test
  fun `work request enforces network and wifi-only constraints plus tags`() {
    val manager = AudioDownloadManager(context, db.audioDownloadDao()) { workManager }

    val meteredReq = manager.buildWorkRequest(
      reciterId = "rec_afasy",
      reciterNameAr = "مشاري العفاسي",
      surahNumber = 1,
      surahNameAr = "الفاتحة",
      qualityLabel = "128 kbps",
      remoteUrl = "https://server8.mp3quran.net/afs/001.mp3",
      quranComReciterId = 7,
      wifiOnly = false
    )
    assertEquals(NetworkType.CONNECTED, meteredReq.workSpec.constraints.requiredNetworkType)
    assertTrue(meteredReq.tags.contains(SurahDownloadWorker.TAG_ALL_DOWNLOADS))
    assertTrue(meteredReq.tags.contains(SurahDownloadWorker.reciterTag("rec_afasy")))

    val wifiReq = manager.buildWorkRequest(
      reciterId = "rec_basit",
      reciterNameAr = "عبد الباسط عبد الصمد",
      surahNumber = 36,
      surahNameAr = "يس",
      qualityLabel = "192 kbps",
      remoteUrl = "https://server7.mp3quran.net/basit/036.mp3",
      wifiOnly = true
    )
    assertEquals(NetworkType.UNMETERED, wifiReq.workSpec.constraints.requiredNetworkType)
    assertEquals(36, wifiReq.workSpec.input.getInt(SurahDownloadWorker.KEY_SURAH_NUMBER, -1))
  }

  @Test
  fun `enqueueing surah download tracks WorkManager job and pauses cleanly`() = runBlocking {
    val manager = AudioDownloadManager(context, db.audioDownloadDao()) { workManager }
    manager.startOrResumeDownload(
      reciterId = "rec_afasy",
      reciterNameAr = "مشاري العفاسي",
      surahNumber = 112,
      surahNameAr = "الإخلاص",
      qualityLabel = "128 kbps",
      remoteUrl = "https://server8.mp3quran.net/afs/112.mp3",
      wifiOnly = true
    )

    // Allow coroutine IO enqueue to settle
    var infos: List<WorkInfo> = emptyList()
    repeat(20) {
      infos = workManager.getWorkInfosForUniqueWork(SurahDownloadWorker.uniqueWorkName("rec_afasy", 112)).get()
      if (infos.isNotEmpty() && db.audioDownloadDao().getDownload("rec_afasy", 112) != null) return@repeat
      Thread.sleep(50)
    }

    assertEquals(1, infos.size)
    val dbRow = db.audioDownloadDao().getDownload("rec_afasy", 112)
    assertNotNull(dbRow)
    assertEquals(DownloadStatus.QUEUED.name, dbRow?.status)

    manager.pauseDownload("rec_afasy", 112)
    repeat(20) {
      val row = db.audioDownloadDao().getDownload("rec_afasy", 112)
      if (row?.status == DownloadStatus.PAUSED.name) return@repeat
      Thread.sleep(50)
    }
    assertEquals(DownloadStatus.PAUSED.name, db.audioDownloadDao().getDownload("rec_afasy", 112)?.status)
  }

  @Test
  fun `worker commits atomic mp3 for ExoPlayer playback and supports HTTP 206 resume`() = runBlocking {
    val manager = AudioDownloadManager(context, db.audioDownloadDao()) { workManager }
    val fullAudioBytes = ByteArray(4096) { (it % 127).toByte() }
    val partFile = SurahDownloadWorker.partAudioFile(context, "rec_basit", 1)
    // Simulate a partial 1024-byte download already saved on disk
    partFile.writeBytes(fullAudioBytes.copyOfRange(0, 1024))

    var capturedRangeHeader: String? = null
    val mockClient = OkHttpClient.Builder()
      .addInterceptor(Interceptor { chain ->
        val req = chain.request()
        capturedRangeHeader = req.header("Range")
        val remaining = fullAudioBytes.copyOfRange(1024, fullAudioBytes.size)
        Response.Builder()
          .request(req)
          .protocol(Protocol.HTTP_1_1)
          .code(206)
          .message("Partial Content")
          .body(remaining.toResponseBody("audio/mpeg".toMediaType()))
          .build()
      })
      .build()

    // While incomplete, ExoPlayer must NOT see a partial file
    assertNull(manager.getLocalAudioFileIfComplete("rec_basit", 1))

    val outcome = SurahDownloadWorker.executeSurahDownload(
      context = context,
      dao = db.audioDownloadDao(),
      httpClient = mockClient,
      reciterId = "rec_basit",
      reciterNameAr = "عبد الباسط عبد الصمد",
      surahNumber = 1,
      surahNameAr = "الفاتحة",
      qualityLabel = "192 kbps",
      remoteUrl = "https://server7.mp3quran.net/basit/001.mp3"
    )

    assertEquals(SurahDownloadWorker.DownloadOutcome.SUCCESS, outcome)
    assertEquals("bytes=1024-", capturedRangeHeader)

    val completedRow = db.audioDownloadDao().getDownload("rec_basit", 1)
    assertEquals(DownloadStatus.COMPLETED.name, completedRow?.status)
    assertEquals(4096L, completedRow?.fileSizeBytes)

    // Verify ExoPlayer's offline file lookup returns the complete verified MP3
    val exoFile = manager.getLocalAudioFileIfComplete("rec_basit", 1)
    assertNotNull(exoFile)
    assertTrue(File(exoFile!!.absolutePath).exists())
    assertArrayEquals(fullAudioBytes, exoFile.readBytes())
    assertTrue(!partFile.exists())
  }

  @Test
  fun `worker failure marks FAILED and keeps ExoPlayer away from incomplete audio`() = runBlocking {
    val manager = AudioDownloadManager(context, db.audioDownloadDao()) { workManager }
    val mock404Client = OkHttpClient.Builder()
      .addInterceptor(Interceptor { chain ->
        Response.Builder()
          .request(chain.request())
          .protocol(Protocol.HTTP_1_1)
          .code(404)
          .message("Not Found")
          .body(ByteArray(0).toResponseBody("text/plain".toMediaType()))
          .build()
      })
      .build()

    val outcome = SurahDownloadWorker.executeSurahDownload(
      context = context,
      dao = db.audioDownloadDao(),
      httpClient = mock404Client,
      reciterId = "rec_husary",
      reciterNameAr = "محمود خليل الحصري",
      surahNumber = 2,
      surahNameAr = "البقرة",
      qualityLabel = "128 kbps",
      remoteUrl = "https://server13.mp3quran.net/husr/002.mp3"
    )

    assertEquals(SurahDownloadWorker.DownloadOutcome.PERMANENT_ERROR, outcome)
    assertEquals(DownloadStatus.FAILED.name, db.audioDownloadDao().getDownload("rec_husary", 2)?.status)
    assertNull(manager.getLocalAudioFileIfComplete("rec_husary", 2))
  }
}
