package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.AdhanSoundOption
import com.example.data.repository.PrayerRepository
import com.example.ui.components.InlineVoiceMicButton
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.WarmIvoryBackground
import com.example.ui.viewmodel.CityPreset
import com.example.ui.viewmodel.PrayerQiblaUiState
import com.example.util.AdhanAudioPlayer
import com.example.util.MamoTimeZoneHelper
import com.example.util.PrayerNotificationScheduler

private data class PrayerRowSpec(
  val key: String?,
  val label: String,
  val time: String,
  val isNext: Boolean,
  val badgeColor: Color,
  val icon: ImageVector
)

@Composable
fun PrayerQiblaScreen(
  isArabic: Boolean,
  state: PrayerQiblaUiState,
  cityPresets: List<CityPreset>,
  onRequestGpsLocation: () -> Unit,
  onSelectCity: (CityPreset) -> Unit,
  onSelectMethod: (Int) -> Unit,
  onSelectAsrSchool: (Int) -> Unit,
  onToggleAdhan: (Boolean) -> Unit,
  onToggleSinglePrayerAlert: (String) -> Unit,
  onSelectPrePrayerMinutes: (Int) -> Unit,
  onSelectAdhanSound: (AdhanSoundOption) -> Unit,
  onTogglePreviewAdhan: () -> Unit,
  onToggleHighVolumeBoost: (Boolean, Int) -> Unit = { _, _ -> },
  onCacheAdhansOffline: () -> Unit = {},
  onSelectSyriaPreset: () -> Unit = {},
  onSelectSyriaAleppoPreset: () -> Unit = {},
  onToggle12HourFormat: (Boolean) -> Unit = {},
  onTestPrayerNotification: () -> Unit = {},
  onRescheduleWorkManagerAlerts: () -> Unit = {},
  onVoiceMicClick: () -> Unit = {},
  isVoiceListeningHere: Boolean = false,
  onOpenSettings: () -> Unit = {}
) {
  val context = LocalContext.current
  var cityMenuOpen by remember { mutableStateOf(false) }
  var methodMenuOpen by remember { mutableStateOf(false) }
  var asrMenuOpen by remember { mutableStateOf(false) }

  val locationLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions()
  ) { grants ->
    val fine = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
    val coarse = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    if (fine || coarse) {
      onRequestGpsLocation()
    }
  }

  val notificationLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) onToggleAdhan(true)
  }

  val testNotificationLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) onTestPrayerNotification()
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentPadding = PaddingValues(bottom = 84.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    // 1. Reference Image 4 Header Banner + Overlapping White City/GPS Search Bar
    item {
      Column(modifier = Modifier.fillMaxWidth()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp))
            .background(
              Brush.verticalGradient(
                listOf(Color(0xFF05241A), EmeraldDeep, Color(0xFF0B4432))
              )
            )
            .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.size(48.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.Settings,
                  contentDescription = if (isArabic) "الإعدادات" else "Settings",
                  tint = WarmIvoryBackground.copy(alpha = 0.85f)
                )
              }
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                  imageVector = Icons.Filled.Mosque,
                  contentDescription = null,
                  tint = ChampagneGoldBright,
                  modifier = Modifier.size(24.dp)
                )
                Text(
                  text = if (isArabic) "نور ورحمة" else "Noor Wa Rahma",
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = ChampagneGoldBright
                )
                Text(
                  text = if (isArabic) "معاً إلى طاعة الله" else "Together towards obedience",
                  style = MaterialTheme.typography.labelSmall,
                  color = WarmIvoryBackground.copy(alpha = 0.85f)
                )
              }
              InlineVoiceMicButton(
                tagSuffix = "prayer",
                isListeningHere = isVoiceListeningHere,
                onClick = onVoiceMicClick,
                contentDescriptionText = if (isArabic) "أمر صوتي لمواقيت الصلاة" else "Prayer Voice Command"
              )
            }

            Spacer(modifier = Modifier.height(2.dp))
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text("۞", color = ChampagneGold, fontSize = 14.sp)
              Text(
                text = if (isArabic) "مواقيت الصلاة" else "Prayer Times",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = WarmIvoryBackground
              )
              Text("۞", color = ChampagneGold, fontSize = 14.sp)
            }
            if (!state.prayerTimes?.hijriDateAr.isNullOrBlank()) {
              Text(
                text = state.prayerTimes?.hijriDateAr.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = ChampagneGoldBright
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
          }
        }

        // Overlapping City & GPS Search Pill matching Reference Image 4
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.35f)),
          elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .offset(y = (-8).dp)
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
              ) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = EmeraldDeep)
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { cityMenuOpen = true }
                  ) {
                    Text(
                      text = state.cityLabel,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                      imageVector = Icons.Filled.KeyboardArrowDown,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                      tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                  val tzText = MamoTimeZoneHelper.formatUtcOffsetLabel(state.timeZoneId, isArabic)
                  val clockSuffix = if (state.cityCurrentClockText.isNotBlank()) " • ${state.cityCurrentClockText}" else ""
                  Text(
                    text = "$tzText$clockSuffix",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.testTag("prayer_city_clock_label")
                  )
                }
              }

              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box {
                  OutlinedButton(
                    onClick = { cityMenuOpen = true },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("prayer_city_picker_button")
                  ) {
                    Text(if (isArabic) "مدينة" else "City")
                  }
                  DropdownMenu(expanded = cityMenuOpen, onDismissRequest = { cityMenuOpen = false }) {
                    cityPresets.forEach { preset ->
                      DropdownMenuItem(
                        text = { Text("${preset.nameAr} (${preset.nameEn})") },
                        onClick = {
                          cityMenuOpen = false
                          onSelectCity(preset)
                        }
                      )
                    }
                  }
                }
                Button(
                  onClick = {
                    val hasLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                      PackageManager.PERMISSION_GRANTED
                    if (hasLoc) {
                      onRequestGpsLocation()
                    } else {
                      locationLauncher.launch(
                        arrayOf(
                          Manifest.permission.ACCESS_FINE_LOCATION,
                          Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                      )
                    }
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                  modifier = Modifier.testTag("prayer_gps_button")
                ) {
                  Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("GPS")
                }
              }
            }

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              FilterChip(
                selected = state.cityLabel.contains("حلب") && state.timeZoneId == MamoTimeZoneHelper.SYRIA_TIMEZONE_ID,
                onClick = onSelectSyriaAleppoPreset,
                label = { Text(if (isArabic) "حلب - سوريا" else "Aleppo", maxLines = 1) },
                modifier = Modifier.testTag("syria_aleppo_quick_button")
              )
              FilterChip(
                selected = state.cityLabel.contains("دمشق") && state.timeZoneId == MamoTimeZoneHelper.SYRIA_TIMEZONE_ID,
                onClick = onSelectSyriaPreset,
                label = { Text(if (isArabic) "دمشق - سوريا" else "Damascus", maxLines = 1) },
                modifier = Modifier.testTag("syria_damascus_quick_button")
              )
              FilterChip(
                selected = state.use12HourTime,
                onClick = { onToggle12HourFormat(true) },
                label = { Text(if (isArabic) "12س" else "12h", maxLines = 1) },
                modifier = Modifier.testTag("prayer_12h_format_chip")
              )
              FilterChip(
                selected = !state.use12HourTime,
                onClick = { onToggle12HourFormat(false) },
                label = { Text(if (isArabic) "24س" else "24h", maxLines = 1) },
                modifier = Modifier.testTag("prayer_24h_format_chip")
              )
            }

            if (!state.locationStatusMessage.isNullOrBlank()) {
              Text(
                text = state.locationStatusMessage,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
              )
            }
          }
        }
      }
    }

    // 2. Reference Image 4 Sunlit Sunset Mosque Hero Countdown Card
    item {
      Card(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp)
          .height(124.dp)
          .testTag("prayer_next_hero_card")
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          Image(
            painter = painterResource(id = R.drawable.img_masjid_maghrib_sunset),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.horizontalGradient(
                  colors = listOf(
                    Color(0xFFF6EFDF).copy(alpha = 0.94f),
                    Color(0xFFF6EFDF).copy(alpha = 0.84f),
                    Color(0xFFF6EFDF).copy(alpha = 0.22f)
                  )
                )
              )
          )
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
              Surface(
                shape = RoundedCornerShape(50),
                color = EmeraldDeep
              ) {
                Text(
                  text = if (isArabic) "الصلاة القادمة" else "Next Prayer",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = ChampagneGoldBright,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                )
              }
              Text(
                text = state.nextPrayerNameAr.ifBlank { if (isArabic) "المغرب" else "Maghrib" },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = EmeraldDeep
              )
              Text(
                text = if (isArabic) "يبقى على الأذان" else "Time remaining",
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldDeep.copy(alpha = 0.78f)
              )
              Text(
                text = state.countdownText.ifBlank { "00 : 00 : 00" },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = EmeraldDeep
              )
            }

            Surface(
              shape = CircleShape,
              color = Color(0xFFD4AF37).copy(alpha = 0.90f),
              border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.75f)),
              modifier = Modifier.size(52.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.Mosque,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(28.dp)
                )
              }
            }
          }
        }
      }
    }

    // 3. Reference Image 4: 6 Prayer Rows with Time-of-Day Circular Icons & Alert Toggles
    item {
      val day = state.prayerTimes
      if (day != null) {
        val entries = listOf(
          PrayerRowSpec("fajr", if (isArabic) "الفجر" else "Fajr", day.fajr, state.nextPrayerNameAr == "الفجر", Color(0xFF4CA6D8), Icons.Filled.WbTwilight),
          PrayerRowSpec(null, if (isArabic) "الشروق" else "Sunrise", day.sunrise, state.nextPrayerNameAr == "الشروق", Color(0xFFE3B130), Icons.Filled.WbSunny),
          PrayerRowSpec("dhuhr", if (isArabic) "الظهر" else "Dhuhr", day.dhuhr, state.nextPrayerNameAr == "الظهر", Color(0xFF1E8457), Icons.Filled.WbSunny),
          PrayerRowSpec("asr", if (isArabic) "العصر" else "Asr", day.asr, state.nextPrayerNameAr == "العصر", Color(0xFFD99A2B), Icons.Filled.WbTwilight),
          PrayerRowSpec("maghrib", if (isArabic) "المغرب" else "Maghrib", day.maghrib, state.nextPrayerNameAr == "المغرب", Color(0xFFD65E2A), Icons.Filled.NightsStay),
          PrayerRowSpec("isha", if (isArabic) "العشاء" else "Isha", day.isha, state.nextPrayerNameAr == "العشاء", Color(0xFF0A3D3E), Icons.Filled.Bedtime)
        )
        Column(
          modifier = Modifier.padding(horizontal = 14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          entries.forEach { row ->
            Card(
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(
                containerColor = if (row.isNext) Color(0xFFEBF5EE) else MaterialTheme.colorScheme.surface
              ),
              border = BorderStroke(
                width = if (row.isNext) 1.5.dp else 1.dp,
                color = if (row.isNext) EmeraldPrimary else ChampagneGold.copy(alpha = 0.25f)
              ),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f)
                ) {
                  Surface(
                    shape = CircleShape,
                    color = row.badgeColor,
                    modifier = Modifier.size(40.dp)
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = row.icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                      )
                    }
                  }
                  Spacer(modifier = Modifier.width(12.dp))
                  Column {
                    Text(
                      text = row.label,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = EmeraldDeep
                    )
                    val isQueuedInWorkManager = row.key != null && row.key in state.scheduledPrayerKeys
                    if (row.isNext) {
                      Text(
                        text = if (isArabic) "المتبقي: ${state.countdownText}" else "In ${state.countdownText}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                      )
                    } else if (isQueuedInWorkManager) {
                      Text(
                        text = if (isArabic) "تنبيه الأذان مجدول ✓" else "Adhan Alert Queued ✓",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                      )
                    }
                  }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    text = MamoTimeZoneHelper.formatDisplayTime(row.time, use12Hour = state.use12HourTime, isArabic = isArabic),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldDeep
                  )
                  if (row.key != null) {
                    val isPrayerEnabled = state.adhanEnabled && row.key in state.enabledPrayerKeys
                    IconButton(
                      onClick = { onToggleSinglePrayerAlert(row.key) },
                      modifier = Modifier.size(48.dp).testTag("prayer_alert_toggle_${row.key}")
                    ) {
                      Icon(
                        imageVector = if (isPrayerEnabled) {
                          Icons.Filled.NotificationsActive
                        } else Icons.Filled.NotificationsOff,
                        contentDescription = row.label,
                        tint = if (isPrayerEnabled) {
                          ChampagneGold
                        } else MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                  }
                }
              }
            }
          }
          if (day.isOfflineCalculated) {
            Text(
              text = if (isArabic) "تم الحساب فلكياً محلياً دون إنترنت" else "Calculated offline astronomically",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 4.dp)
            )
          }
        }
      }
    }

    // 4. Reference Image 4: Dual Bottom Selector Cards (طريقة الحساب + المذهب الفقهي للعصر)
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        // Calculation Method Card
        Box(modifier = Modifier.weight(1f)) {
          Card(
            onClick = { methodMenuOpen = true },
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Surface(
                shape = CircleShape,
                color = EmeraldDeep,
                modifier = Modifier.size(34.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = null,
                    tint = ChampagneGoldBright,
                    modifier = Modifier.size(18.dp)
                  )
                }
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (isArabic) "طريقة الحساب" else "Method",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = EmeraldDeep
                )
                Text(
                  text = PrayerRepository.calculationMethodName(state.calculationMethod),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }
          DropdownMenu(expanded = methodMenuOpen, onDismissRequest = { methodMenuOpen = false }) {
            PrayerRepository.CALCULATION_METHODS.forEach { (id, label) ->
              DropdownMenuItem(
                text = { Text(label) },
                onClick = {
                  methodMenuOpen = false
                  onSelectMethod(id)
                }
              )
            }
          }
        }

        // Asr Madhhab Card
        Box(modifier = Modifier.weight(1f)) {
          Card(
            onClick = { asrMenuOpen = true },
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Surface(
                shape = CircleShape,
                color = Color(0xFFE7F2EB),
                modifier = Modifier.size(34.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Filled.MenuBook,
                    contentDescription = null,
                    tint = EmeraldDeep,
                    modifier = Modifier.size(18.dp)
                  )
                }
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (isArabic) "المذهب الفقهي للعصر" else "Asr School",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = EmeraldDeep
                )
                Text(
                  text = if (state.asrSchool == 1) {
                    if (isArabic) "الحنفي" else "Hanafi"
                  } else {
                    if (isArabic) "الجمهور (الشافعي)" else "Standard"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }
          DropdownMenu(expanded = asrMenuOpen, onDismissRequest = { asrMenuOpen = false }) {
            DropdownMenuItem(
              text = { Text(if (isArabic) "الجمهور (الشافعي والمالكي والحنبلي)" else "Standard") },
              onClick = {
                asrMenuOpen = false
                onSelectAsrSchool(0)
              }
            )
            DropdownMenuItem(
              text = { Text(if (isArabic) "الحنفي" else "Hanafi") },
              onClick = {
                asrMenuOpen = false
                onSelectAsrSchool(1)
              }
            )
          }
        }
      }
    }

    // 5. Adhan Sound, Pre-Prayer Reminder & Master Notification Settings (Preserved Full Logic)
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.25f)),
        modifier = Modifier.padding(horizontal = 14.dp)
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(if (isArabic) "تنبيهات الأذان" else "Adhan Alerts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                  text = if (isArabic) "جدولة إشعارات الصلوات الخمس والتنبيه المسبق" else "Daily prayer & pre-prayer reminders",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
            Switch(
              checked = state.adhanEnabled,
              onCheckedChange = { wantEnable ->
                if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  val granted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS
                  ) == PackageManager.PERMISSION_GRANTED
                  if (granted) onToggleAdhan(true)
                  else notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                  onToggleAdhan(wantEnable)
                }
              },
              modifier = Modifier.testTag("adhan_notifications_switch")
            )
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

          Text(
            text = if (isArabic) "صوت الأذان المختار" else "Adhan Sound",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
          )
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AdhanSoundOption.entries.forEach { option ->
              val isCached = AdhanAudioPlayer.isAdhanCachedLocally(context, option.id)
              val suffix = if (isCached && option.fallbackAudioUrls.isNotEmpty()) {
                if (isArabic) " • جاهز بدون إنترنت ✓" else " • Offline Ready ✓"
              } else ""
              FilterChip(
                selected = state.selectedAdhanSound == option,
                onClick = { onSelectAdhanSound(option) },
                label = { Text((if (isArabic) option.labelAr else option.labelEn) + suffix) },
                modifier = Modifier.testTag("adhan_sound_option_${option.id}")
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedButton(
              onClick = onTogglePreviewAdhan,
              modifier = Modifier.weight(1f).testTag("adhan_preview_button")
            ) {
              Icon(
                imageVector = if (state.isPreviewingAdhan) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                if (state.isPreviewingAdhan) {
                  if (isArabic) "إيقاف الأذان" else "Stop Adhan"
                } else {
                  if (isArabic) "استماع وتجربة الأذان" else "Listen & Test Adhan"
                }
              )
            }
            OutlinedButton(
              onClick = onCacheAdhansOffline,
              enabled = !state.isCachingAdhans,
              modifier = Modifier.weight(1f).testTag("cache_adhans_offline_button")
            ) {
              Text(
                if (state.isCachingAdhans) {
                  if (isArabic) "جاري الحفظ..." else "Caching..."
                } else {
                  if (isArabic) "حفظ بدون إنترنت" else "Save Offline"
                }
              )
            }
          }

          if (!state.adhanStatusMessage.isNullOrBlank()) {
            Text(
              text = state.adhanStatusMessage,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (isArabic) "تضخيم الصوت العالي (للأذان والتلاوة)" else "Loud Audio Boost",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
              )
              Text(
                text = if (isArabic) "رفع مستوى الصوت والوضوح تلقائياً عند التشغيل" else "Automatically boost loudness & volume",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Switch(
              checked = state.highVolumeBoostEnabled,
              onCheckedChange = { onToggleHighVolumeBoost(it, state.audioBoostGainMb) },
              modifier = Modifier.testTag("adhan_loud_boost_switch")
            )
          }

          if (state.highVolumeBoostEnabled) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(
                1000 to (if (isArabic) "مرتفع (+10dB)" else "High +10dB"),
                1400 to (if (isArabic) "عالي جداً (+14dB)" else "Very Loud +14dB"),
                1800 to (if (isArabic) "أقصى (+18dB)" else "Max +18dB")
              ).forEach { (gain, label) ->
                FilterChip(
                  selected = state.audioBoostGainMb == gain,
                  onClick = { onToggleHighVolumeBoost(true, gain) },
                  label = { Text(label) }
                )
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

          Text(
            text = if (isArabic) "تنبيه قبل موعد الصلاة بـ:" else "Pre-prayer reminder:",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0, 5, 10, 15, 30).forEach { mins ->
              FilterChip(
                selected = state.prePrayerReminderMinutes == mins,
                onClick = { onSelectPrePrayerMinutes(mins) },
                label = {
                  Text(
                    if (mins == 0) (if (isArabic) "إيقاف" else "Off")
                    else (if (isArabic) "$mins د" else "${mins}m")
                  )
                },
                modifier = Modifier.testTag("pre_prayer_mins_$mins")
              )
            }
          }
        }
      }
    }

    // 6. WorkManager Location-Based Status, Reschedule & Quick Test Card
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.25f)),
        modifier = Modifier.padding(horizontal = 14.dp)
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = if (isArabic) {
              "نظام إشعارات WorkManager حسب الموقع (${state.cityLabel})"
            } else {
              "Location-Based WorkManager Alerts (${state.cityLabel})"
            },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
          Text(
            text = if (isArabic) {
              val locMode = if (state.followDeviceGps) "تتبع GPS التلقائي" else "توقيت ${state.cityLabel}"
              val slotsText = state.scheduled48hSlotsCount.coerceAtLeast(state.scheduledWorkCount)
              "مجدول لـ 48 ساعة: $slotsText موعد أذان (${state.scheduledWorkCount}/5 صلوات) • تفعيل دائم بالخلفية • تنبيهات مسبقة: ${state.preReminderWorkCount} • المصدر: $locMode"
            } else {
              val slotsText = state.scheduled48hSlotsCount.coerceAtLeast(state.scheduledWorkCount)
              "48h Scheduled: $slotsText Adhan triggers (${state.scheduledWorkCount}/5 prayers) • Always-On • Pre-alerts: ${state.preReminderWorkCount}"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("workmanager_prayer_status_text")
          )

          OutlinedButton(
            onClick = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                  context, Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) onRescheduleWorkManagerAlerts()
                else notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              } else {
                onRescheduleWorkManagerAlerts()
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("reschedule_workmanager_alerts_button")
          ) {
            Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              if (isArabic) "إعادة جدولة تنبيهات الصلوات الخمس لموقعي" else "Reschedule 5 Prayer Alerts for Location"
            )
          }

          Button(
            onClick = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                  context, Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) onTestPrayerNotification()
                else testNotificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              } else {
                onTestPrayerNotification()
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("test_prayer_notification_button")
          ) {
            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              if (isArabic) "تجربة إشعار وتنبيه الأذان الآن" else "Test Prayer Notification & Adhan"
            )
          }

          if (!state.notificationStatusMessage.isNullOrBlank()) {
            Text(
              text = state.notificationStatusMessage,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary
            )
          }

          val hasExactAlarmPerm = PrayerNotificationScheduler.canScheduleExactAlarms(context)
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !hasExactAlarmPerm) {
            OutlinedButton(
              onClick = {
                val alarmSettingsIntent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                  data = Uri.parse("package:${context.packageName}")
                }
                runCatching { context.startActivity(alarmSettingsIntent) }
              },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("prayer_exact_alarm_permission_button")
            ) {
              Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                if (isArabic) {
                  "تفعيل منبه الأذان الدقيق خارج التطبيق"
                } else {
                  "Enable Exact Background Adhan Alarms"
                }
              )
            }
          } else {
            Text(
              text = if (isArabic) {
                "✓ منبه الأذان التلقائي والتنبيه قبل الصلاة مفعّلان خارج التطبيق"
              } else {
                "✓ Automatic Adhan & pre-prayer alarms active in background"
              },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.testTag("prayer_exact_alarm_active_text")
            )
          }
        }
      }
    }

    // 7. Live Qibla Compass
    item {
      val needleRotation = (state.qiblaBearingDegrees.toFloat() - state.deviceAzimuthDegrees + 360f) % 360f
      val isAligned = needleRotation < 8f || needleRotation > 352f
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.25f)),
        modifier = Modifier.padding(horizontal = 14.dp)
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(
            text = if (isArabic) "بوصلة اتجاه القبلة الحية" else "Live Qibla Compass",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = if (isArabic) {
              "زاوية القبلة: ${state.qiblaBearingDegrees.toInt()}° • ${if (isAligned) "أنت متجه نحو القبلة ✓" else "حرّك الهاتف للمحاذاة"}"
            } else {
              "Bearing: ${state.qiblaBearingDegrees.toInt()}°"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = if (isAligned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
          )
          Spacer(modifier = Modifier.height(16.dp))
          Box(
            modifier = Modifier.size(210.dp),
            contentAlignment = Alignment.Center
          ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val c = Offset(size.width / 2f, size.height / 2f)
              val r = size.minDimension * 0.45f
              drawCircle(color = EmeraldDeep.copy(alpha = 0.08f), radius = r, center = c)
              drawCircle(color = ChampagneGold, radius = r, center = c, style = Stroke(width = 6f))
              rotate(needleRotation, pivot = c) {
                val arrow = Path().apply {
                  moveTo(c.x, c.y - r * 0.82f)
                  lineTo(c.x - 16f, c.y + 18f)
                  lineTo(c.x, c.y + 4f)
                  lineTo(c.x + 16f, c.y + 18f)
                  close()
                }
                drawPath(arrow, color = if (isAligned) EmeraldPrimary else ChampagneGoldBright)
              }
              drawCircle(color = EmeraldPrimary, radius = 12f, center = c)
            }
          }
        }
      }
    }
  }
}
