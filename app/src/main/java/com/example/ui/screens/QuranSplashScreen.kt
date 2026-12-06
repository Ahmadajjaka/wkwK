package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.SplashQuranAudioController
import com.example.ui.theme.QuranSplashBookmarkCrimson
import com.example.ui.theme.QuranSplashDoorInner
import com.example.ui.theme.QuranSplashEmerald
import com.example.ui.theme.QuranSplashEmeraldDark
import com.example.ui.theme.QuranSplashGold
import com.example.ui.theme.QuranSplashGoldDeep
import com.example.ui.theme.QuranSplashGoldLight
import com.example.ui.theme.QuranSplashInk
import com.example.ui.theme.QuranSplashKaabaBandSeam
import com.example.ui.theme.QuranSplashKaabaFrontBottom
import com.example.ui.theme.QuranSplashKaabaFrontTop
import com.example.ui.theme.QuranSplashKaabaRoof
import com.example.ui.theme.QuranSplashKaabaSideBandShadow
import com.example.ui.theme.QuranSplashKaabaSideLeft
import com.example.ui.theme.QuranSplashNightBottom
import com.example.ui.theme.QuranSplashNightMid
import com.example.ui.theme.QuranSplashNightTop
import com.example.ui.theme.QuranSplashPageEdge
import com.example.ui.theme.QuranSplashPaper
import com.example.ui.theme.QuranSplashPaperShade
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private const val TAU = 6.2831855f
private const val TIMELINE_DURATION_MS = 5_200L
private const val AMBIENT_CYCLE_MS = 24_000L
private const val POST_TIMELINE_SETTLE_MS = 450L
private const val MAX_AUDIO_TAIL_WAIT_MS = 5_000L
private const val EXIT_FADE_MS = 450L

private class Star(val x: Float, val y: Float, val r: Float, val k: Int, val phase: Float)
private class Dust(val x: Float, val y: Float, val r: Float, val speed: Int, val phase: Float, val amp: Float)

private val Stars: List<Star> = Random(42).let { rnd ->
  List(80) {
    Star(
      x = rnd.nextFloat(),
      y = rnd.nextFloat() * 0.85f,
      r = 0.0012f + rnd.nextFloat() * 0.0028f,
      k = 2 + rnd.nextInt(6),
      phase = rnd.nextFloat()
    )
  }
}

private val DustField: List<Dust> = Random(7).let { rnd ->
  List(36) {
    Dust(
      x = rnd.nextFloat(),
      y = rnd.nextFloat(),
      r = 0.0015f + rnd.nextFloat() * 0.0035f,
      speed = 2 + rnd.nextInt(3),
      phase = rnd.nextFloat(),
      amp = 0.01f + rnd.nextFloat() * 0.02f
    )
  }
}

private fun seg(t: Float, s: Float, e: Float): Float = ((t - s) / (e - s)).coerceIn(0f, 1f)
private fun easeOut(x: Float): Float = (1f - (1f - x) * (1f - x) * (1f - x)).coerceIn(0f, 1f)
private fun easeInOut(x: Float): Float = (x * x * (3f - 2f * x)).coerceIn(0f, 1f)
private fun easeOutBack(x: Float): Float {
  val c1 = 1.70158f
  val c3 = c1 + 1f
  val p = x - 1f
  return 1f + c3 * p * p * p + c1 * p * p
}

private fun polar(c: Offset, ang: Float, r: Float) = Offset(c.x + cos(ang) * r, c.y + sin(ang) * r)

@Composable
fun QuranSplashScreen(
  modifier: Modifier = Modifier,
  isArabic: Boolean = true,
  appNameArabic: String = "إسلامك مفتاح نجاتك",
  bismillah: String = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
  verse: String = "﴿ إِنَّا نَحْنُ نَزَّلْنَا الذِّكْرَ وَإِنَّا لَهُ لَحَافِظُونَ ﴾",
  fontFamily: FontFamily = FontFamily.Default,
  soundEnabled: Boolean = true,
  onToggleSound: (Boolean) -> Unit = {},
  onFinished: () -> Unit
) {
  val context = LocalContext.current
  val audioController = remember(context.applicationContext) {
    SplashQuranAudioController(context.applicationContext)
  }
  val audioState by audioController.state.collectAsStateWithLifecycle()

  DisposableEffect(audioController) {
    onDispose {
      audioController.release()
    }
  }

  LaunchedEffect(soundEnabled) {
    audioController.setMuted(!soundEnabled)
  }

  var timeline by remember { mutableFloatStateOf(0f) }
  var ambient by remember { mutableFloatStateOf(0f) }
  var exitProgress by remember { mutableFloatStateOf(0f) }
  var skipRequested by remember { mutableStateOf(false) }

  // Frame-clock driven timeline so animations NEVER collapse to 0ms when ANIMATOR_DURATION_SCALE == 0
  LaunchedEffect(Unit) {
    val isRobolectric = Build.FINGERPRINT.contains("robolectric", ignoreCase = true)
    var lastNanos = 0L
    var timelineElapsedMs = 0L
    var ambientElapsedMs = 0L
    var settleElapsedMs = 0L
    var audioTailElapsedMs = 0L
    var exitElapsedMs = 0L
    var audioStarted = false

    while (true) {
      val frameNanos = withFrameNanos { it }
      val rawDeltaMs = if (lastNanos == 0L) 16L else ((frameNanos - lastNanos) / 1_000_000L).coerceAtLeast(0L)
      lastNanos = frameNanos
      val dtMs = if (isRobolectric) rawDeltaMs else rawDeltaMs.coerceIn(0L, 50L)

      ambientElapsedMs = (ambientElapsedMs + dtMs) % AMBIENT_CYCLE_MS
      ambient = ambientElapsedMs.toFloat() / AMBIENT_CYCLE_MS.toFloat()

      if (!skipRequested) {
        if (timelineElapsedMs < TIMELINE_DURATION_MS) {
          timelineElapsedMs = (timelineElapsedMs + dtMs).coerceAtMost(TIMELINE_DURATION_MS)
          timeline = timelineElapsedMs.toFloat() / TIMELINE_DURATION_MS.toFloat()
          if (!audioStarted && timeline >= 0.08f) {
            audioStarted = true
            audioController.startIfNeeded(soundEnabled = soundEnabled)
          }
        } else if (settleElapsedMs < POST_TIMELINE_SETTLE_MS) {
          settleElapsedMs += dtMs
        } else {
          val latestAudio = audioController.state.value
          val waitingForRecitation = soundEnabled &&
            !latestAudio.isFinishedOrSkipped &&
            (latestAudio.isPlaying || latestAudio.isBuffering) &&
            audioTailElapsedMs < MAX_AUDIO_TAIL_WAIT_MS

          if (waitingForRecitation) {
            audioTailElapsedMs += dtMs
          } else if (exitElapsedMs < EXIT_FADE_MS) {
            exitElapsedMs = (exitElapsedMs + dtMs).coerceAtMost(EXIT_FADE_MS)
            exitProgress = exitElapsedMs.toFloat() / EXIT_FADE_MS.toFloat()
          } else {
            exitProgress = 1f
            break
          }
        }
      } else {
        if (exitElapsedMs < EXIT_FADE_MS) {
          exitElapsedMs = (exitElapsedMs + dtMs).coerceAtMost(EXIT_FADE_MS)
          exitProgress = exitElapsedMs.toFloat() / EXIT_FADE_MS.toFloat()
        } else {
          exitProgress = 1f
          break
        }
      }
    }

    audioController.release()
    onFinished()
  }

  val goldBrush = remember {
    Brush.linearGradient(listOf(QuranSplashGoldLight, QuranSplashGold, QuranSplashGoldDeep))
  }
  val nightSkyBrush = remember {
    Brush.verticalGradient(listOf(QuranSplashNightTop, QuranSplashNightMid, QuranSplashNightBottom))
  }
  val moonFullPath = remember { Path() }
  val moonCutPath = remember { Path() }
  val cachedMoonPath = remember { Path() }
  var cachedMoonKey by remember { mutableStateOf(0L) }
  val raysPath = remember { Path() }
  val beamPath = remember { Path() }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(QuranSplashNightTop)
      .graphicsLayer { alpha = (1f - exitProgress).coerceIn(0f, 1f) }
      .testTag("quran_splash_screen")
  ) {
    val mh = maxHeight
    val mw = maxWidth
    val titleFontSize = if (mw < 380.dp) 30.sp else 38.sp
    val verseFontSize = if (mw < 380.dp) 14.sp else 16.sp

    Canvas(
      Modifier
        .fillMaxSize()
        .testTag("quran_splash_canvas")
    ) {
      val t = timeline
      val a = ambient
      val w = size.width
      val h = size.height
      if (w <= 1f || h <= 1f) return@Canvas

      val cx = w / 2f
      val minDim = min(w, h)
      val k = minDim * 0.23f
      val fh = k * 1.12f
      val kc = Offset(cx, h * 0.30f)
      val kBottom = kc.y + fh / 2f
      val bw = min(w * 0.60f, h * 0.42f)
      val bookTop = kBottom + h * 0.055f
      val mandalaC = Offset(cx, h * 0.40f)

      val bgIn = easeOut(seg(t, 0f, 0.15f))
      val moonIn = easeOut(seg(t, 0.05f, 0.30f))
      val mandalaIn = easeOut(seg(t, 0f, 0.35f))
      val rayIn = easeOut(seg(t, 0.12f, 0.45f))
      val kaabaP = seg(t, 0.10f, 0.40f)
      val kaabaA = easeOut(seg(t, 0.10f, 0.28f))
      val goldP = easeOut(seg(t, 0.30f, 0.50f))
      val bookIn = easeOut(seg(t, 0.32f, 0.46f))
      val openP = easeInOut(seg(t, 0.46f, 0.72f))
      val linesP = seg(t, 0.66f, 0.90f)
      val beamP = easeOut(seg(t, 0.52f, 0.80f))

      // 1) Night sky background
      drawRect(nightSkyBrush)

      // 2) Twinkling stars
      for (s in Stars) {
        val tw = 0.5f + 0.5f * sin(TAU * (a * s.k + s.phase))
        drawCircle(
          color = Color.White,
          radius = (s.r * minDim).coerceAtLeast(0.8f),
          center = Offset(s.x * w, s.y * h),
          alpha = (bgIn * (0.25f + 0.75f * tw)).coerceIn(0f, 1f)
        )
      }

      // 3) Crescent moon (cached Path geometry keyed to canvas dimensions)
      val mc = Offset(w * 0.84f, h * 0.14f)
      val mr = (minDim * 0.055f).coerceAtLeast(2f)
      if (moonIn > 0.001f) {
        val haloRadius = (mr * 3.4f).coerceAtLeast(2f)
        drawCircle(
          brush = Brush.radialGradient(
            listOf(QuranSplashGoldLight.copy(alpha = 0.35f), Color.Transparent),
            center = mc,
            radius = haloRadius
          ),
          radius = haloRadius,
          center = mc,
          alpha = moonIn
        )
        val dimKey = (w.toInt().toLong() shl 32) or (h.toInt().toLong() and 0xffffffffL)
        if (cachedMoonKey != dimKey) {
          moonFullPath.reset()
          moonFullPath.addOval(Rect(mc, mr))
          moonCutPath.reset()
          moonCutPath.addOval(Rect(Offset(mc.x + mr * 0.5f, mc.y - mr * 0.15f), mr * 0.86f))
          cachedMoonPath.reset()
          cachedMoonPath.op(moonFullPath, moonCutPath, PathOperation.Difference)
          cachedMoonKey = dimKey
        }
        drawPath(cachedMoonPath, brush = goldBrush, alpha = moonIn)
      }

      // 4) Islamic geometric mandala
      drawMandala(mandalaC, (minDim * 0.62f).coerceAtLeast(8f), a, mandalaIn)

      // 5) Light beams radiating from Kaaba
      val rayLen = max(w, h) * 0.85f
      if (rayIn > 0.001f && rayLen > 2f) {
        raysPath.reset()
        val n = 14
        val hw = 0.045f
        for (i in 0 until n) {
          val ang = a * TAU + i * TAU / n
          raysPath.moveTo(kc.x, kc.y)
          val p1 = polar(kc, ang - hw, rayLen)
          val p2 = polar(kc, ang + hw, rayLen)
          raysPath.lineTo(p1.x, p1.y)
          raysPath.lineTo(p2.x, p2.y)
          raysPath.close()
        }
        drawPath(
          raysPath,
          brush = Brush.radialGradient(
            listOf(QuranSplashGoldLight.copy(alpha = 0.20f), Color.Transparent),
            center = kc,
            radius = rayLen
          ),
          alpha = rayIn
        )
      }

      // 6) Pulsing golden aura behind Kaaba
      val pulse = 0.85f + 0.15f * sin(TAU * a * 3f)
      val auraRadius = (minDim * 0.55f).coerceAtLeast(2f)
      if (kaabaA > 0.001f) {
        drawCircle(
          brush = Brush.radialGradient(
            listOf(
              QuranSplashGold.copy(alpha = 0.45f),
              QuranSplashGoldDeep.copy(alpha = 0.12f),
              Color.Transparent
            ),
            center = kc,
            radius = auraRadius
          ),
          radius = auraRadius,
          center = kc,
          alpha = (kaabaA * pulse).coerceIn(0f, 1f)
        )
      }

      // 7) Beam of light connecting Mushaf & Kaaba
      if (beamP > 0.001f && bookTop > kBottom + 1f) {
        val bs = bw * 0.40f
        beamPath.reset()
        beamPath.moveTo(cx - bs * 0.5f, bookTop)
        beamPath.lineTo(cx + bs * 0.5f, bookTop)
        beamPath.lineTo(cx + bs * 1.1f, kBottom)
        beamPath.lineTo(cx - bs * 1.1f, kBottom)
        beamPath.close()
        drawPath(
          beamPath,
          brush = Brush.verticalGradient(
            listOf(QuranSplashGoldLight.copy(alpha = 0.38f), Color.Transparent),
            startY = bookTop,
            endY = kBottom
          ),
          alpha = beamP
        )
      }

      // 8) Rising golden dust
      for (d in DustField) {
        val y = ((d.y - a * d.speed) % 1f + 1f) % 1f
        val x = d.x + d.amp * sin(TAU * (a * 3f + d.phase))
        drawCircle(
          color = QuranSplashGoldLight,
          radius = (d.r * minDim).coerceAtLeast(1f),
          center = Offset(x * w, y * h),
          alpha = (bgIn * (0.10f + 0.55f * sin(PI.toFloat() * y))).coerceIn(0f, 1f)
        )
      }

      // 9) Holy Kaaba with orbiting pilgrims
      val ks = 0.82f + 0.18f * easeOutBack(kaabaP)
      if (kaabaA > 0.001f) {
        translate(top = (1f - easeOut(kaabaP)) * h * 0.035f) {
          scale(ks, ks, pivot = kc) {
            drawKaaba(kc, k, kaabaA, goldP, a)
          }
        }
      }

      // 10) Burst of light when Mushaf opens
      val burst = (0.25f * openP + 0.35f * sin(openP * PI.toFloat())).coerceIn(0f, 1f)
      if (burst > 0.001f) {
        val bc = Offset(cx, bookTop)
        val burstR = (bw * 0.75f).coerceAtLeast(2f)
        drawCircle(
          brush = Brush.radialGradient(
            listOf(QuranSplashGoldLight.copy(alpha = 0.55f), Color.Transparent),
            center = bc,
            radius = burstR
          ),
          radius = burstR,
          center = bc,
          alpha = burst
        )
      }

      // 11) Opening Holy Quran book
      if (bookIn > 0.001f) {
        translate(top = (1f - bookIn) * h * 0.03f) {
          drawQuranBook(Offset(cx, bookTop), bw, openP, linesP, bookIn)
        }
      }
    }

    // Top bar controls: Skip (Start) + Sound Toggle (End)
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
      if (timeline > 0.22f) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .align(Alignment.CenterStart)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(QuranSplashNightMid.copy(alpha = 0.65f))
            .border(1.dp, QuranSplashGold.copy(alpha = 0.38f), RoundedCornerShape(24.dp))
            .clickable(role = Role.Button) {
              skipRequested = true
            }
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("quran_splash_skip_button")
        ) {
          Text(
            text = if (isArabic) "تخطي" else "Skip",
            color = QuranSplashGoldLight,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = fontFamily
          )
        }
      }

      IconButton(
        onClick = { onToggleSound(!soundEnabled) },
        modifier = Modifier
          .align(Alignment.CenterEnd)
          .size(48.dp)
          .clip(RoundedCornerShape(24.dp))
          .background(QuranSplashNightMid.copy(alpha = 0.65f))
          .border(1.dp, QuranSplashGold.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
          .testTag("quran_splash_sound_toggle")
      ) {
        Icon(
          imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
          contentDescription = if (isArabic) {
            if (soundEnabled) "كتم تلاوة الآية" else "تشغيل تلاوة الآية"
          } else {
            if (soundEnabled) "Mute Ayah recitation" else "Play Ayah recitation"
          },
          tint = QuranSplashGoldLight
        )
      }
    }

    // Bismillah at top (positioned cleanly below status bar)
    BasicText(
      text = bismillah,
      modifier = Modifier
        .align(Alignment.TopCenter)
        .statusBarsPadding()
        .padding(top = mh * 0.065f, start = 68.dp, end = 68.dp)
        .graphicsLayer {
          val p = easeOut(seg(timeline, 0.15f, 0.35f))
          alpha = p
          translationY = (1f - p) * -24f
        }
        .testTag("quran_splash_bismillah"),
      style = TextStyle(
        color = QuranSplashGold,
        fontSize = if (mw < 380.dp) 18.sp else 22.sp,
        fontFamily = fontFamily,
        textAlign = TextAlign.Center
      )
    )

    // Title + Ornamental Divider + Quranic Verse + Emotional Reciter Badge
    Column(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .offset(y = mh * 0.64f)
        .fillMaxWidth()
        .padding(horizontal = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      BasicText(
        text = appNameArabic,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
          .graphicsLayer {
            val p = easeOut(seg(timeline, 0.70f, 0.90f))
            alpha = p
            translationY = (1f - p) * 36f
            scaleX = 0.92f + 0.08f * p
            scaleY = 0.92f + 0.08f * p
          }
          .testTag("quran_splash_title"),
        style = TextStyle(
          brush = goldBrush,
          fontSize = titleFontSize,
          fontWeight = FontWeight.Bold,
          fontFamily = fontFamily,
          textAlign = TextAlign.Center
        )
      )

      Canvas(
        Modifier
          .padding(vertical = 10.dp)
          .size(width = 130.dp, height = 12.dp)
          .graphicsLayer { alpha = easeOut(seg(timeline, 0.78f, 0.92f)) }
      ) {
        val cy = size.height / 2f
        val cxx = size.width / 2f
        val s = size.height * 0.45f
        drawLine(
          Brush.horizontalGradient(listOf(Color.Transparent, QuranSplashGold)),
          Offset(0f, cy),
          Offset(cxx - s * 2f, cy),
          strokeWidth = 2f
        )
        drawLine(
          Brush.horizontalGradient(listOf(QuranSplashGold, Color.Transparent)),
          Offset(cxx + s * 2f, cy),
          Offset(size.width, cy),
          strokeWidth = 2f
        )
        rotate(45f, Offset(cxx, cy)) {
          drawRect(QuranSplashGold, Offset(cxx - s, cy - s), Size(s * 2f, s * 2f))
        }
      }

      BasicText(
        text = verse,
        modifier = Modifier
          .graphicsLayer {
            val p = easeOut(seg(timeline, 0.80f, 0.96f))
            alpha = p * 0.92f
            translationY = (1f - p) * 20f
          }
          .testTag("quran_splash_verse"),
        style = TextStyle(
          color = QuranSplashPaper,
          fontSize = verseFontSize,
          fontFamily = fontFamily,
          textAlign = TextAlign.Center,
          lineHeight = 26.sp
        )
      )

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
          .graphicsLayer {
            val p = easeOut(seg(timeline, 0.55f, 0.85f))
            alpha = p * 0.9f
          }
          .clip(RoundedCornerShape(20.dp))
          .background(QuranSplashNightMid.copy(alpha = 0.72f))
          .border(1.dp, QuranSplashGold.copy(alpha = 0.32f), RoundedCornerShape(20.dp))
          .padding(horizontal = 14.dp, vertical = 6.dp)
          .testTag("quran_splash_reciter")
      ) {
        Icon(
          imageVector = Icons.Filled.GraphicEq,
          contentDescription = null,
          tint = if (audioState.isPlaying) QuranSplashGoldLight else QuranSplashGold.copy(alpha = 0.65f),
          modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        val reciterLabel = if (isArabic) {
          "تلاوة خاشعة: ${audioState.activeReciterNameAr}"
        } else {
          "Recitation: ${audioState.activeReciterNameEn}"
        }
        Text(
          text = reciterLabel,
          color = QuranSplashGoldLight,
          fontSize = 12.sp,
          fontFamily = fontFamily
        )
      }
    }

    // Bottom progress bar
    Canvas(
      Modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding()
        .padding(bottom = 28.dp)
        .size(width = 148.dp, height = 3.dp)
    ) {
      val r = CornerRadius(size.height / 2f)
      val p = seg(timeline, 0.08f, 1f)
      drawRoundRect(Color.White, size = size, cornerRadius = r, alpha = 0.14f)
      drawRoundRect(
        brush = Brush.horizontalGradient(listOf(QuranSplashGoldDeep, QuranSplashGoldLight)),
        size = Size(size.width * p, size.height),
        cornerRadius = r
      )
    }
  }
}

private fun DrawScope.drawMandala(m: Offset, radius: Float, a: Float, alpha: Float) {
  if (alpha <= 0.001f || radius <= 1f) return
  for (i in 0 until 3) {
    val r = radius * (0.50f + 0.20f * i) * (0.80f + 0.20f * alpha)
    val dir = if (i % 2 == 0) 1f else -1f
    val side = r * sqrt(2f)
    rotate(dir * a * 360f + i * 15f, m) {
      for (q in 0..1) {
        rotate(q * 45f, m) {
          drawRect(
            color = QuranSplashGold,
            topLeft = Offset(m.x - side / 2f, m.y - side / 2f),
            size = Size(side, side),
            style = Stroke(width = 1.6f),
            alpha = (0.11f * alpha).coerceIn(0f, 1f)
          )
        }
      }
    }
    drawCircle(QuranSplashGold, radius = r, center = m, style = Stroke(1.2f), alpha = (0.09f * alpha).coerceIn(0f, 1f))
    val dots = 16
    for (j in 0 until dots) {
      val ang = (if (i % 2 == 0) 1f else -1f) * a * TAU + j * TAU / dots
      drawCircle(QuranSplashGoldLight, radius = 2.2f, center = polar(m, ang, r), alpha = (0.22f * alpha).coerceIn(0f, 1f))
    }
  }
}

private fun DrawScope.drawKaaba(c: Offset, k: Float, alpha: Float, goldP: Float, a: Float) {
  if (k <= 2f || alpha <= 0.001f) return
  val fw = k
  val fh = k * 1.12f
  val d = k * 0.5f
  val sk = d * 0.38f
  val x0 = c.x - (fw + d) / 2f
  val y0 = c.y - fh / 2f + sk / 2f
  val bottom = y0 + fh

  val bc = Offset(x0 + fw / 2f + d / 2f, bottom - sk / 2f)
  val rx = (fw * 1.3f).coerceAtLeast(2f)
  val ry = (fw * 0.30f).coerceAtLeast(2f)

  drawOval(
    brush = Brush.radialGradient(
      listOf(QuranSplashGold.copy(alpha = 0.30f), Color.Transparent),
      center = bc,
      radius = rx * 1.2f
    ),
    topLeft = Offset(bc.x - rx * 1.2f, bc.y - ry * 1.4f),
    size = Size(rx * 2.4f, ry * 2.8f),
    alpha = alpha.coerceIn(0f, 1f)
  )
  for (i in 0..2) {
    val s = 1f + 0.22f * i
    drawOval(
      color = QuranSplashGold,
      topLeft = Offset(bc.x - rx * s, bc.y - ry * s),
      size = Size(rx * 2f * s, ry * 2f * s),
      style = Stroke(1.5f),
      alpha = ((0.30f - 0.08f * i) * alpha).coerceIn(0f, 1f)
    )
  }

  fun pilgrims(back: Boolean) {
    val n = 14
    for (i in 0 until n) {
      val ang = a * TAU * 3f + i * TAU / n
      val sn = sin(ang)
      if ((sn < 0f) != back) continue
      val p = Offset(bc.x + cos(ang) * rx * 1.12f, bc.y + sn * ry * 1.12f)
      val r = (k * 0.024f * (0.8f + 0.25f * sn)).coerceAtLeast(0.8f)
      drawCircle(Color.White, radius = r, center = p, alpha = (alpha * (if (back) 0.45f else 0.95f)).coerceIn(0f, 1f))
    }
  }
  pilgrims(back = true)

  drawRect(
    brush = Brush.verticalGradient(
      listOf(QuranSplashKaabaFrontTop, QuranSplashKaabaFrontBottom),
      startY = y0,
      endY = bottom
    ),
    topLeft = Offset(x0, y0),
    size = Size(fw, fh),
    alpha = alpha.coerceIn(0f, 1f)
  )

  val side = Path().apply {
    moveTo(x0 + fw, y0)
    lineTo(x0 + fw + d, y0 - sk)
    lineTo(x0 + fw + d, bottom - sk)
    lineTo(x0 + fw, bottom)
    close()
  }
  drawPath(
    side,
    brush = Brush.horizontalGradient(
      listOf(QuranSplashKaabaSideLeft, Color.Black),
      startX = x0 + fw,
      endX = x0 + fw + d
    ),
    alpha = alpha.coerceIn(0f, 1f)
  )

  val top = Path().apply {
    moveTo(x0, y0)
    lineTo(x0 + fw, y0)
    lineTo(x0 + fw + d, y0 - sk)
    lineTo(x0 + d, y0 - sk)
    close()
  }
  drawPath(top, color = QuranSplashKaabaRoof, alpha = alpha.coerceIn(0f, 1f))

  for (i in 1..5) {
    val x = x0 + fw * i / 6f
    drawLine(Color.White, Offset(x, y0), Offset(x, bottom), strokeWidth = 1.2f, alpha = (0.035f * alpha).coerceIn(0f, 1f))
  }

  val b1 = y0 + fh * 0.15f
  val b2 = y0 + fh * 0.27f
  val bandAlpha = (alpha * goldP).coerceIn(0f, 1f)
  if (bandAlpha > 0.001f) {
    val bandBrush = Brush.horizontalGradient(
      listOf(QuranSplashGoldDeep, QuranSplashGoldLight, QuranSplashGoldDeep),
      startX = x0,
      endX = x0 + fw
    )
    drawRect(bandBrush, Offset(x0, b1), Size(fw, b2 - b1), alpha = bandAlpha)
    val sideBand = Path().apply {
      moveTo(x0 + fw, b1)
      lineTo(x0 + fw + d, b1 - sk)
      lineTo(x0 + fw + d, b2 - sk)
      lineTo(x0 + fw, b2)
      close()
    }
    drawPath(
      sideBand,
      brush = Brush.horizontalGradient(
        listOf(QuranSplashGoldDeep, QuranSplashKaabaSideBandShadow),
        startX = x0 + fw,
        endX = x0 + fw + d
      ),
      alpha = bandAlpha
    )
    drawLine(
      QuranSplashKaabaBandSeam,
      Offset(x0, (b1 + b2) / 2f),
      Offset(x0 + fw, (b1 + b2) / 2f),
      strokeWidth = 1.2f,
      alpha = (0.6f * bandAlpha).coerceIn(0f, 1f)
    )

    val dx0 = x0 + fw * 0.60f
    val dw = fw * 0.26f
    val dy0 = y0 + fh * 0.50f
    val dh = fh * 0.40f
    drawRoundRect(
      brush = Brush.verticalGradient(listOf(QuranSplashGoldLight, QuranSplashGoldDeep), startY = dy0, endY = dy0 + dh),
      topLeft = Offset(dx0, dy0),
      size = Size(dw, dh),
      cornerRadius = CornerRadius(3f),
      alpha = bandAlpha
    )
    drawRoundRect(
      color = QuranSplashDoorInner,
      topLeft = Offset(dx0 + dw * 0.14f, dy0 + dh * 0.08f),
      size = Size(dw * 0.72f, dh * 0.84f),
      cornerRadius = CornerRadius(2f),
      alpha = (bandAlpha * 0.85f).coerceIn(0f, 1f)
    )
    drawLine(
      QuranSplashGoldLight,
      Offset(dx0 + dw / 2f, dy0 + dh * 0.08f),
      Offset(dx0 + dw / 2f, dy0 + dh * 0.92f),
      strokeWidth = 1.2f,
      alpha = (bandAlpha * 0.6f).coerceIn(0f, 1f)
    )
  }

  drawLine(QuranSplashGold, Offset(x0 + fw, y0), Offset(x0 + fw, bottom), strokeWidth = 1.5f, alpha = (0.40f * alpha).coerceIn(0f, 1f))
  drawLine(QuranSplashGold, Offset(x0, y0), Offset(x0 + fw, y0), strokeWidth = 1.5f, alpha = (0.35f * alpha).coerceIn(0f, 1f))
  drawLine(QuranSplashGold, Offset(x0 + fw, y0), Offset(x0 + fw + d, y0 - sk), strokeWidth = 1.5f, alpha = (0.30f * alpha).coerceIn(0f, 1f))

  pilgrims(back = false)
}

private fun pagePath(sx: Float, top: Float, ph: Float, pw: Float, dir: Float): Path = Path().apply {
  moveTo(sx, top + ph * 0.02f)
  quadraticTo(sx + dir * pw * 0.5f, top - ph * 0.06f, sx + dir * pw, top)
  lineTo(sx + dir * pw, top + ph)
  quadraticTo(sx + dir * pw * 0.5f, top + ph * 1.06f, sx, top + ph * 0.98f)
  close()
}

private fun DrawScope.drawQuranBook(topPos: Offset, bw: Float, open: Float, lines: Float, alpha: Float) {
  if (bw <= 2f || alpha <= 0.001f) return
  val sx = topPos.x
  val y = topPos.y
  val ph = bw * 0.55f
  val pageW = bw * 0.40f * open
  val pad = ph * 0.045f
  val coverW = lerp(bw * 0.34f, bw * 0.80f, open)

  drawOval(
    Color.Black,
    topLeft = Offset(sx - coverW * 0.55f, y + ph + pad * 0.2f),
    size = Size(coverW * 1.1f, ph * 0.12f),
    alpha = (0.35f * alpha).coerceIn(0f, 1f)
  )

  val coverTL = Offset(sx - coverW / 2f - pad, y - pad)
  val coverSize = Size(coverW + 2f * pad, ph + 2f * pad)
  drawRoundRect(
    brush = Brush.verticalGradient(listOf(QuranSplashEmerald, QuranSplashEmeraldDark), startY = y - pad, endY = y + ph + pad),
    topLeft = coverTL,
    size = coverSize,
    cornerRadius = CornerRadius(pad * 1.2f),
    alpha = alpha.coerceIn(0f, 1f)
  )
  drawRoundRect(
    color = QuranSplashGold,
    topLeft = Offset(coverTL.x + pad * 0.4f, coverTL.y + pad * 0.4f),
    size = Size(coverSize.width - pad * 0.8f, coverSize.height - pad * 0.8f),
    cornerRadius = CornerRadius(pad),
    style = Stroke(2f),
    alpha = (0.8f * alpha).coerceIn(0f, 1f)
  )

  val mA = ((1f - open * 1.6f).coerceIn(0f, 1f) * alpha).coerceIn(0f, 1f)
  if (mA > 0.001f) {
    val center = Offset(sx, y + ph / 2f)
    val r = coverW * 0.28f
    drawCircle(QuranSplashGold, radius = r, center = center, style = Stroke(2.5f), alpha = (0.9f * mA).coerceIn(0f, 1f))
    for (q in 0..1) {
      rotate(q * 45f, center) {
        drawRect(
          QuranSplashGold,
          topLeft = Offset(center.x - r * 0.7f, center.y - r * 0.7f),
          size = Size(r * 1.4f, r * 1.4f),
          style = Stroke(2f),
          alpha = mA
        )
      }
    }
    drawCircle(QuranSplashGoldLight, radius = r * 0.12f, center = center, alpha = mA)
  }

  if (open > 0.01f && pageW > 1f) {
    for (i in 0..1) {
      val dir = if (i == 0) -1f else 1f
      val path = pagePath(sx, y, ph, pageW, dir)

      translate(left = dir * 4f, top = 5f) {
        drawPath(pagePath(sx, y, ph, pageW, dir), color = QuranSplashPageEdge, alpha = alpha.coerceIn(0f, 1f))
      }
      val sX = min(sx, sx + dir * pageW)
      val eX = max(sx, sx + dir * pageW).coerceAtLeast(sX + 1f)
      drawPath(
        path,
        brush = Brush.horizontalGradient(
          colors = if (dir < 0f) listOf(QuranSplashPaper, QuranSplashPaperShade) else listOf(QuranSplashPaperShade, QuranSplashPaper),
          startX = sX,
          endX = eX
        ),
        alpha = alpha.coerceIn(0f, 1f)
      )
      drawPath(path, color = QuranSplashGoldDeep, style = Stroke(1.5f), alpha = (0.5f * alpha).coerceIn(0f, 1f))

      if (lines > 0f) {
        drawRoundRect(
          color = QuranSplashGoldDeep,
          topLeft = Offset(sx + dir * pageW * 0.5f - pageW * 0.3f, y + ph * 0.06f),
          size = Size(pageW * 0.6f, ph * 0.055f),
          cornerRadius = CornerRadius(ph * 0.02f),
          style = Stroke(1.6f),
          alpha = (lines * alpha * 0.8f).coerceIn(0f, 1f)
        )
      }

      for (l in 0 until 11) {
        val p = (lines * 14f - l).coerceIn(0f, 1f)
        if (p <= 0f) continue
        val ly = y + ph * (0.17f + l * 0.07f)
        val x1 = sx + dir * pageW * 0.12f
        val len = 0.76f * p * (if (l % 4 == 3) 0.7f else 1f)
        val x2 = sx + dir * pageW * (0.12f + len)
        drawLine(
          QuranSplashInk,
          Offset(x1, ly),
          Offset(x2, ly),
          strokeWidth = ph * 0.011f,
          cap = StrokeCap.Round,
          alpha = (0.6f * alpha).coerceIn(0f, 1f)
        )
      }
    }

    val spineStartX = sx - pageW * 0.12f
    val spineEndX = (sx + pageW * 0.12f).coerceAtLeast(spineStartX + 1f)
    drawRect(
      brush = Brush.horizontalGradient(
        listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f), Color.Transparent),
        startX = spineStartX,
        endX = spineEndX
      ),
      topLeft = Offset(spineStartX, y),
      size = Size(spineEndX - spineStartX, ph),
      alpha = (alpha * open).coerceIn(0f, 1f)
    )

    drawRect(
      QuranSplashBookmarkCrimson,
      topLeft = Offset(sx - 4f, y + ph * 0.92f),
      size = Size(8f, ph * 0.14f * open),
      alpha = alpha.coerceIn(0f, 1f)
    )
  }
}
