package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.OfflinePreloadState
import com.example.ui.theme.MamoThemeExtras

@Composable
fun OfflineDatabasePreloadCard(
  isArabic: Boolean,
  preloadState: OfflinePreloadState,
  autoPreloadEnabled: Boolean,
  onToggleAutoPreload: (Boolean) -> Unit,
  onStartFullPreload: () -> Unit,
  modifier: Modifier = Modifier
) {
  val extras = MamoThemeExtras.colors
  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("offline_preload_card"),
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(
      width = 1.2.dp,
      color = if (preloadState.isCoreDatabaseReady) extras.goldAccent.copy(alpha = 0.65f)
      else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    ),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            imageVector = if (preloadState.isCoreDatabaseReady) Icons.Filled.CloudDone else Icons.Filled.Storage,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp)
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = if (isArabic) "التحميل المسبق لقاعدة بيانات Room" else "Room Offline Preload Center",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary
            )
            Text(
              text = if (isArabic) {
                "حفظ نصوص القرآن والأذكار والتفسير والأحاديث وأصوات الأذان محلياً"
              } else {
                "Store Quran, Adhkar, Tafsir, Hadith & Adhan voices locally"
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        Surface(
          color = if (preloadState.isCoreDatabaseReady) {
            MaterialTheme.colorScheme.primaryContainer
          } else {
            MaterialTheme.colorScheme.secondaryContainer
          },
          shape = RoundedCornerShape(12.dp)
        ) {
          Text(
            text = if (preloadState.isCoreDatabaseReady) {
              if (isArabic) "جاهز بدون نت ✓" else "Offline Ready ✓"
            } else {
              if (isArabic) "يحتاج تهيئة" else "Needs Init"
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
          )
        }
      }

      // Room database inventory summary row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        DbStatPill(
          label = if (isArabic) "القرآن (Room)" else "Quran",
          value = "${preloadState.surahsInRoom} س / ${preloadState.ayahsInRoom} آية",
          modifier = Modifier.weight(1f)
        )
        DbStatPill(
          label = if (isArabic) "الأذكار والنصائح" else "Adhkar & Advices",
          value = "${preloadState.adhkarInRoom} ذ • ${preloadState.dailyAdvicesInRoom} ن",
          modifier = Modifier.weight(1f)
        )
        DbStatPill(
          label = if (isArabic) "الأذان والحديث" else "Adhan & Hadith",
          value = "${preloadState.cachedAdhansCount}/${preloadState.totalRemoteAdhansCount} • ${preloadState.hadithsInRoom}",
          modifier = Modifier.weight(1f)
        )
      }

      if (preloadState.isPreloading) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          LinearProgressIndicator(
            progress = { preloadState.progressFraction.coerceIn(0f, 1f) },
            modifier = Modifier
              .fillMaxWidth()
              .height(8.dp)
              .testTag("offline_preload_progress")
          )
          Text(
            text = if (isArabic) preloadState.currentStageAr else preloadState.currentStageEn,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
          )
        }
      } else if (!preloadState.lastStatusMessage.isNullOrBlank()) {
        Text(
          text = preloadState.lastStatusMessage,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.secondary
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = if (isArabic) "التحميل المسبق التلقائي عند الفتح" else "Auto-preload offline DBs on startup",
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.weight(1f)
        )
        Switch(
          checked = autoPreloadEnabled,
          onCheckedChange = onToggleAutoPreload,
          modifier = Modifier.testTag("auto_preload_switch")
        )
      }

      Button(
        onClick = onStartFullPreload,
        enabled = !preloadState.isPreloading,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("preload_all_databases_button")
      ) {
        Icon(
          imageVector = Icons.Filled.CloudDownload,
          contentDescription = null,
          modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          if (preloadState.isPreloading) {
            if (isArabic) "جاري التهيئة والتحميل المسبق..." else "Preloading Databases..."
          } else if (preloadState.isCoreDatabaseReady) {
            if (isArabic) "تحديث والتحميل المسبق لقواعد البيانات والأذان" else "Refresh & Preload DBs + Adhan"
          } else {
            if (isArabic) "تحميل وتهيئة قواعد البيانات والأذان الآن" else "Preload All Databases & Adhan"
          }
        )
      }
    }
  }
}

@Composable
private fun DbStatPill(
  label: String,
  value: String,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Text(
        text = value,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
      )
    }
  }
}
