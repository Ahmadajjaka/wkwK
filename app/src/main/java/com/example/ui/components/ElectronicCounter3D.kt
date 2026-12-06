package com.example.ui.components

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.ui.theme.MamoThemeExtras
import com.example.util.RealCounterHaptics
import java.util.Locale

/**
 * Tactile 3D Electronic Tasbeeh / Dhikr Counter ("عدادة إلكترونية 3D") with:
 * - Layered 3D metallic beveled body & specular depth
 * - Recessed illuminated LCD readout
 * - Spring-animated physical dome count button with progress ring & haptic vibration
 * - Hardware-style 3D -1 and Reset buttons
 */
@Composable
fun ElectronicCounter3D(
  isArabic: Boolean,
  count: Long,
  target: Int = 33,
  phraseTitle: String = "",
  onIncrement: () -> Unit,
  onDecrement: (() -> Unit)? = null,
  onReset: () -> Unit,
  onSelectTarget: ((Int) -> Unit)? = null,
  tapButtonTestTag: String = "tasbeeh_tap_circle",
  resetButtonTestTag: String = "tasbeeh_reset_button",
  modifier: Modifier = Modifier
) {
  val haptics = LocalHapticFeedback.current
  val context = LocalContext.current
  val extras = MamoThemeExtras.colors
  val goldAccent = extras.goldAccent
  val primary = MaterialTheme.colorScheme.primary

  val tapInteraction = remember { MutableInteractionSource() }
  val isTapPressed by tapInteraction.collectIsPressedAsState()
  val buttonScale by animateFloatAsState(
    targetValue = if (isTapPressed) 0.91f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
    label = "3dTapScale"
  )
  val buttonElevationOffset by animateFloatAsState(
    targetValue = if (isTapPressed) 5f else 0f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
    label = "3dTapSink"
  )

  val resetInteraction = remember { MutableInteractionSource() }
  val isResetPressed by resetInteraction.collectIsPressedAsState()
  val resetScale by animateFloatAsState(targetValue = if (isResetPressed) 0.88f else 1f, label = "resetScale")

  val progressFraction = if (target > 0) ((count % target).let { if (it == 0L && count > 0L) target.toFloat() else it.toFloat() } / target.toFloat()).coerceIn(0f, 1f) else 1f
  val completedCycles = if (target > 0) (count / target) else 0L

  val chassisBrush = Brush.verticalGradient(
    colors = listOf(
      MaterialTheme.colorScheme.surfaceVariant,
      MaterialTheme.colorScheme.surface,
      extras.deepEmeraldBanner.copy(alpha = 0.25f)
    )
  )

  Box(
    modifier = modifier
      .fillMaxWidth(),
    contentAlignment = Alignment.Center
  ) {
    // 3D Drop-base shadow layer
    Box(
      modifier = Modifier
        .size(width = 278.dp, height = 342.dp)
        .graphicsLayer {
          translationY = 14f
          rotationX = 4f
        }
        .clip(RoundedCornerShape(topStart = 48.dp, topEnd = 48.dp, bottomStart = 88.dp, bottomEnd = 88.dp))
        .background(extras.bevelShadow.copy(alpha = 0.45f))
    )

    // Main 3D Electronic Counter Chassis
    Column(
      modifier = Modifier
        .size(width = 272.dp, height = 336.dp)
        .shadow(18.dp, RoundedCornerShape(topStart = 46.dp, topEnd = 46.dp, bottomStart = 86.dp, bottomEnd = 86.dp))
        .clip(RoundedCornerShape(topStart = 46.dp, topEnd = 46.dp, bottomStart = 86.dp, bottomEnd = 86.dp))
        .background(chassisBrush)
        .border(
          width = 2.5.dp,
          brush = Brush.linearGradient(
            colors = listOf(extras.bevelHighlight, goldAccent, extras.bevelShadow)
          ),
          shape = RoundedCornerShape(topStart = 46.dp, topEnd = 46.dp, bottomStart = 86.dp, bottomEnd = 86.dp)
        )
        .padding(horizontal = 22.dp, vertical = 18.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      // Recessed Digital 7-Segment-Style LCD Screen
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(92.dp)
          .clip(RoundedCornerShape(18.dp))
          .background(Color(0xFF0A1E16))
          .border(
            width = 2.dp,
            brush = Brush.verticalGradient(listOf(extras.bevelShadow, goldAccent.copy(alpha = 0.7f))),
            shape = RoundedCornerShape(18.dp)
          )
          .padding(horizontal = 14.dp, vertical = 8.dp)
      ) {
        // Subtle LCD inner glow
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.radialGradient(
                colors = listOf(Color(0xFF153E2E), Color.Transparent)
              )
            )
        )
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
              text = if (target > 0) {
                if (isArabic) "الهدف $target • دورات $completedCycles" else "GOAL $target • ×$completedCycles"
              } else {
                if (isArabic) "عدّ مفتوح 3D" else "OPEN 3D"
              },
              color = Color(0xFF8BE2B6),
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold
            )
            if (phraseTitle.isNotBlank()) {
              Text(
                text = phraseTitle,
                color = goldAccent,
                fontSize = 11.sp,
                maxLines = 1
              )
            }
          }
          Text(
            text = String.format(Locale.US, "%04d", count.coerceAtMost(999999L)),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 40.sp,
            letterSpacing = 4.sp,
            color = Color(0xFF66FFB2),
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth()
          )
        }
      }

      // Secondary Hardware Pins Row: (-1) & (RESET)
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        if (onDecrement != null) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            shadowElevation = 4.dp,
            border = BorderStroke(1.5.dp, goldAccent.copy(alpha = 0.7f)),
            modifier = Modifier
              .size(48.dp)
              .clickable(enabled = count > 0L) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDecrement()
              }
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                Icons.Filled.Remove,
                contentDescription = if (isArabic) "إنقاص" else "Decrement",
                tint = primary
              )
            }
          }
        } else {
          Spacer(modifier = Modifier.size(48.dp))
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "MAMO 3D",
            style = MaterialTheme.typography.labelSmall,
            color = goldAccent,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp
          )
          if (onSelectTarget != null) {
            Text(
              text = if (isArabic) "تصفير / هدف" else "RESET / GOAL",
              fontSize = 9.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        Surface(
          shape = CircleShape,
          color = Color(0xFFB3261E).copy(alpha = 0.90f),
          shadowElevation = if (isResetPressed) 1.dp else 5.dp,
          border = BorderStroke(1.5.dp, goldAccent.copy(alpha = 0.8f)),
          modifier = Modifier
            .size(48.dp)
            .graphicsLayer { scaleX = resetScale; scaleY = resetScale }
            .clickable(interactionSource = resetInteraction, indication = null) {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              onReset()
            }
            .testTag(resetButtonTestTag)
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              Icons.Filled.Refresh,
              contentDescription = "Reset Tasbeeh",
              tint = Color.White,
              modifier = Modifier.size(22.dp)
            )
          }
        }
      }

      // Main 3D Raised Physical Push Dome Button + Target Progress Arc
      Box(
        modifier = Modifier.size(134.dp),
        contentAlignment = Alignment.Center
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val strokeW = 7.dp.toPx()
          val pad = strokeW / 2f
          drawArc(
            color = goldAccent.copy(alpha = 0.22f),
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = Size(size.width - strokeW, size.height - strokeW),
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
          )
          drawArc(
            brush = Brush.sweepGradient(listOf(goldAccent, primary, goldAccent)),
            startAngle = -90f,
            sweepAngle = 360f * progressFraction,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = Size(size.width - strokeW, size.height - strokeW),
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
          )
        }

        // Tactile 3D Dome Button
        Box(
          modifier = Modifier
            .size(106.dp)
            .graphicsLayer {
              scaleX = buttonScale
              scaleY = buttonScale
              translationY = buttonElevationOffset
            }
            .shadow(if (isTapPressed) 3.dp else 12.dp, CircleShape)
            .clip(CircleShape)
            .background(
              Brush.radialGradient(
                colors = listOf(
                  primary.copy(alpha = 0.85f),
                  primary,
                  extras.deepEmeraldBanner
                ),
                center = Offset(34f, 28f),
                radius = 130f
              )
            )
            .border(
              width = 3.dp,
              brush = Brush.verticalGradient(listOf(extras.bevelHighlight, goldAccent)),
              shape = CircleShape
            )
            .clickable(interactionSource = tapInteraction, indication = null) {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              val goalHit = target > 0 && ((count + 1L) % target.toLong() == 0L)
              RealCounterHaptics.triggerTick(context, enabled = true, isGoalHit = goalHit)
              onIncrement()
            }
            .testTag(tapButtonTestTag),
          contentAlignment = Alignment.Center
        ) {
          // Specular Top Glint
          Box(
            modifier = Modifier
              .align(Alignment.TopCenter)
              .padding(top = 10.dp)
              .size(width = 52.dp, height = 18.dp)
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.24f))
          )
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = if (isArabic) "سبّح" else "COUNT",
              color = Color.White,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 18.sp
            )
            Text(
              text = "+1",
              color = goldAccent,
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp
            )
          }
        }
      }
    }
  }
}

/**
 * Compact 3D Electronic Counter Strip integrated directly into the Mushaf Reader,
 * with a button to open the full 3D Electronic Counter device dialog anytime.
 */
@Composable
fun CompactElectronicCounter3D(
  isArabic: Boolean,
  count: Int,
  target: Int,
  dailyPagesRead: Int,
  onIncrement: () -> Unit,
  onDecrement: () -> Unit,
  onReset: () -> Unit,
  onSelectTarget: (Int) -> Unit
) {
  val haptic = LocalHapticFeedback.current
  val context = LocalContext.current
  val extras = MamoThemeExtras.colors
  val goldAccent = extras.goldAccent
  val reachedGoal = target > 0 && count >= target
  var showFull3dDialog by remember { mutableStateOf(false) }

  val pressInteraction = remember { MutableInteractionSource() }
  val isPressed by pressInteraction.collectIsPressedAsState()
  val tapScale by animateFloatAsState(
    targetValue = if (isPressed) 0.88f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
    label = "compactTapScale"
  )

  Card(
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.5.dp, if (reachedGoal) MaterialTheme.colorScheme.primary else goldAccent.copy(alpha = 0.72f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (reachedGoal) {
        MaterialTheme.colorScheme.primaryContainer
      } else {
        MaterialTheme.colorScheme.surface
      }
    ),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("mushaf_counter_card")
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Digital 3D LCD Window + Daily Pages
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f)
        ) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(10.dp))
              .background(Color(0xFF0A1E16))
              .border(1.2.dp, goldAccent.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
              .padding(horizontal = 10.dp, vertical = 6.dp)
          ) {
            Text(
              text = String.format(Locale.US, "%03d", count),
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 20.sp,
              color = Color(0xFF66FFB2)
            )
          }
          Column {
            Text(
              text = if (isArabic) "عدّادة 3D للقراءة والذكر" else "3D Electronic Counter",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary
            )
            Text(
              text = if (isArabic) {
                val goalStr = if (target > 0) " / $target" else ""
                "العدّ: $count$goalStr • اليوم: $dailyPagesRead ص"
              } else {
                val goalStr = if (target > 0) " / $target" else ""
                "Count: $count$goalStr • Today: $dailyPagesRead p"
              },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(2.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          IconButton(
            onClick = { showFull3dDialog = true },
            modifier = Modifier.size(42.dp).testTag("mushaf_counter_expand_3d")
          ) {
            Icon(
              Icons.Filled.OpenInFull,
              contentDescription = if (isArabic) "عرض العدادة 3D كاملة" else "Expand 3D Counter",
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(18.dp)
            )
          }
          IconButton(
            onClick = onDecrement,
            enabled = count > 0,
            modifier = Modifier.size(48.dp).testTag("mushaf_counter_decrement")
          ) {
            Icon(Icons.Filled.Remove, contentDescription = "Decrement")
          }
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 6.dp,
            border = BorderStroke(1.5.dp, goldAccent),
            modifier = Modifier
              .size(48.dp)
              .graphicsLayer { scaleX = tapScale; scaleY = tapScale }
              .clickable(interactionSource = pressInteraction, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                RealCounterHaptics.triggerTick(context, enabled = true, intensity = RealCounterHaptics.Intensity.REAL)
                onIncrement()
              }
              .testTag("mushaf_counter_increment")
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = "+1",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp
              )
            }
          }
          IconButton(
            onClick = onReset,
            modifier = Modifier.size(48.dp).testTag("mushaf_counter_reset")
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = "Reset Counter")
          }
        }
      }

      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = if (isArabic) "الهدف:" else "Goal:",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        listOf(3, 7, 10, 20, 33, 0).forEach { goal ->
          FilterChip(
            selected = target == goal,
            onClick = { onSelectTarget(goal) },
            label = {
              Text(
                if (goal == 0) (if (isArabic) "مفتوح" else "Open")
                else "$goal"
              )
            },
            modifier = Modifier.testTag("counter_target_$goal")
          )
        }
      }
    }
  }

  if (showFull3dDialog) {
    AlertDialog(
      onDismissRequest = { showFull3dDialog = false },
      title = {
        Text(
          text = if (isArabic) "العدّادة الإلكترونية 3D" else "3D Electronic Counter",
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth()
        )
      },
      text = {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          ElectronicCounter3D(
            isArabic = isArabic,
            count = count.toLong(),
            target = target,
            phraseTitle = if (isArabic) "عدّاد الحفظ والذكر" else "Quran & Dhikr",
            onIncrement = onIncrement,
            onDecrement = onDecrement,
            onReset = onReset,
            onSelectTarget = onSelectTarget,
            tapButtonTestTag = "dialog_3d_counter_tap",
            resetButtonTestTag = "dialog_3d_counter_reset"
          )
        }
      },
      confirmButton = {
        TextButton(onClick = { showFull3dDialog = false }) {
          Text(if (isArabic) "إغلاق" else "Close")
        }
      }
    )
  }
}
