package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.SplashQuranAudioController
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.KfgqpcUthmanicHafsFont
import com.example.ui.theme.WarmIvoryBackground
import com.example.util.SadaqahShareHelper
import com.example.util.SakinaDailyDesignerMessages
import com.example.util.SakinaDesignerMessage
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * Photorealistic Dark-Emerald & Gold Mihrab Arch Splash Screen matching Reference Image 2 ("نور وَرَحْمَة"),
 * displaying Sadaqah Jariyah dedication for the late Al-Hajjah Nafous Yousef Sheikho Al-Nabhan,
 * Surah Ya-Sin (36:12) in authentic KFGQPC Uthmanic HAFS script recited by Sheikh Yasser Al-Dosari,
 * and automatic entrance upon completion alongside manual Skip & direct Dua/Share actions.
 */
@Composable
fun SakinaWelcomeScreen(
  isArabic: Boolean = true,
  designerMessage: SakinaDesignerMessage = SakinaDailyDesignerMessages.forDate(
    SakinaDailyDesignerMessages.currentDateKey()
  ),
  soundEnabled: Boolean = true,
  autoAdvance: Boolean = true,
  onToggleSound: ((Boolean) -> Unit)? = null,
  onToggleLanguage: () -> Unit = {},
  onOpenDeceasedDua: () -> Unit = {},
  onShareReward: (() -> Unit)? = null,
  onStartDay: () -> Unit
) {
  val context = LocalContext.current
  val audioController = remember(context.applicationContext) {
    SplashQuranAudioController(context.applicationContext)
  }
  val audioState by audioController.state.collectAsStateWithLifecycle()
  var localSoundOn by remember(soundEnabled) { mutableStateOf(soundEnabled) }
  var minHoldElapsed by remember { mutableStateOf(false) }
  var hasNavigated by remember { mutableStateOf(false) }
  var showContent by remember { mutableStateOf(false) }

  val triggerExit: () -> Unit = {
    if (!hasNavigated) {
      hasNavigated = true
      audioController.release()
      onStartDay()
    }
  }

  DisposableEffect(audioController) {
    audioController.startIfNeeded(soundEnabled = localSoundOn)
    onDispose { audioController.release() }
  }

  LaunchedEffect(Unit) {
    showContent = true
    delay(3_200L)
    minHoldElapsed = true
  }

  // Fallback timeout in case device is offline and audio is not yet cached locally
  LaunchedEffect(autoAdvance) {
    if (autoAdvance && !SplashQuranAudioController.isRobolectricEnvironment()) {
      delay(12_000L)
      triggerExit()
    }
  }

  // Auto-advance smoothly as soon as Yasser Al-Dosari finishes reciting Surah Ya-Sin (36:12)
  LaunchedEffect(autoAdvance, minHoldElapsed, audioState.isFinishedOrSkipped) {
    if (autoAdvance &&
      !SplashQuranAudioController.isRobolectricEnvironment() &&
      minHoldElapsed &&
      audioState.isFinishedOrSkipped
    ) {
      delay(400L)
      triggerExit()
    }
  }

  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val btnScale by animateFloatAsState(
    targetValue = if (isPressed) 0.96f else 1f,
    animationSpec = spring(),
    label = "noorSplashSkipScale"
  )

  val infiniteTransition = rememberInfiniteTransition(label = "noorSplashLoader")
  val spinnerAngle by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(1_600, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "spinnerRotation"
  )

  val splashGoldLight = Color(0xFFF2D479)
  val splashGoldMid = Color(0xFFD5A848)
  val splashEmeraldDark = Color(0xFF042218)
  val splashEmeraldBottom = Color(0xFF02140E)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(splashEmeraldDark, Color(0xFF062C20), splashEmeraldBottom)
        )
      )
      .statusBarsPadding()
      .navigationBarsPadding()
      .testTag("sakina_welcome_screen")
  ) {
    // Authentic Golden Geometric Arabesque Mihrab Arch Frame (Reference Image 2)
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val marginX = w * 0.085f
      val archLeft = marginX
      val archRight = w - marginX
      val archTop = h * 0.075f
      val archSpringY = h * 0.27f
      val archBottom = h * 0.895f

      // Subtle corner octagonal star geometric accents along perimeter
      val starGold = splashGoldMid.copy(alpha = 0.22f)
      val cols = 6
      val rows = 10
      val cellW = w / cols
      val cellH = h / rows
      for (r in 0..rows) {
        for (c in 0..cols) {
          val cx = c * cellW
          val cy = r * cellH
          if (cx < archLeft + 18f || cx > archRight - 18f || cy < archTop + 24f || cy > archBottom - 16f) {
            val rad = min(cellW, cellH) * 0.34f
            rotate(degrees = 45f, pivot = Offset(cx, cy)) {
              drawRect(
                color = starGold,
                topLeft = Offset(cx - rad, cy - rad),
                size = Size(rad * 2f, rad * 2f),
                style = Stroke(width = 1.1.dp.toPx())
              )
            }
            drawRect(
              color = starGold,
              topLeft = Offset(cx - rad, cy - rad),
              size = Size(rad * 2f, rad * 2f),
              style = Stroke(width = 1.1.dp.toPx())
            )
          }
        }
      }

      // Inner dark emerald vignette inside Mihrab arch
      fun buildMihrabPath(inset: Float): Path {
        val l = archLeft + inset
        val r = archRight - inset
        val t = archTop + inset
        val b = archBottom - inset
        val midX = w * 0.5f
        val sy = archSpringY + inset * 0.35f
        val shoulder = (r - l) * 0.14f
        return Path().apply {
          moveTo(midX, t)
          cubicTo(midX + shoulder, t + (sy - t) * 0.42f, r, sy - 42f, r, sy)
          lineTo(r, b - 24f)
          quadraticTo(r, b, r - 24f, b)
          lineTo(l + 24f, b)
          quadraticTo(l, b, l, b - 24f)
          lineTo(l, sy)
          cubicTo(l, sy - 42f, midX - shoulder, t + (sy - t) * 0.42f, midX, t)
          close()
        }
      }

      val outerArch = buildMihrabPath(0f)
      val innerArch = buildMihrabPath(7.dp.toPx())

      drawPath(
        path = outerArch,
        brush = Brush.verticalGradient(
          colors = listOf(
            Color(0xFF062C1E).copy(alpha = 0.86f),
            Color(0xFF042016).copy(alpha = 0.94f),
            Color(0xFF02140E).copy(alpha = 0.97f)
          )
        )
      )
      drawPath(
        path = outerArch,
        color = splashGoldLight.copy(alpha = 0.88f),
        style = Stroke(width = 1.8.dp.toPx())
      )
      drawPath(
        path = innerArch,
        color = splashGoldMid.copy(alpha = 0.42f),
        style = Stroke(width = 1.dp.toPx())
      )
    }

    // Main Centered Mihrab Arch Content (Matching Reference Image 2)
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 520.dp)
        .align(Alignment.Center)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 36.dp, vertical = 56.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      Spacer(modifier = Modifier.height(10.dp))

      AnimatedVisibility(
        visible = showContent,
        enter = fadeIn(tween(600))
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.fillMaxWidth()
        ) {
          // Luminous Golden Mosque-Dome + Open Quran + Crescent Emblem
          NoorGoldMosqueBookEmblem(
            modifier = Modifier.size(134.dp),
            goldLight = splashGoldLight,
            goldMid = splashGoldMid
          )

          Spacer(modifier = Modifier.height(8.dp))

          // Embossed Gold Title: نور وَرَحْمَة
          Text(
            text = if (isArabic) "نور وَرَحْمَة" else "Noor Wa Rahma",
            fontFamily = AmiriQuranFont,
            fontSize = 42.sp,
            fontWeight = FontWeight.Bold,
            color = splashGoldLight,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("sakina_welcome_brand_title")
          )

          Spacer(modifier = Modifier.height(6.dp))

          // Ornamental Geometric Star Divider (─ ۞ ─)
          Row(
            modifier = Modifier.fillMaxWidth(0.72f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            HorizontalDivider(
              modifier = Modifier.weight(1f),
              thickness = 1.dp,
              color = splashGoldMid.copy(alpha = 0.72f)
            )
            Text(
              text = "۞",
              color = splashGoldLight,
              fontSize = 20.sp,
              modifier = Modifier.padding(horizontal = 10.dp)
            )
            HorizontalDivider(
              modifier = Modifier.weight(1f),
              thickness = 1.dp,
              color = splashGoldMid.copy(alpha = 0.72f)
            )
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Memorial Dedication (Exact phrasing from Reference Image 2)
          Text(
            text = if (isArabic) SadaqahShareHelper.SPLASH_DEDICATION_TITLE_AR else SadaqahShareHelper.SPLASH_DEDICATION_TITLE_EN,
            style = MaterialTheme.typography.titleMedium,
            fontSize = if (isArabic) 19.sp else 16.sp,
            color = WarmIvoryBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("sakina_welcome_deceased_dedication")
          )

          Spacer(modifier = Modifier.height(4.dp))

          Text(
            text = if (isArabic) SadaqahShareHelper.SPLASH_DEDICATION_NAME_AR else SadaqahShareHelper.DECEASED_FULL_NAME_EN,
            style = MaterialTheme.typography.headlineSmall,
            fontSize = if (isArabic) 22.sp else 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFFFDF7),
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("sakina_welcome_designer_credit")
          )

          Spacer(modifier = Modifier.height(8.dp))

          Text(
            text = if (isArabic) SadaqahShareHelper.SPLASH_DEDICATION_DUA_AR else SadaqahShareHelper.SPLASH_DEDICATION_DUA_EN,
            style = MaterialTheme.typography.bodyLarge,
            fontSize = if (isArabic) 17.sp else 14.sp,
            color = WarmIvoryBackground.copy(alpha = 0.88f),
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("sakina_welcome_dedication_dua")
          )

          Spacer(modifier = Modifier.height(16.dp))

          // Surah Ya-Sin (36:12) Plaque in Authentic KFGQPC Uthmanic Script HAFS + Yasser Al-Dosari status
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF041D14).copy(alpha = 0.85f),
            border = BorderStroke(1.dp, splashGoldMid.copy(alpha = 0.65f)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("sakina_welcome_yasin_verse_card")
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = SadaqahShareHelper.SPLASH_YASIN_VERSE_AR,
                fontFamily = KfgqpcUthmanicHafsFont,
                fontSize = 21.sp,
                lineHeight = 38.sp,
                color = WarmIvoryBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("sakina_welcome_yasin_text")
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.GraphicEq,
                  contentDescription = null,
                  tint = splashGoldLight,
                  modifier = Modifier.size(16.dp)
                )
                Text(
                  text = if (isArabic) {
                    "${SadaqahShareHelper.SPLASH_YASIN_REF_AR} • ${audioState.activeReciterNameAr}"
                  } else {
                    "Ya-Sin 36:12 • ${audioState.activeReciterNameEn}"
                  },
                  style = MaterialTheme.typography.labelMedium,
                  color = splashGoldLight,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.testTag("sakina_welcome_reciter_label")
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Golden Dot Loader (Reference Image 2 bottom center) + Direct Dua/Share Links
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Canvas(modifier = Modifier.size(38.dp)) {
          val count = 8
          val orbit = size.minDimension * 0.34f
          val center = Offset(size.width / 2f, size.height / 2f)
          for (i in 0 until count) {
            val angleDeg = spinnerAngle + i * (360f / count)
            val rad = angleDeg * (PI / 180.0).toFloat()
            val alpha = 0.25f + 0.75f * (i.toFloat() / (count - 1))
            val radius = (1.6f + 1.8f * (i.toFloat() / (count - 1))).dp.toPx()
            drawCircle(
              color = splashGoldLight.copy(alpha = alpha),
              radius = radius,
              center = Offset(center.x + cos(rad) * orbit, center.y + sin(rad) * orbit)
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedButton(
            onClick = {
              audioController.release()
              onOpenDeceasedDua()
            },
            border = BorderStroke(1.dp, splashGoldMid.copy(alpha = 0.75f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = WarmIvoryBackground),
            shape = RoundedCornerShape(50),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            modifier = Modifier
              .weight(1f)
              .defaultMinSize(minHeight = 48.dp)
              .testTag("sakina_welcome_open_dua_button")
          ) {
            Icon(
              imageVector = Icons.Filled.Favorite,
              contentDescription = null,
              tint = splashGoldLight,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (isArabic) "الدعاء للمرحومة" else "Prayers",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1
            )
          }

          OutlinedButton(
            onClick = {
              if (onShareReward != null) {
                onShareReward()
              } else {
                SadaqahShareHelper.launchShareApkChooser(context, isArabic)
              }
            },
            border = BorderStroke(1.dp, splashGoldMid.copy(alpha = 0.75f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = WarmIvoryBackground),
            shape = RoundedCornerShape(50),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            modifier = Modifier
              .weight(1f)
              .defaultMinSize(minHeight = 48.dp)
              .testTag("sakina_welcome_share_reward_button")
          ) {
            Icon(
              imageVector = Icons.Filled.VolunteerActivism,
              contentDescription = null,
              tint = splashGoldLight,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (isArabic) "شارك الأجر" else "Share Reward",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1
            )
          }
        }
      }
    }

    // Top Corner Controls (Audio Mute/Unmute & Skip + Language Switch) rendered above scrollable layer
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp)
        .align(Alignment.TopCenter),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      IconButton(
        onClick = {
          localSoundOn = !localSoundOn
          audioController.setMuted(!localSoundOn)
          onToggleSound?.invoke(localSoundOn)
        },
        modifier = Modifier
          .size(48.dp)
          .testTag("splash_sound_toggle")
      ) {
        Icon(
          imageVector = if (localSoundOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
          contentDescription = if (isArabic) "صوت التلاوة" else "Recitation Sound",
          tint = splashGoldLight
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        IconButton(
          onClick = onToggleLanguage,
          modifier = Modifier
            .size(48.dp)
            .testTag("sakina_welcome_language_toggle")
        ) {
          Icon(
            imageVector = Icons.Filled.Language,
            contentDescription = if (isArabic) "تغيير اللغة" else "Switch Language",
            tint = splashGoldLight
          )
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = splashEmeraldDark.copy(alpha = 0.85f),
          border = BorderStroke(1.dp, splashGoldLight.copy(alpha = 0.78f)),
          modifier = Modifier
            .scale(btnScale)
            .defaultMinSize(minWidth = 76.dp, minHeight = 48.dp)
            .clickable(
              interactionSource = interactionSource,
              indication = null,
              onClick = triggerExit
            )
            .testTag("sakina_start_day_button")
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(
              text = if (isArabic) "تخطي" else "Enter",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = splashGoldLight
            )
          }
        }
      }
    }
  }
}

@Composable
private fun NoorGoldMosqueBookEmblem(
  modifier: Modifier = Modifier,
  goldLight: Color,
  goldMid: Color
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f

    // Warm golden ambient glow behind mosque emblem
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(goldLight.copy(alpha = 0.35f), Color.Transparent),
        center = Offset(cx, h * 0.50f),
        radius = w * 0.45f
      ),
      radius = w * 0.45f,
      center = Offset(cx, h * 0.50f)
    )

    // Outer pointed Mihrab frame outline
    val archPath = Path().apply {
      moveTo(cx, h * 0.06f)
      cubicTo(cx + w * 0.28f, h * 0.16f, w * 0.84f, h * 0.30f, w * 0.84f, h * 0.46f)
      lineTo(w * 0.80f, h * 0.72f)
      lineTo(cx, h * 0.86f)
      lineTo(w * 0.20f, h * 0.72f)
      lineTo(w * 0.16f, h * 0.46f)
      cubicTo(w * 0.16f, h * 0.30f, cx - w * 0.28f, h * 0.16f, cx, h * 0.06f)
      close()
    }
    drawPath(
      path = archPath,
      brush = Brush.verticalGradient(listOf(goldLight, goldMid)),
      style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
    )

    // Crescent at top of mosque dome
    drawArc(
      color = goldLight,
      startAngle = 25f,
      sweepAngle = 240f,
      useCenter = false,
      topLeft = Offset(cx - w * 0.06f, h * 0.22f),
      size = Size(w * 0.12f, w * 0.12f),
      style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
    )

    // Illuminated mosque dome & central door
    val domePath = Path().apply {
      moveTo(cx, h * 0.37f)
      cubicTo(cx + w * 0.16f, h * 0.42f, cx + w * 0.21f, h * 0.52f, cx + w * 0.21f, h * 0.67f)
      lineTo(cx - w * 0.21f, h * 0.67f)
      cubicTo(cx - w * 0.21f, h * 0.52f, cx - w * 0.16f, h * 0.42f, cx, h * 0.37f)
      close()
    }
    drawPath(
      path = domePath,
      brush = Brush.verticalGradient(listOf(goldLight, goldMid))
    )

    // Mosque doorway inner arch
    drawPath(
      path = Path().apply {
        moveTo(cx, h * 0.49f)
        quadraticTo(cx + w * 0.09f, h * 0.53f, cx + w * 0.08f, h * 0.67f)
        lineTo(cx - w * 0.08f, h * 0.67f)
        quadraticTo(cx - w * 0.09f, h * 0.53f, cx, h * 0.49f)
        close()
      },
      color = EmeraldDeep
    )

    // Open Book wings cradling base of mosque
    val leftPage = Path().apply {
      moveTo(cx - 3.dp.toPx(), h * 0.72f)
      quadraticTo(w * 0.25f, h * 0.66f, w * 0.11f, h * 0.72f)
      quadraticTo(w * 0.25f, h * 0.84f, cx - 3.dp.toPx(), h * 0.89f)
      close()
    }
    val rightPage = Path().apply {
      moveTo(cx + 3.dp.toPx(), h * 0.72f)
      quadraticTo(w * 0.75f, h * 0.66f, w * 0.89f, h * 0.72f)
      quadraticTo(w * 0.75f, h * 0.84f, cx + 3.dp.toPx(), h * 0.89f)
      close()
    }
    drawPath(leftPage, brush = Brush.linearGradient(listOf(goldLight, goldMid)))
    drawPath(rightPage, brush = Brush.linearGradient(listOf(goldLight, goldMid)))
  }
}
