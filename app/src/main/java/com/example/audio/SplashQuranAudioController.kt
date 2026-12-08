package com.example.audio

import android.content.Context
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

data class SplashReciterCandidate(
  val id: String,
  val nameAr: String,
  val nameEn: String,
  val audioUrl: String,
  val cacheFileName: String
)

data class SplashAudioUiState(
  val isPlaying: Boolean = false,
  val isBuffering: Boolean = false,
  val isFinishedOrSkipped: Boolean = false,
  val activeReciterNameAr: String = "الشيخ ياسر الدوسري",
  val activeReciterNameEn: String = "Sheikh Yasser Al-Dosari"
)

/**
 * Plays an emotional recitation of Surah Ya-Sin (36:12):
 * "إِنَّا نَحْنُ نُحْىِ ٱلْمَوْتَىٰ وَنَكْتُبُ مَا قَدَّمُوا۟ وَءَاثَٰرَهُمْ..."
 * in the voice of Sheikh Yasser Al-Dosari (with fallback reciters & background offline cache)
 * at the Splash screen as Sadaqah Jariyah.
 */
class SplashQuranAudioController(private val appContext: Context) {

  private val _state = MutableStateFlow(SplashAudioUiState())
  val state: StateFlow<SplashAudioUiState> = _state.asStateFlow()

  private var exoPlayer: ExoPlayer? = null
  private var loudnessEnhancer: LoudnessEnhancer? = null
  private var released = false
  private var started = false
  private var muted = false

  fun startIfNeeded(soundEnabled: Boolean) {
    muted = !soundEnabled
    if (started || released) return
    started = true

    if (!soundEnabled || isRobolectricEnvironment()) {
      _state.value = _state.value.copy(
        isPlaying = false,
        isBuffering = false,
        isFinishedOrSkipped = true
      )
      return
    }

    val cached = findFirstCachedCandidate(appContext)
    if (cached != null) {
      val (candidate, file) = cached
      playUri(
        candidate = candidate,
        uri = Uri.fromFile(file),
        fallbackStartIndex = 0,
        isLocalFile = true
      )
    } else {
      tryRemoteCandidate(index = 0)
    }
  }

  fun setMuted(isMuted: Boolean) {
    muted = isMuted
    runCatching {
      exoPlayer?.volume = if (isMuted) 0f else 1.0f
    }
    if (isMuted) {
      _state.value = _state.value.copy(
        isPlaying = false,
        isBuffering = false,
        isFinishedOrSkipped = true
      )
    } else if (!started && !released) {
      startIfNeeded(soundEnabled = true)
    }
  }

  fun release() {
    if (released) return
    released = true
    runCatching { loudnessEnhancer?.release() }
    loudnessEnhancer = null
    runCatching {
      exoPlayer?.stop()
      exoPlayer?.release()
    }
    exoPlayer = null
  }

  private fun tryRemoteCandidate(index: Int) {
    if (released) return
    if (index >= RECITER_CANDIDATES.size) {
      _state.value = _state.value.copy(
        isPlaying = false,
        isBuffering = false,
        isFinishedOrSkipped = true
      )
      return
    }
    val candidate = RECITER_CANDIDATES[index]
    playUri(
      candidate = candidate,
      uri = Uri.parse(candidate.audioUrl),
      fallbackStartIndex = index + 1,
      isLocalFile = false
    )
  }

  private fun playUri(
    candidate: SplashReciterCandidate,
    uri: Uri,
    fallbackStartIndex: Int,
    isLocalFile: Boolean
  ) {
    if (released) return
    releasePlayerOnly()

    _state.value = _state.value.copy(
      isBuffering = !isLocalFile,
      activeReciterNameAr = candidate.nameAr,
      activeReciterNameEn = candidate.nameEn
    )

    runCatching {
      val attrs = AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
        .build()

      val player = ExoPlayer.Builder(appContext)
        .setAudioAttributes(attrs, true)
        .setHandleAudioBecomingNoisy(true)
        .build()

      player.volume = if (muted) 0f else 0.78f
      player.addListener(object : Player.Listener {
        override fun onAudioSessionIdChanged(audioSessionId: Int) {
          attachGentlePresenceBoost(audioSessionId)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
          if (released) return
          when (playbackState) {
            Player.STATE_BUFFERING -> {
              _state.value = _state.value.copy(isBuffering = true)
            }
            Player.STATE_READY -> {
              attachGentlePresenceBoost(player.audioSessionId)
              _state.value = _state.value.copy(
                isBuffering = false,
                isPlaying = !muted && player.playWhenReady
              )
              if (!isLocalFile) {
                cacheCandidateInBackground(appContext, candidate)
              }
            }
            Player.STATE_ENDED -> {
              _state.value = _state.value.copy(
                isPlaying = false,
                isBuffering = false,
                isFinishedOrSkipped = true
              )
            }
            else -> Unit
          }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
          if (released) return
          _state.value = _state.value.copy(isPlaying = isPlaying && !muted)
        }

        override fun onPlayerError(error: PlaybackException) {
          Log.w(TAG, "Splash Quran audio failed (${candidate.id}): ${error.errorCodeName}")
          releasePlayerOnly()
          if (isLocalFile) {
            tryRemoteCandidate(index = 0)
          } else {
            tryRemoteCandidate(index = fallbackStartIndex)
          }
        }
      })

      player.setMediaItem(MediaItem.fromUri(uri))
      player.prepare()
      player.playWhenReady = true
      exoPlayer = player
    }.onFailure { err ->
      Log.w(TAG, "Splash ExoPlayer init failed (${candidate.id}): ${err.message}")
      releasePlayerOnly()
      if (isLocalFile) {
        tryRemoteCandidate(index = 0)
      } else {
        tryRemoteCandidate(index = fallbackStartIndex)
      }
    }
  }

  private fun attachGentlePresenceBoost(audioSessionId: Int) {
    if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) return
    runCatching {
      loudnessEnhancer?.release()
      loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply {
        setTargetGain(120)
        enabled = true
      }
    }
  }

  private fun releasePlayerOnly() {
    runCatching { loudnessEnhancer?.release() }
    loudnessEnhancer = null
    runCatching {
      exoPlayer?.stop()
      exoPlayer?.release()
    }
    exoPlayer = null
  }

  companion object {
    private const val TAG = "SplashQuranAudio"
    private const val DIR_NAME = "splash_audio"
    private const val MIN_VALID_MP3_BYTES = 4_096L

    /**
     * Ordered reciters for Surah Ya-Sin (36:12) led by Sheikh Yasser Al-Dosari:
     * "إِنَّا نَحْنُ نُحْىِ ٱلْمَوْتَىٰ وَنَكْتُبُ مَا قَدَّمُوا۟ وَءَاثَٰرَهُمْ..."
     */
    val RECITER_CANDIDATES = listOf(
      SplashReciterCandidate(
        id = "dosari",
        nameAr = "الشيخ ياسر الدوسري",
        nameEn = "Sheikh Yasser Al-Dosari",
        audioUrl = "https://everyayah.com/data/Yasser_Ad-Dussary_128kbps/036012.mp3",
        cacheFileName = "yasin_036012_dosari.mp3"
      ),
      SplashReciterCandidate(
        id = "qatami",
        nameAr = "الشيخ ناصر القطامي",
        nameEn = "Sheikh Nasser Al-Qatami",
        audioUrl = "https://everyayah.com/data/Nasser_Alqatami_128kbps/036012.mp3",
        cacheFileName = "yasin_036012_qatami.mp3"
      ),
      SplashReciterCandidate(
        id = "minshawi",
        nameAr = "الشيخ محمد صديق المنشاوي",
        nameEn = "Sheikh Mohamed Siddiq Al-Minshawi",
        audioUrl = "https://everyayah.com/data/Minshawy_Mujawwad_192kbps/036012.mp3",
        cacheFileName = "yasin_036012_minshawi.mp3"
      ),
      SplashReciterCandidate(
        id = "afasy",
        nameAr = "الشيخ مشاري راشد العفاسي",
        nameEn = "Sheikh Mishary Rashid Alafasy",
        audioUrl = "https://everyayah.com/data/Alafasy_128kbps/036012.mp3",
        cacheFileName = "yasin_036012_afasy.mp3"
      )
    )

    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val httpClient: OkHttpClient by lazy {
      OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
    }

    fun isRobolectricEnvironment(): Boolean =
      Build.FINGERPRINT.contains("robolectric", ignoreCase = true)

    fun splashAudioDir(context: Context): File =
      File(context.filesDir, DIR_NAME).apply { if (!exists()) mkdirs() }

    fun findFirstCachedCandidate(context: Context): Pair<SplashReciterCandidate, File>? {
      val dir = splashAudioDir(context)
      for (candidate in RECITER_CANDIDATES) {
        val file = File(dir, candidate.cacheFileName)
        if (file.exists() && file.length() > MIN_VALID_MP3_BYTES) {
          return candidate to file
        }
      }
      return null
    }

    fun prefetchDefaultReciter(context: Context) {
      if (isRobolectricEnvironment()) return
      if (findFirstCachedCandidate(context) != null) return
      cacheCandidateInBackground(context, RECITER_CANDIDATES.first())
    }

    private fun cacheCandidateInBackground(context: Context, candidate: SplashReciterCandidate) {
      bgScope.launch {
        runCatching {
          val dir = splashAudioDir(context)
          val dest = File(dir, candidate.cacheFileName)
          if (dest.exists() && dest.length() > MIN_VALID_MP3_BYTES) return@launch
          val tmp = File(dir, "${candidate.cacheFileName}.tmp")
          val req = Request.Builder().url(candidate.audioUrl).build()
          httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@launch
            val body = resp.body ?: return@launch
            tmp.outputStream().use { out ->
              body.byteStream().copyTo(out)
            }
          }
          if (tmp.length() > MIN_VALID_MP3_BYTES) {
            if (dest.exists()) dest.delete()
            tmp.renameTo(dest)
          } else {
            tmp.delete()
          }
        }
      }
    }
  }
}
