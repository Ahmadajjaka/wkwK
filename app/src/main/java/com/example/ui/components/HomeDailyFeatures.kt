package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.PrayerTimesDay
import com.example.data.repository.DailyInspirationSnapshot
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.MamoThemeExtras
import com.example.util.HaramImageState
import com.example.util.MasjidShowcaseResolver

@Composable
fun MasjidAlHaramHomeCard(
  isArabic: Boolean,
  haramImageState: HaramImageState,
  onClickCard: () -> Unit,
  modifier: Modifier = Modifier,
  prayerTimes: PrayerTimesDay? = null,
  timeZoneId: String = "Asia/Riyadh",
  cityLabel: String = "مكة المكرمة",
  nextPrayerNameAr: String = "",
  countdownText: String = ""
) {
  val extras = MamoThemeExtras.colors
  val context = LocalContext.current
  val visual = remember(prayerTimes, timeZoneId, cityLabel, nextPrayerNameAr) {
    MasjidShowcaseResolver.resolve(
      prayerTimes = prayerTimes,
      timeZoneId = timeZoneId,
      cityLabel = cityLabel
    )
  }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("home_masjid_haram_card")
      .clickable { onClickCard() },
    shape = RoundedCornerShape(24.dp),
    border = BorderStroke(1.5.dp, extras.goldAccent.copy(alpha = 0.72f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(224.dp)
    ) {
      Crossfade(
        targetState = visual,
        animationSpec = tween(durationMillis = 650),
        label = "masjid_timing_photo_crossfade"
      ) { currentVisual ->
        val cachedSlotFile = haramImageState.cachedFileForSlot(
          slotKey = currentVisual.slotKey,
          allowHaramLegacyFallback = currentVisual.allowDownloadedHaramPhoto
        )
        val dataSource: Any = cachedSlotFile ?: currentVisual.drawableResId
        val imageModel = remember(dataSource) {
          ImageRequest.Builder(context)
            .data(dataSource)
            .crossfade(true)
            .build()
        }
        AsyncImage(
          model = imageModel,
          contentDescription = if (isArabic) currentVisual.titleAr else currentVisual.titleEn,
          placeholder = painterResource(id = currentVisual.drawableResId),
          error = painterResource(id = currentVisual.drawableResId),
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize()
        )
      }

      // Subtle atmospheric scrim for crisp contrast without hiding the mosque architecture
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(
                Color.Black.copy(alpha = 0.28f),
                Color.Transparent,
                Color.Black.copy(alpha = 0.80f)
              )
            )
          )
      )

      // Top timing pill (auto-switches on every prayer timing & timezone change)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(14.dp)
          .align(Alignment.TopStart),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = Color.Black.copy(alpha = 0.58f),
          border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.75f)),
          modifier = Modifier.testTag("haram_image_status_badge")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            if (haramImageState.isDownloading) {
              CircularProgressIndicator(
                modifier = Modifier.size(12.dp),
                strokeWidth = 2.dp,
                color = ChampagneGoldBright
              )
            } else {
              Icon(
                imageVector = Icons.Filled.Mosque,
                contentDescription = null,
                tint = ChampagneGoldBright,
                modifier = Modifier.size(14.dp)
              )
            }
            Text(
              text = if (isArabic) visual.period.labelAr else visual.period.labelEn,
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              fontWeight = FontWeight.SemiBold
            )
          }
        }

        if (nextPrayerNameAr.isNotBlank() && countdownText.isNotBlank() && countdownText != "--:--:--") {
          Surface(
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = 0.56f),
            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f))
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.Schedule,
                contentDescription = null,
                tint = ChampagneGoldBright,
                modifier = Modifier.size(13.dp)
              )
              Text(
                text = if (isArabic) "$nextPrayerNameAr • $countdownText" else countdownText,
                style = MaterialTheme.typography.labelSmall,
                color = ChampagneGoldBright,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }

      // Bottom Masjid timing caption
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .align(Alignment.BottomStart)
          .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
      ) {
        Text(
          text = if (isArabic) visual.titleAr else visual.titleEn,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = ChampagneGoldBright,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = if (isArabic) visual.subtitleAr else visual.subtitleEn,
          style = MaterialTheme.typography.labelMedium,
          color = Color.White.copy(alpha = 0.92f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}

@Composable
fun DailyAdviceCard(
  isArabic: Boolean,
  snapshot: DailyInspirationSnapshot,
  onToggleApplied: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val advice = snapshot.dailyAdvice ?: return
  val extras = MamoThemeExtras.colors
  val clipboard = LocalClipboardManager.current
  var copiedRecently by remember(advice.dateKey) { mutableStateOf(false) }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("home_daily_advice_card"),
    shape = RoundedCornerShape(22.dp),
    border = BorderStroke(1.3.dp, extras.goldAccent.copy(alpha = 0.65f)),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.verticalGradient(
            listOf(
              MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
              MaterialTheme.colorScheme.surface
            )
          )
        )
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(38.dp)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.Lightbulb,
                contentDescription = null,
                tint = ChampagneGoldBright,
                modifier = Modifier.size(20.dp)
              )
            }
          }
          Column {
            Text(
              text = if (isArabic) "نصيحة اليوم" else "Daily Advice",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary
            )
            Text(
              text = if (isArabic) {
                "${advice.categoryAr} • متجددة يومياً (${advice.dateKey})"
              } else {
                "${advice.categoryEn} • Daily (${advice.dateKey})"
              },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        IconButton(
          onClick = {
            clipboard.setText(
              AnnotatedString("${advice.titleAr}\n${advice.bodyAr}\n${advice.actionTipAr}\n(${advice.sourceRefAr})")
            )
            copiedRecently = true
          },
          modifier = Modifier.testTag("daily_advice_copy_button")
        ) {
          Icon(
            imageVector = Icons.Filled.ContentCopy,
            contentDescription = if (isArabic) "نسخ النصيحة" else "Copy Advice",
            tint = MaterialTheme.colorScheme.primary
          )
        }
      }

      Text(
        text = advice.titleAr,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
      )

      Text(
        text = advice.bodyAr,
        style = MaterialTheme.typography.bodyMedium,
        lineHeight = 23.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(
            imageVector = Icons.Filled.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(18.dp)
          )
          Text(
            text = if (isArabic) "خطوتك العملية: ${advice.actionTipAr}" else "Today's step: ${advice.actionTipAr}",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer
          )
        }
      }

      Text(
        text = advice.sourceRefAr,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Button(
          onClick = { onToggleApplied(advice.dateKey) },
          colors = ButtonDefaults.buttonColors(
            containerColor = if (advice.isApplied) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
          ),
          modifier = Modifier.testTag("daily_advice_apply_button")
        ) {
          Icon(
            imageVector = if (advice.isApplied) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (advice.isApplied) {
              if (isArabic) "تم تطبيق نصيحة اليوم ✓" else "Applied Today ✓"
            } else {
              if (isArabic) "تطبيق نصيحة اليوم" else "Mark Applied"
            }
          )
        }

        Text(
          text = if (copiedRecently) {
            if (isArabic) "تم النسخ ✓" else "Copied ✓"
          } else {
            if (isArabic) "${snapshot.shownAdvicesCount}/${snapshot.totalAdvicesInPool}" else "${snapshot.shownAdvicesCount}/${snapshot.totalAdvicesInPool}"
          },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}

@Composable
fun DailyHadithCard(
  isArabic: Boolean,
  snapshot: DailyInspirationSnapshot,
  onSyncLargeHadithDatabase: () -> Unit,
  onOpenHadithLibrary: () -> Unit,
  modifier: Modifier = Modifier
) {
  val hadith = snapshot.dailyHadith ?: return
  val extras = MamoThemeExtras.colors
  val clipboard = LocalClipboardManager.current
  var copiedRecently by remember(hadith.dateKey) { mutableStateOf(false) }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("home_daily_hadith_card"),
    shape = RoundedCornerShape(22.dp),
    border = BorderStroke(1.5.dp, extras.goldAccent.copy(alpha = 0.72f)),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 9.dp)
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
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(38.dp)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
              )
            }
          }
          Column {
            Text(
              text = if (isArabic) "حديث اليوم (يتغير يومياً ولا يتكرر)" else "Daily Hadith (Non-Repeating)",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary
            )
            Text(
              text = if (isArabic) {
                "${hadith.dateKey} • ${snapshot.hadithPoolSourceLabelAr}"
              } else {
                "${hadith.dateKey} • ${snapshot.totalHadithsInPool} authentic hadiths"
              },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        IconButton(
          onClick = {
            clipboard.setText(
              AnnotatedString("${hadith.textAr}\n— ${hadith.referenceAr}\n[${hadith.gradeAr}]")
            )
            copiedRecently = true
          },
          modifier = Modifier.testTag("daily_hadith_copy_button")
        ) {
          Icon(
            imageVector = Icons.Filled.ContentCopy,
            contentDescription = if (isArabic) "نسخ الحديث" else "Copy Hadith",
            tint = MaterialTheme.colorScheme.primary
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = "«${hadith.textAr}»",
          fontFamily = AmiriQuranFont,
          fontSize = 19.sp,
          lineHeight = 33.sp,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.padding(14.dp)
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = hadith.referenceAr,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.primaryContainer
        ) {
          Text(
            text = if (copiedRecently) (if (isArabic) "تم النسخ ✓" else "Copied ✓") else hadith.gradeAr,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        if (snapshot.totalHadithsInPool < 500) {
          OutlinedButton(
            onClick = onSyncLargeHadithDatabase,
            enabled = !snapshot.isSyncingLargeHadithPool,
            modifier = Modifier
              .weight(1f)
              .testTag("sync_large_hadith_pool_button")
          ) {
            if (snapshot.isSyncingLargeHadithPool) {
              CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
              Spacer(modifier = Modifier.width(6.dp))
              Text(if (isArabic) "جاري التنزيل..." else "Syncing...")
            } else {
              Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (isArabic) "تحميل قاعدة البخاري ومسلم الكبرى" else "Sync Full Bukhari/Muslim",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
        Button(
          onClick = onOpenHadithLibrary,
          modifier = Modifier
            .weight(1f)
            .testTag("open_hadith_library_from_daily")
        ) {
          Text(if (isArabic) "مكتبة الحديث الشريف" else "Hadith Library")
        }
      }
    }
  }
}
