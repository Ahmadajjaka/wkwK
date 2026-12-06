package com.example.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldDeep
import com.example.ui.theme.SplashGoldLight
import com.example.ui.theme.SplashPearlWhite
import org.intellij.lang.annotations.Language
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Language("AGSL")
private const val GOLDEN_GLOW_AGSL_SHADER = """
  uniform float2 uResolution;
  uniform float uTime;
  uniform float2 uCenter;
  uniform float uAttraction;
  uniform float uGlowIntensity;
  uniform float uWarpFactor;

  half4 main(float2 fragCoord) {
    float2 res = max(uResolution, float2(1.0, 1.0));
    float2 uv = (fragCoord - uCenter) / min(res.x, res.y);
    float dist = length(uv);
    float angle = atan(uv.y, uv.x);

    // Volumetric golden core halo boosted when particles are pulled inward
    float coreFalloff = exp(-dist * (3.6 - uAttraction * 1.45 - uWarpFactor * 0.7));
    float rayPattern = 0.5 + 0.5 * sin(angle * 8.0 + uTime * 2.2 - dist * (4.0 + uWarpFactor * 8.0));
    float rayMask = exp(-dist * 2.2) * rayPattern * (0.22 + uAttraction * 0.45 + uWarpFactor * 0.45);

    // Subtle swirling time-warp ring interference
    float ringWave = exp(-abs(dist - (0.35 + fract(uTime * 0.35) * 0.65)) * 12.0) * (0.15 + uWarpFactor * 0.55);

    float intensity = clamp((coreFalloff * (0.35 + uGlowIntensity * 0.65) + rayMask + ringWave), 0.0, 1.0);
    half3 warmGold = half3(0.83, 0.68, 0.22);
    half3 pearlCore = half3(1.0, 0.96, 0.82);
    half3 col = mix(warmGold, pearlCore, clamp(coreFalloff * 1.15, 0.0, 1.0));
    float alpha = intensity * (0.22 + uGlowIntensity * 0.48);
    return half4(col * alpha, alpha);
  }
"""

data class InteractiveCanvasParticle(
  val baseAngle: Float,
  val baseOrbitFraction: Float,
  val speedMul: Float,
  val phase: Float,
  val radiusPx: Float,
  val warmth: Float
)

fun buildInteractiveShaderParticles(count: Int): List<InteractiveCanvasParticle> =
  List(count.coerceAtLeast(16)) { i ->
    val goldenRatioAngle = i * 2.3999632f
    val orbit = 0.14f + ((i.toFloat() / count.coerceAtLeast(1).toFloat()) * 0.84f)
    InteractiveCanvasParticle(
      baseAngle = goldenRatioAngle,
      baseOrbitFraction = orbit,
      speedMul = 0.45f + (i % 5) * 0.22f,
      phase = (i % 12) * 0.52f,
      radiusPx = 1.8f + (i % 4) * 1.15f,
      warmth = (i % 3) * 0.5f
    )
  }

/**
 * Interactive Compose Canvas Particle System enhanced with an AGSL RuntimeShader (API 33+)
 * and multi-stop GPU ShaderBrush fallback for API 24-32. Particles drift gently in charcoal darkness,
 * then pull spirally toward the center of the screen when the smart bulb is pressed.
 */
@Composable
fun CinematicGoldenShaderCanvas(
  particles: List<InteractiveCanvasParticle>,
  ambientTimePhase: Float,
  centerAttraction: Float,
  burstExpansion: Float,
  warpSpeed: Float,
  shaderGlowStrength: Float,
  globalFadeMultiplier: Float,
  modifier: Modifier = Modifier
) {
  val runtimeShaderHolder = remember {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      createSafeGoldenShader()
    } else {
      null
    }
  }

  Canvas(
    modifier = modifier
      .fillMaxSize()
      .semantics {
        contentDescription = "Interactive golden shader particle canvas"
      }
      .testTag("splash_particle_shader_canvas")
  ) {
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.5f, h * 0.46f)
    val maxOrbit = hypot(w * 0.5f, h * 0.5f) * 0.96f
    val timeSec = ambientTimePhase * 6.5f
    val visibility = globalFadeMultiplier.coerceIn(0f, 1f)
    if (visibility <= 0.01f) return@Canvas

    // 1. Shader Pass: AGSL RuntimeShader on API 33+ with seamless GPU Radial Shader fallback
    drawGoldenShaderBloom(
      runtimeShader = runtimeShaderHolder,
      center = center,
      width = w,
      height = h,
      timeSec = timeSec,
      attraction = centerAttraction,
      glowStrength = shaderGlowStrength * visibility,
      warpFactor = warpSpeed
    )

    // 2. Particle System Pass: Center-Attracting Spiral Field + Time-Travel Warp Streaks
    val swirlPull = centerAttraction.coerceIn(0f, 1f)
    val releasePush = burstExpansion.coerceIn(0f, 1f)
    val warp = warpSpeed.coerceIn(0f, 1f)

    particles.forEach { p ->
      val spin = timeSec * p.speedMul * (0.4f + swirlPull * 2.8f) + p.baseAngle
      // When bulb is tapped, particles pull inward into the center; then burst & orbit smoothly
      val pulledRadius = p.baseOrbitFraction * maxOrbit * (1f - swirlPull * 0.86f)
      val releasedRadius = pulledRadius + releasePush * (maxOrbit * 0.48f * (0.4f + p.baseOrbitFraction))
      val activeRadius = (releasedRadius * (1f + warp * 0.85f)).coerceAtLeast(8f)

      val px = center.x + cos(spin) * activeRadius
      val py = center.y + sin(spin) * activeRadius

      val twinkle = 0.48f + 0.52f * sin(timeSec * 1.4f + p.phase)
      val alpha = ((0.28f + swirlPull * 0.58f + warp * 0.25f) * twinkle * visibility).coerceIn(0f, 0.95f)
      val color = when {
        p.warmth > 0.75f -> SplashPearlWhite.copy(alpha = alpha)
        p.warmth > 0.25f -> SplashGoldLight.copy(alpha = alpha)
        else -> ChampagneGoldBright.copy(alpha = alpha)
      }

      if (warp > 0.08f) {
        // Time-travel star streaks radiating outward from the focal center
        val streakLen = activeRadius * (0.14f + warp * 0.32f)
        val tailX = center.x + cos(spin) * (activeRadius - streakLen).coerceAtLeast(4f)
        val tailY = center.y + sin(spin) * (activeRadius - streakLen).coerceAtLeast(4f)
        drawLine(
          brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, color),
            start = Offset(tailX, tailY),
            end = Offset(px, py)
          ),
          start = Offset(tailX, tailY),
          end = Offset(px, py),
          strokeWidth = p.radiusPx * (0.85f + warp * 0.7f),
          cap = StrokeCap.Round
        )
      } else {
        // Volumetric particle dot + soft shader aura
        val dotSize = p.radiusPx * (1f + swirlPull * 0.55f)
        drawCircle(
          color = color.copy(alpha = alpha * 0.28f),
          radius = dotSize * 2.4f,
          center = Offset(px, py)
        )
        drawCircle(
          color = color,
          radius = dotSize,
          center = Offset(px, py)
        )

        // Subtle luminous traction tail while rushing toward screen center
        if (swirlPull > 0.15f) {
          val trailRadius = activeRadius + 24f * swirlPull
          val tx = center.x + cos(spin - 0.18f * swirlPull) * trailRadius
          val ty = center.y + sin(spin - 0.18f * swirlPull) * trailRadius
          drawLine(
            color = ChampagneGold.copy(alpha = alpha * 0.42f),
            start = Offset(tx, ty),
            end = Offset(px, py),
            strokeWidth = dotSize * 0.7f,
            cap = StrokeCap.Round
          )
        }
      }
    }

    // 3. Central Magnetic Convergence Core when attraction peaks
    if (swirlPull > 0.1f) {
      val coreRadius = (28f + swirlPull * 54f) * (1f - releasePush * 0.35f)
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            SplashPearlWhite.copy(alpha = 0.72f * swirlPull * visibility),
            SplashGoldLight.copy(alpha = 0.46f * swirlPull * visibility),
            ChampagneGoldDeep.copy(alpha = 0.16f * swirlPull * visibility),
            Color.Transparent
          ),
          center = center,
          radius = coreRadius * 2.2f
        ),
        radius = coreRadius * 2.2f,
        center = center
      )
    }
  }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createSafeGoldenShader(): Any? = runCatching {
  RuntimeShader(GOLDEN_GLOW_AGSL_SHADER)
}.getOrNull()

private fun DrawScope.drawGoldenShaderBloom(
  runtimeShader: Any?,
  center: Offset,
  width: Float,
  height: Float,
  timeSec: Float,
  attraction: Float,
  glowStrength: Float,
  warpFactor: Float
) {
  var drewAgsl = false
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && runtimeShader is RuntimeShader) {
    drewAgsl = runCatching {
      runtimeShader.setFloatUniform("uResolution", width, height)
      runtimeShader.setFloatUniform("uTime", timeSec)
      runtimeShader.setFloatUniform("uCenter", center.x, center.y)
      runtimeShader.setFloatUniform("uAttraction", attraction.coerceIn(0f, 1f))
      runtimeShader.setFloatUniform("uGlowIntensity", glowStrength.coerceIn(0f, 1.5f))
      runtimeShader.setFloatUniform("uWarpFactor", warpFactor.coerceIn(0f, 1f))
      drawRect(brush = ShaderBrush(runtimeShader))
    }.isSuccess
  }

  // Fallback Shader / RadialGradient glow for API 24-32 or software renderers
  if (!drewAgsl) {
    val bloomRadius = hypot(width * 0.5f, height * 0.5f) * (0.65f + attraction * 0.25f + warpFactor * 0.25f)
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          SplashPearlWhite.copy(alpha = (0.14f + glowStrength * 0.30f).coerceIn(0f, 0.58f)),
          SplashGoldLight.copy(alpha = (0.10f + glowStrength * 0.24f).coerceIn(0f, 0.46f)),
          ChampagneGold.copy(alpha = (0.05f + glowStrength * 0.14f).coerceIn(0f, 0.28f)),
          Color.Transparent
        ),
        center = center,
        radius = bloomRadius
      ),
      radius = bloomRadius,
      center = center
    )
  }
}
