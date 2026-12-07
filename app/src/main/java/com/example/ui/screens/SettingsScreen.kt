package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.LocalAppSettings
import com.example.data.local.OfflinePreloadState
import com.example.data.model.UserProfile
import com.example.ui.components.OfflineDatabasePreloadCard
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldContainerLight
import com.example.ui.theme.MamoAppThemeStyle
import com.example.ui.theme.MamoThemeExtras
import com.example.ui.theme.WarmIvoryBackground

@Composable
fun SettingsScreen(
  isArabic: Boolean,
  isDarkTheme: Boolean,
  isGuestMode: Boolean,
  userProfile: UserProfile?,
  localSettings: LocalAppSettings,
  selectedThemeStyle: MamoAppThemeStyle,
  preloadState: OfflinePreloadState,
  onBack: () -> Unit,
  onToggleDarkTheme: (Boolean) -> Unit,
  onSelectThemeStyle: (MamoAppThemeStyle) -> Unit,
  onToggleLanguage: () -> Unit,
  onToggle12HourTime: (Boolean) -> Unit,
  onToggleDailyReminder: (Boolean) -> Unit,
  onToggleAutoPreload: (Boolean) -> Unit,
  onStartFullPreload: () -> Unit,
  onDeleteDatabaseAndReset: () -> Unit,
  onNavigatePro: () -> Unit,
  onSignOut: () -> Unit,
  onUpdateOfflineReminder: (String, Boolean) -> Unit = { _, _ -> },
  onTestSpiritualReminder: () -> Unit = {}
) {
  val extras = MamoThemeExtras.colors
  var showDeleteConfirmDialog by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // Header (Sakina style: Centered title + back button)
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.size(48.dp).testTag("settings_back_button")
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = if (isArabic) "رجوع" else "Back",
            tint = MaterialTheme.colorScheme.primary
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isArabic) "الإعدادات" else "Settings",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = if (isArabic) "التنبيهات، المظهر، التوقيت والتخزين المحلي" else "Alerts, theme, clock & offline storage",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Icon(
          imageVector = Icons.Filled.Settings,
          contentDescription = null,
          tint = extras.goldAccent,
          modifier = Modifier.size(22.dp)
        )
      }
    }

    // Guest / Profile Summary Card matching Sakina Mockup 5
    item {
      val displayTitle = userProfile?.displayName?.takeIf { it.isNotBlank() }
        ?: if (isArabic) "زائر" else "Guest"
      val initialChar = displayTitle.firstOrNull()?.toString() ?: "ز"
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("settings_guest_profile_card")
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          Box(
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(Brush.linearGradient(listOf(EmeraldDeep, EmeraldPrimary))),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = initialChar,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = WarmIvoryBackground
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = displayTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary
            )
            Text(
              text = when {
                userProfile?.isPro == true -> "SAKINA PRO ✓"
                isGuestMode -> if (isArabic) "وضع الضيف نشط • كل المزايا متاحة" else "Guest Mode Active"
                else -> userProfile?.email.orEmpty().ifBlank { if (isArabic) "حساب متصل" else "Signed-in Account" }
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          AssistChip(
            onClick = onNavigatePro,
            label = {
              Text(
                when {
                  userProfile?.isPro == true -> "PRO ✓"
                  isGuestMode -> if (isArabic) "وضع الضيف" else "Guest"
                  else -> if (isArabic) "ترقية" else "PRO"
                }
              )
            }
          )
        }
      }
    }

    // Appearance, Language, 12h Time Format & Daily Reminder
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(4.dp)
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Text(
            text = if (isArabic) "المظهر والتوقيت" else "Appearance & Clock",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(Icons.Filled.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(modifier = Modifier.width(10.dp))
              Text(if (isArabic) "الوضع الليلي" else "Dark Theme", style = MaterialTheme.typography.bodyLarge)
            }
            Switch(
              checked = isDarkTheme,
              onCheckedChange = onToggleDarkTheme,
              modifier = Modifier.testTag("settings_dark_theme_switch")
            )
          }

          Text(
            text = if (isArabic) "ثيمات ثلاثية الأبعاد 3D" else "3D App Themes",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .testTag("theme_selector_strip"),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            MamoAppThemeStyle.entries.forEach { style ->
              val selected = style == selectedThemeStyle
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                shadowElevation = if (selected) 8.dp else 2.dp,
                border = BorderStroke(
                  width = if (selected) 2.dp else 1.dp,
                  color = if (selected) extras.goldAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                  .clickable { onSelectThemeStyle(style) }
                  .testTag("theme_option_${style.id}")
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Box(
                    modifier = Modifier
                      .size(22.dp)
                      .clip(CircleShape)
                      .background(Brush.linearGradient(listOf(style.previewPrimary, style.previewSecondary)))
                      .border(1.5.dp, Color.White.copy(alpha = 0.75f), CircleShape)
                  )
                  Text(
                    text = if (isArabic) style.labelAr else style.labelEn,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                  )
                }
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(Icons.Filled.AccessTime, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = if (isArabic) "عرض الوقت بنظام 12 ساعة (ص / م)" else "12-Hour Clock (AM / PM)",
                  style = MaterialTheme.typography.bodyLarge
                )
                Text(
                  text = if (isArabic) "ينطبق على مواقيت الصلاة وساعة المدينة" else "Applies to prayer times & city clock",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
            Switch(
              checked = localSettings.use12HourTime,
              onCheckedChange = onToggle12HourTime,
              modifier = Modifier.testTag("settings_time_12h_switch")
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = if (isArabic) "تذكير الورد القرآني اليومي" else "Daily Quran Reading Reminder",
                style = MaterialTheme.typography.bodyLarge
              )
            }
            Switch(
              checked = localSettings.dailyReminderEnabled,
              onCheckedChange = onToggleDailyReminder,
              modifier = Modifier.testTag("settings_daily_reminder_switch")
            )
          }

          OutlinedButton(
            onClick = onToggleLanguage,
            modifier = Modifier.fillMaxWidth().testTag("settings_language_button")
          ) {
            Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (isArabic) "تغيير اللغة إلى English" else "Switch Language to العربية")
          }
        }
      }
    }

    // Offline Spiritual & Quranic Reminders Card (Works outside app without internet)
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.4f)),
        elevation = CardDefaults.cardElevation(3.dp),
        modifier = Modifier.fillMaxWidth().testTag("settings_offline_reminders_card")
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Text(
            text = if (isArabic) "التذكيرات الدينية بدون إنترنت (أحمد نوار المامو)" else "Offline Spiritual Reminders",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
          Text(
            text = if (isArabic) {
              "تعمل خارج التطبيق وبدون إنترنت، والضغط على «موافق» في الإشعار يفتح السورة أو الذكر مباشرة."
            } else {
              "Works offline outside the app; tapping Agree in any notification opens the target Surah or Adhkar directly."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          SettingsReminderToggleRow(
            label = if (isArabic) "أصبحنا وأصبح الملك لله + أذكار الصباح" else "Morning Adhkar & Salawat",
            checked = localSettings.morningAdhkarReminderEnabled,
            tag = "settings_rem_morning",
            onCheckedChange = { onUpdateOfflineReminder("morning", it) }
          )
          SettingsReminderToggleRow(
            label = if (isArabic) "عطر فمك بالصلاة على النبي محمد ﷺ (دورياً)" else "Periodic Salawat Reminder",
            checked = localSettings.salawatPeriodicReminderEnabled,
            tag = "settings_rem_salawat",
            onCheckedChange = { onUpdateOfflineReminder("salawat", it) }
          )
          SettingsReminderToggleRow(
            label = if (isArabic) "تذكير آية الكرسي يومياً" else "Daily Ayah Al-Kursi Reminder",
            checked = localSettings.dailyAyahKursiReminderEnabled,
            tag = "settings_rem_kursi",
            onCheckedChange = { onUpdateOfflineReminder("kursi", it) }
          )
          SettingsReminderToggleRow(
            label = if (isArabic) "سورة الملك ليلاً وأذكار المساء" else "Nightly Surah Al-Mulk & Evening Adhkar",
            checked = localSettings.eveningAndMulkReminderEnabled,
            tag = "settings_rem_mulk_evening",
            onCheckedChange = { onUpdateOfflineReminder("evening_mulk", it) }
          )
          SettingsReminderToggleRow(
            label = if (isArabic) "سورة الكهف كل يوم جمعة" else "Friday Surah Al-Kahf Reminder",
            checked = localSettings.fridayKahfReminderEnabled,
            tag = "settings_rem_kahf",
            onCheckedChange = { onUpdateOfflineReminder("kahf", it) }
          )
          SettingsReminderToggleRow(
            label = if (isArabic) "تنبيه الأيام المباركة (رجب، عرفة، ليلة القدر...)" else "Blessed Hijri Days Alerts",
            checked = localSettings.blessedDaysReminderEnabled,
            tag = "settings_rem_blessed",
            onCheckedChange = { onUpdateOfflineReminder("blessed", it) }
          )
          OutlinedButton(
            onClick = onTestSpiritualReminder,
            shape = RoundedCornerShape(50),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("settings_test_spiritual_reminder_button")
          ) {
            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (isArabic) "إرسال إشعار تجريبي مع زر «موافق»" else "Send Test Notification with Agree Action")
          }
        }
      }
    }

    // Room Offline Preload Center (Moved here from HomeScreen)
    item {
      OfflineDatabasePreloadCard(
        isArabic = isArabic,
        preloadState = preloadState,
        autoPreloadEnabled = localSettings.autoPreloadOfflineDatabases,
        onToggleAutoPreload = onToggleAutoPreload,
        onStartFullPreload = onStartFullPreload
      )
    }

    // Delete Database & Full Reset Card
    item {
      Card(
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(20.dp)
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Text(
            text = if (isArabic) "حذف قاعدة البيانات وإعادة الضبط" else "Delete Database & Reset App",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.error
          )
          Text(
            text = if (isArabic) {
              "عند حذف قاعدة البيانات يتم مسح البيانات المحلية المحفوظة (القرآن، الأذكار، الحديث، الصوتيات المحملة) وإعادة ضبط الإعدادات والواجهات الرئيسية إلى الوضع الافتراضي."
            } else {
              "Deleting the local database erases cached Room tables and downloaded media, and resets all app settings & main views to factory defaults."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
          )
          Button(
            onClick = { showDeleteConfirmDialog = true },
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError
            ),
            modifier = Modifier.fillMaxWidth().testTag("settings_delete_database_button")
          ) {
            Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (isArabic) "حذف قاعدة البيانات" else "Delete Database")
          }
        }
      }
    }

    // Create Account / Save Preferences Soft-Sage Card + Sign-in / Sign-out CTA
    item {
      Card(
        colors = CardDefaults.cardColors(
          containerColor = if (isDarkTheme) MaterialTheme.colorScheme.surfaceVariant else EmeraldContainerLight
        ),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f)),
        modifier = Modifier
          .fillMaxWidth()
          .clickable { onSignOut() }
          .testTag("settings_sign_out_button")
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Surface(
            shape = CircleShape,
            color = EmeraldPrimary.copy(alpha = 0.14f),
            modifier = Modifier.size(44.dp)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.PersonOutline,
                contentDescription = null,
                tint = EmeraldPrimary
              )
            }
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (isGuestMode) {
                if (isArabic) "أنشئ حساباً لحفظ تفضيلاتك" else "Create an account to save preferences"
              } else {
                if (isArabic) "تسجيل الخروج" else "Sign Out"
              },
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary
            )
            Text(
              text = if (isGuestMode) {
                if (isArabic) "احفظ تقدمك، وراجع تفضيلاتك في أي وقت" else "Sync your progress and settings across devices"
              } else {
                if (isArabic) "العودة إلى شاشة الدخول أو وضع الضيف" else "Return to login or guest mode"
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
          )
        }
      }
      Spacer(modifier = Modifier.height(72.dp))
    }
  }

  if (showDeleteConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirmDialog = false },
      icon = {
        Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error)
      },
      title = {
        Text(if (isArabic) "تأكيد حذف قاعدة البيانات" else "Confirm Database Deletion")
      },
      text = {
        Text(
          if (isArabic) {
            "سيتم حذف جميع الجداول المحلية والملفات المحمّلة، وإعادة ضبط جميع الإعدادات والواجهات الرئيسية للوضع الافتراضي مع بقاء منبه الأذان مفعّلاً. هل تريد المتابعة؟"
          } else {
            "This will erase local databases and cached files, and reset settings and main screens to defaults while keeping background Adhan active. Continue?"
          }
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showDeleteConfirmDialog = false
            onDeleteDatabaseAndReset()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("confirm_delete_database_button")
        ) {
          Text(if (isArabic) "نعم، احذف وأعد الضبط" else "Delete & Reset")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showDeleteConfirmDialog = false },
          modifier = Modifier.testTag("cancel_delete_database_button")
        ) {
          Text(if (isArabic) "إلغاء" else "Cancel")
        }
      }
    )
  }
}

@Composable
private fun SettingsReminderToggleRow(
  label: String,
  checked: Boolean,
  tag: String,
  onCheckedChange: (Boolean) -> Unit
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      modifier = Modifier.weight(1f).padding(end = 8.dp)
    )
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(tag)
    )
  }
}
