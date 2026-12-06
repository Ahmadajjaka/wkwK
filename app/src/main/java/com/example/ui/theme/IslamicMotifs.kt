package com.example.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Subtle Islamic geometric lattice (Rub el Hizb octagonal grid) drawn cleanly with Canvas.
 */
@Composable
fun IslamicGeometricBackground(
  modifier: Modifier = Modifier,
  tint: Color = MamoThemeExtras.colors.goldAccent.copy(alpha = 0.08f)
) {
  Canvas(modifier = modifier.fillMaxSize()) {
    val step = 72.dp.toPx()
    val cols = (size.width / step).toInt() + 2
    val rows = (size.height / step).toInt() + 2
    val radius = step * 0.34f
    for (r in 0..rows) {
      for (c in 0..cols) {
        val cx = c * step + if (r % 2 == 1) step * 0.5f else 0f
        val cy = r * step
        drawRubElHizb(Offset(cx, cy), radius, tint, strokeWidth = 1.1.dp.toPx())
      }
    }
  }
}

fun DrawScope.drawRubElHizb(
  center: Offset,
  radius: Float,
  color: Color,
  strokeWidth: Float = 2f
) {
  val half = radius * 0.72f
  drawRect(
    color = color,
    topLeft = Offset(center.x - half, center.y - half),
    size = Size(half * 2f, half * 2f),
    style = Stroke(width = strokeWidth)
  )
  rotate(45f, pivot = center) {
    drawRect(
      color = color,
      topLeft = Offset(center.x - half, center.y - half),
      size = Size(half * 2f, half * 2f),
      style = Stroke(width = strokeWidth)
    )
  }
}

/**
 * Animated 3D-style rotating gold Islamic star & crescent emblem for Splash & Audio Player.
 */
@Composable
fun RotatingIslamicStarMedallion(
  modifier: Modifier = Modifier,
  rotationAngle: Float,
  tiltScaleX: Float = 1f,
  primaryColor: Color = ChampagneGold,
  secondaryColor: Color = EmeraldPrimary
) {
  Canvas(modifier = modifier) {
    val minDim = size.minDimension
    val center = Offset(size.width / 2f, size.height / 2f)
    val outerRadius = minDim * 0.44f

    // Outer ambient halo
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(primaryColor.copy(alpha = 0.28f), Color.Transparent),
        center = center,
        radius = outerRadius * 1.15f
      ),
      radius = outerRadius * 1.15f,
      center = center
    )

    // Simulated 3D perspective width via tiltScaleX
    val rx = outerRadius * tiltScaleX.coerceIn(0.25f, 1.0f)
    rotate(rotationAngle, pivot = center) {
      val path1 = Path().apply {
        val pts = 8
        for (i in 0 until pts) {
          val a = (i * 45.0) * PI / 180.0
          val r = if (i % 2 == 0) rx else rx * 0.56f
          val x = center.x + (r * cos(a)).toFloat()
          val y = center.y + (outerRadius * (if (i % 2 == 0) 1f else 0.56f) * sin(a)).toFloat()
          if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
      }
      drawPath(
        path = path1,
        brush = Brush.linearGradient(
          colors = listOf(ChampagneGoldBright, primaryColor, ChampagneGoldDeep)
        ),
        style = Stroke(width = 4.dp.toPx())
      )
      drawRubElHizb(
        center = center,
        radius = outerRadius * 0.72f * tiltScaleX.coerceIn(0.4f, 1f),
        color = primaryColor.copy(alpha = 0.85f),
        strokeWidth = 2.5.dp.toPx()
      )
    }

    // Inner emerald jewel disk
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(EmeraldBright, secondaryColor, EmeraldDeep),
        center = center,
        radius = outerRadius * 0.44f
      ),
      radius = outerRadius * 0.44f,
      center = center
    )
    drawCircle(
      color = ChampagneGoldBright,
      radius = outerRadius * 0.44f,
      center = center,
      style = Stroke(width = 2.dp.toPx())
    )
  }
}

/**
 * Animated golden audio waveform equalizer shown during Quran recitation playback.
 */
@Composable
fun AnimatedAudioWaveform(
  isPlaying: Boolean,
  modifier: Modifier = Modifier,
  barColor: Color = MamoThemeExtras.colors.goldAccent
) {
  val transition = rememberInfiniteTransition(label = "waveform")
  val phase by transition.animateFloat(
    initialValue = 0f,
    targetValue = (2 * PI).toFloat(),
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1200, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "wavePhase"
  )

  Canvas(modifier = modifier) {
    val barCount = 18
    val spacing = size.width / barCount
    val barWidth = spacing * 0.52f
    for (i in 0 until barCount) {
      val fraction = if (isPlaying) {
        0.25f + 0.7f * ((sin(phase + i * 0.65f) + 1f) / 2f)
      } else {
        0.22f
      }
      val barHeight = size.height * fraction
      val left = i * spacing + (spacing - barWidth) / 2f
      val top = (size.height - barHeight) / 2f
      drawRoundRect(
        color = barColor.copy(alpha = if (isPlaying) 0.9f else 0.4f),
        topLeft = Offset(left, top),
        size = Size(barWidth, barHeight),
        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
      )
    }
  }
}
