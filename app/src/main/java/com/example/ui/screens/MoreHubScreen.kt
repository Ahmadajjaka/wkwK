package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.OfflinePreloadState
import com.example.data.model.AdminInviteItem
import com.example.ui.components.InlineVoiceMicButton
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldContainerLight
import com.example.ui.theme.EmeraldPrimary
import com.example.util.AppStrings

@Suppress("UNUSED_PARAMETER")
@Composable
fun MoreHubScreen(
  isArabic: Boolean,
  isVerifiedAdmin: Boolean,
  onNavigateAdhkar: () -> Unit,
  onNavigateHadith: () -> Unit,
  onNavigateAi: () -> Unit,
  onNavigateIslamicContent: () -> Unit,
  onNavigatePro: () -> Unit,
  onNavigateAdmin: () -> Unit,
  onNavigateCounter: () -> Unit = {},
  preloadState: OfflinePreloadState = OfflinePreloadState(),
  autoPreloadEnabled: Boolean = true,
  onToggleAutoPreload: (Boolean) -> Unit = {},
  onStartFullPreload: () -> Unit = {},
  pendingAdminInvite: AdminInviteItem? = null,
  isClaimingAdmin: Boolean = false,
  adminClaimError: String? = null,
  onClaimAdminInvite: (String) -> Unit = {},
  onVoiceMicClick: () -> Unit = {},
  isVoiceListeningHere: Boolean = false,
  onNavigateSettings: () -> Unit = {},
  onNavigateSunnah: () -> Unit = {},
  onNavigatePrayers: () -> Unit = {},
  onNavigateAchievements: () -> Unit = {},
  onNavigateDeceasedDua: () -> Unit = {},
  onShareApkReward: () -> Unit = {},
  onNavigateAudio: () -> Unit = {}
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = AppStrings.navMore(isArabic),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
          Text(
            text = "${AppStrings.appBrand(isArabic)} • ${AppStrings.managerCredit(isArabic)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        InlineVoiceMicButton(
          tagSuffix = "more",
          isListeningHere = isVoiceListeningHere,
          onClick = onVoiceMicClick,
          contentDescriptionText = if (isArabic) "المساعد الصوتي الذكي" else "Voice Assistant"
        )
      }
      Spacer(modifier = Modifier.height(4.dp))
    }

    item {
      MoreTile(
        title = AppStrings.deceasedDuaTitle(isArabic),
        subtitle = if (isArabic) {
          "صدقة جارية عن روح الحجة نفّوس يوسف شيخو النبهان • أدعية ومشاركة"
        } else {
          "Sadaqah Jariyah prayers for Al-Hajjah Nafous Yousef Sheikho Al-Nabhan"
        },
        icon = Icons.Filled.Favorite,
        onClick = onNavigateDeceasedDua,
        modifier = Modifier.testTag("more_deceased_dua_tile")
      )
    }

    item {
      MoreTile(
        title = AppStrings.shareRewardTitle(isArabic),
        subtitle = if (isArabic) {
          "مشاركة ملف التطبيق (APK) لنشر الخير والدعاء للمرحومة ولك"
        } else {
          "Share APK file to spread goodness and reward"
        },
        icon = Icons.Filled.VolunteerActivism,
        onClick = onShareApkReward,
        modifier = Modifier.testTag("more_share_reward_tile")
      )
    }

    item {
      MoreTile(
        title = if (isArabic) "لوحة الإنجازات والذكاء الاصطناعي المحلي" else "Achievements & Local AI Coach",
        subtitle = if (isArabic) "تقييم الالتزام الديني الأسبوعي، الأوسمة، واقتراحات زيادة العبادة" else "Weekly worship score, badges & offline AI suggestions",
        icon = Icons.Filled.EmojiEvents,
        onClick = onNavigateAchievements,
        modifier = Modifier.testTag("more_achievements_tile")
      )
    }

    item {
      MoreTile(
        title = if (isArabic) "تلاوات القرآن الكريم والاستماع" else "Quran Audio Library",
        subtitle = if (isArabic) "الاستماع لقراء العالم الإسلامي وتحميل السور بدون إنترنت" else "Stream & download Surah recitations offline",
        icon = Icons.Filled.GraphicEq,
        onClick = onNavigateAudio,
        modifier = Modifier.testTag("more_audio_library_tile")
      )
    }

    item {
      MoreTile(
        title = if (isArabic) "مواقيت الصلاة واتجاه القبلة" else "Prayer Times & Qibla Compass",
        subtitle = if (isArabic) "أوقات الصلاة الخمسة، بوصلة القبلة، وضبط الأذان التلقائي" else "5 daily prayers, Qibla direction & Adhan alerts",
        icon = Icons.Filled.Explore,
        onClick = onNavigatePrayers,
        modifier = Modifier.testTag("more_prayers_qibla_tile")
      )
    }

    item {
      MoreTile(
        title = AppStrings.islamicContent(isArabic),
        subtitle = if (isArabic) "قصص الأنبياء، السيرة، السنة، أسماء الله الحسنى، الرقية، التقويم الهجري" else "Prophets, Seerah, Sunnah, 99 Names, Ruqyah, Hijri",
        icon = Icons.Filled.Mosque,
        onClick = onNavigateIslamicContent
      )
    }

    item {
      MoreTile(
        title = if (isArabic) "السنة النبوية الشاملة" else "Prophetic Sunnah",
        subtitle = if (isArabic) "السنن اليومية، السنن الرواتب (12 ركعة)، والأخلاق النبوية بالأسانيد" else "Daily Sunan, 12-Rakah Rawatib & Prophetic Ethics",
        icon = Icons.Filled.AutoAwesome,
        onClick = onNavigateSunnah,
        modifier = Modifier.testTag("more_sunnah_tile")
      )
    }

    item {
      MoreTile(
        title = AppStrings.hadithLibrary(isArabic),
        subtitle = if (isArabic) "البخاري ومسلم والسنن الأربعة مع التخريج والدرجة" else "Bukhari, Muslim & Sunan with grading",
        icon = Icons.AutoMirrored.Filled.MenuBook,
        onClick = onNavigateHadith
      )
    }

    item {
      MoreTile(
        title = if (isArabic) "العدّادة الإلكترونية الحقيقية 3D" else "Real 3D Electronic Counter",
        subtitle = if (isArabic) "واجهة عدّادة مستقلة باهتزاز حقيقي وألوان متعددة" else "Dedicated vibrating digital counter",
        icon = Icons.Filled.TouchApp,
        onClick = onNavigateCounter
      )
    }

    item {
      MoreTile(
        title = AppStrings.adhkarTasbeeh(isArabic),
        subtitle = if (isArabic) "أذكار الصباح والمساء والنوم وبعد الصلاة + السبحة" else "Morning, evening, prayer Adhkar & Tasbeeh",
        icon = Icons.Filled.Favorite,
        onClick = onNavigateAdhkar
      )
    }

    item {
      MoreTile(
        title = if (isArabic) "المساعد الصوتي الذكي المحلي (بدون إنترنت)" else "Offline AI Voice Assistant",
        subtitle = if (isArabic) "تحدث بالعربية لتنفيذ الأوامر والبحث دون إنترنت" else "Speak Arabic offline to navigate & search",
        icon = Icons.Filled.Mic,
        onClick = onVoiceMicClick,
        modifier = Modifier.testTag("more_voice_assistant_tile")
      )
    }

    item {
      MoreTile(
        title = AppStrings.mamoAiTitle(isArabic),
        subtitle = if (isArabic) "مساعد إسلامي ذكي موثق بالمصادر الشرعية" else "Source-cited Islamic AI assistant",
        icon = Icons.Filled.AutoAwesome,
        onClick = onNavigateAi
      )
    }

    item {
      MoreTile(
        title = if (isArabic) "الإعدادات وتفضيلات الأذان" else "Settings & Adhan Controls",
        subtitle = if (isArabic) "المظهر، توقيت 12 ساعة، قاعدة البيانات وحالة وضع الضيف" else "Themes, 12h clock, DB preload & guest account",
        icon = Icons.Filled.Settings,
        onClick = onNavigateSettings,
        modifier = Modifier.testTag("more_settings_tile")
      )
    }

    item {
      MoreTile(
        title = AppStrings.mamoPro(isArabic),
        subtitle = if (isArabic) "تفعيل رموز PRO واستعادة الاشتراك" else "Activate PRO codes & restore entitlement",
        icon = Icons.Filled.WorkspacePremium,
        onClick = onNavigatePro
      )
    }

    if (!isVerifiedAdmin && pendingAdminInvite != null) {
      item {
        AdminInviteClaimCard(
          isArabic = isArabic,
          invite = pendingAdminInvite,
          isBusy = isClaimingAdmin,
          errorMessage = adminClaimError,
          onSubmitKey = onClaimAdminInvite
        )
      }
    }

    if (isVerifiedAdmin) {
      item {
        MoreTile(
          title = AppStrings.adminDashboard(isArabic),
          subtitle = if (isArabic) "لوحة إدارة التطبيق الشاملة (البرو، المشرفون، الإشعارات)" else "Server-verified Comprehensive Admin Console",
          icon = Icons.Filled.AdminPanelSettings,
          onClick = onNavigateAdmin
        )
      }
    }

    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 6.dp, bottom = 76.dp),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = "${AppStrings.appBrand(isArabic)} • ${AppStrings.managerCredit(isArabic)}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}

@Composable
private fun MoreTile(
  title: String,
  subtitle: String,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier.fillMaxWidth().clickable { onClick() },
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.32f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = EmeraldContainerLight,
        modifier = Modifier.size(40.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = EmeraldPrimary,
            modifier = Modifier.size(22.dp)
          )
        }
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = ChampagneGold
      )
    }
  }
}
