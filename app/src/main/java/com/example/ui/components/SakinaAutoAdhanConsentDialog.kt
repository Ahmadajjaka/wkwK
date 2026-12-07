package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.WarmIvoryBackground
import com.example.ui.theme.WarmParchmentSurface
import com.example.util.SakinaPermissionStatus
import com.example.util.SakinaPermissionStep

/**
 * Sakina Sequential Auto-Adhan & Full-Screen Lock-Screen Permissions Approval Modal ("موافق").
 * Displays a live checklist of the 4 essential permissions (Notifications, Exact Alarms,
 * Full-Screen Intent, Battery Optimization) and guides the user sequentially one by one.
 */
@Composable
fun SakinaAutoAdhanConsentDialog(
  isArabic: Boolean,
  cityLabel: String,
  onApprove: () -> Unit,
  onLater: () -> Unit,
  permissionStatus: SakinaPermissionStatus = SakinaPermissionStatus(),
  onRequestNextPermission: ((SakinaPermissionStep) -> Unit)? = null
) {
  val nextStep = permissionStatus.nextMissingStep()
  val hasPendingStep = nextStep != null && onRequestNextPermission != null

  Dialog(onDismissRequest = onLater) {
    Card(
      shape = RoundedCornerShape(28.dp),
      colors = CardDefaults.cardColors(containerColor = WarmParchmentSurface),
      border = BorderStroke(1.5.dp, ChampagneGold.copy(alpha = 0.75f)),
      elevation = CardDefaults.cardElevation(defaultElevation = 14.dp),
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 660.dp)
        .testTag("auto_adhan_consent_dialog")
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Pinned Emerald Header Banner
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(
              Brush.verticalGradient(listOf(EmeraldDeep, EmeraldPrimary))
            )
            .padding(horizontal = 20.dp, vertical = 14.dp),
          contentAlignment = Alignment.Center
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
              shape = CircleShape,
              color = ChampagneGold.copy(alpha = 0.22f),
              border = BorderStroke(1.2.dp, ChampagneGoldBright),
              modifier = Modifier.size(46.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.NotificationsActive,
                  contentDescription = null,
                  tint = ChampagneGoldBright,
                  modifier = Modifier.size(24.dp)
                )
              }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = if (isArabic) "تجهيز القرآن والأذان التلقائي" else "Offline Quran & Auto-Adhan Setup",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = WarmIvoryBackground,
              textAlign = TextAlign.Center
            )
            if (cityLabel.isNotBlank()) {
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = if (isArabic) {
                  "$cityLabel • ${permissionStatus.grantedCount()} / 4 أذونات مكتملة"
                } else {
                  "$cityLabel • ${permissionStatus.grantedCount()} / 4 Permissions Ready"
                },
                style = MaterialTheme.typography.labelMedium,
                color = ChampagneGoldBright
              )
            }
          }
        }

        // Scrollable Middle Content
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(
            text = if (isArabic) {
              "بالضغط على «موافق»، يبدأ تحميل قاعدة بيانات القرآن الكريم والأذان للعمل بدون إنترنت وتُطلب الأذونات اللازمة مرة واحدة ليعمل المؤذن والأذكار خارج التطبيق."
            } else {
              "Tap Agree to download the offline Quran & Adhan database and grant the one-time permissions so Adhan and daily reminders work reliably offline."
            },
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF1F2B24),
            textAlign = TextAlign.Center
          )

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = EmeraldPrimary.copy(alpha = 0.11f),
            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.65f)),
            modifier = Modifier
              .fillMaxWidth()
              .semantics(mergeDescendants = true) {}
              .testTag("auto_adhan_offline_db_banner")
          ) {
            Text(
              text = if (isArabic) {
                "✦ تحميل قاعدة بيانات القرآن الكريم (114 سورة) والأذان والتذكيرات بدون إنترنت عند الضغط على «موافق»"
              } else {
                "✦ Preloads Offline Quran (114 Surahs), Adhan Audio & Daily Reminders upon Agree"
              },
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = EmeraldDeep,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
          }

          // Sequential 4-Permission Checklist
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("auto_adhan_permissions_checklist"),
            verticalArrangement = Arrangement.spacedBy(7.dp)
          ) {
            PermissionStepRow(
              isArabic = isArabic,
              icon = Icons.Filled.NotificationsActive,
              titleAr = "1. إشعارات الأذان والصلوات",
              titleEn = "1. Prayer Notifications",
              granted = permissionStatus.notificationsGranted,
              isNext = nextStep == SakinaPermissionStep.NOTIFICATIONS,
              testTag = "perm_step_notifications",
              onClick = {
                if (!permissionStatus.notificationsGranted) {
                  onRequestNextPermission?.invoke(SakinaPermissionStep.NOTIFICATIONS)
                }
              }
            )
            PermissionStepRow(
              isArabic = isArabic,
              icon = Icons.Filled.Alarm,
              titleAr = "2. منبه الأذان في الوقت المحدد",
              titleEn = "2. Exact Prayer Alarms",
              granted = permissionStatus.exactAlarmsGranted,
              isNext = nextStep == SakinaPermissionStep.EXACT_ALARMS,
              testTag = "perm_step_exact_alarm",
              onClick = {
                if (!permissionStatus.exactAlarmsGranted) {
                  onRequestNextPermission?.invoke(SakinaPermissionStep.EXACT_ALARMS)
                }
              }
            )
            PermissionStepRow(
              isArabic = isArabic,
              icon = Icons.Filled.Fullscreen,
              titleAr = "3. شاشة الأذان ملء الشاشة فوق القفل",
              titleEn = "3. Full-Screen Adhan on Lock Screen",
              granted = permissionStatus.fullScreenIntentGranted,
              isNext = nextStep == SakinaPermissionStep.FULL_SCREEN_INTENT,
              testTag = "perm_step_fullscreen",
              onClick = {
                if (!permissionStatus.fullScreenIntentGranted) {
                  onRequestNextPermission?.invoke(SakinaPermissionStep.FULL_SCREEN_INTENT)
                }
              }
            )
            PermissionStepRow(
              isArabic = isArabic,
              icon = Icons.Filled.BatterySaver,
              titleAr = "4. العمل بالخلفية (استثناء البطارية)",
              titleEn = "4. Background Reliability (Battery)",
              granted = permissionStatus.batteryOptimizationIgnored,
              isNext = nextStep == SakinaPermissionStep.BATTERY_OPTIMIZATION,
              testTag = "perm_step_battery",
              onClick = {
                if (!permissionStatus.batteryOptimizationIgnored) {
                  onRequestNextPermission?.invoke(SakinaPermissionStep.BATTERY_OPTIMIZATION)
                }
              }
            )
          }

          // Lock-screen Full-Screen Adhan Mini-Preview
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = EmeraldDeep,
            border = BorderStroke(1.2.dp, ChampagneGold.copy(alpha = 0.7f)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("auto_adhan_lockscreen_preview")
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Icon(
                    imageVector = Icons.Filled.Mosque,
                    contentDescription = null,
                    tint = ChampagneGoldBright,
                    modifier = Modifier.size(15.dp)
                  )
                  Text(
                    text = if (isArabic) "سَكِينَة • الأذان بملء الشاشة" else "Sakina • Full-Screen Adhan",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGoldBright,
                    fontWeight = FontWeight.Bold
                  )
                }
                Text(
                  text = if (isArabic) "فوق القفل" else "Lock Screen",
                  style = MaterialTheme.typography.labelSmall,
                  color = WarmIvoryBackground.copy(alpha = 0.75f)
                )
              }

              Text(
                text = if (isArabic) "الأذان الآن • حان وقت صلاة العصر" else "Adhan Now • Asr Prayer Time",
                fontFamily = AmiriQuranFont,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = WarmIvoryBackground
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Surface(
                  shape = RoundedCornerShape(50),
                  color = Color(0xFFB3261E),
                  modifier = Modifier.weight(1f)
                ) {
                  Text(
                    text = if (isArabic) "إيقاف الأذان" else "Stop Adhan",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 5.dp)
                  )
                }
                Surface(
                  shape = RoundedCornerShape(50),
                  color = ChampagneGold.copy(alpha = 0.25f),
                  border = BorderStroke(1.dp, ChampagneGoldBright),
                  modifier = Modifier.weight(1f)
                ) {
                  Text(
                    text = if (isArabic) "فتح التطبيق" else "Open App",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGoldBright,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 5.dp)
                  )
                }
              }
            }
          }
        }

        // Pinned Action Footer (Always visible without scrolling)
        HorizontalDivider(color = ChampagneGold.copy(alpha = 0.35f), thickness = 1.dp)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          TextButton(
            onClick = onLater,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("auto_adhan_later_button")
          ) {
            Text(
              text = if (isArabic) "لاحقاً" else "Later",
              color = EmeraldPrimary,
              fontWeight = FontWeight.SemiBold
            )
          }
          Button(
            onClick = {
              if (nextStep != null && onRequestNextPermission != null) {
                onRequestNextPermission.invoke(nextStep)
              } else {
                onApprove()
              }
            },
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
              containerColor = EmeraldPrimary,
              contentColor = WarmIvoryBackground
            ),
            border = BorderStroke(1.2.dp, ChampagneGold),
            modifier = Modifier
              .weight(1.5f)
              .height(48.dp)
              .testTag("auto_adhan_approve_button")
          ) {
            Text(
              text = if (isArabic) {
                if (hasPendingStep) "موافق • منح التالي" else "موافق"
              } else {
                if (hasPendingStep) "Agree • Next" else "Agree"
              },
              fontWeight = FontWeight.Bold,
              fontSize = 15.sp
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PermissionStepRow(
  isArabic: Boolean,
  icon: ImageVector,
  titleAr: String,
  titleEn: String,
  granted: Boolean,
  isNext: Boolean,
  testTag: String,
  onClick: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = when {
      granted -> EmeraldPrimary.copy(alpha = 0.10f)
      isNext -> ChampagneGold.copy(alpha = 0.22f)
      else -> Color.White.copy(alpha = 0.72f)
    },
    border = BorderStroke(
      width = if (isNext) 1.4.dp else 1.dp,
      color = when {
        granted -> EmeraldPrimary.copy(alpha = 0.55f)
        isNext -> ChampagneGold
        else -> EmeraldPrimary.copy(alpha = 0.18f)
      }
    ),
    modifier = Modifier
      .fillMaxWidth()
      .clickable(enabled = !granted) { onClick() }
      .testTag(testTag)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Icon(
        imageVector = if (granted) Icons.Filled.CheckCircle else icon,
        contentDescription = null,
        tint = if (granted) EmeraldPrimary else EmeraldDeep,
        modifier = Modifier.size(20.dp)
      )
      Text(
        text = if (isArabic) titleAr else titleEn,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
        color = Color(0xFF1F2B24),
        modifier = Modifier.weight(1f)
      )
      Text(
        text = when {
          granted -> if (isArabic) "ممنوح ✓" else "Granted ✓"
          isNext -> if (isArabic) "التالي" else "Next"
          else -> if (isArabic) "مطلوب" else "Needed"
        },
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = if (granted) EmeraldPrimary else Color(0xFF7D580C)
      )
    }
  }
}
