package com.example.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 8-point Rub el Hizb octagonal medallion used in Sakina Quran, Recitations, Names of Allah & Date cards.
 */
@Composable
fun SakinaOctagonMedallion(
  text: String,
  modifier: Modifier = Modifier,
  size: Dp = 44.dp,
  fillColor: Color = MaterialTheme.colorScheme.primaryContainer,
  borderColor: Color = MamoThemeExtras.colors.goldAccent,
  textColor: Color = MaterialTheme.colorScheme.primary
) {
  Box(
    modifier = modifier
      .size(size)
      .drawBehind {
        val c = center
        val r = this.size.minDimension * 0.42f
        val half = r * 0.72f
        drawRect(
          color = fillColor,
          topLeft = Offset(c.x - half, c.y - half),
          size = androidx.compose.ui.geometry.Size(half * 2f, half * 2f)
        )
        rotate(45f, pivot = c) {
          drawRect(
            color = fillColor,
            topLeft = Offset(c.x - half, c.y - half),
            size = androidx.compose.ui.geometry.Size(half * 2f, half * 2f)
          )
        }
        drawRubElHizb(c, r, borderColor, strokeWidth = 1.6.dp.toPx())
      },
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
      fontSize = if (text.length > 2) 12.sp else 14.sp,
      color = textColor
    )
  }
}

/**
 * Subtle gold corner arabesque border inspired by Sakina Welcome & Ayah cards.
 */
fun Modifier.sakinaCornerArabesqueBorder(
  goldColor: Color,
  emeraldColor: Color
): Modifier = drawBehind {
  val stroke = 1.2.dp.toPx()
  val accent = 22.dp.toPx()
  val r = 10.dp.toPx()

  // Top-left & Top-right subtle gold corner rosettes
  drawRubElHizb(Offset(r + 6.dp.toPx(), r + 6.dp.toPx()), 9.dp.toPx(), goldColor.copy(alpha = 0.45f), stroke)
  drawRubElHizb(Offset(size.width - r - 6.dp.toPx(), r + 6.dp.toPx()), 9.dp.toPx(), goldColor.copy(alpha = 0.45f), stroke)
  drawRubElHizb(Offset(r + 6.dp.toPx(), size.height - r - 6.dp.toPx()), 9.dp.toPx(), emeraldColor.copy(alpha = 0.35f), stroke)
  drawRubElHizb(Offset(size.width - r - 6.dp.toPx(), size.height - r - 6.dp.toPx()), 9.dp.toPx(), emeraldColor.copy(alpha = 0.35f), stroke)

  // Thin corner bracket lines
  drawLine(
    color = goldColor.copy(alpha = 0.38f),
    start = Offset(6.dp.toPx(), 6.dp.toPx()),
    end = Offset(6.dp.toPx() + accent, 6.dp.toPx()),
    strokeWidth = stroke,
    cap = StrokeCap.Round
  )
  drawLine(
    color = goldColor.copy(alpha = 0.38f),
    start = Offset(size.width - 6.dp.toPx() - accent, 6.dp.toPx()),
    end = Offset(size.width - 6.dp.toPx(), 6.dp.toPx()),
    strokeWidth = stroke,
    cap = StrokeCap.Round
  )
}

/**
 * Islamic Crescent & Hanging Golden Lantern Arch artwork for the Sakina Welcome & Home Header.
 */
@Composable
fun SakinaCrescentLanternArtwork(
  modifier: Modifier = Modifier,
  emeraldColor: Color = EmeraldPrimary,
  emeraldDeepColor: Color = EmeraldDeep,
  goldColor: Color = ChampagneGold,
  goldLightColor: Color = ChampagneGoldBright
) {
  val fullCirclePath = remember { Path() }
  val cutCirclePath = remember { Path() }
  val crescentPath = remember { Path() }
  val archPath = remember { Path() }

  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val cx = w / 2f

    // Delicate pointed Islamic arch outline behind crescent
    archPath.reset()
    val archW = w * 0.72f
    val archTop = h * 0.04f
    val archBot = h * 0.72f
    archPath.moveTo(cx - archW / 2f, archBot)
    archPath.lineTo(cx - archW / 2f, h * 0.38f)
    archPath.quadraticTo(cx - archW * 0.42f, h * 0.14f, cx, archTop)
    archPath.quadraticTo(cx + archW * 0.42f, h * 0.14f, cx + archW / 2f, h * 0.38f)
    archPath.lineTo(cx + archW / 2f, archBot)
    drawPath(
      path = archPath,
      color = goldColor.copy(alpha = 0.48f),
      style = Stroke(width = 1.4.dp.toPx())
    )

    // Hanging golden chain & lantern inside arch
    val chainBottomY = h * 0.40f
    drawLine(
      color = goldColor,
      start = Offset(cx, archTop + 2.dp.toPx()),
      end = Offset(cx, chainBottomY),
      strokeWidth = 1.5.dp.toPx()
    )
    val lanternTopY = chainBottomY
    val lanternH = h * 0.19f
    val lanternW = w * 0.11f
    drawRoundRect(
      brush = Brush.verticalGradient(listOf(goldLightColor, goldColor)),
      topLeft = Offset(cx - lanternW / 2f, lanternTopY),
      size = androidx.compose.ui.geometry.Size(lanternW, lanternH),
      cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
    )
    drawCircle(
      color = goldLightColor.copy(alpha = 0.42f),
      radius = lanternW * 0.85f,
      center = Offset(cx, lanternTopY + lanternH * 0.55f)
    )

    // Emerald & Gold crescent cradle below lantern
    val moonCenter = Offset(cx, h * 0.63f)
    val outerR = minOf(w, h) * 0.25f
    fullCirclePath.reset()
    fullCirclePath.addOval(
      Rect(moonCenter.x - outerR, moonCenter.y - outerR, moonCenter.x + outerR, moonCenter.y + outerR)
    )
    cutCirclePath.reset()
    val cutCenter = Offset(moonCenter.x - outerR * 0.18f, moonCenter.y - outerR * 0.42f)
    val cutR = outerR * 0.88f
    cutCirclePath.addOval(
      Rect(cutCenter.x - cutR, cutCenter.y - cutR, cutCenter.x + cutR, cutCenter.y + cutR)
    )
    crescentPath.reset()
    crescentPath.op(fullCirclePath, cutCirclePath, PathOperation.Difference)

    drawPath(
      path = crescentPath,
      brush = Brush.linearGradient(
        colors = listOf(emeraldColor, emeraldDeepColor),
        start = Offset(moonCenter.x - outerR, moonCenter.y),
        end = Offset(moonCenter.x + outerR, moonCenter.y + outerR)
      )
    )
    drawPath(
      path = crescentPath,
      color = goldColor,
      style = Stroke(width = 1.6.dp.toPx())
    )

    // Small 4-point gold stars beside the crescent
    listOf(
      Offset(cx - outerR * 1.38f, moonCenter.y + outerR * 0.10f),
      Offset(cx + outerR * 1.38f, moonCenter.y + outerR * 0.10f)
    ).forEach { starCenter ->
      val sr = 5.5.dp.toPx()
      drawLine(goldColor, Offset(starCenter.x - sr, starCenter.y), Offset(starCenter.x + sr, starCenter.y), 1.6.dp.toPx())
      drawLine(goldColor, Offset(starCenter.x, starCenter.y - sr), Offset(starCenter.x, starCenter.y + sr), 1.6.dp.toPx())
    }
  }
}

/**
 * Misty sage-emerald mosque skyline silhouette used along the bottom of Sakina Greeting & Header.
 */
@Composable
fun SakinaMosqueSkylineSilhouette(
  modifier: Modifier = Modifier,
  domeColor: Color = EmeraldPrimary.copy(alpha = 0.22f),
  mistColor: Color = WarmIvoryBackground
) {
  val skylinePath = remember { Path() }
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val cx = w / 2f

    skylinePath.reset()
    skylinePath.moveTo(0f, h)
    skylinePath.lineTo(0f, h * 0.70f)
    // Left domes & minaret
    skylinePath.lineTo(w * 0.10f, h * 0.70f)
    skylinePath.quadraticTo(w * 0.15f, h * 0.50f, w * 0.20f, h * 0.70f)
    skylinePath.lineTo(w * 0.27f, h * 0.70f)
    skylinePath.lineTo(w * 0.285f, h * 0.22f)
    skylinePath.lineTo(w * 0.305f, h * 0.22f)
    skylinePath.lineTo(w * 0.32f, h * 0.70f)
    // Central grand dome
    skylinePath.lineTo(w * 0.38f, h * 0.65f)
    skylinePath.quadraticTo(cx, h * 0.14f, w * 0.62f, h * 0.65f)
    // Right minaret & domes
    skylinePath.lineTo(w * 0.68f, h * 0.70f)
    skylinePath.lineTo(w * 0.695f, h * 0.22f)
    skylinePath.lineTo(w * 0.715f, h * 0.22f)
    skylinePath.lineTo(w * 0.73f, h * 0.70f)
    skylinePath.lineTo(w * 0.80f, h * 0.70f)
    skylinePath.quadraticTo(w * 0.85f, h * 0.50f, w * 0.90f, h * 0.70f)
    skylinePath.lineTo(w, h * 0.70f)
    skylinePath.lineTo(w, h)
    skylinePath.close()

    drawPath(
      path = skylinePath,
      brush = Brush.verticalGradient(
        colors = listOf(domeColor, domeColor.copy(alpha = domeColor.alpha * 0.3f), mistColor.copy(alpha = 0f))
      )
    )
  }
}
