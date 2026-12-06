package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.CinematicGoldenShaderCanvas
import com.example.ui.components.EXACT_DESIGNER_NAME
import com.example.ui.components.LightParticleCalligraphy3D
import com.example.ui.components.LuxuryBulbCanvas3D
import com.example.ui.components.QuranFormationScene3D
import com.example.ui.components.TimeTravelMakkahBackdropScene
import com.example.ui.components.buildInteractiveShaderParticles
import com.example.ui.components.sampleArabicGlyphTargets
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.SplashCharcoalDeep
import com.example.ui.theme.SplashCharcoalMid
import com.example.ui.theme.SplashGoldLight
import com.example.ui.theme.SplashMakkahNightSky
import com.example.ui.theme.SplashPearlWhite
import com.example.util.SplashAudioEffects
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class SplashPhase {
  ENTRANCE,
  WAITING_FOR_TAP,
  IGNITING_ATTRACT,
  QURAN_FORMING,
  FORMING_NAME,
  HOLDING_NAME,
  MAKKAH_TIME_TRAVEL_SHADER,
  TRANSITION_REVEAL,
  COMPLETED
}

@Composable
fun SplashScreen3D(
  isArabic: Boolean,
  soundEnabled: Boolean = true,
  onToggleSound: (Boolean) -> Unit = {},
  onRevealProgress: (Float) -> Unit = {},
  onFinished: () -> Unit
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current

  val isLowPower = remember(context) { SplashAudioEffects.isLowPowerDevice(context) }
  val glyphTargetCount = if (isLowPower) 48 else 128
  val shaderParticleCount = if (isLowPower) 36 else 96

  val glyphTargets = remember(context, glyphTargetCount) {
    sampleArabicGlyphTargets(context = context, text = EXACT_DESIGNER_NAME, count = glyphTargetCount)
  }
  val shaderParticles = remember(shaderParticleCount) {
    buildInteractiveShaderParticles(shaderParticleCount)
  }

  var phase by remember { mutableStateOf(SplashPhase.ENTRANCE) }
  var hasTriggered by remember { mutableStateOf(false) }

  // Choreographed GPU Animatables (synchronized smoothly across Choreographer & Compose test clock)
  val entranceAlpha = remember { Animatable(0f) }
  val entranceScale = remember { Animatable(0.84f) }
  val pressDepth = remember { Animatable(0f) }
  val glowIntensity = remember { Animatable(0.20f) }
  val bulbAlpha = remember { Animatable(1f) }
  val bulbScale = remember { Animatable(1f) }
  val shockwaveProgress = remember { Animatable(0f) }

  // Interactive Shader Canvas Particle System Controls
  val centerAttraction = remember { Animatable(0f) }
  val burstExpansion = remember { Animatable(0f) }
  val warpSpeed = remember { Animatable(0f) }
  val shaderGlowStrength = remember { Animatable(0.22f) }
  val skyTintFactor = remember { Animatable(0f) }

  // Quran -> "أحمد نوار المامو" -> Post-Name Time-Travel Shader Backdrop (Makkah & Kaaba) -> App
  val quranFormation = remember { Animatable(0f) }
  val quranTransitionOut = remember { Animatable(0f) }
  val formationProgress = remember { Animatable(0f) }
  val beamSweepProgress = remember { Animatable(0f) }
  val holdShimmerPhase = remember { Animatable(0f) }
  val collapseProgress = remember { Animatable(0f) }
  val makkahBackdropProgress = remember { Animatable(0f) }
  val revealWaveProgress = remember { Animatable(0f) }
  val revealAperture = remember { Animatable(0f) }

  val infinite = rememberInfiniteTransition(label = "luxuryCinemaSplash")
  val ambientPhase by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 6500, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "shaderAmbientTime"
  )
  val floatPhase by infinite.animateFloat(
    initialValue = 0f,
    targetValue = (2f * PI).toFloat(),
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 3800, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "bulbLevitation"
  )

  // Act 0: Entrance (~1.0s), then awaits user's genuine touch on the 3D smart bulb
  LaunchedEffect(Unit) {
    coroutineScope {
      launch { entranceAlpha.animateTo(1f, tween(durationMillis = 820, easing = FastOutSlowInEasing)) }
      launch {
        entranceScale.animateTo(
          targetValue = 1f,
          animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
        )
      }
    }
    if (!hasTriggered) {
      phase = SplashPhase.WAITING_FOR_TAP
    }
  }

  // Triggered once upon bulb touch; blocks repeated taps cleanly
  LaunchedEffect(hasTriggered) {
    if (!hasTriggered) return@LaunchedEffect

    // Act 1: Bulb Tactile Ignition + Center-Attracted Particle Vortex + Shader Bloom (~1.0s)
    phase = SplashPhase.IGNITING_ATTRACT
    pressDepth.animateTo(1f, tween(durationMillis = 100, easing = FastOutSlowInEasing))
    coroutineScope {
      launch {
        pressDepth.animateTo(
          targetValue = 0f,
          animationSpec = spring(dampingRatio = 0.52f, stiffness = 420f)
        )
      }
      launch {
        glowIntensity.animateTo(1.45f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
        glowIntensity.animateTo(0.85f, tween(durationMillis = 340, easing = FastOutSlowInEasing))
      }
      launch { shaderGlowStrength.animateTo(1.25f, tween(durationMillis = 400, easing = FastOutSlowInEasing)) }
      launch { centerAttraction.animateTo(1f, tween(durationMillis = 620, easing = FastOutSlowInEasing)) }
      launch { shockwaveProgress.animateTo(1f, tween(durationMillis = 880, easing = FastOutSlowInEasing)) }
    }

    // Act 2: Slow Formation of Illuminated 3D Holy Quran (~2.1s)
    phase = SplashPhase.QURAN_FORMING
    coroutineScope {
      launch { bulbAlpha.animateTo(0f, tween(durationMillis = 420, easing = FastOutSlowInEasing)) }
      launch { bulbScale.animateTo(0.76f, tween(durationMillis = 420, easing = FastOutSlowInEasing)) }
      launch { burstExpansion.animateTo(0.65f, tween(durationMillis = 680, easing = FastOutSlowInEasing)) }
      launch { centerAttraction.animateTo(0.30f, tween(durationMillis = 850, easing = FastOutSlowInEasing)) }
      launch { shaderGlowStrength.animateTo(0.76f, tween(durationMillis = 650)) }
      launch { quranFormation.animateTo(1f, tween(durationMillis = 1650, easing = FastOutSlowInEasing)) }
    }
    SplashAudioEffects.playCalligraphySweepSound(soundEnabled)
    quranTransitionOut.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))

    // Act 3: Golden Particles Sculpt "أحمد نوار المامو" RTL in 3D Embossed Gold (~2.1s)
    phase = SplashPhase.FORMING_NAME
    coroutineScope {
      launch { centerAttraction.animateTo(0.45f, tween(durationMillis = 850)) }
      launch { formationProgress.animateTo(1f, tween(durationMillis = 1650, easing = FastOutSlowInEasing)) }
    }
    SplashAudioEffects.playCalligraphySweepSound(soundEnabled)
    beamSweepProgress.animateTo(1f, tween(durationMillis = 440, easing = FastOutSlowInEasing))

    // Act 4: Settle & Shimmer Hold on "أحمد نوار المامو" (~1.3s)
    phase = SplashPhase.HOLDING_NAME
    holdShimmerPhase.animateTo(1f, tween(durationMillis = 1300, easing = LinearEasing))

    // Act 5: POST-NAME Progressive Shader Time-Travel Backdrop + Slow Makkah & Kaaba (~2.6s)
    phase = SplashPhase.MAKKAH_TIME_TRAVEL_SHADER
    SplashAudioEffects.playTimeWarpWhooshSound(soundEnabled)
    coroutineScope {
      launch { collapseProgress.animateTo(1f, tween(durationMillis = 480, easing = FastOutSlowInEasing)) }
      launch { skyTintFactor.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing)) }
      launch {
        warpSpeed.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
        warpSpeed.animateTo(0.18f, tween(durationMillis = 1500, easing = FastOutSlowInEasing))
      }
      launch { shaderGlowStrength.animateTo(0.95f, tween(durationMillis = 1200)) }
      launch { makkahBackdropProgress.animateTo(1f, tween(durationMillis = 2550, easing = FastOutSlowInEasing)) }
    }

    // Act 6: Smooth Radial Light Reveal Portal into Main App UI (~1.05s)
    phase = SplashPhase.TRANSITION_REVEAL
    SplashAudioEffects.playRevealWaveSound(soundEnabled)
    coroutineScope {
      launch { centerAttraction.animateTo(1f, tween(durationMillis = 400)) }
      launch { revealWaveProgress.animateTo(1f, tween(durationMillis = 960, easing = FastOutSlowInEasing)) }
      launch {
        revealAperture.animateTo(
          targetValue = 1f,
          animationSpec = tween(durationMillis = 960, easing = FastOutSlowInEasing)
        ) {
          onRevealProgress(value)
        }
      }
    }

    onRevealProgress(1f)
    phase = SplashPhase.COMPLETED
    onFinished()
  }

  val onBulbTap = {
    if (!hasTriggered) {
      hasTriggered = true
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      SplashAudioEffects.triggerTactileBulbHaptic(context)
      SplashAudioEffects.playBulbIgniteSound(soundEnabled)
    }
  }

  val floatOffsetPx = if (!hasTriggered) sin(floatPhase) * 14f else 0f
  val tiltDeg = if (!hasTriggered) cos(floatPhase * 0.75f) * 1.8f else 0f
  val showTapPrompt = !hasTriggered && entranceAlpha.value > 0.35f
  val showBulbStage = phase == SplashPhase.ENTRANCE ||
    phase == SplashPhase.WAITING_FOR_TAP ||
    phase == SplashPhase.IGNITING_ATTRACT ||
    bulbAlpha.value > 0.02f
  val showCalligraphy = phase == SplashPhase.FORMING_NAME ||
    phase == SplashPhase.HOLDING_NAME ||
    (phase == SplashPhase.MAKKAH_TIME_TRAVEL_SHADER && collapseProgress.value < 0.92f)
  val showMakkahShaderBackdrop = phase == SplashPhase.MAKKAH_TIME_TRAVEL_SHADER ||
    phase == SplashPhase.TRANSITION_REVEAL

  val topBgColor = lerp(SplashCharcoalMid, SplashMakkahNightSky, skyTintFactor.value)

  Box(modifier = Modifier.fillMaxSize()) {
    // Charcoal -> Makkah night sky backdrop & cinematic acts opened cleanly by DstOut Light Portal
    Box(
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
          compositingStrategy = CompositingStrategy.Offscreen
        }
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.radialGradient(
              colors = listOf(topBgColor, SplashCharcoalDeep, SplashCharcoalDeep),
              radius = 1280f
            )
          )
      ) {
        // Post-Name Progressive Shader Time-Travel + Makkah & Sacred Kaaba Backdrop
        if (showMakkahShaderBackdrop) {
          TimeTravelMakkahBackdropScene(
            progress = makkahBackdropProgress.value,
            shimmerPhase = ambientPhase,
            isArabic = isArabic
          )
        }

        // Interactive Canvas Particle System + AGSL Golden Glow Shader
        CinematicGoldenShaderCanvas(
          particles = shaderParticles,
          ambientTimePhase = ambientPhase,
          centerAttraction = centerAttraction.value,
          burstExpansion = burstExpansion.value,
          warpSpeed = warpSpeed.value,
          shaderGlowStrength = shaderGlowStrength.value,
          globalFadeMultiplier = entranceAlpha.value * (1f - revealAperture.value)
        )

        Box(
          modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
          // Mute / Unmute Audio Button (>= 48dp accessible touch target)
          if (phase != SplashPhase.TRANSITION_REVEAL && phase != SplashPhase.COMPLETED) {
            IconButton(
              onClick = { onToggleSound(!soundEnabled) },
              modifier = Modifier
                .align(Alignment.TopEnd)
                .size(48.dp)
                .testTag("splash_sound_toggle")
            ) {
              Icon(
                imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                contentDescription = if (isArabic) {
                  if (soundEnabled) "تعطيل المؤثرات الصوتية" else "تفعيل المؤثرات الصوتية"
                } else {
                  if (soundEnabled) "Mute splash sound" else "Unmute splash sound"
                },
                tint = ChampagneGoldBright.copy(alpha = 0.85f)
              )
            }
          }

          // Act 0 & 1: Interactive 3D Smart Glass Bulb + Tap Prompt
          if (showBulbStage) {
            Column(
              modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                  alpha = entranceAlpha.value
                  scaleX = entranceScale.value
                  scaleY = entranceScale.value
                },
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center
            ) {
              LuxuryBulbCanvas3D(
                glowIntensity = glowIntensity.value,
                pressDepth = pressDepth.value,
                floatOffsetPx = floatOffsetPx,
                tiltDegrees = tiltDeg,
                shockwaveProgress = shockwaveProgress.value,
                isInteractive = !hasTriggered,
                bulbAlpha = bulbAlpha.value,
                bulbScale = bulbScale.value,
                contentDescriptionText = if (isArabic) "لمبة ذكية ثلاثية الأبعاد، المس للبدء" else "3D Smart Bulb, tap to begin",
                onBulbClick = onBulbTap
              )

              Spacer(modifier = Modifier.height(14.dp))

              AnimatedVisibility(
                visible = showTapPrompt,
                enter = fadeIn(tween(650)),
                exit = fadeOut(tween(240))
              ) {
                Text(
                  text = "المس اللمبة للبدء",
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = AmiriQuranFont,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    shadow = Shadow(
                      color = ChampagneGold.copy(alpha = 0.42f),
                      offset = Offset(0f, 2f),
                      blurRadius = 12f
                    )
                  ),
                  color = SplashGoldLight.copy(alpha = 0.92f),
                  textAlign = TextAlign.Center,
                  modifier = Modifier.testTag("splash_tap_prompt")
                )
              }
            }
          }

          // Act 2: Slowly Forming Illuminated 3D Holy Quran
          if (phase == SplashPhase.QURAN_FORMING) {
            QuranFormationScene3D(
              formationProgress = quranFormation.value,
              shimmerPhase = ambientPhase,
              transitionOut = quranTransitionOut.value,
              isArabic = isArabic,
              modifier = Modifier.align(Alignment.Center)
            )
          }

          // Act 3 & 4: RTL Light-Particle Formation of "أحمد نوار المامو" in 3D Embossed Gold
          LightParticleCalligraphy3D(
            isVisible = showCalligraphy,
            formationProgress = formationProgress.value,
            beamSweepProgress = beamSweepProgress.value,
            holdShimmerPhase = holdShimmerPhase.value,
            collapseProgress = collapseProgress.value,
            ambientPhase = ambientPhase,
            glyphTargets = glyphTargets,
            modifier = Modifier.align(Alignment.Center)
          )
        }
      }

      // Act 6: Radial DstOut Aperture Mask punching a circular light portal to reveal App UI inside
      if (revealAperture.value > 0.005f) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val maxRadius = hypot(size.width * 0.5f, size.height * 0.5f) * 1.18f
          val openRadius = maxRadius * revealAperture.value
          if (openRadius > 1f) {
            drawCircle(
              brush = Brush.radialGradient(
                colors = listOf(
                  SplashCharcoalDeep,
                  SplashCharcoalDeep,
                  SplashCharcoalDeep.copy(alpha = 0.72f),
                  Color.Transparent
                ),
                center = center,
                radius = openRadius
              ),
              radius = openRadius,
              center = center,
              blendMode = BlendMode.DstOut
            )
          }
        }
      }
    }

    // Expanding luminous golden-pearl shockwave ring around the opening Light Reveal portal
    if (revealWaveProgress.value in 0.01f..0.99f) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val maxRadius = hypot(size.width * 0.5f, size.height * 0.5f) * 1.18f
        val waveRadius = (maxRadius * revealAperture.value).coerceAtLeast(18f)
        val waveAlpha = (1f - revealWaveProgress.value) * 0.88f
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              Color.Transparent,
              ChampagneGoldBright.copy(alpha = waveAlpha * 0.45f),
              SplashPearlWhite.copy(alpha = waveAlpha * 0.92f),
              ChampagneGold.copy(alpha = waveAlpha * 0.35f),
              Color.Transparent
            ),
            center = center,
            radius = waveRadius + 38f
          ),
          radius = waveRadius,
          center = center,
          style = Stroke(width = 24f * (1f - revealWaveProgress.value * 0.4f))
        )
      }
    }
  }
}
