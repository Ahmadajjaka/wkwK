package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.testTag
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

/**
 * Sakina Auto-Adhan & Lock-Screen Alert Approval Modal ("موافق").
 * Visually previews the outside-app / lock-screen Adhan notification card so the user knows
 * exactly what permission is being granted and can tap "موافق" once to activate it.
 */
@Composable
fun SakinaAutoAdhanConsentDialog(
  isArabic: Boolean,
  cityLabel: String,
  onApprove: () -> Unit,
  onLater: () -> Unit
) {
  Dialog(onDismissRequest = onLater) {
    Card(
      shape = RoundedCornerShape(28.dp),
      colors = CardDefaults.cardColors(containerColor = WarmParchmentSurface),
      border = BorderStroke(1.5.dp, ChampagneGold.copy(alpha = 0.75f)),
      elevation = CardDefaults.cardElevation(defaultElevation = 14.dp),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("auto_adhan_consent_dialog")
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Emerald Header Banner
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(
              Brush.verticalGradient(listOf(EmeraldDeep, EmeraldPrimary))
            )
            .padding(horizontal = 20.dp, vertical = 18.dp),
          contentAlignment = Alignment.Center
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
              shape = CircleShape,
              color = ChampagneGold.copy(alpha = 0.22f),
              border = BorderStroke(1.2.dp, ChampagneGoldBright),
              modifier = Modifier.size(54.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.NotificationsActive,
                  contentDescription = null,
                  tint = ChampagneGoldBright,
                  modifier = Modifier.size(28.dp)
                )
              }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = if (isArabic) "تفعيل الأذان التلقائي خارج التطبيق" else "Enable Automatic Outside-App Adhan",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = WarmIvoryBackground,
              textAlign = TextAlign.Center
            )
            if (cityLabel.isNotBlank()) {
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = cityLabel,
                style = MaterialTheme.typography.labelMedium,
                color = ChampagneGoldBright
              )
            }
          }
        }

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(
            text = if (isArabic) {
              "بالضغط على «موافق»، يسمح التطبيق بإرسال إشعارات الأذان وتشغيل صوت الأذان تلقائياً خارج التطبيق وعلى شاشة القفل عند دخول وقت كل صلاة."
            } else {
              "By tapping Agree, Sakina will automatically sound the Adhan and show full lock-screen alerts outside the app at every prayer time."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF1F2B24),
            textAlign = TextAlign.Center
          )

          // Lock-screen Notification Mini-Preview (inspired by reference lockscreen card)
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = EmeraldDeep,
            border = BorderStroke(1.2.dp, ChampagneGold.copy(alpha = 0.7f)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("auto_adhan_lockscreen_preview")
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    modifier = Modifier.size(16.dp)
                  )
                  Text(
                    text = if (isArabic) "سَكِينَة • الأذان يعمل" else "Sakina • Adhan Active",
                    style = MaterialTheme.typography.labelMedium,
                    color = ChampagneGoldBright,
                    fontWeight = FontWeight.Bold
                  )
                }
                Text(
                  text = if (isArabic) "الآن" else "Now",
                  style = MaterialTheme.typography.labelSmall,
                  color = WarmIvoryBackground.copy(alpha = 0.7f)
                )
              }

              Text(
                text = if (isArabic) "الأذان الآن • حان وقت صلاة العصر" else "Adhan Now • Asr Prayer Time",
                fontFamily = AmiriQuranFont,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = WarmIvoryBackground
              )
              Text(
                text = if (isArabic) "حي على الصلاة، حي على الفلاح" else "Hayya 'ala as-Salah, Hayya 'ala al-Falah",
                style = MaterialTheme.typography.bodySmall,
                color = WarmIvoryBackground.copy(alpha = 0.85f)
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
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 6.dp)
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
                    style = MaterialTheme.typography.labelMedium,
                    color = ChampagneGoldBright,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 6.dp)
                  )
                }
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            TextButton(
              onClick = onLater,
              modifier = Modifier
                .weight(1f)
                .testTag("auto_adhan_later_button")
            ) {
              Text(
                text = if (isArabic) "لاحقاً" else "Later",
                color = EmeraldPrimary,
                fontWeight = FontWeight.SemiBold
              )
            }
            Button(
              onClick = onApprove,
              shape = RoundedCornerShape(50),
              colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldPrimary,
                contentColor = WarmIvoryBackground
              ),
              border = BorderStroke(1.2.dp, ChampagneGold),
              modifier = Modifier
                .weight(1.4f)
                .height(48.dp)
                .testTag("auto_adhan_approve_button")
            ) {
              Text(
                text = if (isArabic) "موافق" else "Agree",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
              )
            }
          }
        }
      }
    }
  }
}
