package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.AdhanSoundOption
import com.example.data.repository.PrayerRepository
import com.example.ui.components.InlineVoiceMicButton
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.viewmodel.CityPreset
import com.example.ui.viewmodel.PrayerQiblaUiState
import com.example.util.AdhanAudioPlayer
import com.example.util.MamoTimeZoneHelper
import com.example.util.PrayerNotificationScheduler

private data class PrayerRowSpec(
  val key: String?,
  val label: String,
  val time: String,
  val isNext: Boolean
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
  isVoiceListeningHere: Boolean = false
) {
  val context = LocalContext.current
  var cityMenuOpen by remember { mutableStateOf(false) }
  var methodMenuOpen by remember { mutableStateOf(false) }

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
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isArabic) "مواقيت الصلاة والقبلة" else "Prayer Times & Qibla",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
          )
          Text(
            text = state.prayerTimes?.hijriDateAr ?: "",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary
          )
        }
        InlineVoiceMicButton(
          tagSuffix = "prayer",
          isListeningHere = isVoiceListeningHere,
          onClick = onVoiceMicClick,
          contentDescriptionText = if (isArabic) "أمر صوتي لمواقيت الصلاة" else "Prayer Voice Command"
        )
      }
    }

    // Location & Method Controls
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(modifier = Modifier.width(6.dp))
              Column {
                Text(state.cityLabel, style = MaterialTheme.typography.titleMedium)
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
                modifier = Modifier.testTag("prayer_gps_button")
              ) {
                Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("GPS")
              }
              Box {
                OutlinedButton(
                  onClick = { cityMenuOpen = true },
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
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = state.cityLabel.contains("حلب") && state.timeZoneId == MamoTimeZoneHelper.SYRIA_TIMEZONE_ID,
              onClick = onSelectSyriaAleppoPreset,
              label = { Text(if (isArabic) "حلب - سوريا (UTC+3)" else "Aleppo, Syria") },
              modifier = Modifier.testTag("syria_aleppo_quick_button")
            )
            FilterChip(
              selected = state.cityLabel.contains("دمشق") && state.timeZoneId == MamoTimeZoneHelper.SYRIA_TIMEZONE_ID,
              onClick = onSelectSyriaPreset,
              label = { Text(if (isArabic) "دمشق - سوريا (UTC+3)" else "Damascus, Syria") },
              modifier = Modifier.testTag("syria_damascus_quick_button")
            )
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = state.use12HourTime,
              onClick = { onToggle12HourFormat(true) },
              label = { Text(if (isArabic) "توقيت 12 ساعة (ص/م)" else "12-Hour (AM/PM)") },
              modifier = Modifier.testTag("prayer_12h_format_chip")
            )
            FilterChip(
              selected = !state.use12HourTime,
              onClick = { onToggle12HourFormat(false) },
              label = { Text(if (isArabic) "توقيت 24 ساعة" else "24-Hour") },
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

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = PrayerRepository.calculationMethodName(state.calculationMethod),
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.weight(1f)
            )
            Box {
              OutlinedButton(onClick = { methodMenuOpen = true }) {
                Text(if (isArabic) "طريقة الحساب" else "Method")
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
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = state.asrSchool == 0,
              onClick = { onSelectAsrSchool(0) },
              label = { Text(if (isArabic) "العصر: الجمهور" else "Asr: Standard") }
            )
            FilterChip(
              selected = state.asrSchool == 1,
              onClick = { onSelectAsrSchool(1) },
              label = { Text(if (isArabic) "العصر: الحنفي" else "Asr: Hanafi") }
            )
          }
        }
      }
    }

    // 6 Prayer Times Grid with independent per-prayer notification toggle
    item {
      val day = state.prayerTimes
      if (day != null) {
        val entries = listOf(
          PrayerRowSpec("fajr", if (isArabic) "الفجر" else "Fajr", day.fajr, state.nextPrayerNameAr == "الفجر"),
          PrayerRowSpec(null, if (isArabic) "الشروق" else "Sunrise", day.sunrise, state.nextPrayerNameAr == "الشروق"),
          PrayerRowSpec("dhuhr", if (isArabic) "الظهر" else "Dhuhr", day.dhuhr, state.nextPrayerNameAr == "الظهر"),
          PrayerRowSpec("asr", if (isArabic) "العصر" else "Asr", day.asr, state.nextPrayerNameAr == "العصر"),
          PrayerRowSpec("maghrib", if (isArabic) "المغرب" else "Maghrib", day.maghrib, state.nextPrayerNameAr == "المغرب"),
          PrayerRowSpec("isha", if (isArabic) "العشاء" else "Isha", day.isha, state.nextPrayerNameAr == "العشاء")
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          entries.forEach { row ->
            Card(
              colors = CardDefaults.cardColors(
                containerColor = if (row.isNext) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
              ),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(row.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  val isQueuedInWorkManager = row.key != null && row.key in state.scheduledPrayerKeys
                  if (row.isNext) {
                    Text(
                      text = if (isArabic) "المتبقي: ${state.countdownText}" else "In ${state.countdownText}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.secondary
                    )
                  } else if (isQueuedInWorkManager) {
                    Text(
                      text = if (isArabic) "تنبيه WorkManager مجدول ✓" else "WorkManager Alert Queued ✓",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary
                    )
                  }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    text = MamoTimeZoneHelper.formatDisplayTime(row.time, use12Hour = state.use12HourTime, isArabic = isArabic),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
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
                          MaterialTheme.colorScheme.secondary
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
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }

    // Adhan Sound, Pre-Prayer Reminder & Master Notification Settings
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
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
                Text(if (isArabic) "تنبيهات الأذان" else "Adhan Alerts", style = MaterialTheme.typography.titleMedium)
                Text(
                  text = if (isArabic) "جدولة إشعارات الصلوات الخمس والتنبيه المسبق" else "Daily prayer & pre-prayer reminders",
                  style = MaterialTheme.typography.bodyMedium,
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

    // WorkManager Location-Based Status, Reschedule & Quick Test Card
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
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

    // Live Qibla Compass
    item {
      val needleRotation = (state.qiblaBearingDegrees.toFloat() - state.deviceAzimuthDegrees + 360f) % 360f
      val isAligned = needleRotation < 8f || needleRotation > 352f
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(
            text = if (isArabic) "بوصلة اتجاه القبلة الحية" else "Live Qibla Compass",
            style = MaterialTheme.typography.titleLarge,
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
            modifier = Modifier.size(220.dp),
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
      Spacer(modifier = Modifier.height(76.dp))
    }
  }
}
