package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MamoThemeExtras
import com.example.voice.VoiceAssistantPhase
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * 3D layered metallic emerald & gold microphone orb shared across the app and inside the sheet.
 */
@Composable
fun VoiceOrb3D(
  phase: VoiceAssistantPhase,
  liveRmsNormalized: Float,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  orbSize: Dp = 62.dp,
  testTag: String = "floating_voice_orb",
  contentDescriptionText: String = "المساعد الصوتي الذكي المحلي"
) {
  val extras = MamoThemeExtras.colors
  val primaryColor = MaterialTheme.colorScheme.primary
  val goldColor = extras.goldAccent
  val errorColor = MaterialTheme.colorScheme.error

  val interaction = remember { MutableInteractionSource() }
  val isPressed by interaction.collectIsPressedAsState()

  val isActiveMotion = phase == VoiceAssistantPhase.LISTENING ||
    phase == VoiceAssistantPhase.PROCESSING ||
    phase == VoiceAssistantPhase.SPEAKING

  val transition = rememberInfiniteTransition(label = "voiceOrbTransition")
  val pulse by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (phase == VoiceAssistantPhase.LISTENING) 900 else 1500, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "voiceOrbPulse"
  )
  val orbitAngle by transition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 3600, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "voiceOrbAngle"
  )

  val pressScale by animateFloatAsState(
    targetValue = when {
      isPressed -> 0.88f
      phase == VoiceAssistantPhase.LISTENING -> 1.06f + (liveRmsNormalized * 0.08f)
      else -> 1f
    },
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
    label = "voiceOrbScale"
  )

  val coreTop by animateColorAsState(
    targetValue = when (phase) {
      VoiceAssistantPhase.LISTENING -> Color(0xFF19A974)
      VoiceAssistantPhase.PROCESSING -> goldColor
      VoiceAssistantPhase.SPEAKING -> primaryColor
      VoiceAssistantPhase.AWAITING_CONFIRMATION -> Color(0xFFD98A1A)
      VoiceAssistantPhase.ERROR -> errorColor
      VoiceAssistantPhase.IDLE -> primaryColor
    },
    label = "voiceOrbTopColor"
  )

  val icon = when (phase) {
    VoiceAssistantPhase.LISTENING -> Icons.Filled.Stop
    VoiceAssistantPhase.SPEAKING, VoiceAssistantPhase.PROCESSING -> Icons.Filled.GraphicEq
    else -> Icons.Filled.Mic
  }

  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .size(orbSize + 14.dp)
      .graphicsLayer {
        scaleX = pressScale
        scaleY = pressScale
      }
      .clip(CircleShape)
      .clickable(interactionSource = interaction, indication = null, onClick = onClick)
      .semantics { contentDescription = contentDescriptionText }
      .testTag(testTag),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val c = center
      val baseRadius = (size.minDimension * 0.38f)

      // Outer 3D energy halo
      val haloRadius = if (isActiveMotion) {
        baseRadius + 4.dp.toPx() + (pulse * 6.dp.toPx()) + (liveRmsNormalized * 6.dp.toPx())
      } else {
        baseRadius + 3.dp.toPx() + (pulse * 2.dp.toPx())
      }
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            goldColor.copy(alpha = if (isActiveMotion) 0.42f else 0.18f),
            coreTop.copy(alpha = if (isActiveMotion) 0.22f else 0.08f),
            Color.Transparent
          ),
          center = c,
          radius = haloRadius
        ),
        center = c,
        radius = haloRadius
      )

      // Drop shadow for floating 3D depth
      drawCircle(
        color = Color.Black.copy(alpha = 0.28f),
        radius = baseRadius * 0.96f,
        center = Offset(c.x, c.y + 3.dp.toPx())
      )

      // Outer golden bezel ring
      drawCircle(
        brush = Brush.sweepGradient(
          colors = listOf(
            goldColor,
            Color(0xFFFFF1B8),
            goldColor.copy(alpha = 0.72f),
            goldColor
          ),
          center = c
        ),
        radius = baseRadius,
        center = c,
        style = Stroke(width = 2.6.dp.toPx())
      )

      // Rotating orbital arc while processing / listening
      if (isActiveMotion) {
        drawArc(
          color = Color(0xFFFFF3C4),
          startAngle = orbitAngle,
          sweepAngle = 72f,
          useCenter = false,
          topLeft = Offset(c.x - baseRadius - 2.dp.toPx(), c.y - baseRadius - 2.dp.toPx()),
          size = Size((baseRadius + 2.dp.toPx()) * 2f, (baseRadius + 2.dp.toPx()) * 2f),
          style = Stroke(width = 2.dp.toPx())
        )
      }

      // Main 3D sphere shading
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            coreTop.copy(alpha = 0.98f),
            coreTop.copy(alpha = 0.85f),
            Color(0xFF062C1E)
          ),
          center = Offset(c.x - baseRadius * 0.28f, c.y - baseRadius * 0.30f),
          radius = baseRadius * 1.4f
        ),
        radius = baseRadius - 1.5.dp.toPx(),
        center = c
      )

      // Top-left 3D specular gloss sheen
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            Color.White.copy(alpha = 0.44f),
            Color.White.copy(alpha = 0.08f),
            Color.Transparent
          ),
          center = Offset(c.x - baseRadius * 0.30f, c.y - baseRadius * 0.34f),
          radius = baseRadius * 0.55f
        ),
        radius = baseRadius * 0.55f,
        center = Offset(c.x - baseRadius * 0.28f, c.y - baseRadius * 0.30f)
      )
    }

    Icon(
      imageVector = icon,
      contentDescription = contentDescriptionText,
      tint = Color.White,
      modifier = Modifier.size(orbSize * 0.43f)
    )
  }
}

/**
 * Compact, accessible 48dp+ inline context microphone placed inside every app screen.
 * Connects to the same shared [OfflineVoiceAssistantViewModel] with current screen context.
 */
@Composable
fun InlineVoiceMicButton(
  tagSuffix: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  isListeningHere: Boolean = false,
  contentDescriptionText: String = "الميكروفون الذكي لهذه الشاشة"
) {
  val extras = MamoThemeExtras.colors
  val bg = if (isListeningHere) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
  val fg = if (isListeningHere) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary

  Surface(
    color = bg,
    shape = CircleShape,
    tonalElevation = if (isListeningHere) 6.dp else 2.dp,
    shadowElevation = if (isListeningHere) 6.dp else 2.dp,
    border = BorderStroke(
      width = if (isListeningHere) 1.8.dp else 1.dp,
      color = extras.goldAccent.copy(alpha = if (isListeningHere) 0.95f else 0.55f)
    ),
    modifier = modifier
      .minimumInteractiveComponentSize()
      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      .clip(CircleShape)
      .clickable(onClick = onClick)
      .semantics { contentDescription = contentDescriptionText }
      .testTag("inline_voice_mic_$tagSuffix")
  ) {
    Box(
      modifier = Modifier.size(48.dp),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = if (isListeningHere) Icons.Filled.GraphicEq else Icons.Filled.Mic,
        contentDescription = contentDescriptionText,
        tint = fg,
        modifier = Modifier.size(22.dp)
      )
    }
  }
}

/**
 * Smooth multi-bar audio equalizer reacting dynamically to live mic RMS or assistant TTS cadence.
 */
@Composable
fun VoiceWaveformVisualizer(
  phase: VoiceAssistantPhase,
  liveRmsNormalized: Float,
  modifier: Modifier = Modifier
) {
  val extras = MamoThemeExtras.colors
  val primary = MaterialTheme.colorScheme.primary
  val gold = extras.goldAccent

  val animTransition = rememberInfiniteTransition(label = "waveformFlow")
  val wavePhase by animTransition.animateFloat(
    initialValue = 0f,
    targetValue = (2f * PI).toFloat(),
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1200, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "wavePhase"
  )

  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(50.dp)
      .testTag("voice_waveform_canvas")
  ) {
    val barCount = 28
    val spacing = size.width / (barCount * 1.45f)
    val barWidth = (size.width / barCount) * 0.58f
    val midY = size.height / 2f

    for (i in 0 until barCount) {
      val normIndex = i.toFloat() / (barCount - 1).coerceAtLeast(1)
      val envelope = sin(normIndex * PI).toFloat().coerceAtLeast(0.18f)
      val harmonic = abs(sin(wavePhase + i * 0.45f))

      val amplitude = when (phase) {
        VoiceAssistantPhase.LISTENING -> {
          val liveBoost = (liveRmsNormalized * 1.15f + 0.14f).coerceIn(0.14f, 1f)
          (harmonic * 0.65f + 0.35f) * liveBoost * envelope
        }
        VoiceAssistantPhase.PROCESSING, VoiceAssistantPhase.SPEAKING -> {
          (harmonic * 0.7f + 0.25f) * 0.85f * envelope
        }
        else -> 0.12f * envelope
      }

      val barH = (size.height * 0.88f * amplitude).coerceAtLeast(5.dp.toPx())
      val x = i * (barWidth + spacing * 0.55f) + spacing * 0.5f
      val barColor = if (i % 3 == 0) gold else primary

      drawRoundRect(
        color = barColor.copy(alpha = if (phase == VoiceAssistantPhase.IDLE) 0.45f else 0.92f),
        topLeft = Offset(x, midY - barH / 2f),
        size = Size(barWidth, barH),
        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
      )
    }
  }
}
