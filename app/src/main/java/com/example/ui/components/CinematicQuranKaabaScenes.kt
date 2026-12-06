package com.example.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldDeep
import com.example.ui.theme.SplashChromeHighlight
import com.example.ui.theme.SplashGoldBronze
import com.example.ui.theme.SplashGoldDarkShadow
import com.example.ui.theme.SplashGoldLight
import com.example.ui.theme.SplashKaabaObsidian
import com.example.ui.theme.SplashMakkahHorizonGold
import com.example.ui.theme.SplashMakkahNightSky
import com.example.ui.theme.SplashPearlWhite
import com.example.ui.theme.SplashQuranParchment
import org.intellij.lang.annotations.Language
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Language("AGSL")
private const val MAKKAH_TIME_TRAVEL_AGSL_SHADER = """
  uniform float2 uResolution;
  uniform float uProgress;
  uniform float uTime;

  half4 main(float2 fragCoord) {
    float2 res = max(uResolution, float2(1.0, 1.0));
    float2 uv = fragCoord / res;
    float2 centered = (fragCoord - res * 0.5) / min(res.x, res.y);
    float dist = length(centered);
    float angle = atan(centered.y, centered.x);

    // Smooth Time-Travel portal wave peaking during early warp transition
    float warpEnv = sin(clamp(uProgress * 1.35, 0.0, 1.0) * 3.14159);
    float warpRipple = 0.5 + 0.5 * sin(dist * 24.0 - uTime * 8.0 + angle * 2.0);
    float streakRays = 0.5 + 0.5 * cos(angle * 16.0 - uTime * 3.5);
    float warpGlow = exp(-dist * 1.9) * warpRipple * streakRays * warpEnv;

    // Progressive Makkah horizon golden aura rising softly from below
    float horizonBand = smoothstep(0.95, 0.42, uv.y) * smoothstep(0.15, 0.85, uProgress);
    float sanctuaryGlow = exp(-length(float2(centered.x, centered.y - 0.10)) * 2.4) * smoothstep(0.20, 0.90, uProgress);

    half3 nightBlue = half3(0.04, 0.05, 0.10);
    half3 warmAmber = half3(0.28, 0.19, 0.05);
    half3 champagne = half3(0.90, 0.78, 0.42);
    half3 pearl = half3(1.0, 0.98, 0.90);

    half3 col = mix(nightBlue, warmAmber, clamp(horizonBand * 0.65, 0.0, 1.0));
    col += champagne * clamp(warpGlow * 0.65 + sanctuaryGlow * 0.48, 0.0, 1.0);
    col += pearl * clamp(exp(-dist * 4.5) * warpEnv * 0.55, 0.0, 1.0);
    float alpha = smoothstep(0.0, 0.25, uProgress) * 0.92;
    return half4(col * alpha, alpha);
  }
"""

/**
 * Illuminated 3D Open Holy Quran forming slowly out of golden light particles.
 */
@Composable
fun QuranFormationScene3D(
  formationProgress: Float,
  shimmerPhase: Float,
  transitionOut: Float,
  isArabic: Boolean,
  modifier: Modifier = Modifier
) {
  val p = formationProgress.coerceIn(0f, 1f)
  val sceneAlpha = (p * 1.45f).coerceIn(0f, 1f) * (1f - transitionOut.coerceIn(0f, 1f))
  val scale = 0.82f + 0.18f * p - transitionOut * 0.14f

  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 24.dp)
      .graphicsLayer {
        alpha = sceneAlpha
        scaleX = scale
        scaleY = scale
      }
      .testTag("splash_cinema_quran_scene"),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center
  ) {
    Box(
      modifier = Modifier.size(280.dp, 210.dp),
      contentAlignment = Alignment.Center
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.52f
        val shimmerOffset = sin(shimmerPhase * 2f * PI.toFloat()) * (w * 0.12f)

        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              SplashGoldLight.copy(alpha = 0.42f * p),
              ChampagneGold.copy(alpha = 0.18f * p),
              Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = w * 0.56f
          ),
          radius = w * 0.56f,
          center = Offset(cx, cy)
        )

        val bookW = w * 0.84f * (0.4f + 0.6f * p)
        val bookH = h * 0.64f * (0.4f + 0.6f * p)
        val halfW = bookW * 0.5f
        val topY = cy - bookH * 0.48f
        val bottomY = cy + bookH * 0.52f

        val coverPath = Path().apply {
          moveTo(cx - halfW - 10f, topY + 14f)
          quadraticTo(cx - halfW * 0.5f, topY - 4f, cx, topY + 14f)
          quadraticTo(cx + halfW * 0.5f, topY - 4f, cx + halfW + 10f, topY + 14f)
          lineTo(cx + halfW + 14f, bottomY + 12f)
          quadraticTo(cx + halfW * 0.5f, bottomY + 26f, cx, bottomY + 10f)
          quadraticTo(cx - halfW * 0.5f, bottomY + 26f, cx - halfW - 14f, bottomY + 12f)
          close()
        }
        drawPath(
          path = coverPath,
          brush = Brush.linearGradient(
            colors = listOf(SplashGoldDarkShadow, SplashGoldBronze, ChampagneGoldDeep),
            start = Offset(cx - halfW, topY),
            end = Offset(cx + halfW, bottomY)
          )
        )
        drawPath(
          path = coverPath,
          color = ChampagneGoldBright.copy(alpha = 0.78f * p),
          style = Stroke(width = 3f, join = StrokeJoin.Round)
        )

        val leftPage = buildArchedPagePath(cx, halfW, topY, bottomY, isLeft = true)
        val rightPage = buildArchedPagePath(cx, halfW, topY, bottomY, isLeft = false)
        val pageRevealAlpha = ((p - 0.14f) / 0.55f).coerceIn(0f, 1f)

        if (pageRevealAlpha > 0.02f) {
          drawPath(
            path = leftPage,
            brush = Brush.horizontalGradient(
              colors = listOf(
                SplashQuranParchment.copy(alpha = pageRevealAlpha),
                SplashGoldLight.copy(alpha = pageRevealAlpha * 0.92f),
                ChampagneGoldDeep.copy(alpha = pageRevealAlpha * 0.55f)
              ),
              startX = cx - halfW,
              endX = cx
            )
          )
          drawPath(
            path = rightPage,
            brush = Brush.horizontalGradient(
              colors = listOf(
                ChampagneGoldDeep.copy(alpha = pageRevealAlpha * 0.55f),
                SplashGoldLight.copy(alpha = pageRevealAlpha * 0.92f),
                SplashQuranParchment.copy(alpha = pageRevealAlpha)
              ),
              startX = cx,
              endX = cx + halfW
            )
          )
          val borderStroke = Stroke(width = 2.2f, join = StrokeJoin.Round)
          drawPath(path = leftPage, color = ChampagneGold.copy(alpha = pageRevealAlpha), style = borderStroke)
          drawPath(path = rightPage, color = ChampagneGold.copy(alpha = pageRevealAlpha), style = borderStroke)
        }

        val linePhase = ((p - 0.30f) / 0.65f).coerceIn(0f, 1f)
        if (linePhase > 0.02f) {
          val lineCount = 6
          val lineTopStart = topY + bookH * 0.22f
          val lineGap = (bookH * 0.56f) / lineCount
          for (row in 0 until lineCount) {
            val rowThreshold = row.toFloat() / lineCount.toFloat()
            val rowFill = ((linePhase - rowThreshold * 0.65f) / 0.35f).coerceIn(0f, 1f)
            if (rowFill > 0.01f) {
              val y = lineTopStart + row * lineGap
              drawLine(
                color = SplashGoldBronze.copy(alpha = 0.85f * rowFill),
                start = Offset(cx + halfW * 0.80f, y),
                end = Offset(cx + halfW * (0.80f - 0.64f * rowFill), y),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
              )
              drawLine(
                color = SplashGoldBronze.copy(alpha = 0.85f * rowFill),
                start = Offset(cx - halfW * 0.16f, y),
                end = Offset(cx - halfW * (0.16f + 0.64f * rowFill), y),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
              )
            }
          }
        }

        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              SplashPearlWhite.copy(alpha = 0.35f * p),
              Color.Transparent
            ),
            center = Offset(cx + shimmerOffset, cy - bookH * 0.14f),
            radius = w * 0.26f
          ),
          radius = w * 0.26f,
          center = Offset(cx + shimmerOffset, cy - bookH * 0.14f)
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    Text(
      text = if (isArabic) "كِتَابٌ أَنزَلْنَاهُ إِلَيْكَ مُبَارَكٌ" else "The Noble Quran Illuminates the Path",
      style = MaterialTheme.typography.titleMedium.copy(
        fontFamily = AmiriQuranFont,
        fontSize = if (isArabic) 21.sp else 16.sp,
        fontWeight = FontWeight.Bold
      ),
      color = SplashGoldLight.copy(alpha = 0.92f),
      textAlign = TextAlign.Center
    )
  }
}

private fun buildArchedPagePath(
  cx: Float,
  halfW: Float,
  topY: Float,
  bottomY: Float,
  isLeft: Boolean
): Path {
  val dir = if (isLeft) -1f else 1f
  val edgeX = cx + dir * (halfW - 8f)
  val midX = cx + dir * (halfW * 0.52f)
  return Path().apply {
    moveTo(cx, topY + 16f)
    quadraticTo(midX, topY - 4f, edgeX, topY + 12f)
    lineTo(edgeX, bottomY + 4f)
    quadraticTo(midX, bottomY + 16f, cx, bottomY + 6f)
    close()
  }
}

/**
 * Progressive Cinematic Shader Backdrop shown AFTER "أحمد نوار المامو" forms and BEFORE entering
 * the Main App UI: blends a smooth AGSL 'Time Travel' portal shader into a slowly forming
 * symbolic night panorama of Makkah Al-Mukarramah and the Sacred Kaaba.
 */
@Composable
fun TimeTravelMakkahBackdropScene(
  progress: Float,
  shimmerPhase: Float,
  isArabic: Boolean,
  modifier: Modifier = Modifier
) {
  val p = progress.coerceIn(0f, 1f)
  val agslShader = remember {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      runCatching { RuntimeShader(MAKKAH_TIME_TRAVEL_AGSL_SHADER) }.getOrNull()
    } else {
      null
    }
  }

  // Overlap Time-Travel warp rings (0f..0.55f) with slow Makkah & Kaaba emergence (0.24f..1f)
  val warpPhaseAlpha = sin(((p / 0.58f).coerceIn(0f, 1f)) * PI.toFloat()).coerceIn(0f, 1f)
  val makkahFormProgress = ((p - 0.20f) / 0.78f).coerceIn(0f, 1f)

  Box(
    modifier = modifier
      .fillMaxSize()
      .semantics {
        contentDescription = if (isArabic) {
          "مشهد سينمائي تدريجي لمكة المكرمة والكعبة المشرفة مع السفر عبر الزمن"
        } else {
          "Progressive cinematic Makkah and Kaaba time-travel Shader backdrop"
        }
      }
      .testTag("splash_cinema_makkah_shader_backdrop"),
    contentAlignment = Alignment.Center
  ) {
    // Fullscreen Smooth Shader Time-Travel + Makkah Sky Aura Backdrop
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val timeSec = shimmerPhase * 6.5f
      var drewShader = false

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && agslShader != null) {
        drewShader = runCatching {
          agslShader.setFloatUniform("uResolution", w, h)
          agslShader.setFloatUniform("uProgress", p)
          agslShader.setFloatUniform("uTime", timeSec)
          drawRect(brush = ShaderBrush(agslShader))
        }.isSuccess
      }

      if (!drewShader) {
        drawRect(
          brush = Brush.verticalGradient(
            colors = listOf(
              SplashMakkahNightSky.copy(alpha = p * 0.90f),
              SplashMakkahHorizonGold.copy(alpha = p * 0.55f),
              SplashMakkahNightSky.copy(alpha = p * 0.92f)
            )
          )
        )
      }

      // Rotating 3D Time-Travel Islamic Octagram Portal Rings
      if (warpPhaseAlpha > 0.02f) {
        val portalCenter = Offset(w * 0.5f, h * 0.45f)
        val maxPortalR = size.minDimension * 0.46f
        for (i in 0 until 5) {
          val cycle = ((p * 2.4f + i * 0.20f) % 1f)
          val radius = 16f + cycle * cycle * maxPortalR
          val ringAlpha = (1f - cycle) * warpPhaseAlpha * 0.85f
          rotate(degrees = cycle * 70f + i * 24f, pivot = portalCenter) {
            drawIslamicOctagramRing(
              center = portalCenter,
              radius = radius,
              color = if (i % 2 == 0) ChampagneGoldBright.copy(alpha = ringAlpha) else SplashPearlWhite.copy(alpha = ringAlpha)
            )
          }
        }
      }
    }

    // Centerpiece Symbolic Makkah & 3D Sacred Kaaba Slowly Forming Inside Shader Light
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp)
        .graphicsLayer {
          alpha = (makkahFormProgress * 1.4f).coerceIn(0f, 1f)
          val scale = 0.86f + 0.14f * makkahFormProgress
          scaleX = scale
          scaleY = scale
        },
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Box(
        modifier = Modifier.size(300.dp, 240.dp),
        contentAlignment = Alignment.Center
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val w = size.width
          val h = size.height
          val cx = w * 0.5f
          val horizonY = h * 0.78f
          val kProg = makkahFormProgress

          // Symbolic Makkah mountain ridge silhouette emerging in background
          val ridgeAlpha = ((kProg - 0.05f) / 0.45f).coerceIn(0f, 1f)
          if (ridgeAlpha > 0.02f) {
            val mountainPath = Path().apply {
              moveTo(0f, horizonY + 12f)
              lineTo(w * 0.14f, horizonY - 26f)
              lineTo(w * 0.30f, horizonY - 8f)
              lineTo(w * 0.50f, horizonY - 34f)
              lineTo(w * 0.72f, horizonY - 12f)
              lineTo(w * 0.88f, horizonY - 28f)
              lineTo(w, horizonY + 12f)
              close()
            }
            drawPath(
              path = mountainPath,
              color = SplashMakkahHorizonGold.copy(alpha = 0.46f * ridgeAlpha)
            )
          }

          // Crescent moon (Hilal) over Makkah
          val moonAlpha = ((kProg - 0.15f) / 0.45f).coerceIn(0f, 1f)
          if (moonAlpha > 0.02f) {
            val moonCenter = Offset(cx + w * 0.29f, h * 0.15f)
            drawCircle(
              color = SplashGoldLight.copy(alpha = moonAlpha * 0.92f),
              radius = 13f,
              center = moonCenter
            )
            drawCircle(
              color = SplashMakkahNightSky,
              radius = 11.5f,
              center = Offset(moonCenter.x - 5.5f, moonCenter.y - 3.5f)
            )
          }

          // Twin Al-Masjid Al-Haram minarets rising gradually
          val minaretAlpha = ((kProg - 0.10f) / 0.50f).coerceIn(0f, 1f)
          if (minaretAlpha > 0.02f) {
            drawHaramMinaretSilhouette(x = cx - w * 0.34f, baseY = horizonY, height = h * 0.48f * minaretAlpha, alpha = minaretAlpha)
            drawHaramMinaretSilhouette(x = cx + w * 0.34f, baseY = horizonY, height = h * 0.48f * minaretAlpha, alpha = minaretAlpha)
          }

          // Mataf courtyard glow & Hijr Ismail crescent arc
          drawOval(
            brush = Brush.radialGradient(
              colors = listOf(
                ChampagneGoldBright.copy(alpha = 0.34f * kProg),
                SplashGoldBronze.copy(alpha = 0.12f * kProg),
                Color.Transparent
              ),
              center = Offset(cx, horizonY + 8f),
              radius = w * 0.46f
            ),
            topLeft = Offset(cx - w * 0.44f, horizonY - 14f),
            size = Size(w * 0.88f, 44f)
          )
          drawArc(
            color = ChampagneGoldBright.copy(alpha = 0.72f * kProg),
            startAngle = 155f,
            sweepAngle = 125f,
            useCenter = false,
            topLeft = Offset(cx - w * 0.30f, horizonY - 22f),
            size = Size(w * 0.24f, 28f),
            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
          )

          // 3D Isometric Sacred Kaaba constructing slowly from golden wireframe -> solid Kiswah
          val cubeGrow = kProg.coerceIn(0.05f, 1f)
          val kaabaHalfW = w * 0.175f
          val kaabaHeight = h * 0.46f * cubeGrow
          val baseCenterY = horizonY + 8f
          val topY = baseCenterY - kaabaHeight
          val perspectiveLift = 20f

          val leftWall = Path().apply {
            moveTo(cx, baseCenterY)
            lineTo(cx - kaabaHalfW, baseCenterY - perspectiveLift)
            lineTo(cx - kaabaHalfW, topY - perspectiveLift)
            lineTo(cx, topY)
            close()
          }
          val rightWall = Path().apply {
            moveTo(cx, baseCenterY)
            lineTo(cx + kaabaHalfW, baseCenterY - perspectiveLift)
            lineTo(cx + kaabaHalfW, topY - perspectiveLift)
            lineTo(cx, topY)
            close()
          }
          val roofWall = Path().apply {
            moveTo(cx, topY)
            lineTo(cx - kaabaHalfW, topY - perspectiveLift)
            lineTo(cx, topY - perspectiveLift * 2f)
            lineTo(cx + kaabaHalfW, topY - perspectiveLift)
            close()
          }

          val solidAlpha = ((kProg - 0.18f) / 0.55f).coerceIn(0f, 1f)
          if (solidAlpha > 0.02f) {
            drawPath(
              path = leftWall,
              brush = Brush.verticalGradient(
                colors = listOf(SplashKaabaObsidian.copy(alpha = solidAlpha), SplashMakkahNightSky.copy(alpha = solidAlpha))
              )
            )
            drawPath(
              path = rightWall,
              brush = Brush.verticalGradient(
                colors = listOf(SplashMakkahNightSky.copy(alpha = solidAlpha), SplashKaabaObsidian.copy(alpha = solidAlpha))
              )
            )
            drawPath(
              path = roofWall,
              color = SplashChromeHighlight.copy(alpha = 0.26f * solidAlpha)
            )
          }

          val rimStroke = Stroke(width = 2.4f, join = StrokeJoin.Round)
          drawPath(path = leftWall, color = ChampagneGoldBright.copy(alpha = 0.85f * kProg), style = rimStroke)
          drawPath(path = rightWall, color = ChampagneGoldBright.copy(alpha = 0.85f * kProg), style = rimStroke)
          drawPath(path = roofWall, color = SplashGoldLight.copy(alpha = 0.90f * kProg), style = rimStroke)

          // Glowing Gold Hizam belt & Bab Al-Kaaba Golden Door
          val detailAlpha = ((kProg - 0.40f) / 0.48f).coerceIn(0f, 1f)
          if (detailAlpha > 0.02f) {
            val hizamTop = topY + kaabaHeight * 0.22f
            val hizamThickness = (kaabaHeight * 0.13f).coerceAtLeast(6f)
            val hizamLeft = Path().apply {
              moveTo(cx, hizamTop)
              lineTo(cx - kaabaHalfW, hizamTop - perspectiveLift)
              lineTo(cx - kaabaHalfW, hizamTop - perspectiveLift + hizamThickness)
              lineTo(cx, hizamTop + hizamThickness)
              close()
            }
            val hizamRight = Path().apply {
              moveTo(cx, hizamTop)
              lineTo(cx + kaabaHalfW, hizamTop - perspectiveLift)
              lineTo(cx + kaabaHalfW, hizamTop - perspectiveLift + hizamThickness)
              lineTo(cx, hizamTop + hizamThickness)
              close()
            }
            val shimmerGlow = 0.84f + 0.16f * sin(shimmerPhase * 2f * PI.toFloat())
            val goldBeltBrush = Brush.horizontalGradient(
              colors = listOf(ChampagneGoldDeep, SplashGoldLight, ChampagneGoldBright, ChampagneGoldDeep),
              startX = cx - kaabaHalfW,
              endX = cx + kaabaHalfW
            )
            drawPath(path = hizamLeft, brush = goldBeltBrush, alpha = detailAlpha * shimmerGlow)
            drawPath(path = hizamRight, brush = goldBeltBrush, alpha = detailAlpha * shimmerGlow)

            val doorX = cx + kaabaHalfW * 0.44f
            val doorW = kaabaHalfW * 0.28f
            val doorH = kaabaHeight * 0.34f
            val doorBottom = baseCenterY - perspectiveLift * 0.44f - kaabaHeight * 0.08f
            drawRoundRect(
              brush = Brush.verticalGradient(
                colors = listOf(SplashPearlWhite, ChampagneGoldBright, ChampagneGoldDeep)
              ),
              topLeft = Offset(doorX - doorW * 0.5f, doorBottom - doorH),
              size = Size(doorW, doorH),
              cornerRadius = CornerRadius(4f, 4f),
              alpha = detailAlpha
            )

            drawCircle(
              brush = Brush.radialGradient(
                colors = listOf(SplashPearlWhite.copy(alpha = detailAlpha), Color.Transparent),
                center = Offset(cx, baseCenterY - kaabaHeight * 0.18f),
                radius = 12f
              ),
              radius = 12f,
              center = Offset(cx, baseCenterY - kaabaHeight * 0.18f)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      val captionText = if (p < 0.40f) {
        if (isArabic) "السفر عبر الزمن إلى مكة المكرمة" else "Time Travel to Makkah Al-Mukarramah"
      } else {
        if (isArabic) "مكة المكرمة • الكعبة المشرفة" else "Makkah Al-Mukarramah • The Sacred Kaaba"
      }
      Text(
        text = captionText,
        style = MaterialTheme.typography.titleMedium.copy(
          fontFamily = AmiriQuranFont,
          fontSize = if (isArabic) 21.sp else 16.sp,
          fontWeight = FontWeight.Bold
        ),
        color = SplashGoldLight.copy(alpha = 0.94f),
        textAlign = TextAlign.Center
      )
    }
  }
}

private fun DrawScope.drawIslamicOctagramRing(
  center: Offset,
  radius: Float,
  color: Color
) {
  val side = radius * 1.414f
  val topLeft = Offset(center.x - side * 0.5f, center.y - side * 0.5f)
  drawRect(
    color = color,
    topLeft = topLeft,
    size = Size(side, side),
    style = Stroke(width = 2.2f)
  )
  rotate(degrees = 45f, pivot = center) {
    drawRect(
      color = color,
      topLeft = topLeft,
      size = Size(side, side),
      style = Stroke(width = 2.2f)
    )
  }
}

private fun DrawScope.drawHaramMinaretSilhouette(
  x: Float,
  baseY: Float,
  height: Float,
  alpha: Float
) {
  val halfW = 5.5f
  val shaftTop = baseY - height
  drawRect(
    brush = Brush.verticalGradient(
      colors = listOf(
        ChampagneGoldBright.copy(alpha = 0.48f * alpha),
        SplashMakkahHorizonGold.copy(alpha = 0.65f * alpha)
      )
    ),
    topLeft = Offset(x - halfW, shaftTop),
    size = Size(halfW * 2f, height)
  )
  drawCircle(
    color = SplashGoldLight.copy(alpha = 0.72f * alpha),
    radius = 6.5f,
    center = Offset(x, shaftTop + 14f)
  )
  drawLine(
    color = ChampagneGoldBright.copy(alpha = 0.85f * alpha),
    start = Offset(x, shaftTop),
    end = Offset(x, shaftTop - 16f),
    strokeWidth = 2.2f,
    cap = StrokeCap.Round
  )
}
