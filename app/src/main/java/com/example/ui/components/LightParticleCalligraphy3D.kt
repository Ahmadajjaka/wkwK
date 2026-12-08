package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldDeep
import com.example.ui.theme.SplashGoldBronze
import com.example.ui.theme.SplashGoldDarkShadow
import com.example.ui.theme.SplashGoldLight
import com.example.ui.theme.SplashPearlWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

const val EXACT_DESIGNER_NAME = "الحجة نفّوس يوسف شيخو النبهان"

data class NormalizedGlyphPoint(
  val x: Float,
  val y: Float,
  val sizeWeight: Float,
  val delayWeight: Float
)

data class AmbientLightParticle(
  val startX: Float,
  val startY: Float,
  val driftRadius: Float,
  val speedMul: Float,
  val phase: Float,
  val radiusScale: Float,
  val alphaScale: Float
)

/**
 * Samples pixel coordinates of the exact Arabic calligraphy ("أحمد نوار المامو") in RTL order
 * (descending X) so golden light particles converge from right to left to sculpt the letters.
 */
fun sampleArabicGlyphTargets(
  context: Context,
  text: String = EXACT_DESIGNER_NAME,
  count: Int = 120
): List<NormalizedGlyphPoint> {
  val safeCount = count.coerceAtLeast(16)
  val sampled = runCatching {
    val bmpW = 420
    val bmpH = 128
    val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val typeface = runCatching { ResourcesCompat.getFont(context, R.font.amiri) }.getOrNull()
      ?: Typeface.DEFAULT_BOLD
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.WHITE
      textSize = 54f
      textAlign = Paint.Align.CENTER
      this.typeface = Typeface.create(typeface, Typeface.BOLD)
    }
    val metrics = paint.fontMetrics
    val baselineY = (bmpH - metrics.bottom - metrics.top) * 0.5f
    canvas.drawText(text, bmpW * 0.5f, baselineY, paint)

    val pixels = IntArray(bmpW * bmpH)
    bitmap.getPixels(pixels, 0, bmpW, 0, 0, bmpW, bmpH)
    bitmap.recycle()

    val rawPoints = ArrayList<Pair<Float, Float>>(2048)
    for (y in 2 until bmpH step 2) {
      val rowOffset = y * bmpW
      for (x in 2 until bmpW step 2) {
        val alpha = (pixels[rowOffset + x] ushr 24) and 0xFF
        if (alpha > 84) {
          rawPoints.add((x.toFloat() / bmpW.toFloat()) to (y.toFloat() / bmpH.toFloat()))
        }
      }
    }
    if (rawPoints.isEmpty()) return@runCatching emptyList<NormalizedGlyphPoint>()

    // Sort Right-to-Left (highest x first) so particles trace natural Arabic writing direction
    rawPoints.sortByDescending { it.first }
    val step = (rawPoints.size.toFloat() / safeCount.toFloat()).coerceAtLeast(1f)
    buildList {
      var idx = 0f
      while (size < safeCount && idx < rawPoints.size) {
        val pt = rawPoints[idx.toInt().coerceIn(0, rawPoints.lastIndex)]
        val rtlFraction = (1f - pt.first).coerceIn(0f, 1f)
        add(
          NormalizedGlyphPoint(
            x = pt.first,
            y = pt.second,
            sizeWeight = 0.65f + ((size % 5) * 0.14f),
            delayWeight = rtlFraction
          )
        )
        idx += step
      }
    }
  }.getOrDefault(emptyList())

  if (sampled.isNotEmpty()) return sampled

  // Deterministic RTL cursive fallback if a headless canvas skips rasterization
  return List(safeCount) { i ->
    val t = i.toFloat() / (safeCount - 1).coerceAtLeast(1).toFloat()
    val rtlX = 0.88f - t * 0.76f
    val waveY = 0.50f + sin(t * PI.toFloat() * 6f) * 0.14f
    NormalizedGlyphPoint(
      x = rtlX,
      y = waveY,
      sizeWeight = 0.7f + (i % 4) * 0.15f,
      delayWeight = t
    )
  }
}

fun buildAmbientParticles(count: Int): List<AmbientLightParticle> =
  List(count.coerceAtLeast(8)) { i ->
    val goldenAngle = i * 2.3999632f
    val norm = (i.toFloat() / count.coerceAtLeast(1).toFloat())
    AmbientLightParticle(
      startX = (0.12f + ((cos(goldenAngle) * 0.5f + 0.5f) * 0.76f)),
      startY = (0.14f + ((sin(goldenAngle * 1.37f) * 0.5f + 0.5f) * 0.72f)),
      driftRadius = 10f + (i % 6) * 4.5f,
      speedMul = 0.65f + (i % 4) * 0.25f,
      phase = goldenAngle + norm * PI.toFloat(),
      radiusScale = 0.7f + (i % 5) * 0.28f,
      alphaScale = 0.35f + (i % 3) * 0.22f
    )
  }

/**
 * Renders the 3D Embossed Gold Arabic Calligraphy ("أحمد نوار المامو") sculpted progressively
 * from Right to Left by converging light particles and a glowing pen-of-light nib, followed by
 * a luxury specular light beam sweep and smooth collapse into a focal point of light.
 */
@Composable
fun LightParticleCalligraphy3D(
  isVisible: Boolean,
  formationProgress: Float,
  beamSweepProgress: Float,
  holdShimmerPhase: Float,
  collapseProgress: Float,
  ambientPhase: Float,
  glyphTargets: List<NormalizedGlyphPoint>,
  sourceOriginRatio: Offset = Offset(0.5f, 0.42f),
  modifier: Modifier = Modifier
) {
  if (!isVisible) return

  val textMeasurer = rememberTextMeasurer()
  val textAlpha = when {
    formationProgress < 0.08f -> 0f
    collapseProgress > 0f -> (1f - collapseProgress * 1.15f).coerceIn(0f, 1f)
    else -> ((formationProgress - 0.08f) / 0.24f).coerceIn(0f, 1f)
  }

  val collapseScale = 1f - collapseProgress * 0.86f
  val settleScale = if (formationProgress < 1f) {
    0.94f + 0.06f * formationProgress
  } else {
    1f
  }

  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(210.dp)
      .padding(horizontal = 12.dp)
      .graphicsLayer {
        scaleX = settleScale * collapseScale
        scaleY = settleScale * collapseScale
      }
      .testTag("splash_formed_name_3d")
      .semantics {
        contentDescription = EXACT_DESIGNER_NAME
        text = AnnotatedString(EXACT_DESIGNER_NAME)
      },
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxWidth().height(210.dp)) {
      val w = size.width
      val h = size.height
      val center = Offset(w * 0.5f, h * 0.5f)
      val sourcePt = Offset(w * sourceOriginRatio.x, h * sourceOriginRatio.y)

      // Responsive calligraphic sizing so the full connected Arabic name never wraps or clips
      val baseFontSizeSp = when {
        w < 780f -> 30.sp
        w < 1050f -> 35.sp
        else -> 40.sp
      }

      val baseStyle = TextStyle(
        fontFamily = AmiriQuranFont,
        fontSize = baseFontSizeSp,
        fontWeight = FontWeight.ExtraBold,
        textAlign = TextAlign.Center,
        textDirection = TextDirection.Rtl
      )

      val layoutResult = textMeasurer.measure(
        text = AnnotatedString(EXACT_DESIGNER_NAME),
        style = baseStyle,
        maxLines = 1,
        constraints = Constraints(maxWidth = (w * 0.96f).toInt().coerceAtLeast(100))
      )

      val textW = layoutResult.size.width.toFloat()
      val textH = layoutResult.size.height.toFloat()
      val textTopLeft = Offset(
        x = (w - textW) * 0.5f,
        y = (h - textH) * 0.5f
      )

      // 1. Soft atmospheric gold illumination behind the forming calligraphy
      val auraAlpha = (formationProgress * 0.36f * (1f - collapseProgress * 0.65f)).coerceIn(0f, 0.42f)
      if (auraAlpha > 0.01f) {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              SplashGoldLight.copy(alpha = auraAlpha),
              ChampagneGold.copy(alpha = auraAlpha * 0.42f),
              Color.Transparent
            ),
            center = center,
            radius = w * 0.48f
          ),
          radius = w * 0.48f,
          center = center
        )
      }

      // 2. RTL Light-Pen Reveal Clip + 3D Embossed Gold Extrusion Stack
      val rtlRevealFraction = (formationProgress * 1.06f).coerceIn(0f, 1f)
      val revealLeftEdge = textTopLeft.x + textW * (1f - rtlRevealFraction)

      if (textAlpha > 0.01f && rtlRevealFraction > 0.01f) {
        val visibleRect = Rect(
          left = (revealLeftEdge - 10f).coerceAtLeast(0f),
          top = 0f,
          right = w,
          bottom = h
        )
        clipRect(
          left = visibleRect.left,
          top = visibleRect.top,
          right = visibleRect.right,
          bottom = visibleRect.bottom
        ) {
          // Deep 3D beveled shadow layers (extruding downward-right)
          for (depth in 6 downTo 1) {
            val depthColor = if (depth > 3) SplashGoldDarkShadow else SplashGoldBronze
            val depthResult = textMeasurer.measure(
              text = AnnotatedString(EXACT_DESIGNER_NAME),
              style = baseStyle.copy(color = depthColor.copy(alpha = 0.88f * textAlpha)),
              maxLines = 1,
              constraints = Constraints(maxWidth = (w * 0.96f).toInt().coerceAtLeast(100))
            )
            drawText(
              textLayoutResult = depthResult,
              topLeft = Offset(
                x = textTopLeft.x + depth * 1.4f,
                y = textTopLeft.y + depth * 1.75f
              )
            )
          }

          // Upper-left crisp pearl-gold embossed rim highlight
          val rimResult = textMeasurer.measure(
            text = AnnotatedString(EXACT_DESIGNER_NAME),
            style = baseStyle.copy(color = SplashPearlWhite.copy(alpha = 0.42f * textAlpha)),
            maxLines = 1,
            constraints = Constraints(maxWidth = (w * 0.96f).toInt().coerceAtLeast(100))
          )
          drawText(
            textLayoutResult = rimResult,
            topLeft = Offset(textTopLeft.x - 1.3f, textTopLeft.y - 1.4f)
          )

          // Front sculpted metallic 3D gold face with moving specular reflection sheen
          val activeSweep = if (beamSweepProgress in 0.01f..0.99f) {
            beamSweepProgress
          } else {
            holdShimmerPhase
          }
          val sweepX = textTopLeft.x + textW * (1.25f - activeSweep * 1.50f)
          val faceBrush = Brush.linearGradient(
            colors = listOf(
              ChampagneGoldDeep,
              ChampagneGold,
              SplashGoldLight,
              SplashPearlWhite,
              ChampagneGoldBright,
              ChampagneGold,
              ChampagneGoldDeep
            ),
            start = Offset(sweepX - textW * 0.45f, textTopLeft.y),
            end = Offset(sweepX + textW * 0.45f, textTopLeft.y + textH)
          )
          val faceResult = textMeasurer.measure(
            text = AnnotatedString(EXACT_DESIGNER_NAME),
            style = baseStyle.copy(
              brush = faceBrush,
              alpha = textAlpha,
              shadow = Shadow(
                color = ChampagneGoldBright.copy(alpha = 0.48f * textAlpha),
                offset = Offset(0f, 3f),
                blurRadius = 18f
              )
            ),
            maxLines = 1,
            constraints = Constraints(maxWidth = (w * 0.96f).toInt().coerceAtLeast(100))
          )
          drawText(
            textLayoutResult = faceResult,
            topLeft = textTopLeft
          )
        }
      }

      // 3. Pen of Light Nib travelling Right-to-Left while sculpting the name
      if (formationProgress in 0.03f..0.96f && collapseProgress < 0.1f) {
        val nibX = revealLeftEdge.coerceIn(textTopLeft.x, textTopLeft.x + textW)
        val nibY = center.y + sin(formationProgress * PI.toFloat() * 8f) * (textH * 0.16f)
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              SplashPearlWhite,
              SplashGoldLight.copy(alpha = 0.85f),
              ChampagneGold.copy(alpha = 0.35f),
              Color.Transparent
            ),
            center = Offset(nibX, nibY),
            radius = 52f
          ),
          radius = 52f,
          center = Offset(nibX, nibY)
        )
        drawLine(
          brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, SplashPearlWhite, Color.Transparent),
            startY = nibY - 46f,
            endY = nibY + 46f
          ),
          start = Offset(nibX, nibY - 46f),
          end = Offset(nibX, nibY + 46f),
          strokeWidth = 3f
        )
      }

      // 4. Converging & Orbiting Light Particles forming the Arabic Calligraphy
      val boxTopX = textTopLeft.x
      val boxTopY = textTopLeft.y
      glyphTargets.forEachIndexed { idx, target ->
        val destX = boxTopX + target.x * textW
        val destY = boxTopY + target.y * textH
        val localT = ((formationProgress - target.delayWeight * 0.56f) / 0.44f).coerceIn(0f, 1f)
        val easedT = 1f - (1f - localT) * (1f - localT) * (1f - localT)

        // Swirl curve en route from bulb light burst -> RTL glyph position
        val angle = idx * 1.9f + (1f - easedT) * 3.8f
        val scatterAmp = (1f - easedT) * (62f + (idx % 5) * 14f)
        var px = sourcePt.x + (destX - sourcePt.x) * easedT + cos(angle) * scatterAmp
        var py = sourcePt.y + (destY - sourcePt.y) * easedT + sin(angle) * scatterAmp * 0.62f

        // Gentle orbital sparkle around the settled calligraphy
        if (easedT > 0.92f && collapseProgress < 0.05f) {
          val orbitAngle = ambientPhase * 2f * PI.toFloat() + idx * 0.7f
          px += cos(orbitAngle) * 3.5f
          py += sin(orbitAngle) * 3.5f
        }

        // Smooth contraction into golden focal point during final reveal
        if (collapseProgress > 0f) {
          val collapseEased = collapseProgress * collapseProgress
          px += (center.x - px) * collapseEased
          py += (center.y - py) * collapseEased
        }

        val settleFade = if (localT > 0.85f && collapseProgress == 0f) 0.38f else 0.95f
        val pAlpha = ((0.2f + localT * 0.8f) * settleFade * (1f - collapseProgress * 0.45f)).coerceIn(0f, 1f)
        val pRadius = (2.1f + target.sizeWeight * 2.1f) * (1f + (1f - localT) * 0.4f)

        drawCircle(
          color = if (idx % 3 == 0) SplashPearlWhite.copy(alpha = pAlpha) else ChampagneGoldBright.copy(alpha = pAlpha),
          radius = pRadius,
          center = Offset(px, py)
        )
        if (localT in 0.1f..0.92f) {
          drawCircle(
            color = SplashGoldLight.copy(alpha = pAlpha * 0.34f),
            radius = pRadius * 2.5f,
            center = Offset(px, py)
          )
        }
      }

      // 5. Post-formation radiant golden light beam sweep across the completed name
      if (beamSweepProgress in 0.02f..0.98f && collapseProgress < 0.2f) {
        val beamCenterX = textTopLeft.x + textW * (1.15f - beamSweepProgress * 1.3f)
        val beamAlpha = sin(beamSweepProgress * PI.toFloat()) * 0.55f
        drawRect(
          brush = Brush.horizontalGradient(
            colors = listOf(
              Color.Transparent,
              ChampagneGoldBright.copy(alpha = beamAlpha * 0.5f),
              SplashPearlWhite.copy(alpha = beamAlpha),
              ChampagneGoldBright.copy(alpha = beamAlpha * 0.5f),
              Color.Transparent
            ),
            startX = beamCenterX - 90f,
            endX = beamCenterX + 90f
          ),
          topLeft = Offset(beamCenterX - 90f, textTopLeft.y - 16f),
          size = androidx.compose.ui.geometry.Size(180f, textH + 32f)
        )
      }

      // 6. Central golden focal star point as the name collapses into light
      if (collapseProgress > 0.2f) {
        val starProgress = ((collapseProgress - 0.2f) / 0.8f).coerceIn(0f, 1f)
        val starRadius = (18f + sqrt(starProgress) * 44f) * (1f - (starProgress * 0.35f))
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              SplashPearlWhite,
              SplashGoldLight.copy(alpha = 0.88f),
              ChampagneGold.copy(alpha = 0.45f),
              Color.Transparent
            ),
            center = center,
            radius = starRadius * 2.2f
          ),
          radius = starRadius * 2.2f,
          center = center
        )
      }
    }
  }
}
