package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.local.LocalAppSettings
import com.example.data.local.OfflinePreloadState
import com.example.data.model.AdminInviteItem
import com.example.data.model.AnnouncementItem
import com.example.data.model.UserProfile
import com.example.data.repository.DailyInspirationSnapshot
import com.example.ui.components.InlineVoiceMicButton
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MamoAppThemeStyle
import com.example.ui.theme.MamoThemeExtras
import com.example.ui.theme.SakinaMosqueSkylineSilhouette
import com.example.ui.theme.SakinaOctagonMedallion
import com.example.ui.theme.WarmIvoryBackground
import com.example.ui.viewmodel.AudioPlayerUiState
import com.example.ui.viewmodel.PrayerQiblaUiState
import com.example.util.AppStrings
import com.example.util.BlessedDayAlert
import com.example.util.MamoTimeZoneHelper
import com.example.util.MasjidShowcaseResolver
import com.example.util.SadaqahShareHelper
import com.example.util.SakinaDailyDesignerMessages
import com.example.util.SakinaDesignerMessage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Suppress("UNUSED_PARAMETER")
@Composable
fun HomeScreen(
  isArabic: Boolean,
  isDarkTheme: Boolean,
  isGuestMode: Boolean,
  isVerifiedAdmin: Boolean,
  userProfile: UserProfile?,
  localSettings: LocalAppSettings,
  prayerState: PrayerQiblaUiState,
  audioState: AudioPlayerUiState,
  announcements: List<AnnouncementItem>,
  morningAdhkarCount: Int,
  onToggleTheme: () -> Unit,
  onToggleLanguage: () -> Unit,
  onOpenQuranSurah: (Int) -> Unit,
  onOpenMushafPage: (Int) -> Unit,
  onSelectKhatmahDays: (Int) -> Unit = {},
  onCompleteKhatmah: () -> Unit = {},
  onToggleDailyReminder: (Boolean) -> Unit = {},
  onResumeAudio: () -> Unit = {},
  onNavigateAudio: () -> Unit = {},
  onNavigatePrayers: () -> Unit,
  onNavigateAdhkar: () -> Unit = {},
  onNavigateHadith: () -> Unit = {},
  onNavigateAi: () -> Unit = {},
  onNavigateIslamicContent: () -> Unit = {},
  onNavigatePro: () -> Unit = {},
  onNavigateAdmin: () -> Unit = {},
  onSignOut: () -> Unit = {},
  selectedThemeStyle: MamoAppThemeStyle = MamoAppThemeStyle.EMERALD_GOLD_LIGHT,
  onSelectThemeStyle: (MamoAppThemeStyle) -> Unit = {},
  onNavigateCounter: () -> Unit = {},
  preloadState: OfflinePreloadState = OfflinePreloadState(),
  autoPreloadEnabled: Boolean = true,
  onToggleAutoPreload: (Boolean) -> Unit = {},
  onStartFullPreload: () -> Unit = {},
  haramImageState: com.example.util.HaramImageState = com.example.util.HaramImageState(),
  onRefreshHaramImage: () -> Unit = {},
  dailyInspiration: DailyInspirationSnapshot = DailyInspirationSnapshot(),
  onToggleDailyAdviceApplied: (String) -> Unit = {},
  onSyncLargeHadithDatabase: () -> Unit = {},
  pendingAdminInvite: AdminInviteItem? = null,
  isClaimingAdmin: Boolean = false,
  adminClaimError: String? = null,
  onClaimAdminInvite: (String) -> Unit = {},
  onVoiceMicClick: () -> Unit = {},
  isVoiceListeningHere: Boolean = false,
  onNavigateSettings: () -> Unit = {},
  statusBanner: String? = null,
  designerMessage: SakinaDesignerMessage = SakinaDailyDesignerMessages.forDate(
    SakinaDailyDesignerMessages.currentDateKey()
  ),
  autoAdhanConsentAccepted: Boolean = false,
  onOpenAutoAdhanConsent: () -> Unit = {},
  weeklyScore: Int = 0,
  onNavigateAchievements: () -> Unit = {},
  blessedDayAlert: BlessedDayAlert? = null,
  onOpenBlessedDayTarget: (BlessedDayAlert) -> Unit = {},
  onNavigateDeceasedDua: () -> Unit = {}
) {
  val extras = MamoThemeExtras.colors
  val context = LocalContext.current
  val lastSurah = localSettings.lastSurah.coerceAtLeast(userProfile?.lastSurah ?: 1)
  val lastAyah = localSettings.lastAyah.coerceAtLeast(userProfile?.lastAyah ?: 1)
  val lastPage = localSettings.lastPage.coerceIn(1, 604)
  val mosqueVisual = remember(
    prayerState.prayerTimes,
    prayerState.timeZoneId,
    prayerState.cityLabel,
    prayerState.cityCurrentClockText,
    prayerState.nextPrayerNameAr
  ) {
    MasjidShowcaseResolver.resolve(
      prayerTimes = prayerState.prayerTimes,
      timeZoneId = prayerState.timeZoneId,
      cityLabel = prayerState.cityLabel
    )
  }

  val gregorianShort = remember(isArabic, prayerState.timeZoneId) {
    val tz = runCatching { MamoTimeZoneHelper.resolveTimeZone(prayerState.timeZoneId) }
      .getOrElse { java.util.TimeZone.getDefault() }
    val locale = if (isArabic) Locale("ar") else Locale.US
    SimpleDateFormat(if (isArabic) "d MMMM" else "MMM d", locale)
      .apply { timeZone = tz }
      .format(Date())
  }
  val gregorianWeekday = remember(isArabic, prayerState.timeZoneId) {
    val tz = runCatching { MamoTimeZoneHelper.resolveTimeZone(prayerState.timeZoneId) }
      .getOrElse { java.util.TimeZone.getDefault() }
    val locale = if (isArabic) Locale("ar") else Locale.US
    SimpleDateFormat(if (isArabic) "EEEE" else "EEE", locale)
      .apply { timeZone = tz }
      .format(Date())
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentPadding = PaddingValues(bottom = 84.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    // 1. Photorealistic Mosque & Brass Lantern Header + Overlapping 3-Card Row (Reference Image 5)
    item {
      Box(modifier = Modifier.fillMaxWidth()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(172.dp)
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_noor_home_header),
            contentDescription = AppStrings.appBrand(isArabic),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(
                    Color(0xFF042218).copy(alpha = 0.72f),
                    Color(0xFF073225).copy(alpha = 0.56f),
                    Color(0xFF042218).copy(alpha = 0.84f)
                  )
                )
              )
          )

          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                  onClick = onNavigateSettings,
                  modifier = Modifier
                    .size(48.dp)
                    .testTag("home_settings_button")
                ) {
                  Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = if (isArabic) "الإعدادات" else "Settings",
                    tint = ChampagneGoldBright
                  )
                }
                if (isVerifiedAdmin) {
                  IconButton(
                    onClick = onNavigateAdmin,
                    modifier = Modifier
                      .size(48.dp)
                      .testTag("home_admin_icon_button")
                  ) {
                    Icon(
                      imageVector = Icons.Filled.AdminPanelSettings,
                      contentDescription = AppStrings.adminDashboard(isArabic),
                      tint = ChampagneGoldBright
                    )
                  }
                }
              }

              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = AppStrings.appBrand(isArabic),
                  fontFamily = AmiriQuranFont,
                  fontSize = 24.sp,
                  fontWeight = FontWeight.Bold,
                  color = ChampagneGoldBright
                )
                Text(
                  text = AppStrings.appTagline(isArabic),
                  style = MaterialTheme.typography.labelSmall,
                  color = WarmIvoryBackground.copy(alpha = 0.90f)
                )
              }

              Row(verticalAlignment = Alignment.CenterVertically) {
                InlineVoiceMicButton(
                  tagSuffix = "home",
                  isListeningHere = isVoiceListeningHere,
                  onClick = onVoiceMicClick,
                  contentDescriptionText = if (isArabic) "المساعد الصوتي" else "Voice Assistant"
                )
                IconButton(
                  onClick = onOpenAutoAdhanConsent,
                  modifier = Modifier
                    .size(48.dp)
                    .testTag("home_auto_adhan_bell_button")
                ) {
                  Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = if (isArabic) "إذن الأذان التلقائي" else "Auto-Adhan Permission",
                    tint = if (autoAdhanConsentAccepted) ChampagneGoldBright else Color.White
                  )
                }
              }
            }

            Text(
              text = if (isArabic) "السلام عليكم" else "As-Salamu Alaykum",
              fontFamily = AmiriQuranFont,
              fontSize = 22.sp,
              fontWeight = FontWeight.Bold,
              color = WarmIvoryBackground
            )
            Text(
              text = if (isArabic) {
                "اللهم اجعل هذا اليوم مليئاً بالخير والبركة"
              } else {
                "May Allah fill this day with goodness and blessings"
              },
              style = MaterialTheme.typography.labelMedium,
              color = WarmIvoryBackground.copy(alpha = 0.92f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        // Overlapping 3-Card Row: Gregorian | Emerald Arched Next-Prayer Countdown | Hijri
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .align(Alignment.BottomCenter)
            .offset(y = 38.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.Bottom
        ) {
          // Gregorian Date Card
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.38f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier
              .weight(0.95f)
              .height(94.dp)
              .clickable { onNavigateIslamicContent() }
          ) {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 8.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center
            ) {
              Text(
                text = if (isArabic) "التاريخ الميلادي" else "Gregorian",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = gregorianShort,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
              )
              Text(
                text = gregorianWeekday,
                style = MaterialTheme.typography.labelSmall,
                color = extras.goldAccent,
                maxLines = 1
              )
            }
          }

          // Center Emerald Arched Next-Prayer Countdown Card (hero card)
          Card(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
            border = BorderStroke(1.3.dp, ChampagneGold.copy(alpha = 0.78f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier
              .weight(1.45f)
              .height(106.dp)
              .testTag("home_prayer_hero_card")
              .clickable { onNavigatePrayers() }
          ) {
            Box(modifier = Modifier.fillMaxSize()) {
              Crossfade(
                targetState = mosqueVisual,
                animationSpec = tween(durationMillis = 650),
                label = "home_daily_prayer_mosque_crossfade"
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
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      colors = listOf(
                        EmeraldDeep.copy(alpha = 0.88f),
                        EmeraldPrimary.copy(alpha = 0.80f),
                        EmeraldDeep.copy(alpha = 0.92f)
                      )
                    )
                  )
              )
              SakinaMosqueSkylineSilhouette(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(34.dp)
                  .align(Alignment.BottomCenter),
                domeColor = ChampagneGoldBright.copy(alpha = 0.14f),
                mistColor = Color.Transparent
              )

              Column(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = if (isArabic) "الوقت المتبقي للصلاة القادمة" else "Next Prayer Countdown",
                  style = MaterialTheme.typography.labelSmall,
                  fontSize = 10.sp,
                  color = WarmIvoryBackground.copy(alpha = 0.90f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  textAlign = TextAlign.Center
                )
                Text(
                  text = prayerState.countdownText,
                  style = MaterialTheme.typography.titleLarge,
                  fontSize = 21.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = ChampagneGoldBright,
                  maxLines = 1
                )
                Surface(
                  color = Color.Black.copy(alpha = 0.35f),
                  shape = RoundedCornerShape(50),
                  modifier = Modifier.testTag("home_mosque_showcase_badge")
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Mosque,
                      contentDescription = null,
                      tint = ChampagneGoldBright,
                      modifier = Modifier.size(11.dp)
                    )
                    Text(
                      text = "${prayerState.nextPrayerNameAr} • ${prayerState.cityLabel}",
                      style = MaterialTheme.typography.labelSmall,
                      fontSize = 10.sp,
                      color = WarmIvoryBackground,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                }
              }
            }
          }

          // Hijri Date Card
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.38f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier
              .weight(0.95f)
              .height(94.dp)
              .clickable { onNavigateIslamicContent() }
          ) {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 8.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center
            ) {
              Text(
                text = if (isArabic) "التاريخ الهجري" else "Hijri",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = if (isArabic) {
                  prayerState.prayerTimes?.hijriDateAr ?: "١٤٤٧ هـ"
                } else {
                  prayerState.prayerTimes?.hijriDateEn ?: "1447 AH"
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
              )
            }
          }
        }
      }
      Spacer(modifier = Modifier.height(34.dp))
    }

    if (!statusBanner.isNullOrBlank()) {
      item {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.45f)),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .testTag("home_status_banner")
        ) {
          Text(
            text = statusBanner,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(10.dp)
          )
        }
      }
    }

    // 2. Photorealistic 2x3 Category Photo Grid (Reference Image 5: المسبحة / الأذكار / القرآن كريم / القبلة / مواقيت الصلاة / الأدعية)
    item {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          PhotorealisticHomeTile(
            title = if (isArabic) "المسبحة" else "Tasbeeh",
            drawableRes = R.drawable.img_noor_tasbeeh_purple,
            onClick = onNavigateCounter,
            modifier = Modifier.weight(1f).testTag("home_tile_tasbeeh")
          )
          PhotorealisticHomeTile(
            title = if (isArabic) "الأذكار" else "Adhkar",
            drawableRes = R.drawable.img_islamic_hero_banner,
            onClick = onNavigateAdhkar,
            modifier = Modifier.weight(1f).testTag("home_tile_adhkar")
          )
          PhotorealisticHomeTile(
            title = if (isArabic) "القرآن كريم" else "Quran",
            drawableRes = R.drawable.img_noor_quran_card,
            onClick = { onOpenMushafPage(lastPage) },
            modifier = Modifier.weight(1f).testTag("home_tile_quran")
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          PhotorealisticHomeTile(
            title = if (isArabic) "القبلة" else "Qibla",
            drawableRes = R.drawable.img_masjid_al_haram_fallback,
            onClick = onNavigatePrayers,
            modifier = Modifier.weight(1f).testTag("home_tile_qibla")
          )
          PhotorealisticHomeTile(
            title = if (isArabic) "مواقيت الصلاة" else "Prayers",
            drawableRes = R.drawable.img_masjid_maghrib_sunset,
            onClick = onNavigatePrayers,
            modifier = Modifier.weight(1f).testTag("home_tile_prayers")
          )
          PhotorealisticHomeTile(
            title = if (isArabic) "الأدعية" else "Duas",
            drawableRes = R.drawable.img_noor_duas_hands,
            onClick = onNavigateAdhkar,
            modifier = Modifier.weight(1f).testTag("home_tile_duas")
          )
        }
      }
    }

    // 3. Five Daily Prayer Times Compact Strip
    item {
      val day = prayerState.prayerTimes
      val use12h = localSettings.use12HourTime
      val items = listOf(
        Triple("الفجر", day?.fajr ?: "--:--", Icons.Filled.WbTwilight),
        Triple("الظهر", day?.dhuhr ?: "--:--", Icons.Filled.WbSunny),
        Triple("العصر", day?.asr ?: "--:--", Icons.Filled.WbSunny),
        Triple("المغرب", day?.maghrib ?: "--:--", Icons.Filled.WbTwilight),
        Triple("العشاء", day?.isha ?: "--:--", Icons.Filled.Bedtime)
      )
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp)
          .testTag("home_5prayers_strip")
          .clickable { onNavigatePrayers() }
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceEvenly
        ) {
          items.forEach { (nameAr, rawTime, iconVec) ->
            val isNext = prayerState.nextPrayerNameAr == nameAr
            val formatted = if (rawTime.contains(":")) {
              MamoTimeZoneHelper.formatDisplayTime(rawTime, use12Hour = use12h, isArabic = isArabic)
                .replace(" ص", "")
                .replace(" م", "")
            } else rawTime

            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (isNext) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
              border = if (isNext) BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.7f)) else null,
              modifier = Modifier.weight(1f)
            ) {
              Column(
                modifier = Modifier.padding(vertical = 5.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
              ) {
                Icon(
                  imageVector = iconVec,
                  contentDescription = nameAr,
                  tint = if (isNext) MaterialTheme.colorScheme.primary else extras.goldAccent,
                  modifier = Modifier.size(15.dp)
                )
                Text(
                  text = nameAr,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                  color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                  maxLines = 1
                )
                Text(
                  text = formatted,
                  style = MaterialTheme.typography.labelSmall,
                  fontSize = 10.sp,
                  color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1
                )
              }
            }
          }
        }
      }
    }

    // 4. Compact Guest Mode Strip
    if (isGuestMode) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
          border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.55f)),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .testTag("home_guest_mode_card")
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Surface(
              shape = CircleShape,
              color = EmeraldPrimary,
              border = BorderStroke(1.dp, ChampagneGold),
              modifier = Modifier.size(34.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.PersonOutline,
                  contentDescription = if (isArabic) "وضع الضيف" else "Guest Mode",
                  tint = ChampagneGoldBright,
                  modifier = Modifier.size(18.dp)
                )
              }
            }
            Text(
              text = if (isArabic) "وضع الضيف نشط • بدون تسجيل دخول" else "Guest Mode Active",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            FilledTonalButton(
              onClick = onSignOut,
              shape = RoundedCornerShape(50),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              modifier = Modifier.testTag("home_guest_signin_button")
            ) {
              Text(
                text = if (isArabic) "دخول" else "Sign In",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }
    }

    // 5. Photorealistic Floral-Arch Memorial Dedication Card + Daily Advice (Reference Image 5 bottom)
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.2.dp, extras.goldAccent.copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp)
          .testTag("home_designer_daily_message_card")
          .clickable { onNavigateDeceasedDua() }
      ) {
        Box(modifier = Modifier.fillMaxWidth()) {
          Image(
            painter = painterResource(id = R.drawable.img_noor_memorial_banner),
            contentDescription = if (isArabic) "دعاء ورحمة للمرحومة" else "Memorial Prayer",
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
          )
          Box(
            modifier = Modifier
              .matchParentSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(
                    Color(0xFFFAF6EB).copy(alpha = 0.88f),
                    Color(0xFFFDFBF4).copy(alpha = 0.92f),
                    Color(0xFFF4ECDA).copy(alpha = 0.94f)
                  )
                )
              )
          )

          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
          ) {
            Text(
              text = if (isArabic) "دعاء ورحمة" else "Prayer & Mercy",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = ChampagneGoldDeepText
            )
            Text(
              text = if (isArabic) "للمرحومة" else "For the Late",
              style = MaterialTheme.typography.labelLarge,
              color = EmeraldDeep
            )
            Text(
              text = if (isArabic) SadaqahShareHelper.SPLASH_DEDICATION_NAME_AR else SadaqahShareHelper.DECEASED_FULL_NAME_EN,
              fontFamily = AmiriQuranFont,
              fontSize = 23.sp,
              fontWeight = FontWeight.Bold,
              color = Color(0xFF1A241E),
              textAlign = TextAlign.Center
            )
            Text(
              text = if (isArabic) "اللهم ارحمها واغفر لها واجعلها من أهل الجنة" else "O Allah, have mercy upon her and grant her Paradise",
              style = MaterialTheme.typography.bodyMedium,
              color = Color(0xFF433A2E),
              textAlign = TextAlign.Center
            )

            HorizontalDivider(
              modifier = Modifier
                .fillMaxWidth(0.55f)
                .padding(vertical = 3.dp),
              thickness = 0.8.dp,
              color = ChampagneGold.copy(alpha = 0.55f)
            )

            Surface(
              shape = RoundedCornerShape(50),
              color = EmeraldPrimary.copy(alpha = 0.10f),
              border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
              modifier = Modifier
                .semantics(mergeDescendants = true) {}
                .testTag("home_daily_message_counter_badge")
            ) {
              val topicSuffix = if (isArabic && designerMessage.categoryAr.isNotBlank()) {
                " • ${designerMessage.categoryAr}"
              } else if (!isArabic && designerMessage.categoryEn.isNotBlank()) {
                " • ${designerMessage.categoryEn}"
              } else ""
              Text(
                text = if (isArabic) {
                  "نصيحة دينية #${designerMessage.displayNumber} / 10,000$topicSuffix"
                } else {
                  "Religious Advice #${designerMessage.displayNumber} / 10,000$topicSuffix"
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = EmeraldPrimary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
              )
            }
            Text(
              text = if (isArabic) "« ${designerMessage.messageAr} »" else "\"${designerMessage.messageEn}\"",
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFF28342E),
              textAlign = TextAlign.Center
            )
          }
        }
      }
    }

    // 6. Continue Reading Quick Bar
    item {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp)
          .testTag("home_resume_reading_card")
          .clickable { onOpenMushafPage(lastPage) },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = EmeraldPrimary),
        border = BorderStroke(1.2.dp, extras.goldAccent.copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
          ) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = ChampagneGold.copy(alpha = 0.22f),
              border = BorderStroke(1.dp, ChampagneGoldBright.copy(alpha = 0.7f)),
              modifier = Modifier.size(44.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.MenuBook,
                  contentDescription = AppStrings.resumeReading(isArabic),
                  tint = ChampagneGoldBright
                )
              }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = AppStrings.resumeReading(isArabic),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = WarmIvoryBackground
              )
              Text(
                text = if (isArabic) {
                  "صفحة $lastPage • سورة $lastSurah • آية $lastAyah"
                } else {
                  "Page $lastPage • Surah $lastSurah:$lastAyah"
                },
                style = MaterialTheme.typography.bodySmall,
                color = ChampagneGoldBright
              )
            }
          }
          Surface(
            shape = RoundedCornerShape(50),
            color = ChampagneGoldBright,
            modifier = Modifier.clickable { onOpenMushafPage(lastPage) }
          ) {
            Text(
              text = if (isArabic) "افتح" else "Open",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = EmeraldDeep,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
          }
        }
      }
    }

    // 7. Active or Upcoming Blessed Hijri Day Card
    if (blessedDayAlert != null) {
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)),
          border = BorderStroke(1.2.dp, extras.goldAccent.copy(alpha = 0.7f)),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clickable { onOpenBlessedDayTarget(blessedDayAlert) }
            .testTag("home_blessed_day_card")
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            SakinaOctagonMedallion(text = "☽", size = 38.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(
                text = blessedDayAlert.titleAr,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
              )
              Text(
                text = blessedDayAlert.bodyAr,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
            }
            FilledTonalButton(
              onClick = { onOpenBlessedDayTarget(blessedDayAlert) },
              shape = RoundedCornerShape(50),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier.testTag("home_blessed_day_approve_button")
            ) {
              Text(if (isArabic) "موافق" else "Open", fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }

    // 8. Achievements & Offline Local AI Weekly Commitment Summary Card
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, extras.goldAccent.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp)
          .clickable { onNavigateAchievements() }
          .testTag("home_achievements_ai_card")
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Surface(
            shape = CircleShape,
            color = EmeraldPrimary.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.65f)),
            modifier = Modifier.size(42.dp)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = if (isArabic) "لوحة الإنجازات" else "Achievements",
                tint = extras.goldAccent
              )
            }
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Filled.Psychology, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
              Text(
                text = if (isArabic) "لوحة الإنجازات والذكاء الاصطناعي المحلي" else "Achievements & Local AI Coach",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
              )
            }
            Text(
              text = if (isArabic) {
                "التزامك الأسبوعي: $weeklyScore / 100 • اضغط لعرض التقييم والاقتراحات"
              } else {
                "Weekly commitment score: $weeklyScore / 100 • Tap for insights"
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Surface(
            shape = RoundedCornerShape(50),
            color = EmeraldPrimary
          ) {
            Text(
              text = "$weeklyScore%",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = WarmIvoryBackground,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
          }
        }
      }
    }

    // 9. Compact Database Ready / Download Action
    item {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FilledTonalButton(
          onClick = onStartFullPreload,
          enabled = !preloadState.isPreloading,
          shape = RoundedCornerShape(50),
          contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
          modifier = Modifier.testTag("home_small_download_db_button")
        ) {
          Icon(
            imageVector = if (preloadState.isCoreDatabaseReady) Icons.Filled.CloudDone else Icons.Filled.CloudDownload,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = when {
              preloadState.isPreloading -> if (isArabic) "جاري تحميل قاعدة البيانات..." else "Downloading..."
              preloadState.isCoreDatabaseReady -> if (isArabic) "قاعدة البيانات جاهزة ✓" else "Database Ready ✓"
              else -> if (isArabic) "تحميل قاعدة البيانات" else "Download Database"
            },
            style = MaterialTheme.typography.labelLarge
          )
        }

        if (preloadState.isPreloading) {
          LinearProgressIndicator(
            progress = { preloadState.progressFraction.coerceIn(0f, 1f) },
            modifier = Modifier
              .fillMaxWidth(0.75f)
              .height(6.dp)
              .testTag("home_small_db_progress")
          )
        }
      }
    }

    if (!isVerifiedAdmin && pendingAdminInvite != null) {
      item {
        Box(modifier = Modifier.padding(horizontal = 12.dp)) {
          AdminInviteClaimCard(
            isArabic = isArabic,
            invite = pendingAdminInvite,
            isBusy = isClaimingAdmin,
            errorMessage = adminClaimError,
            onSubmitKey = onClaimAdminInvite
          )
        }
      }
    }
  }
}

private val ChampagneGoldDeepText = Color(0xFF9E7A2A)

@Composable
private fun PhotorealisticHomeTile(
  title: String,
  drawableRes: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.50f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    modifier = modifier
      .height(92.dp)
      .clickable(onClick = onClick)
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Image(
        painter = painterResource(id = drawableRes),
        contentDescription = title,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(
                Color.Black.copy(alpha = 0.08f),
                Color.Black.copy(alpha = 0.28f),
                Color(0xFF041D14).copy(alpha = 0.88f)
              )
            )
          )
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .align(Alignment.BottomCenter)
          .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
          color = WarmIvoryBackground,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
        )
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
          contentDescription = null,
          tint = ChampagneGoldBright,
          modifier = Modifier.size(15.dp)
        )
      }
    }
  }
}

@Composable
fun AdminInviteClaimCard(
  isArabic: Boolean,
  invite: AdminInviteItem,
  isBusy: Boolean,
  errorMessage: String?,
  onSubmitKey: (String) -> Unit
) {
  var apiKeyInput by remember(invite.id) { mutableStateOf("") }
  val extras = MamoThemeExtras.colors

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    border = BorderStroke(1.5.dp, extras.goldAccent),
    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("pending_admin_claim_card")
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Icon(
          Icons.Filled.Key,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(28.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isArabic) "دعوة انضمام كمشرف (أدمن)" else "Admin Access Invitation",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
          val label = invite.labelAr?.takeIf { it.isNotBlank() }
            ?: if (isArabic) "صلاحية إدارة التطبيق" else "App Admin Access"
          Text(
            text = "${invite.email} • $label",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer
          )
        }
      }

      Text(
        text = if (isArabic) {
          "أدخل مفتاح API المخصّص لك من قاعدة البيانات لفتح لوحة تحكم التطبيق الشاملة."
        } else {
          "Enter your assigned Admin API Key to unlock the comprehensive Admin Dashboard."
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onPrimaryContainer
      )

      OutlinedTextField(
        value = apiKeyInput,
        onValueChange = { apiKeyInput = it },
        label = { Text(if (isArabic) "مفتاح API للأدمن" else "Admin API Key") },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("admin_claim_apikey_input")
      )

      if (!errorMessage.isNullOrBlank()) {
        Text(
          text = errorMessage,
          color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.labelMedium
        )
      }

      Button(
        onClick = { onSubmitKey(apiKeyInput.trim()) },
        enabled = !isBusy && apiKeyInput.isNotBlank(),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("admin_claim_submit_button")
      ) {
        if (isBusy) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary
          )
          Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
          text = if (isArabic) "تفعيل وفتح لوحة التحكم" else "Verify & Unlock Admin Dashboard"
        )
      }
    }
  }
}
