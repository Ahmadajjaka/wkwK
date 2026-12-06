package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.InlineVoiceMicButton
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.theme.MamoThemeExtras
import com.example.util.RealCounterHaptics
import java.util.Locale

enum class CounterBodyFinish(
  val id: String,
  val labelAr: String,
  val topShell: Color,
  val midShell: Color,
  val bottomShell: Color,
  val trimGold: Color
) {
  EMERALD("EMERALD", "زمردي", Color(0xFF146F4B), Color(0xFF0A4A31), Color(0xFF062E1E), Color(0xFFD8AF37)),
  OBSIDIAN("OBSIDIAN", "أسود مطفي", Color(0xFF33393D), Color(0xFF1E2326), Color(0xFF111416), Color(0xFFD4AF37)),
  PEARL("PEARL", "لؤلؤي عاجي", Color(0xFFFDFBF5), Color(0xFFEBE4D4), Color(0xFFD4C9B2), Color(0xFFB58922)),
  SAPPHIRE("SAPPHIRE", "ياقوت أزرق", Color(0xFF1A438A), Color(0xFF112C5E), Color(0xFF0A1B3D), Color(0xFFE5C158)),
  GOLD("GOLD", "ذهبي ملكي", Color(0xFFE4BC58), Color(0xFFB88B28), Color(0xFF7B5A12), Color(0xFFFFEBA8)),
  CRIMSON("CRIMSON", "عنابي فاخر", Color(0xFF8A223D), Color(0xFF5D1326), Color(0xFF3A0915), Color(0xFFE2BE5C));

  companion object {
    fun fromId(id: String?): CounterBodyFinish = entries.firstOrNull { it.id == id } ?: EMERALD
  }
}

enum class CounterLedBacklight(
  val id: String,
  val labelAr: String,
  val digitColor: Color,
  val glowColor: Color
) {
  NEON_GREEN("NEON_GREEN", "أخضر LCD", Color(0xFF68FFB6), Color(0xFF184A32)),
  AMBER_GOLD("AMBER_GOLD", "عنبر دافئ", Color(0xFFFFD066), Color(0xFF4A3411)),
  ICE_CYAN("ICE_CYAN", "سماوي LED", Color(0xFF70F3FF), Color(0xFF123F4A)),
  PURE_WHITE("PURE_WHITE", "أبيض ناصع", Color(0xFFF4F8FF), Color(0xFF283442));

  companion object {
    fun fromId(id: String?): CounterLedBacklight = entries.firstOrNull { it.id == id } ?: NEON_GREEN
  }
}

/**
 * Dedicated full-screen Real-Feel 3D Hardware Electronic Counter ("العدّادة الإلكترونية الحقيقية").
 * Features physical spring depression, real Android Vibrator mechanical click & goal celebration
 * pulses, LCD LED backlight toggle, accidental-reset Lock switch, body finishes, and goal tracking.
 */
@Composable
fun ElectronicCounterScreen(
  isArabic: Boolean,
  count: Long,
  goal: Int,
  vibrateEnabled: Boolean,
  vibrateIntensityId: String,
  bodyColorId: String,
  ledColorId: String,
  onBack: () -> Unit,
  onIncrement: () -> Unit,
  onDecrement: () -> Unit,
  onReset: () -> Unit,
  onUpdateSettings: (
    vibrateEnabled: Boolean?,
    vibrateIntensityId: String?,
    goal: Int?,
    bodyColorId: String?,
    ledColorId: String?
  ) -> Unit,
  onVoiceMicClick: () -> Unit = {},
  isVoiceListeningHere: Boolean = false
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val extras = MamoThemeExtras.colors

  val intensity = RealCounterHaptics.Intensity.fromId(vibrateIntensityId)
  val finish = CounterBodyFinish.fromId(bodyColorId)
  val ledColor = CounterLedBacklight.fromId(ledColorId)

  var ledOn by remember { mutableStateOf(true) }
  var resetLocked by remember { mutableStateOf(false) }
  var selectedPhraseIdx by remember { mutableIntStateOf(0) }

  val phrases = remember {
    listOf(
      "سُبْحَانَ اللَّهِ",
      "الْحَمْدُ لِلَّهِ",
      "اللَّهُ أَكْبَرُ",
      "لَا إِلَهَ إِلَّا اللَّهُ",
      "أَسْتَغْفِرُ اللَّهَ",
      "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ",
      "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ"
    )
  }

  val tapInteraction = remember { MutableInteractionSource() }
  val isTapPressed by tapInteraction.collectIsPressedAsState()
  val buttonScale by animateFloatAsState(
    targetValue = if (isTapPressed) 0.90f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
    label = "realCounterScale"
  )
  val buttonSink by animateFloatAsState(
    targetValue = if (isTapPressed) 9f else 0f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
    label = "realCounterSink"
  )

  val resetInteraction = remember { MutableInteractionSource() }
  val isResetPressed by resetInteraction.collectIsPressedAsState()
  val resetScale by animateFloatAsState(targetValue = if (isResetPressed) 0.86f else 1f, label = "resetBtnScale")

  val progressFraction = if (goal > 0) {
    val mod = (count % goal.toLong())
    (if (mod == 0L && count > 0L) goal.toFloat() else mod.toFloat()) / goal.toFloat()
  } else {
    ((count % 100L).toFloat() / 100f)
  }.coerceIn(0f, 1f)

  val cycles = if (goal > 0) (count / goal.toLong()) else 0L
  val justHitGoal = goal > 0 && count > 0L && (count % goal.toLong() == 0L)

  val animatedLcdBg by animateColorAsState(
    targetValue = if (ledOn) Color(0xFF091A13) else Color(0xFF39423B),
    label = "lcdBacklight"
  )
  val activeDigitColor = if (ledOn) ledColor.digitColor else Color(0xFF101914)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Top Header + Back + Lock + Vibration Switch
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("counter_screen_back")) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (isArabic) "رجوع" else "Back")
      }
      Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = if (isArabic) "العدّادة الإلكترونية الحقيقية" else "Real 3D Electronic Counter",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary
        )
        Text(
          text = if (isArabic) "اهتزاز ميكانيكي حقيقي • تصميم 3D" else "Hardware Vibration • Tactile 3D Tally",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        InlineVoiceMicButton(
          tagSuffix = "counter",
          isListeningHere = isVoiceListeningHere,
          onClick = onVoiceMicClick,
          contentDescriptionText = if (isArabic) "أمر صوتي للعدّادة" else "Counter Voice Command"
        )
        IconButton(
          onClick = { resetLocked = !resetLocked },
          modifier = Modifier.size(48.dp).testTag("counter_lock_toggle")
        ) {
          Icon(
            imageVector = if (resetLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
            contentDescription = if (isArabic) "قفل التصفير" else "Lock Reset",
            tint = if (resetLocked) extras.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }

    // Dhikr Phrase Chips
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      phrases.forEachIndexed { idx, phrase ->
        FilterChip(
          selected = selectedPhraseIdx == idx,
          onClick = { selectedPhraseIdx = idx },
          label = { Text(phrase) }
        )
      }
    }

    Text(
      text = phrases[selectedPhraseIdx],
      fontFamily = AmiriQuranFont,
      fontSize = 26.sp,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.primary,
      textAlign = TextAlign.Center
    )

    // Physical 3D Handheld Electronic Counter Device
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 4.dp)
        .testTag("dedicated_counter_device"),
      contentAlignment = Alignment.Center
    ) {
      // Deep 3D Ground Shadow Layer
      Box(
        modifier = Modifier
          .size(width = 304.dp, height = 408.dp)
          .graphicsLayer {
            translationY = 18f
            rotationX = 5f
          }
          .clip(RoundedCornerShape(topStart = 58.dp, topEnd = 58.dp, bottomStart = 112.dp, bottomEnd = 112.dp))
          .background(Color.Black.copy(alpha = 0.36f))
      )

      // Outer 3D Molded Tally Counter Chassis
      Column(
        modifier = Modifier
          .size(width = 296.dp, height = 400.dp)
          .shadow(22.dp, RoundedCornerShape(topStart = 54.dp, topEnd = 54.dp, bottomStart = 108.dp, bottomEnd = 108.dp))
          .clip(RoundedCornerShape(topStart = 54.dp, topEnd = 54.dp, bottomStart = 108.dp, bottomEnd = 108.dp))
          .background(
            Brush.verticalGradient(
              colors = listOf(finish.topShell, finish.midShell, finish.bottomShell)
            )
          )
          .border(
            width = 3.dp,
            brush = Brush.linearGradient(
              colors = listOf(Color.White.copy(alpha = 0.55f), finish.trimGold, Color.Black.copy(alpha = 0.4f))
            ),
            shape = RoundedCornerShape(topStart = 54.dp, topEnd = 54.dp, bottomStart = 108.dp, bottomEnd = 108.dp)
          )
          .padding(horizontal = 24.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
      ) {
        // Recessed Digital LCD Window
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(106.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(animatedLcdBg)
            .border(
              width = 2.5.dp,
              brush = Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.65f), finish.trimGold)),
              shape = RoundedCornerShape(20.dp)
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
          if (ledOn) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(
                  Brush.radialGradient(
                    colors = listOf(ledColor.glowColor.copy(alpha = 0.85f), Color.Transparent)
                  )
                )
            )
          }
          Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = if (goal > 0) "GOAL $goal • ×$cycles" else "OPEN COUNT",
                color = activeDigitColor.copy(alpha = 0.82f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = if (justHitGoal) "★ مَاشَاءَ اللَّهُ ★" else if (resetLocked) "LOCKED" else "MAMO 3D",
                color = if (justHitGoal) finish.trimGold else activeDigitColor.copy(alpha = 0.72f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
              )
            }
            Text(
              text = String.format(Locale.US, "%05d", count.coerceAtMost(99999L)),
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 44.sp,
              letterSpacing = 4.sp,
              color = activeDigitColor,
              textAlign = TextAlign.End,
              modifier = Modifier.fillMaxWidth().testTag("dedicated_counter_readout")
            )
          }
        }

        // Physical Hardware Row: [LED] [-1] [RESET]
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          // LED Backlight Button
          Surface(
            shape = CircleShape,
            color = if (ledOn) finish.trimGold else Color.Black.copy(alpha = 0.35f),
            shadowElevation = 5.dp,
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.5f)),
            modifier = Modifier
              .size(48.dp)
              .clickable {
                ledOn = !ledOn
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                RealCounterHaptics.triggerTick(context, vibrateEnabled, RealCounterHaptics.Intensity.SOFT)
              }
              .testTag("counter_led_toggle")
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                Icons.Filled.Lightbulb,
                contentDescription = if (isArabic) "إضاءة الشاشة" else "LED",
                tint = if (ledOn) Color(0xFF1A1406) else Color.White
              )
            }
          }

          // Decrement Button (-1)
          Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.16f),
            shadowElevation = 4.dp,
            border = BorderStroke(1.5.dp, finish.trimGold.copy(alpha = 0.8f)),
            modifier = Modifier
              .size(48.dp)
              .clickable(enabled = count > 0L) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                RealCounterHaptics.triggerTick(context, vibrateEnabled, RealCounterHaptics.Intensity.SOFT)
                onDecrement()
              }
              .testTag("counter_decrement_btn")
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                Icons.Filled.Remove,
                contentDescription = if (isArabic) "إنقاص" else "Decrement",
                tint = if (finish == CounterBodyFinish.PEARL) Color(0xFF231D14) else Color.White
              )
            }
          }

          // Reset Pin Button
          Surface(
            shape = CircleShape,
            color = if (resetLocked) Color.Gray.copy(alpha = 0.55f) else Color(0xFFB3261E),
            shadowElevation = if (isResetPressed) 1.dp else 6.dp,
            border = BorderStroke(1.5.dp, finish.trimGold),
            modifier = Modifier
              .size(48.dp)
              .graphicsLayer { scaleX = resetScale; scaleY = resetScale }
              .clickable(enabled = !resetLocked, interactionSource = resetInteraction, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                RealCounterHaptics.triggerTick(context, vibrateEnabled, intensity, isGoalHit = false)
                onReset()
              }
              .testTag("counter_reset_btn")
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = if (resetLocked) Icons.Filled.Lock else Icons.Filled.Refresh,
                contentDescription = if (isArabic) "تصفير" else "Reset",
                tint = Color.White
              )
            }
          }
        }

        // Giant Real-Feel Concave/Convex Physical Push Button + Progress Ring
        Box(
          modifier = Modifier.size(168.dp),
          contentAlignment = Alignment.Center
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeW = 8.dp.toPx()
            val pad = strokeW / 2f
            drawArc(
              color = Color.Black.copy(alpha = 0.25f),
              startAngle = -90f,
              sweepAngle = 360f,
              useCenter = false,
              topLeft = Offset(pad, pad),
              size = Size(size.width - strokeW, size.height - strokeW),
              style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            drawArc(
              brush = Brush.sweepGradient(listOf(finish.trimGold, Color.White, finish.trimGold)),
              startAngle = -90f,
              sweepAngle = 360f * progressFraction,
              useCenter = false,
              topLeft = Offset(pad, pad),
              size = Size(size.width - strokeW, size.height - strokeW),
              style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
          }

          // Recessed Metal Bezel Ring
          Box(
            modifier = Modifier
              .size(144.dp)
              .clip(CircleShape)
              .background(Color.Black.copy(alpha = 0.32f))
              .padding(6.dp),
            contentAlignment = Alignment.Center
          ) {
            // Physical 3D Click Dome Button
            Box(
              modifier = Modifier
                .size(132.dp)
                .graphicsLayer {
                  scaleX = buttonScale
                  scaleY = buttonScale
                  translationY = buttonSink
                }
                .shadow(if (isTapPressed) 2.dp else 14.dp, CircleShape)
                .clip(CircleShape)
                .background(
                  Brush.radialGradient(
                    colors = listOf(
                      finish.topShell.copy(alpha = 0.96f),
                      finish.midShell,
                      finish.bottomShell
                    ),
                    center = Offset(44f, 34f),
                    radius = 170f
                  )
                )
                .border(
                  width = 3.dp,
                  brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.65f), finish.trimGold)),
                  shape = CircleShape
                )
                .clickable(interactionSource = tapInteraction, indication = null) {
                  val nextVal = count + 1L
                  val goalHit = goal > 0 && (nextVal % goal.toLong() == 0L)
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  RealCounterHaptics.triggerTick(
                    context = context,
                    enabled = vibrateEnabled,
                    intensity = intensity,
                    isGoalHit = goalHit
                  )
                  onIncrement()
                }
                .testTag("counter_main_press_button"),
              contentAlignment = Alignment.Center
            ) {
              // Specular Gloss Highlight
              Box(
                modifier = Modifier
                  .align(Alignment.TopCenter)
                  .padding(top = 12.dp)
                  .size(width = 64.dp, height = 22.dp)
                  .clip(CircleShape)
                  .background(Color.White.copy(alpha = 0.24f))
              )
              val btnTextColor = if (finish == CounterBodyFinish.PEARL || finish == CounterBodyFinish.GOLD) {
                Color(0xFF211B11)
              } else {
                Color.White
              }
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = if (isArabic) "اضغط" else "COUNT",
                  color = btnTextColor,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 20.sp
                )
                Text(
                  text = "+1",
                  color = finish.trimGold,
                  fontWeight = FontWeight.Bold,
                  fontSize = 14.sp
                )
              }
            }
          }
        }
      }
    }

    // Vibration Controls Card
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.4f)),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Vibration, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (isArabic) "الاهتزاز الحقيقي عند الضغط" else "Hardware Vibration",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold
            )
          }
          Switch(
            checked = vibrateEnabled,
            onCheckedChange = { onUpdateSettings(it, null, null, null, null) },
            modifier = Modifier.testTag("counter_vibration_switch")
          )
        }
        if (vibrateEnabled) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RealCounterHaptics.Intensity.entries.forEach { level ->
              FilterChip(
                selected = intensity == level,
                onClick = {
                  RealCounterHaptics.triggerTick(context, true, level)
                  onUpdateSettings(null, level.id, null, null, null)
                },
                label = { Text(if (isArabic) level.labelAr else level.labelEn) },
                modifier = Modifier.testTag("counter_vibe_${level.id}")
              )
            }
          }
        }
      }
    }

    // Target Goals
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = if (isArabic) "الهدف:" else "Goal:",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary
      )
      listOf(33, 99, 100, 500, 1000, 0).forEach { g ->
        FilterChip(
          selected = goal == g,
          onClick = { onUpdateSettings(null, null, g, null, null) },
          label = { Text(if (g == 0) (if (isArabic) "مفتوح" else "Open") else "$g") },
          modifier = Modifier.testTag("counter_goal_chip_$g")
        )
      }
    }

    // Counter 3D Body Colors + LED Backlight Colors
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = if (isArabic) "لون هيكل العدّادة 3D:" else "Counter Body Finish:",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.secondary
      )
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        CounterBodyFinish.entries.forEach { option ->
          val chosen = option == finish
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (chosen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
            border = BorderStroke(if (chosen) 2.dp else 1.dp, if (chosen) option.trimGold else Color.Gray.copy(alpha = 0.35f)),
            modifier = Modifier
              .clickable { onUpdateSettings(null, null, null, option.id, null) }
              .testTag("counter_body_${option.id}")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(18.dp)
                  .clip(CircleShape)
                  .background(Brush.linearGradient(listOf(option.topShell, option.bottomShell)))
                  .border(1.dp, option.trimGold, CircleShape)
              )
              Text(option.labelAr, style = MaterialTheme.typography.labelMedium)
            }
          }
        }
      }

      Text(
        text = if (isArabic) "لون إضاءة الشاشة:" else "LCD Backlight Color:",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.secondary
      )
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        CounterLedBacklight.entries.forEach { led ->
          val chosen = led == ledColor
          FilterChip(
            selected = chosen,
            onClick = { onUpdateSettings(null, null, null, null, led.id) },
            label = { Text(led.labelAr) },
            leadingIcon = {
              Box(
                modifier = Modifier
                  .size(12.dp)
                  .clip(CircleShape)
                  .background(led.digitColor)
              )
            },
            modifier = Modifier.testTag("counter_led_${led.id}")
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(72.dp))
  }
}
