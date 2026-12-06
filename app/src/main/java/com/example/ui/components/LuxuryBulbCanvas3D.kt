package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldDeep
import com.example.ui.theme.SplashCharcoalDeep
import com.example.ui.theme.SplashChromeHighlight
import com.example.ui.theme.SplashDarkChrome
import com.example.ui.theme.SplashGoldBronze
import com.example.ui.theme.SplashGoldLight
import com.example.ui.theme.SplashPearlWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Photorealistic 3D smart glass light bulb with dark-chrome & champagne-gold socket,
 * transparent specular glass envelope, inner illuminated dual filament, cinematic light beams,
 * and circular light shockwave.
 */
@Composable
fun LuxuryBulbCanvas3D(
  glowIntensity: Float,
  pressDepth: Float,
  floatOffsetPx: Float,
  tiltDegrees: Float,
  shockwaveProgress: Float,
  isInteractive: Boolean,
  bulbAlpha: Float,
  bulbScale: Float,
  contentDescriptionText: String,
  onBulbClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val interactionSource = remember { MutableInteractionSource() }
  val pressedScale = 1f - (pressDepth * 0.085f)
  val pressedTranslationY = pressDepth * 14f

  Box(
    modifier = modifier
      .size(240.dp, 290.dp)
      .graphicsLayer {
        alpha = bulbAlpha.coerceIn(0f, 1f)
        scaleX = bulbScale * pressedScale
        scaleY = bulbScale * pressedScale
        translationY = floatOffsetPx + pressedTranslationY
        rotationZ = tiltDegrees * (1f - pressDepth * 0.6f)
        rotationX = pressDepth * 7f
        cameraDistance = 14f * density
      }
      .semantics {
        contentDescription = contentDescriptionText
        role = Role.Button
      }
      .testTag("splash_bulb_trigger")
      .clickable(
        enabled = isInteractive,
        interactionSource = interactionSource,
        indication = null,
        onClick = onBulbClick
      ),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val cx = w * 0.5f
      val globeRadius = w * 0.305f
      val globeCenterY = h * 0.39f
      val normalizedGlow = glowIntensity.coerceIn(0.08f, 1.5f)

      // 1. Ambient outer champagne-white halo around the smart bulb
      val haloRadius = globeRadius * (2.05f + normalizedGlow * 1.15f)
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            SplashPearlWhite.copy(alpha = (0.14f + normalizedGlow * 0.30f).coerceIn(0f, 0.72f)),
            SplashGoldLight.copy(alpha = (0.09f + normalizedGlow * 0.24f).coerceIn(0f, 0.56f)),
            ChampagneGold.copy(alpha = (0.05f + normalizedGlow * 0.14f).coerceIn(0f, 0.32f)),
            Color.Transparent
          ),
          center = Offset(cx, globeCenterY),
          radius = haloRadius
        ),
        radius = haloRadius,
        center = Offset(cx, globeCenterY)
      )

      // 2. Cinematic volumetric light beams radiating during ignition
      if (normalizedGlow > 0.34f) {
        val beamAlpha = ((normalizedGlow - 0.34f) * 0.42f).coerceIn(0f, 0.52f)
        drawVolumetricLightBeams(
          center = Offset(cx, globeCenterY),
          maxLength = globeRadius * (2.6f + normalizedGlow * 0.9f),
          alpha = beamAlpha
        )
      }

      // 3. Expanding circular light wave from the bulb core
      if (shockwaveProgress in 0.01f..0.99f) {
        val waveRadius = globeRadius * 0.45f + shockwaveProgress * (w * 1.65f)
        val waveAlpha = (1f - shockwaveProgress) * 0.78f
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              Color.Transparent,
              ChampagneGoldBright.copy(alpha = waveAlpha * 0.32f),
              SplashPearlWhite.copy(alpha = waveAlpha * 0.78f),
              Color.Transparent
            ),
            center = Offset(cx, globeCenterY),
            radius = waveRadius
          ),
          radius = waveRadius,
          center = Offset(cx, globeCenterY),
          style = Stroke(width = (10f * (1f - shockwaveProgress * 0.5f)).coerceAtLeast(2f))
        )
      }

      // 4. Glass Envelope Path (teardrop bulb contour tapering cleanly into collar)
      val collarTopY = globeCenterY + globeRadius * 1.07f
      val collarWidth = globeRadius * 0.78f
      val glassPath = buildBulbGlassPath(
        cx = cx,
        cy = globeCenterY,
        r = globeRadius,
        collarTopY = collarTopY,
        collarHalfW = collarWidth * 0.5f
      )

      // Translucent smoked luxury glass interior + optical Fresnel edge bounce
      drawPath(
        path = glassPath,
        brush = Brush.radialGradient(
          colors = listOf(
            SplashGoldLight.copy(alpha = (0.06f + normalizedGlow * 0.38f).coerceIn(0f, 0.72f)),
            ChampagneGold.copy(alpha = (0.04f + normalizedGlow * 0.16f).coerceIn(0f, 0.34f)),
            SplashDarkChrome.copy(alpha = 0.28f),
            SplashCharcoalDeep.copy(alpha = 0.52f)
          ),
          center = Offset(cx, globeCenterY - globeRadius * 0.12f),
          radius = globeRadius * 1.15f
        )
      )

      // Glass interior rim shadow + bright specular shell outline
      drawPath(
        path = glassPath,
        brush = Brush.linearGradient(
          colors = listOf(
            SplashPearlWhite.copy(alpha = 0.62f),
            ChampagneGoldBright.copy(alpha = 0.35f + normalizedGlow * 0.22f),
            SplashChromeHighlight.copy(alpha = 0.42f),
            SplashPearlWhite.copy(alpha = 0.52f)
          ),
          start = Offset(cx - globeRadius, globeCenterY - globeRadius),
          end = Offset(cx + globeRadius, collarTopY)
        ),
        style = Stroke(width = 2.6f)
      )

      // 5. Internal transparent glass stem & filament mount leads
      val stemBaseY = collarTopY
      val filamentY = globeCenterY - globeRadius * 0.04f
      drawInnerGlassStemAndFilament(
        cx = cx,
        globeCenterY = globeCenterY,
        globeRadius = globeRadius,
        stemBaseY = stemBaseY,
        filamentY = filamentY,
        glowIntensity = normalizedGlow
      )

      // 6. Photorealistic 3D Softbox Specular Glass Reflections (drawn over filament for real depth)
      drawGlassSpecularHighlights(
        cx = cx,
        cy = globeCenterY,
        r = globeRadius,
        glow = normalizedGlow
      )

      // 7. Precision Dark Chrome & Champagne Gold Ribbed Screw Socket
      drawChromeAndGoldSocket(
        cx = cx,
        collarTopY = collarTopY,
        collarWidth = collarWidth,
        totalHeight = globeRadius * 0.84f,
        glow = normalizedGlow
      )
    }
  }
}

private fun buildBulbGlassPath(
  cx: Float,
  cy: Float,
  r: Float,
  collarTopY: Float,
  collarHalfW: Float
): Path {
  val topY = cy - r
  return Path().apply {
    moveTo(cx, topY)
    // Upper-right dome
    cubicTo(
      cx + r * 0.62f, topY,
      cx + r * 1.04f, cy - r * 0.42f,
      cx + r * 0.98f, cy + r * 0.16f
    )
    // Right neck taper into metallic collar
    cubicTo(
      cx + r * 0.90f, cy + r * 0.58f,
      cx + collarHalfW * 1.06f, collarTopY - r * 0.24f,
      cx + collarHalfW, collarTopY
    )
    lineTo(cx - collarHalfW, collarTopY)
    // Left neck taper upward
    cubicTo(
      cx - collarHalfW * 1.06f, collarTopY - r * 0.24f,
      cx - r * 0.90f, cy + r * 0.58f,
      cx - r * 0.98f, cy + r * 0.16f
    )
    // Upper-left dome back to apex
    cubicTo(
      cx - r * 1.04f, cy - r * 0.42f,
      cx - r * 0.62f, topY,
      cx, topY
    )
    close()
  }
}

private fun DrawScope.drawVolumetricLightBeams(
  center: Offset,
  maxLength: Float,
  alpha: Float
) {
  val rayAngles = floatArrayOf(-55f, -22f, 12f, 48f, 130f, 168f, -155f, -112f)
  rayAngles.forEachIndexed { idx, deg ->
    rotate(degrees = deg, pivot = center) {
      val coneHalf = if (idx % 2 == 0) 22f else 14f
      val len = if (idx % 2 == 0) maxLength else maxLength * 0.78f
      val rayPath = Path().apply {
        moveTo(center.x, center.y)
        lineTo(center.x + len, center.y - coneHalf)
        lineTo(center.x + len, center.y + coneHalf)
        close()
      }
      drawPath(
        path = rayPath,
        brush = Brush.horizontalGradient(
          colors = listOf(
            SplashPearlWhite.copy(alpha = alpha * 0.55f),
            ChampagneGoldBright.copy(alpha = alpha * 0.24f),
            Color.Transparent
          ),
          startX = center.x,
          endX = center.x + len
        )
      )
    }
  }
}

private fun DrawScope.drawInnerGlassStemAndFilament(
  cx: Float,
  globeCenterY: Float,
  globeRadius: Float,
  stemBaseY: Float,
  filamentY: Float,
  glowIntensity: Float
) {
  val stemTopY = globeCenterY + globeRadius * 0.28f
  val stemPath = Path().apply {
    moveTo(cx - globeRadius * 0.13f, stemBaseY)
    lineTo(cx - globeRadius * 0.065f, stemTopY)
    lineTo(cx + globeRadius * 0.065f, stemTopY)
    lineTo(cx + globeRadius * 0.13f, stemBaseY)
    close()
  }
  drawPath(
    path = stemPath,
    brush = Brush.horizontalGradient(
      colors = listOf(
        SplashChromeHighlight.copy(alpha = 0.28f),
        SplashPearlWhite.copy(alpha = 0.45f),
        SplashDarkChrome.copy(alpha = 0.35f)
      ),
      startX = cx - globeRadius * 0.13f,
      endX = cx + globeRadius * 0.13f
    )
  )

  // Support molybdenum/gold wire posts
  val leftPostTop = Offset(cx - globeRadius * 0.22f, filamentY + globeRadius * 0.06f)
  val rightPostTop = Offset(cx + globeRadius * 0.22f, filamentY + globeRadius * 0.06f)
  val stemLeftAnchor = Offset(cx - globeRadius * 0.05f, stemTopY)
  val stemRightAnchor = Offset(cx + globeRadius * 0.05f, stemTopY)

  drawLine(
    color = ChampagneGold.copy(alpha = 0.72f),
    start = stemLeftAnchor,
    end = leftPostTop,
    strokeWidth = 2.4f,
    cap = StrokeCap.Round
  )
  drawLine(
    color = ChampagneGold.copy(alpha = 0.72f),
    start = stemRightAnchor,
    end = rightPostTop,
    strokeWidth = 2.4f,
    cap = StrokeCap.Round
  )

  // Luminous core bloom behind coiled filament
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(
        SplashPearlWhite.copy(alpha = (0.35f + glowIntensity * 0.55f).coerceIn(0f, 0.96f)),
        SplashGoldLight.copy(alpha = (0.24f + glowIntensity * 0.45f).coerceIn(0f, 0.85f)),
        ChampagneGold.copy(alpha = (0.10f + glowIntensity * 0.25f).coerceIn(0f, 0.45f)),
        Color.Transparent
      ),
      center = Offset(cx, filamentY - globeRadius * 0.06f),
      radius = globeRadius * (0.45f + glowIntensity * 0.32f)
    ),
    radius = globeRadius * (0.45f + glowIntensity * 0.32f),
    center = Offset(cx, filamentY - globeRadius * 0.06f)
  )

  // Sculpted helical dual-arch filament
  val filamentArch = Path().apply {
    moveTo(leftPostTop.x, leftPostTop.y)
    val segments = 14
    val spanX = rightPostTop.x - leftPostTop.x
    for (i in 1..segments) {
      val t = i.toFloat() / segments.toFloat()
      val baseX = leftPostTop.x + spanX * t
      val archY = filamentY - sin(t * PI.toFloat()) * (globeRadius * 0.30f)
      val coilOffset = sin(t * PI.toFloat() * 10f) * (globeRadius * 0.045f)
      lineTo(baseX, archY + coilOffset)
    }
  }

  // Outer filament glow stroke
  drawPath(
    path = filamentArch,
    color = ChampagneGoldBright.copy(alpha = (0.45f + glowIntensity * 0.50f).coerceIn(0f, 0.95f)),
    style = Stroke(
      width = 6.5f + glowIntensity * 3.5f,
      cap = StrokeCap.Round,
      join = StrokeJoin.Round
    )
  )
  // Hot white-gold filament core stroke
  drawPath(
    path = filamentArch,
    color = SplashPearlWhite.copy(alpha = (0.55f + glowIntensity * 0.45f).coerceIn(0f, 1f)),
    style = Stroke(
      width = 2.6f + glowIntensity * 1.1f,
      cap = StrokeCap.Round,
      join = StrokeJoin.Round
    )
  )

  // Secondary vertical central LED rod for smart-bulb aesthetic
  drawLine(
    brush = Brush.verticalGradient(
      colors = listOf(
        SplashPearlWhite.copy(alpha = (0.45f + glowIntensity * 0.50f).coerceIn(0f, 0.95f)),
        ChampagneGoldBright.copy(alpha = (0.35f + glowIntensity * 0.45f).coerceIn(0f, 0.90f))
      )
    ),
    start = Offset(cx, filamentY - globeRadius * 0.16f),
    end = Offset(cx, stemTopY + 4f),
    strokeWidth = 3.2f,
    cap = StrokeCap.Round
  )
}

private fun DrawScope.drawGlassSpecularHighlights(
  cx: Float,
  cy: Float,
  r: Float,
  glow: Float
) {
  // Primary upper-left studio softbox reflection crescent
  val leftCrescent = Path().apply {
    moveTo(cx - r * 0.64f, cy - r * 0.50f)
    cubicTo(
      cx - r * 0.86f, cy - r * 0.18f,
      cx - r * 0.84f, cy + r * 0.22f,
      cx - r * 0.56f, cy + r * 0.54f
    )
  }
  drawPath(
    path = leftCrescent,
    brush = Brush.verticalGradient(
      colors = listOf(
        SplashPearlWhite.copy(alpha = (0.56f + glow * 0.18f).coerceIn(0f, 0.82f)),
        SplashGoldLight.copy(alpha = 0.22f),
        Color.Transparent
      )
    ),
    style = Stroke(width = r * 0.085f, cap = StrokeCap.Round)
  )

  // Crisp upper-right secondary rim highlight
  val rightRim = Path().apply {
    moveTo(cx + r * 0.68f, cy - r * 0.42f)
    cubicTo(
      cx + r * 0.85f, cy - r * 0.12f,
      cx + r * 0.82f, cy + r * 0.18f,
      cx + r * 0.65f, cy + r * 0.40f
    )
  }
  drawPath(
    path = rightRim,
    color = ChampagneGoldBright.copy(alpha = (0.28f + glow * 0.20f).coerceIn(0f, 0.58f)),
    style = Stroke(width = r * 0.036f, cap = StrokeCap.Round)
  )

  // Specular top dome gleam dot
  drawCircle(
    color = SplashPearlWhite.copy(alpha = 0.62f),
    radius = r * 0.055f,
    center = Offset(cx - r * 0.44f, cy - r * 0.66f)
  )
}

private fun DrawScope.drawChromeAndGoldSocket(
  cx: Float,
  collarTopY: Float,
  collarWidth: Float,
  totalHeight: Float,
  glow: Float
) {
  val left = cx - collarWidth * 0.5f
  val collarHeight = totalHeight * 0.26f

  // Upper precision chamfered collar (Dark Chrome + Champagne Gold trim ring)
  drawRoundRect(
    brush = Brush.horizontalGradient(
      colors = listOf(
        SplashDarkChrome,
        SplashChromeHighlight,
        SplashPearlWhite.copy(alpha = 0.48f),
        SplashDarkChrome,
        SplashCharcoalDeep
      ),
      startX = left,
      endX = left + collarWidth
    ),
    topLeft = Offset(left, collarTopY - 2f),
    size = Size(collarWidth, collarHeight),
    cornerRadius = CornerRadius(8f, 8f)
  )

  // Champagne Gold luxury accent band right below collar
  drawRect(
    brush = Brush.horizontalGradient(
      colors = listOf(
        SplashGoldBronze,
        ChampagneGold,
        SplashGoldLight,
        ChampagneGoldBright,
        SplashGoldBronze
      ),
      startX = left,
      endX = left + collarWidth
    ),
    topLeft = Offset(left + 2f, collarTopY + collarHeight - 3f),
    size = Size(collarWidth - 4f, 6.5f)
  )

  // 4 metallic ribbed E27 screw threads
  val threadTop = collarTopY + collarHeight + 5f
  val threadCount = 4
  val threadPitch = (totalHeight * 0.54f) / threadCount
  val threadWidth = collarWidth * 0.88f
  val threadLeft = cx - threadWidth * 0.5f

  for (i in 0 until threadCount) {
    val y = threadTop + i * threadPitch
    // Shadow trough
    drawRoundRect(
      color = SplashCharcoalDeep,
      topLeft = Offset(threadLeft + 2f, y + threadPitch * 0.45f),
      size = Size(threadWidth - 4f, threadPitch * 0.42f),
      cornerRadius = CornerRadius(6f, 6f)
    )
    // Metallic rib face blending Dark Chrome & Champagne Gold highlight
    drawRoundRect(
      brush = Brush.horizontalGradient(
        colors = listOf(
          SplashDarkChrome,
          SplashChromeHighlight,
          ChampagneGoldBright.copy(alpha = 0.65f + glow * 0.2f),
          SplashDarkChrome,
          SplashCharcoalDeep
        ),
        startX = threadLeft,
        endX = threadLeft + threadWidth
      ),
      topLeft = Offset(threadLeft, y),
      size = Size(threadWidth, threadPitch * 0.68f),
      cornerRadius = CornerRadius(10f, 10f)
    )
  }

  // Insulator cone + golden bottom electrical contact pin
  val insulatorY = threadTop + threadCount * threadPitch + 2f
  val baseW = threadWidth * 0.66f
  val insulatorPath = Path().apply {
    moveTo(cx - baseW * 0.5f, insulatorY)
    lineTo(cx + baseW * 0.5f, insulatorY)
    lineTo(cx + baseW * 0.24f, insulatorY + totalHeight * 0.16f)
    lineTo(cx - baseW * 0.24f, insulatorY + totalHeight * 0.16f)
    close()
  }
  drawPath(
    path = insulatorPath,
    brush = Brush.horizontalGradient(
      colors = listOf(SplashDarkChrome, SplashChromeHighlight, SplashDarkChrome),
      startX = cx - baseW * 0.5f,
      endX = cx + baseW * 0.5f
    )
  )
  drawRoundRect(
    brush = Brush.horizontalGradient(
      colors = listOf(ChampagneGoldDeep, ChampagneGoldBright, ChampagneGoldDeep),
      startX = cx - baseW * 0.24f,
      endX = cx + baseW * 0.24f
    ),
    topLeft = Offset(cx - baseW * 0.22f, insulatorY + totalHeight * 0.15f),
    size = Size(baseW * 0.44f, totalHeight * 0.08f),
    cornerRadius = CornerRadius(6f, 6f)
  )
}
