package com.example.ui.viewmodel

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.audio.AudioDownloadManager
import com.example.audio.ManagedLoudnessController
import com.example.audio.QuranAudioPlaybackService
import com.example.data.local.DownloadedAudioEntity
import com.example.data.local.MamoDatabase
import com.example.data.local.UserPreferencesStore
import com.example.data.model.AdminAudioTrackItem
import com.example.data.model.AudioQuality
import com.example.data.model.PortionBoundary
import com.example.data.model.RecitationCategory
import com.example.data.model.ReciterProfile
import com.example.data.model.SurahSummary
import com.example.data.model.VerseTiming
import com.example.data.repository.FirestoreRepository
import com.example.data.repository.QuranRepository
import com.google.common.util.concurrent.ListenableFuture
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

enum class AudioRepeatMode(val labelAr: String, val labelEn: String) {
  NONE("بدون تكرار", "Off"),
  SINGLE_SURAH("تكرار السورة", "Repeat Surah"),
  QUEUE("تكرار القائمة", "Repeat Queue"),
  AYAH_LOOP("تكرار الآية الحالية", "Repeat Ayah"),
  AYAH_RANGE_LOOP("تكرار نطاق آيات", "Repeat Ayah Range")
}

data class AudioPlayerUiState(
  val reciters: List<ReciterProfile> = emptyList(),
  val isLoadingReciters: Boolean = true,
  val reciterError: String? = null,
  val selectedCategory: RecitationCategory = RecitationCategory.ALL,
  val selectedQuality: AudioQuality = AudioQuality.HIGH,
  val currentReciter: ReciterProfile? = null,
  val currentSurahNumber: Int = 1,
  val currentSurahNameAr: String = "سُورَةُ ٱلْفَاتِحَةِ",
  val isPlaying: Boolean = false,
  val hasActivePlaybackSession: Boolean = false,
  val currentPositionMs: Long = 0L,
  val durationMs: Long = 0L,
  val playbackSpeed: Float = 1.0f,
  val repeatMode: AudioRepeatMode = AudioRepeatMode.NONE,
  val repeatAyahNumber: Int? = null,
  val repeatRangeStartAyah: Int? = null,
  val repeatRangeEndAyah: Int? = null,
  val activeVerseTimings: List<VerseTiming> = emptyList(),
  val currentHighlightedAyah: Int? = null,
  val sleepTimerRemainingMinutes: Int? = null,
  val storageWarning: String? = null,
  val audioPlaybackError: String? = null,
  val isFullPlayerOpen: Boolean = false,
  val syncWithQuranReader: Boolean = true,
  val highVolumeBoostEnabled: Boolean = true,
  val audioBoostGainMb: Int = 1500,
  val activePortionTitle: String? = null,
  val portionBoundary: PortionBoundary? = null,
  val wifiOnlyDownloads: Boolean = false,
  val activeWorkCount: Int = 0,
  val queuedWorkCount: Int = 0
)

class QuranAudioViewModel(
  private val appContext: Context,
  private val quranRepo: QuranRepository,
  private val firestoreRepo: FirestoreRepository,
  private val downloadManager: AudioDownloadManager,
  private val prefsStore: UserPreferencesStore
) : ViewModel() {

  private val _uiState = MutableStateFlow(AudioPlayerUiState())
  val uiState: StateFlow<AudioPlayerUiState> = _uiState.asStateFlow()

  val downloads: StateFlow<List<DownloadedAudioEntity>> = downloadManager.allDownloads
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  val usedStorageBytes: StateFlow<Long> = downloadManager.storageSummaryBytes
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

  private val _adminTracks = MutableStateFlow<List<AdminAudioTrackItem>>(emptyList())
  val adminTracks: StateFlow<List<AdminAudioTrackItem>> = _adminTracks.asStateFlow()

  private var controllerFuture: ListenableFuture<MediaController>? = null
  private var mediaController: MediaController? = null
  private var controllerDeferred: CompletableDeferred<MediaController?>? = null
  private var positionTickerJob: Job? = null
  private var sleepTimerJob: Job? = null
  private var surahsCache: List<SurahSummary> = emptyList()

  init {
    observeAudioCatalog()
    startPositionPolling()
  }

  private suspend fun getOrConnectController(): MediaController? {
    mediaController?.let { return it }
    controllerDeferred?.let { return it.await() }

    val deferred = CompletableDeferred<MediaController?>()
    controllerDeferred = deferred

    val token = SessionToken(appContext, ComponentName(appContext, QuranAudioPlaybackService::class.java))
    val future = MediaController.Builder(appContext, token).buildAsync()
    controllerFuture = future
    future.addListener({
      val resolved = runCatching {
        val controller = future.get()
        mediaController = controller
        controller.setPlaybackSpeed(_uiState.value.playbackSpeed)
        controller.repeatMode = when (_uiState.value.repeatMode) {
          AudioRepeatMode.NONE -> Player.REPEAT_MODE_OFF
          AudioRepeatMode.SINGLE_SURAH -> Player.REPEAT_MODE_ONE
          AudioRepeatMode.QUEUE -> Player.REPEAT_MODE_ALL
          AudioRepeatMode.AYAH_LOOP, AudioRepeatMode.AYAH_RANGE_LOOP -> Player.REPEAT_MODE_OFF
        }
        controller.addListener(object : Player.Listener {
          override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.value = _uiState.value.copy(
              isPlaying = isPlaying,
              hasActivePlaybackSession = if (isPlaying) true else _uiState.value.hasActivePlaybackSession,
              audioPlaybackError = if (isPlaying) null else _uiState.value.audioPlaybackError
            )
          }

          override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            val online = com.example.util.AdhanAudioPlayer.isNetworkAvailable(appContext)
            val msg = if (!online) {
              "التلاوة المباشرة تتطلب اتصالاً بالإنترنت؛ يمكنك تنزيل السورة للاستماع بدون إنترنت."
            } else {
              "تعذر تشغيل التلاوة حالياً؛ جاري المحاولة أو يمكنك اختيار قارئ آخر."
            }
            _uiState.value = _uiState.value.copy(
              isPlaying = false,
              audioPlaybackError = msg
            )
          }

          override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val id = mediaItem?.mediaId ?: return
            val parts = id.split(":")
            if (parts.size >= 2) {
              val surah = parts[1].toIntOrNull() ?: return
              val perAyahNum = parts.getOrNull(2)?.toIntOrNull()
              val name = surahsCache.firstOrNull { it.number == surah }?.nameAr ?: "سورة $surah"
              _uiState.value = _uiState.value.copy(
                currentSurahNumber = surah,
                currentSurahNameAr = name,
                currentHighlightedAyah = perAyahNum,
                repeatAyahNumber = null
              )
              if (perAyahNum == null) {
                loadVerifiedTimingsForCurrent()
              }
            }
          }
        })
        controller
      }.getOrNull()
      if (resolved == null) {
        controllerDeferred = null
      }
      deferred.complete(resolved)
    }, ContextCompat.getMainExecutor(appContext))

    return deferred.await()
  }

  private fun observeAudioCatalog() {
    viewModelScope.launch(Dispatchers.IO) {
      launch {
        prefsStore.settingsFlow.collect { s ->
          _uiState.value = _uiState.value.copy(
            highVolumeBoostEnabled = s.highVolumeBoostEnabled,
            audioBoostGainMb = s.audioBoostGainMb,
            wifiOnlyDownloads = s.wifiOnlyAudioDownloads
          )
        }
      }
      launch {
        downloadManager.workInfosFlow.collect { infos ->
          val running = infos.count { it.state == androidx.work.WorkInfo.State.RUNNING }
          val queued = infos.count {
            it.state == androidx.work.WorkInfo.State.ENQUEUED ||
              it.state == androidx.work.WorkInfo.State.BLOCKED
          }
          _uiState.value = _uiState.value.copy(
            activeWorkCount = running,
            queuedWorkCount = queued
          )
          downloadManager.refreshStorageSummary()
        }
      }
      launch {
        downloadManager.allDownloads.collect {
          downloadManager.refreshStorageSummary()
        }
      }
      surahsCache = quranRepo.ensureSurahsLoaded().getOrDefault(emptyList())
      val savedPrefs = prefsStore.settingsFlow.first()
      val savedQuality = runCatching { AudioQuality.valueOf(savedPrefs.audioQuality) }
        .getOrDefault(AudioQuality.HIGH)

      if (Firebase.auth.currentUser == null) {
        loadReciters(emptyList(), savedPrefs.lastAudioReciterId, savedPrefs.lastAudioSurah, savedQuality)
        return@launch
      }

      launch {
        firestoreRepo.observeActiveAudioTracks()
          .catch { e -> if (e is CancellationException) throw e }
          .collect { _adminTracks.value = it }
      }

      firestoreRepo.observeActiveReciters()
        .catch { e ->
          if (e is CancellationException) throw e
          loadReciters(emptyList(), savedPrefs.lastAudioReciterId, savedPrefs.lastAudioSurah, savedQuality)
        }
        .collect { adminReciters ->
          loadReciters(adminReciters, savedPrefs.lastAudioReciterId, savedPrefs.lastAudioSurah, savedQuality)
        }
    }
  }

  private suspend fun loadReciters(
    adminReciters: List<com.example.data.model.AdminReciterItem>,
    savedReciterId: String,
    savedSurah: Int,
    savedQuality: AudioQuality
  ) {
    _uiState.value = _uiState.value.copy(isLoadingReciters = true, reciterError = null)
    quranRepo.loadVerifiedReciters(adminReciters)
      .onSuccess { list ->
        val selectedReciter = _uiState.value.currentReciter
          ?: list.firstOrNull { it.id == savedReciterId }
          ?: list.firstOrNull()
        val surahNum = if (_uiState.value.currentSurahNumber > 0) _uiState.value.currentSurahNumber else savedSurah
        val surahName = surahsCache.firstOrNull { it.number == surahNum }?.nameAr ?: "سُورَةُ ٱلْفَاتِحَةِ"
        _uiState.value = _uiState.value.copy(
          reciters = list,
          isLoadingReciters = false,
          currentReciter = selectedReciter,
          selectedQuality = savedQuality,
          currentSurahNumber = surahNum,
          currentSurahNameAr = surahName
        )
        loadVerifiedTimingsForCurrent()
      }
      .onFailure { err ->
        _uiState.value = _uiState.value.copy(
          isLoadingReciters = false,
          reciterError = err.localizedMessage ?: "تعذر تحميل قائمة القراء."
        )
      }
  }

  fun selectCategory(category: RecitationCategory) {
    _uiState.value = _uiState.value.copy(selectedCategory = category)
  }

  fun selectQuality(quality: AudioQuality) {
    _uiState.value = _uiState.value.copy(selectedQuality = quality)
    viewModelScope.launch { prefsStore.updateAudioQuality(quality.name) }
  }

  fun setFullPlayerOpen(open: Boolean) {
    _uiState.value = _uiState.value.copy(isFullPlayerOpen = open)
  }

  fun setSyncWithQuranReader(enabled: Boolean) {
    _uiState.value = _uiState.value.copy(syncWithQuranReader = enabled)
  }

  fun setAudioVolumeBoost(enabled: Boolean, gainMb: Int = _uiState.value.audioBoostGainMb) {
    val clamped = gainMb.coerceIn(0, 2000)
    _uiState.value = _uiState.value.copy(
      highVolumeBoostEnabled = enabled,
      audioBoostGainMb = clamped
    )
    viewModelScope.launch {
      prefsStore.updateAudioBoost(enabled, clamped)
    }
  }

  private fun applySafePlaybackVolumeFloorIfNeeded() {
    if (_uiState.value.highVolumeBoostEnabled) {
      ManagedLoudnessController.ensureMinimumStreamVolume(
        context = appContext,
        streamType = AudioManager.STREAM_MUSIC,
        minFraction = 0.78f
      )
    }
  }

  fun selectReciter(reciter: ReciterProfile, keepCurrentSurahAndAyah: Boolean = true) {
    val currentAyah = _uiState.value.currentHighlightedAyah
    val currentSurah = _uiState.value.currentSurahNumber
    val wasPlaying = _uiState.value.isPlaying
    _uiState.value = _uiState.value.copy(currentReciter = reciter)
    viewModelScope.launch {
      loadVerifiedTimingsForCurrent()
      if (keepCurrentSurahAndAyah && wasPlaying) {
        val targetMs = if (currentAyah != null) {
          _uiState.value.activeVerseTimings.firstOrNull { it.ayahNumber == currentAyah }?.startMs ?: 0L
        } else 0L
        playSurah(reciter, currentSurah, startPositionMs = targetMs, openSurahCallback = null)
      }
    }
  }

  fun playSurah(
    reciter: ReciterProfile? = _uiState.value.currentReciter,
    surahNumber: Int,
    startAyahNumber: Int? = null,
    startPositionMs: Long = 0L,
    openSurahCallback: ((Int) -> Unit)? = null
  ) {
    val targetReciter = reciter ?: _uiState.value.currentReciter ?: _uiState.value.reciters.firstOrNull() ?: return
    val surahName = surahsCache.firstOrNull { it.number == surahNumber }?.nameAr ?: "سورة رقم $surahNumber"
    viewModelScope.launch {
      val controller = getOrConnectController() ?: return@launch
      val localFile = downloadManager.getLocalAudioFileIfComplete(targetReciter.id, surahNumber)
      if (localFile == null && !com.example.util.AdhanAudioPlayer.isNetworkAvailable(appContext)) {
        _uiState.value = _uiState.value.copy(
          isPlaying = false,
          audioPlaybackError = "هذه التلاوة تتطلب اتصالاً بالإنترنت ما لم يتم تنزيل السورة مسبقاً؛ باقي أقسام المصحف والتطبيق تعمل بدون إنترنت."
        )
        return@launch
      }

      _uiState.value = _uiState.value.copy(
        currentReciter = targetReciter,
        currentSurahNumber = surahNumber,
        currentSurahNameAr = surahName,
        hasActivePlaybackSession = true,
        repeatAyahNumber = null,
        audioPlaybackError = null,
        activePortionTitle = null,
        portionBoundary = null
      )

      val timings = quranRepo.getVerifiedVerseTimings(targetReciter.quranComReciterId, surahNumber)
      _uiState.value = _uiState.value.copy(activeVerseTimings = timings)

      val resolvedStartMs = if (startAyahNumber != null) {
        timings.firstOrNull { it.ayahNumber == startAyahNumber }?.startMs ?: startPositionMs
      } else {
        startPositionMs
      }

      val item = buildMediaItem(targetReciter, surahNumber, surahName)
      applySafePlaybackVolumeFloorIfNeeded()
      controller.volume = 1.0f
      controller.repeatMode = Player.REPEAT_MODE_OFF
      controller.setMediaItem(item, resolvedStartMs)
      controller.prepare()
      controller.play()

      prefsStore.updateLastAudioPosition(targetReciter.id, surahNumber, resolvedStartMs)
      if (Firebase.auth.currentUser != null) {
        firestoreRepo.updateUserPreferences(
          lastAudioReciterId = targetReciter.id,
          lastAudioSurah = surahNumber,
          lastAudioPositionMs = resolvedStartMs
        )
      }

      if (_uiState.value.syncWithQuranReader) {
        openSurahCallback?.invoke(surahNumber)
      }
    }
  }

  /**
   * Plays ONLY the selected Ayah range [startAyah..endAyah] inside [surahNumber] with [reciter],
   * and strictly stops at [endAyah] (or loops only within [startAyah..endAyah] when [repeatPortion] is true).
   */
  fun playSelectedPortion(
    reciter: ReciterProfile? = _uiState.value.currentReciter,
    surahNumber: Int,
    startAyah: Int,
    endAyah: Int,
    portionTitleAr: String? = null,
    repeatPortion: Boolean = false
  ) {
    val targetReciter = reciter ?: _uiState.value.currentReciter ?: _uiState.value.reciters.firstOrNull() ?: return
    val lo = minOf(startAyah, endAyah).coerceAtLeast(1)
    val hi = maxOf(startAyah, endAyah).coerceAtLeast(lo)
    val surahName = surahsCache.firstOrNull { it.number == surahNumber }?.nameAr ?: "سورة $surahNumber"
    val label = portionTitleAr ?: if (lo == hi) {
      "$surahName • الآية $lo فقط"
    } else {
      "$surahName • الآيات $lo - $hi فقط"
    }

    viewModelScope.launch {
      val controller = getOrConnectController() ?: return@launch
      val localFile = downloadManager.getLocalAudioFileIfComplete(targetReciter.id, surahNumber)
      val isOnline = com.example.util.AdhanAudioPlayer.isNetworkAvailable(appContext)
      val timings = quranRepo.getVerifiedVerseTimings(targetReciter.quranComReciterId, surahNumber)
      val startT = timings.firstOrNull { it.ayahNumber == lo }
      val endT = timings.firstOrNull { it.ayahNumber == hi }

      applySafePlaybackVolumeFloorIfNeeded()
      controller.volume = 1.0f

      // Prefer exact offline clipped local file if downloaded + cached timings exist
      if (localFile != null && startT != null && endT != null && endT.endMs > startT.startMs) {
        val clippedItem = buildClippedSurahItem(targetReciter, surahNumber, surahName, Uri.fromFile(localFile), startT.startMs, endT.endMs)
        val boundary = PortionBoundary(
          surahNumber = surahNumber,
          startAyah = lo,
          endAyah = hi,
          startMs = startT.startMs,
          endMs = endT.endMs,
          titleAr = label,
          repeatPortion = repeatPortion,
          isPerAyahPlaylist = false
        )
        _uiState.value = _uiState.value.copy(
          currentReciter = targetReciter,
          currentSurahNumber = surahNumber,
          currentSurahNameAr = surahName,
          hasActivePlaybackSession = true,
          activeVerseTimings = timings,
          currentHighlightedAyah = lo,
          repeatAyahNumber = null,
          repeatRangeStartAyah = if (repeatPortion) lo else null,
          repeatRangeEndAyah = if (repeatPortion) hi else null,
          repeatMode = if (repeatPortion) AudioRepeatMode.AYAH_RANGE_LOOP else AudioRepeatMode.NONE,
          activePortionTitle = label,
          portionBoundary = boundary,
          audioPlaybackError = null
        )
        controller.repeatMode = if (repeatPortion) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        controller.setMediaItem(clippedItem)
        controller.prepare()
        controller.play()
        return@launch
      }

      if (!isOnline) {
        _uiState.value = _uiState.value.copy(
          isPlaying = false,
          audioPlaybackError = "تشغيل هذا الجزء المحدد يتطلب اتصالاً بالإنترنت أو تحميل السورة مع التوقيتات مسبقاً."
        )
        return@launch
      }

      // Online per-ayah EveryAyah playlist strictly isolates [lo..hi] for any supported reciter
      val ayahItems = (lo..hi).mapNotNull { aNum ->
        val url = quranRepo.buildAyahMp3Url(targetReciter, surahNumber, aNum) ?: return@mapNotNull null
        buildPerAyahMediaItem(targetReciter, surahNumber, surahName, aNum, url)
      }
      if (ayahItems.size == (hi - lo + 1)) {
        val boundary = PortionBoundary(
          surahNumber = surahNumber,
          startAyah = lo,
          endAyah = hi,
          startMs = 0L,
          endMs = Long.MAX_VALUE,
          titleAr = label,
          repeatPortion = repeatPortion,
          isPerAyahPlaylist = true
        )
        _uiState.value = _uiState.value.copy(
          currentReciter = targetReciter,
          currentSurahNumber = surahNumber,
          currentSurahNameAr = surahName,
          hasActivePlaybackSession = true,
          activeVerseTimings = emptyList(),
          currentHighlightedAyah = lo,
          repeatAyahNumber = null,
          repeatRangeStartAyah = if (repeatPortion) lo else null,
          repeatRangeEndAyah = if (repeatPortion) hi else null,
          repeatMode = if (repeatPortion) AudioRepeatMode.AYAH_RANGE_LOOP else AudioRepeatMode.NONE,
          activePortionTitle = label,
          portionBoundary = boundary,
          audioPlaybackError = null
        )
        controller.repeatMode = if (repeatPortion) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
        controller.setMediaItems(ayahItems, 0, 0L)
        controller.prepare()
        controller.play()
        return@launch
      }

      // Fallback for reciters with Quran.com timings (e.g. if no EveryAyah mirror)
      if (startT != null && endT != null && endT.endMs > startT.startMs) {
        val uri = Uri.parse(quranRepo.buildSurahMp3Url(targetReciter, surahNumber))
        val clippedItem = buildClippedSurahItem(targetReciter, surahNumber, surahName, uri, startT.startMs, endT.endMs)
        val boundary = PortionBoundary(
          surahNumber = surahNumber,
          startAyah = lo,
          endAyah = hi,
          startMs = startT.startMs,
          endMs = endT.endMs,
          titleAr = label,
          repeatPortion = repeatPortion,
          isPerAyahPlaylist = false
        )
        _uiState.value = _uiState.value.copy(
          currentReciter = targetReciter,
          currentSurahNumber = surahNumber,
          currentSurahNameAr = surahName,
          hasActivePlaybackSession = true,
          activeVerseTimings = timings,
          currentHighlightedAyah = lo,
          repeatAyahNumber = null,
          repeatRangeStartAyah = if (repeatPortion) lo else null,
          repeatRangeEndAyah = if (repeatPortion) hi else null,
          repeatMode = if (repeatPortion) AudioRepeatMode.AYAH_RANGE_LOOP else AudioRepeatMode.NONE,
          activePortionTitle = label,
          portionBoundary = boundary,
          audioPlaybackError = null
        )
        controller.repeatMode = if (repeatPortion) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        controller.setMediaItem(clippedItem)
        controller.prepare()
        controller.play()
        return@launch
      }

      _uiState.value = _uiState.value.copy(
        isPlaying = false,
        audioPlaybackError = "تعذر عزل النطاق المحدد لهذا القارئ؛ جرّب قارئاً آخر كالعفاسي أو عبد الباسط أو المنشاوي."
      )
    }
  }

  /**
   * Automatically resolves the active or canonical Mujawwad reciter (e.g. Abdul Basit Mujawwad or
   * Al-Minshawi Mujawwad) and recites ONLY the tapped Ayah cleanly, stopping at its end.
   */
  fun playSingleAyahMujawwad(
    surahNumber: Int,
    ayahNumber: Int,
    repeatAyah: Boolean = false
  ) {
    val state = _uiState.value
    val mujawwadReciter = resolveMujawwadReciter(state.reciters, state.currentReciter) ?: return
    playSelectedPortion(
      reciter = mujawwadReciter,
      surahNumber = surahNumber,
      startAyah = ayahNumber,
      endAyah = ayahNumber,
      repeatPortion = repeatAyah
    )
  }

  /**
   * Plays ONLY the verses belonging to the given Mushaf page (1..604) and stops cleanly at page end.
   */
  fun playPageOnly(
    reciter: ReciterProfile? = _uiState.value.currentReciter,
    pageNumber: Int,
    repeatPortion: Boolean = false
  ) {
    val targetReciter = reciter ?: _uiState.value.currentReciter ?: _uiState.value.reciters.firstOrNull() ?: return
    viewModelScope.launch {
      val segments = quranRepo.getPageSurahSegments(pageNumber)
      if (segments.isEmpty()) return@launch
      playSegmentListOnly(
        targetReciter = targetReciter,
        segments = segments,
        portionLabel = "الصفحة $pageNumber فقط",
        repeatPortion = repeatPortion
      )
    }
  }

  /**
   * Plays ONLY the verses belonging to the selected Juz (1..30) and stops cleanly at the Juz boundary.
   */
  fun playJuzOnly(
    reciter: ReciterProfile? = _uiState.value.currentReciter,
    juzNumber: Int,
    repeatPortion: Boolean = false
  ) {
    val targetReciter = reciter ?: _uiState.value.currentReciter ?: _uiState.value.reciters.firstOrNull() ?: return
    viewModelScope.launch {
      val segments = quranRepo.getJuzSurahSegments(juzNumber)
      if (segments.isEmpty()) return@launch
      playSegmentListOnly(
        targetReciter = targetReciter,
        segments = segments,
        portionLabel = "الجزء $juzNumber فقط",
        repeatPortion = repeatPortion
      )
    }
  }

  private suspend fun playSegmentListOnly(
    targetReciter: ReciterProfile,
    segments: List<Triple<Int, Int, Int>>,
    portionLabel: String,
    repeatPortion: Boolean
  ) {
    val controller = getOrConnectController() ?: return
    val isOnline = com.example.util.AdhanAudioPlayer.isNetworkAvailable(appContext)
    val builtItems = mutableListOf<MediaItem>()

    for ((sNum, sStart, sEnd) in segments) {
      val sInfo = surahsCache.firstOrNull { it.number == sNum }
      val sName = sInfo?.nameAr ?: "سورة $sNum"
      val totalInSurah = sInfo?.ayahCount ?: Int.MAX_VALUE
      val isFullSurah = (sStart == 1 && sEnd >= totalInSurah)
      val localFile = downloadManager.getLocalAudioFileIfComplete(targetReciter.id, sNum)

      if (isFullSurah && (localFile != null || isOnline)) {
        builtItems.add(buildMediaItem(targetReciter, sNum, sName))
        continue
      }

      if (localFile != null) {
        val timings = quranRepo.getVerifiedVerseTimings(targetReciter.quranComReciterId, sNum)
        val startT = timings.firstOrNull { it.ayahNumber == sStart }
        val endT = timings.firstOrNull { it.ayahNumber == sEnd }
        if (startT != null && endT != null && endT.endMs > startT.startMs) {
          builtItems.add(buildClippedSurahItem(targetReciter, sNum, sName, Uri.fromFile(localFile), startT.startMs, endT.endMs))
          continue
        }
      }

      if (!isOnline) {
        _uiState.value = _uiState.value.copy(
          isPlaying = false,
          audioPlaybackError = "تشغيل $portionLabel دون إنترنت يتطلب تحميل سُوَر هذا الجزء مسبقاً."
        )
        return
      }

      if (targetReciter.everyAyahFolder != null) {
        for (aNum in sStart..sEnd) {
          val url = quranRepo.buildAyahMp3Url(targetReciter, sNum, aNum)
          if (url != null) {
            builtItems.add(buildPerAyahMediaItem(targetReciter, sNum, sName, aNum, url))
          }
        }
      } else {
        val timings = quranRepo.getVerifiedVerseTimings(targetReciter.quranComReciterId, sNum)
        val startT = timings.firstOrNull { it.ayahNumber == sStart }
        val endT = timings.firstOrNull { it.ayahNumber == sEnd }
        if (startT != null && endT != null && endT.endMs > startT.startMs) {
          builtItems.add(buildClippedSurahItem(targetReciter, sNum, sName, Uri.parse(quranRepo.buildSurahMp3Url(targetReciter, sNum)), startT.startMs, endT.endMs))
        }
      }
    }

    if (builtItems.isEmpty()) {
      _uiState.value = _uiState.value.copy(
        isPlaying = false,
        audioPlaybackError = "تعذر تجهيز تلاوة $portionLabel لهذا القارئ."
      )
      return
    }

    val firstSeg = segments.first()
    val firstSurahName = surahsCache.firstOrNull { it.number == firstSeg.first }?.nameAr ?: "سورة ${firstSeg.first}"
    controller.volume = 1.0f
    controller.repeatMode = if (repeatPortion) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF

    _uiState.value = _uiState.value.copy(
      currentReciter = targetReciter,
      currentSurahNumber = firstSeg.first,
      currentSurahNameAr = firstSurahName,
      hasActivePlaybackSession = true,
      currentHighlightedAyah = firstSeg.second,
      repeatAyahNumber = null,
      repeatRangeStartAyah = null,
      repeatRangeEndAyah = null,
      repeatMode = if (repeatPortion) AudioRepeatMode.QUEUE else AudioRepeatMode.NONE,
      activePortionTitle = portionLabel,
      portionBoundary = PortionBoundary(
        surahNumber = firstSeg.first,
        startAyah = firstSeg.second,
        endAyah = segments.last().third,
        titleAr = portionLabel,
        repeatPortion = repeatPortion,
        isPerAyahPlaylist = true
      ),
      audioPlaybackError = null
    )
    applySafePlaybackVolumeFloorIfNeeded()
    controller.setMediaItems(builtItems, 0, 0L)
    controller.prepare()
    controller.play()
  }

  fun clearAudioPlaybackError() {
    _uiState.value = _uiState.value.copy(audioPlaybackError = null)
  }

  fun playQueueFromSurah(reciter: ReciterProfile, startSurah: Int) {
    viewModelScope.launch {
      val controller = getOrConnectController() ?: return@launch
      val items = (startSurah..114).filter { it in reciter.availableSurahs }.map { sNum ->
        val name = surahsCache.firstOrNull { it.number == sNum }?.nameAr ?: "سورة $sNum"
        buildMediaItem(reciter, sNum, name)
      }
      if (items.isEmpty()) return@launch
      _uiState.value = _uiState.value.copy(
        currentReciter = reciter,
        currentSurahNumber = startSurah,
        currentSurahNameAr = surahsCache.firstOrNull { it.number == startSurah }?.nameAr ?: "سورة $startSurah",
        hasActivePlaybackSession = true
      )
      applySafePlaybackVolumeFloorIfNeeded()
      controller.volume = 1.0f
      controller.setMediaItems(items, 0, 0L)
      controller.prepare()
      controller.play()
      loadVerifiedTimingsForCurrent()
    }
  }

  fun enqueueSurah(reciter: ReciterProfile, surahNumber: Int) {
    viewModelScope.launch {
      val controller = getOrConnectController() ?: return@launch
      val name = surahsCache.firstOrNull { it.number == surahNumber }?.nameAr ?: "سورة $surahNumber"
      controller.addMediaItem(buildMediaItem(reciter, surahNumber, name))
      if (controller.playbackState == Player.STATE_IDLE) {
        controller.prepare()
      }
    }
  }

  private suspend fun buildMediaItem(reciter: ReciterProfile, surahNumber: Int, surahName: String): MediaItem {
    val localFile = downloadManager.getLocalAudioFileIfComplete(reciter.id, surahNumber)
    val adminOverride = _adminTracks.value.firstOrNull {
      it.reciterId == reciter.id &&
        it.surahNumber == surahNumber &&
        it.isActive &&
        it.qualityLabel.contains(_uiState.value.selectedQuality.bitrateLabel.substringBefore(" "))
    } ?: _adminTracks.value.firstOrNull {
      it.reciterId == reciter.id && it.surahNumber == surahNumber && it.isActive
    }

    val uri = when {
      localFile != null -> Uri.fromFile(localFile)
      adminOverride != null -> Uri.parse(adminOverride.audioUrl)
      else -> Uri.parse(quranRepo.buildSurahMp3Url(reciter, surahNumber))
    }

    val metadataBuilder = MediaMetadata.Builder()
      .setTitle(surahName)
      .setArtist(reciter.nameAr)
      .setAlbumTitle(reciter.riwayah)
    if (!reciter.imageUrl.isNullOrBlank()) {
      metadataBuilder.setArtworkUri(Uri.parse(reciter.imageUrl))
    }

    return MediaItem.Builder()
      .setMediaId("${reciter.id}:$surahNumber")
      .setUri(uri)
      .setMediaMetadata(metadataBuilder.build())
      .build()
  }

  private fun buildClippedSurahItem(
    reciter: ReciterProfile,
    surahNumber: Int,
    surahName: String,
    uri: Uri,
    startMs: Long,
    endMs: Long
  ): MediaItem {
    val metadata = MediaMetadata.Builder()
      .setTitle(surahName)
      .setArtist(reciter.nameAr)
      .setAlbumTitle(reciter.riwayah)
      .build()
    return MediaItem.Builder()
      .setMediaId("${reciter.id}:$surahNumber")
      .setUri(uri)
      .setClippingConfiguration(
        MediaItem.ClippingConfiguration.Builder()
          .setStartPositionMs(startMs.coerceAtLeast(0L))
          .setEndPositionMs(endMs.coerceAtLeast(startMs + 200L))
          .build()
      )
      .setMediaMetadata(metadata)
      .build()
  }

  private fun buildPerAyahMediaItem(
    reciter: ReciterProfile,
    surahNumber: Int,
    surahName: String,
    ayahNumber: Int,
    url: String
  ): MediaItem {
    val metadata = MediaMetadata.Builder()
      .setTitle("$surahName • آية $ayahNumber")
      .setArtist(reciter.nameAr)
      .setAlbumTitle(reciter.riwayah)
      .build()
    return MediaItem.Builder()
      .setMediaId("${reciter.id}:$surahNumber:$ayahNumber")
      .setUri(Uri.parse(url))
      .setMediaMetadata(metadata)
      .build()
  }

  fun togglePlayPause() {
    val controller = mediaController
    if (controller == null || controller.mediaItemCount == 0) {
      val reciter = _uiState.value.currentReciter ?: _uiState.value.reciters.firstOrNull() ?: return
      playSurah(reciter, _uiState.value.currentSurahNumber)
      return
    }
    if (controller.isPlaying) {
      controller.pause()
    } else {
      controller.volume = 1.0f
      controller.play()
      _uiState.value = _uiState.value.copy(hasActivePlaybackSession = true)
    }
  }

  fun pauseForVoiceAssistant() {
    runCatching {
      val controller = mediaController
      if (controller != null && controller.isPlaying) {
        controller.pause()
      }
    }
  }

  fun stopPlayback() {
    sleepTimerJob?.cancel()
    runCatching {
      mediaController?.let { controller ->
        controller.stop()
        controller.clearMediaItems()
      }
    }
    _uiState.value = _uiState.value.copy(
      isPlaying = false,
      hasActivePlaybackSession = false,
      isFullPlayerOpen = false,
      currentPositionMs = 0L,
      durationMs = 0L,
      currentHighlightedAyah = null,
      activePortionTitle = null,
      portionBoundary = null,
      audioPlaybackError = null,
      sleepTimerRemainingMinutes = null,
      repeatAyahNumber = null,
      repeatRangeStartAyah = null,
      repeatRangeEndAyah = null,
      repeatMode = AudioRepeatMode.NONE
    )
  }

  fun seekTo(positionMs: Long) {
    mediaController?.seekTo(positionMs.coerceAtLeast(0L))
  }

  fun seekToAyah(ayahNumber: Int) {
    val timing = _uiState.value.activeVerseTimings.firstOrNull { it.ayahNumber == ayahNumber } ?: return
    mediaController?.seekTo(timing.startMs)
    if (mediaController?.isPlaying != true) {
      mediaController?.play()
    }
  }

  fun toggleRepeatSingleAyah(ayahNumber: Int) {
    val current = _uiState.value.repeatAyahNumber
    if (current == ayahNumber) {
      _uiState.value = _uiState.value.copy(
        repeatAyahNumber = null,
        repeatRangeStartAyah = null,
        repeatRangeEndAyah = null,
        repeatMode = AudioRepeatMode.NONE
      )
    } else {
      val timing = _uiState.value.activeVerseTimings.firstOrNull { it.ayahNumber == ayahNumber }
      if (timing != null) {
        _uiState.value = _uiState.value.copy(
          repeatAyahNumber = ayahNumber,
          repeatRangeStartAyah = null,
          repeatRangeEndAyah = null,
          repeatMode = AudioRepeatMode.AYAH_LOOP
        )
        mediaController?.seekTo(timing.startMs)
        if (mediaController?.isPlaying != true) mediaController?.play()
      }
    }
  }

  fun setAyahRangeLoop(startAyah: Int?, endAyah: Int?) {
    if (startAyah == null || endAyah == null) {
      _uiState.value = _uiState.value.copy(
        repeatRangeStartAyah = null,
        repeatRangeEndAyah = null,
        repeatMode = AudioRepeatMode.NONE
      )
      return
    }
    val lo = minOf(startAyah, endAyah)
    val hi = maxOf(startAyah, endAyah)
    val startTiming = _uiState.value.activeVerseTimings.firstOrNull { it.ayahNumber == lo } ?: return
    _uiState.value = _uiState.value.copy(
      repeatAyahNumber = null,
      repeatRangeStartAyah = lo,
      repeatRangeEndAyah = hi,
      repeatMode = AudioRepeatMode.AYAH_RANGE_LOOP
    )
    mediaController?.seekTo(startTiming.startMs)
    if (mediaController?.isPlaying != true) mediaController?.play()
  }

  fun skipNextSurah() {
    val controller = mediaController
    if (controller != null && controller.hasNextMediaItem()) {
      controller.seekToNextMediaItem()
    } else {
      val next = (_uiState.value.currentSurahNumber + 1).coerceAtMost(114)
      val reciter = _uiState.value.currentReciter ?: return
      playSurah(reciter, next)
    }
  }

  fun skipPreviousSurah() {
    val controller = mediaController
    if (controller != null && controller.hasPreviousMediaItem()) {
      controller.seekToPreviousMediaItem()
    } else {
      val prev = (_uiState.value.currentSurahNumber - 1).coerceAtLeast(1)
      val reciter = _uiState.value.currentReciter ?: return
      playSurah(reciter, prev)
    }
  }

  fun setPlaybackSpeed(speed: Float) {
    val clamped = speed.coerceIn(0.5f, 2.0f)
    mediaController?.setPlaybackSpeed(clamped)
    _uiState.value = _uiState.value.copy(playbackSpeed = clamped)
  }

  fun cycleRepeatMode() {
    val next = when (_uiState.value.repeatMode) {
      AudioRepeatMode.NONE -> AudioRepeatMode.SINGLE_SURAH
      AudioRepeatMode.SINGLE_SURAH -> AudioRepeatMode.QUEUE
      AudioRepeatMode.QUEUE -> AudioRepeatMode.NONE
      AudioRepeatMode.AYAH_LOOP, AudioRepeatMode.AYAH_RANGE_LOOP -> AudioRepeatMode.NONE
    }
    mediaController?.repeatMode = when (next) {
      AudioRepeatMode.NONE -> Player.REPEAT_MODE_OFF
      AudioRepeatMode.SINGLE_SURAH -> Player.REPEAT_MODE_ONE
      AudioRepeatMode.QUEUE -> Player.REPEAT_MODE_ALL
      AudioRepeatMode.AYAH_LOOP, AudioRepeatMode.AYAH_RANGE_LOOP -> Player.REPEAT_MODE_OFF
    }
    _uiState.value = _uiState.value.copy(
      repeatMode = next,
      repeatAyahNumber = if (next != AudioRepeatMode.AYAH_LOOP) null else _uiState.value.repeatAyahNumber,
      repeatRangeStartAyah = if (next != AudioRepeatMode.AYAH_RANGE_LOOP) null else _uiState.value.repeatRangeStartAyah,
      repeatRangeEndAyah = if (next != AudioRepeatMode.AYAH_RANGE_LOOP) null else _uiState.value.repeatRangeEndAyah
    )
  }

  fun setSleepTimerMinutes(minutes: Int?) {
    sleepTimerJob?.cancel()
    if (minutes == null || minutes <= 0) {
      _uiState.value = _uiState.value.copy(sleepTimerRemainingMinutes = null)
      return
    }
    _uiState.value = _uiState.value.copy(sleepTimerRemainingMinutes = minutes)
    sleepTimerJob = viewModelScope.launch {
      var remaining = minutes
      while (remaining > 0 && isActive) {
        delay(60_000L)
        remaining -= 1
        _uiState.value = _uiState.value.copy(sleepTimerRemainingMinutes = remaining.takeIf { it > 0 })
      }
      if (isActive) {
        mediaController?.pause()
      }
    }
  }

  fun downloadSurah(reciter: ReciterProfile, surahNumber: Int) {
    val surahName = surahsCache.firstOrNull { it.number == surahNumber }?.nameAr ?: "سورة $surahNumber"
    val remoteUrl = quranRepo.buildSurahMp3Url(reciter, surahNumber)
    downloadManager.startOrResumeDownload(
      reciterId = reciter.id,
      reciterNameAr = reciter.nameAr,
      surahNumber = surahNumber,
      surahNameAr = surahName,
      qualityLabel = _uiState.value.selectedQuality.bitrateLabel,
      remoteUrl = remoteUrl,
      quranComReciterId = reciter.quranComReciterId,
      wifiOnly = _uiState.value.wifiOnlyDownloads
    )
  }

  fun downloadCurrentSurah() {
    val reciter = _uiState.value.currentReciter ?: return
    val surah = _uiState.value.currentSurahNumber.coerceIn(1, 114)
    downloadSurah(reciter, surah)
  }

  fun pauseCurrentDownload() {
    val reciterId = _uiState.value.currentReciter?.id ?: return
    val surah = _uiState.value.currentSurahNumber.coerceIn(1, 114)
    pauseDownload(reciterId, surah)
  }

  fun downloadMultipleSurahs(reciter: ReciterProfile, surahNumbers: List<Int>) {
    val batch = surahNumbers
      .filter { it in reciter.availableSurahs }
      .map { sNum ->
        val surahName = surahsCache.firstOrNull { it.number == sNum }?.nameAr ?: "سورة $sNum"
        val remoteUrl = quranRepo.buildSurahMp3Url(reciter, sNum)
        Triple(sNum, surahName, remoteUrl)
      }
    downloadManager.startBatchDownload(
      reciterId = reciter.id,
      reciterNameAr = reciter.nameAr,
      surahItems = batch,
      qualityLabel = _uiState.value.selectedQuality.bitrateLabel,
      quranComReciterId = reciter.quranComReciterId,
      wifiOnly = _uiState.value.wifiOnlyDownloads
    )
  }

  fun downloadFullMushaf(reciter: ReciterProfile) {
    if (!downloadManager.hasEnoughSpaceForFullMushaf()) {
      _uiState.value = _uiState.value.copy(
        storageWarning = "تحذير المساحة: يتطلب تنزيل المصحف الكامل 1.5 جيجابايت متاحة على الأقل."
      )
      return
    }
    _uiState.value = _uiState.value.copy(storageWarning = null)
    downloadMultipleSurahs(reciter, (1..114).toList())
  }

  fun clearStorageWarning() {
    _uiState.value = _uiState.value.copy(storageWarning = null)
  }

  fun pauseDownload(reciterId: String, surahNumber: Int) =
    downloadManager.pauseDownload(reciterId, surahNumber)

  fun pauseAllDownloads() =
    downloadManager.pauseAllDownloads()

  fun resumeAllPausedDownloads() =
    downloadManager.resumeAllPausedDownloads(wifiOnly = _uiState.value.wifiOnlyDownloads)

  fun setWifiOnlyDownloads(enabled: Boolean) {
    _uiState.value = _uiState.value.copy(wifiOnlyDownloads = enabled)
    viewModelScope.launch {
      prefsStore.updateWifiOnlyDownloads(enabled)
    }
  }

  fun deleteDownload(reciterId: String, surahNumber: Int) =
    downloadManager.deleteDownload(reciterId, surahNumber)

  fun availableStorageMb(): Long = downloadManager.availableStorageBytes() / (1024L * 1024L)

  private fun loadVerifiedTimingsForCurrent() {
    val reciter = _uiState.value.currentReciter ?: return
    val surah = _uiState.value.currentSurahNumber
    viewModelScope.launch {
      val timings = quranRepo.getVerifiedVerseTimings(reciter.quranComReciterId, surah)
      _uiState.value = _uiState.value.copy(activeVerseTimings = timings)
    }
  }

  private fun startPositionPolling() {
    positionTickerJob?.cancel()
    positionTickerJob = viewModelScope.launch {
      while (isActive) {
        val controller = mediaController
        if (controller != null) {
          val pos = controller.currentPosition.coerceAtLeast(0L)
          val dur = controller.duration.coerceAtLeast(0L)
          val timings = _uiState.value.activeVerseTimings
          val activeAyah = if (timings.isNotEmpty()) {
            timings.firstOrNull { pos in it.startMs..it.endMs }?.ayahNumber
          } else null

          // Single Ayah or Ayah-Range repeat guard + Strict Portion boundary enforcement
          val st = _uiState.value
          val boundary = st.portionBoundary
          if (controller.isPlaying && boundary != null && !boundary.isPerAyahPlaylist) {
            val action = resolvePortionBoundaryAction(pos, boundary)
            if (action == PortionBoundaryAction.STOP_AND_RESET) {
              controller.pause()
              controller.seekTo(boundary.startMs)
            } else if (action == PortionBoundaryAction.LOOP_TO_START) {
              controller.seekTo(boundary.startMs)
            }
          } else if (controller.isPlaying && timings.isNotEmpty()) {
            val seekTarget = resolveLoopSeekTargetMs(
              positionMs = pos,
              timings = timings,
              singleLoopAyah = st.repeatAyahNumber,
              rangeStartAyah = st.repeatRangeStartAyah,
              rangeEndAyah = st.repeatRangeEndAyah
            )
            if (seekTarget != null) {
              controller.seekTo(seekTarget)
            }
          }

          if (_uiState.value.currentPositionMs != pos ||
            _uiState.value.durationMs != dur ||
            (activeAyah != null && _uiState.value.currentHighlightedAyah != activeAyah)
          ) {
            _uiState.value = _uiState.value.copy(
              currentPositionMs = pos,
              durationMs = dur,
              currentHighlightedAyah = activeAyah ?: _uiState.value.currentHighlightedAyah
            )
          }
        }
        delay(250L)
      }
    }
  }

  override fun onCleared() {
    positionTickerJob?.cancel()
    sleepTimerJob?.cancel()
    controllerDeferred?.complete(null)
    controllerDeferred = null
    controllerFuture?.let { MediaController.releaseFuture(it) }
    super.onCleared()
  }

  enum class PortionBoundaryAction {
    CONTINUE,
    STOP_AND_RESET,
    LOOP_TO_START
  }

  companion object {
    fun resolveMujawwadReciter(
      reciters: List<ReciterProfile>,
      currentReciter: ReciterProfile?
    ): ReciterProfile? {
      if (currentReciter?.category == RecitationCategory.MUJAWWAD) return currentReciter
      return reciters.firstOrNull { it.id == "rec_basit" }
        ?: reciters.firstOrNull { it.category == RecitationCategory.MUJAWWAD }
        ?: currentReciter
        ?: reciters.firstOrNull()
    }

    fun findHighlightedAyah(positionMs: Long, timings: List<VerseTiming>): Int? =
      timings.firstOrNull { positionMs in it.startMs..it.endMs }?.ayahNumber

    fun resolvePortionBoundaryAction(positionMs: Long, boundary: PortionBoundary): PortionBoundaryAction {
      if (boundary.isPerAyahPlaylist || boundary.endMs == Long.MAX_VALUE) return PortionBoundaryAction.CONTINUE
      if (positionMs >= boundary.endMs) {
        return if (boundary.repeatPortion) PortionBoundaryAction.LOOP_TO_START else PortionBoundaryAction.STOP_AND_RESET
      }
      return PortionBoundaryAction.CONTINUE
    }

    fun resolveLoopSeekTargetMs(
      positionMs: Long,
      timings: List<VerseTiming>,
      singleLoopAyah: Int?,
      rangeStartAyah: Int?,
      rangeEndAyah: Int?
    ): Long? {
      if (timings.isEmpty()) return null
      if (singleLoopAyah != null) {
        val target = timings.firstOrNull { it.ayahNumber == singleLoopAyah }
        if (target != null && positionMs >= target.endMs) return target.startMs
      }
      if (rangeStartAyah != null && rangeEndAyah != null) {
        val lo = minOf(rangeStartAyah, rangeEndAyah)
        val hi = maxOf(rangeStartAyah, rangeEndAyah)
        val startT = timings.firstOrNull { it.ayahNumber == lo }
        val endT = timings.firstOrNull { it.ayahNumber == hi }
        if (startT != null && endT != null && positionMs >= endT.endMs) {
          return startT.startMs
        }
      }
      return null
    }
  }

  class Factory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      val appCtx = context.applicationContext
      val db = MamoDatabase.getInstance(appCtx)
      return QuranAudioViewModel(
        appContext = appCtx,
        quranRepo = QuranRepository(db.quranCacheDao(), appCtx),
        firestoreRepo = FirestoreRepository(appCtx),
        downloadManager = AudioDownloadManager(appCtx, db.audioDownloadDao()),
        prefsStore = UserPreferencesStore(appCtx)
      ) as T
    }
  }
}
