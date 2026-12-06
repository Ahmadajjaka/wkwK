package com.example.ui.viewmodel

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.MamoDatabase
import com.example.data.local.UserPreferencesStore
import com.example.data.model.AdhanSoundOption
import com.example.data.model.PrayerTimesDay
import com.example.data.repository.FirestoreRepository
import com.example.data.repository.PrayerRepository
import com.example.util.AdhanAudioPlayer
import com.example.util.MamoTimeZoneHelper
import com.example.util.PrayerNotificationScheduler
import com.example.util.QiblaSensorHelper
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class CityPreset(
  val nameAr: String,
  val nameEn: String,
  val countryEn: String,
  val lat: Double,
  val lng: Double,
  val timeZoneId: String = "Asia/Riyadh",
  val suggestedMethod: Int? = null
)

data class PrayerQiblaUiState(
  val prayerTimes: PrayerTimesDay? = null,
  val isLoading: Boolean = true,
  val cityLabel: String = "مكة المكرمة",
  val latitude: Double = 21.4225,
  val longitude: Double = 39.8262,
  val timeZoneId: String = "Asia/Riyadh",
  val calculationMethod: Int = 4,
  val asrSchool: Int = 0,
  val adhanEnabled: Boolean = true,
  val enabledPrayerKeys: Set<String> = setOf("fajr", "dhuhr", "asr", "maghrib", "isha"),
  val prePrayerReminderMinutes: Int = 10,
  val selectedAdhanSound: AdhanSoundOption = AdhanSoundOption.MAKKAH,
  val isPreviewingAdhan: Boolean = false,
  val highVolumeBoostEnabled: Boolean = true,
  val audioBoostGainMb: Int = 1400,
  val cachedAdhanCount: Int = 0,
  val isCachingAdhans: Boolean = false,
  val adhanStatusMessage: String? = null,
  val notificationStatusMessage: String? = null,
  val nextPrayerNameAr: String = "الفجر",
  val countdownText: String = "--:--:--",
  val qiblaBearingDegrees: Double = 0.0,
  val deviceAzimuthDegrees: Float = 0f,
  val locationStatusMessage: String? = null,
  val followDeviceGps: Boolean = false,
  val scheduledWorkCount: Int = 0,
  val scheduledPrayerKeys: Set<String> = emptySet(),
  val preReminderWorkCount: Int = 0,
  val scheduled48hSlotsCount: Int = 0,
  val use12HourTime: Boolean = true,
  val cityCurrentClockText: String = "",
  val tomorrowPrayerTimes: PrayerTimesDay? = null,
  val dayAfterTomorrowPrayerTimes: PrayerTimesDay? = null
)

class PrayerQiblaViewModel(
  private val appContext: Context,
  private val prayerRepo: PrayerRepository,
  private val prefsStore: UserPreferencesStore,
  private val firestoreRepo: FirestoreRepository,
  private val qiblaHelper: QiblaSensorHelper
) : ViewModel() {

  private val _uiState = MutableStateFlow(PrayerQiblaUiState())
  val uiState: StateFlow<PrayerQiblaUiState> = _uiState.asStateFlow()

  val cityPresets = listOf(
    CityPreset("حلب - سوريا", "Aleppo", "Syria", 36.2021, 37.1343, MamoTimeZoneHelper.SYRIA_TIMEZONE_ID, PrayerRepository.METHOD_SYRIA_AWQAF),
    CityPreset("دمشق - سوريا", "Damascus", "Syria", 33.5138, 36.2765, MamoTimeZoneHelper.SYRIA_TIMEZONE_ID, PrayerRepository.METHOD_SYRIA_AWQAF),
    CityPreset("حمص - سوريا", "Homs", "Syria", 34.7324, 36.7137, MamoTimeZoneHelper.SYRIA_TIMEZONE_ID, PrayerRepository.METHOD_SYRIA_AWQAF),
    CityPreset("اللاذقية - سوريا", "Latakia", "Syria", 35.5317, 35.7918, MamoTimeZoneHelper.SYRIA_TIMEZONE_ID, PrayerRepository.METHOD_SYRIA_AWQAF),
    CityPreset("حماة - سوريا", "Hama", "Syria", 35.1318, 36.7578, MamoTimeZoneHelper.SYRIA_TIMEZONE_ID, PrayerRepository.METHOD_SYRIA_AWQAF),
    CityPreset("مكة المكرمة", "Makkah", "Saudi Arabia", 21.4225, 39.8262, "Asia/Riyadh", 4),
    CityPreset("المدينة المنورة", "Madinah", "Saudi Arabia", 24.4672, 39.6111, "Asia/Riyadh", 4),
    CityPreset("الرياض", "Riyadh", "Saudi Arabia", 24.7136, 46.6753, "Asia/Riyadh", 4),
    CityPreset("القاهرة", "Cairo", "Egypt", 30.0444, 31.2357, "Africa/Cairo", 5),
    CityPreset("عمّان", "Amman", "Jordan", 31.9454, 35.9284, "Asia/Amman", 3),
    CityPreset("دبي", "Dubai", "UAE", 25.2048, 55.2708, "Asia/Dubai", 4),
    CityPreset("إسطنبول", "Istanbul", "Turkey", 41.0082, 28.9784, "Europe/Istanbul", 3),
    CityPreset("لندن", "London", "UK", 51.5072, -0.1276, "Europe/London", 3)
  )

  init {
    val isRobolectric = Build.FINGERPRINT.contains("robolectric", ignoreCase = true)
    viewModelScope.launch(Dispatchers.IO) {
      val prefs = prefsStore.settingsFlow.first()
      val cachedCount = AdhanAudioPlayer.cachedRemoteAdhanCount(appContext)
      _uiState.value = _uiState.value.copy(
        cityLabel = prefs.cityName,
        latitude = prefs.latitude,
        longitude = prefs.longitude,
        timeZoneId = prefs.cityTimeZoneId,
        calculationMethod = prefs.prayerMethod,
        asrSchool = prefs.prayerSchool,
        adhanEnabled = prefs.adhanEnabled,
        enabledPrayerKeys = prefs.enabledPrayerKeys(),
        prePrayerReminderMinutes = prefs.prePrayerReminderMinutes,
        selectedAdhanSound = AdhanSoundOption.fromId(prefs.adhanReciterKey),
        highVolumeBoostEnabled = prefs.highVolumeBoostEnabled,
        audioBoostGainMb = prefs.audioBoostGainMb,
        cachedAdhanCount = cachedCount,
        qiblaBearingDegrees = prayerRepo.calculateQiblaBearing(prefs.latitude, prefs.longitude),
        followDeviceGps = prefs.followDeviceGpsForAlerts,
        use12HourTime = prefs.use12HourTime,
        cityCurrentClockText = MamoTimeZoneHelper.formatCityClockNow(prefs.cityTimeZoneId, prefs.use12HourTime, isArabic = prefs.languageCode == "ar")
      )
      refreshPrayerTimes()
      if (!isRobolectric) delay(350L)
      if (prefs.followDeviceGpsForAlerts && hasLocationPermission()) {
        withContext(Dispatchers.Main) {
          fetchDeviceGpsLocation(silentIfUnavailable = true)
        }
      }
      cacheAllAdhansForOffline(silent = true)
    }
    viewModelScope.launch {
      prefsStore.settingsFlow.collect { prefs ->
        if (prefs.use12HourTime != _uiState.value.use12HourTime) {
          _uiState.value = _uiState.value.copy(
            use12HourTime = prefs.use12HourTime,
            cityCurrentClockText = MamoTimeZoneHelper.formatCityClockNow(_uiState.value.timeZoneId, prefs.use12HourTime, isArabic = prefs.languageCode == "ar")
          )
        }
      }
    }
    viewModelScope.launch {
      PrayerNotificationScheduler.observeScheduledPrayerSummary(appContext).collect { summary ->
        _uiState.value = _uiState.value.copy(
          scheduledWorkCount = summary.activeAdhanCount,
          scheduledPrayerKeys = summary.scheduledPrayerKeys,
          preReminderWorkCount = summary.activePreReminderCount,
          scheduled48hSlotsCount = summary.totalScheduledSlots48h
        )
      }
    }
    viewModelScope.launch {
      qiblaHelper.observeDeviceAzimuthDegrees().collect { azimuth ->
        _uiState.value = _uiState.value.copy(deviceAzimuthDegrees = azimuth)
      }
    }
    viewModelScope.launch {
      while (isActive) {
        updateNextPrayerCountdown()
        delay(1000L)
      }
    }
  }

  private fun hasLocationPermission(): Boolean {
    val fine = androidx.core.content.ContextCompat.checkSelfPermission(
      appContext,
      android.Manifest.permission.ACCESS_FINE_LOCATION
    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    val coarse = androidx.core.content.ContextCompat.checkSelfPermission(
      appContext,
      android.Manifest.permission.ACCESS_COARSE_LOCATION
    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    return fine || coarse
  }

  fun refreshPrayerTimes() {
    viewModelScope.launch {
      val st = _uiState.value
      _uiState.value = st.copy(isLoading = true)
      val day = prayerRepo.getPrayerTimesForDayOffset(
        latitude = st.latitude,
        longitude = st.longitude,
        cityLabel = st.cityLabel,
        method = st.calculationMethod,
        school = st.asrSchool,
        timeZoneId = st.timeZoneId,
        dayOffset = 0
      )
      val tomorrow = prayerRepo.getPrayerTimesForDayOffset(
        latitude = st.latitude,
        longitude = st.longitude,
        cityLabel = st.cityLabel,
        method = st.calculationMethod,
        school = st.asrSchool,
        timeZoneId = st.timeZoneId,
        dayOffset = 1
      )
      val dayAfterTomorrow = prayerRepo.getPrayerTimesForDayOffset(
        latitude = st.latitude,
        longitude = st.longitude,
        cityLabel = st.cityLabel,
        method = st.calculationMethod,
        school = st.asrSchool,
        timeZoneId = st.timeZoneId,
        dayOffset = 2
      )
      _uiState.value = _uiState.value.copy(
        prayerTimes = day,
        tomorrowPrayerTimes = tomorrow,
        dayAfterTomorrowPrayerTimes = dayAfterTomorrow,
        isLoading = false,
        qiblaBearingDegrees = prayerRepo.calculateQiblaBearing(st.latitude, st.longitude),
        cityCurrentClockText = MamoTimeZoneHelper.formatCityClockNow(st.timeZoneId, st.use12HourTime, isArabic = true)
      )
      rescheduleReminders(day, tomorrow, dayAfterTomorrow)
      updateNextPrayerCountdown()
    }
  }

  fun forceRescheduleWorkManagerAlerts() {
    viewModelScope.launch {
      val st = _uiState.value
      val day = st.prayerTimes ?: prayerRepo.getPrayerTimesForDayOffset(
        latitude = st.latitude,
        longitude = st.longitude,
        cityLabel = st.cityLabel,
        method = st.calculationMethod,
        school = st.asrSchool,
        timeZoneId = st.timeZoneId,
        dayOffset = 0
      )
      val tomorrow = st.tomorrowPrayerTimes ?: prayerRepo.getPrayerTimesForDayOffset(
        latitude = st.latitude,
        longitude = st.longitude,
        cityLabel = st.cityLabel,
        method = st.calculationMethod,
        school = st.asrSchool,
        timeZoneId = st.timeZoneId,
        dayOffset = 1
      )
      val dayAfterTomorrow = st.dayAfterTomorrowPrayerTimes ?: prayerRepo.getPrayerTimesForDayOffset(
        latitude = st.latitude,
        longitude = st.longitude,
        cityLabel = st.cityLabel,
        method = st.calculationMethod,
        school = st.asrSchool,
        timeZoneId = st.timeZoneId,
        dayOffset = 2
      )
      val summary = rescheduleReminders(day, tomorrow, dayAfterTomorrow)
      _uiState.value = _uiState.value.copy(
        notificationStatusMessage = if (_uiState.value.adhanEnabled) {
          "تمت جدولة ${summary.totalScheduledSlots48h} موعد أذان خلال 48 ساعة (${summary.activeAdhanCount}/5 صلوات) بتوقيت ${st.cityLabel} ✓"
        } else {
          "يرجى تفعيل تنبيهات الأذان لجدولة الصلوات الخمس."
        }
      )
    }
  }

  private fun rescheduleReminders(
    day: PrayerTimesDay? = _uiState.value.prayerTimes,
    tomorrowDay: PrayerTimesDay? = _uiState.value.tomorrowPrayerTimes,
    dayAfterTomorrow: PrayerTimesDay? = _uiState.value.dayAfterTomorrowPrayerTimes
  ): com.example.util.ScheduledPrayerWorkSummary {
    val targetDay = day ?: return com.example.util.ScheduledPrayerWorkSummary()
    val st = _uiState.value
    val resolvedTz = MamoTimeZoneHelper.resolveTimeZone(st.timeZoneId)
    val summary = PrayerNotificationScheduler.scheduleDailyPrayerReminders(
      context = appContext,
      day = targetDay,
      tomorrowDay = tomorrowDay,
      dayAfterTomorrow = dayAfterTomorrow,
      enabled = st.adhanEnabled,
      enabledPrayerKeys = st.enabledPrayerKeys,
      preReminderMinutes = st.prePrayerReminderMinutes,
      adhanSound = st.selectedAdhanSound,
      timeZone = resolvedTz,
      latitude = st.latitude,
      longitude = st.longitude,
      use12HourFormat = st.use12HourTime,
      isArabic = true
    )
    _uiState.value = _uiState.value.copy(
      scheduledWorkCount = summary.activeAdhanCount,
      scheduledPrayerKeys = summary.scheduledPrayerKeys,
      preReminderWorkCount = summary.activePreReminderCount,
      scheduled48hSlotsCount = summary.totalScheduledSlots48h
    )
    return summary
  }

  fun toggle12HourFormat(use12Hour: Boolean) {
    viewModelScope.launch {
      prefsStore.updateTimeFormat(use12Hour)
      _uiState.value = _uiState.value.copy(
        use12HourTime = use12Hour,
        cityCurrentClockText = MamoTimeZoneHelper.formatCityClockNow(_uiState.value.timeZoneId, use12Hour, isArabic = true)
      )
      rescheduleReminders()
    }
  }

  fun reloadFromDefaultSettings() {
    viewModelScope.launch {
      val prefs = prefsStore.settingsFlow.first()
      _uiState.value = _uiState.value.copy(
        cityLabel = prefs.cityName,
        latitude = prefs.latitude,
        longitude = prefs.longitude,
        timeZoneId = prefs.cityTimeZoneId,
        calculationMethod = prefs.prayerMethod,
        asrSchool = prefs.prayerSchool,
        adhanEnabled = prefs.adhanEnabled,
        enabledPrayerKeys = prefs.enabledPrayerKeys(),
        prePrayerReminderMinutes = prefs.prePrayerReminderMinutes,
        selectedAdhanSound = AdhanSoundOption.fromId(prefs.adhanReciterKey),
        highVolumeBoostEnabled = prefs.highVolumeBoostEnabled,
        audioBoostGainMb = prefs.audioBoostGainMb,
        cachedAdhanCount = AdhanAudioPlayer.cachedRemoteAdhanCount(appContext),
        qiblaBearingDegrees = prayerRepo.calculateQiblaBearing(prefs.latitude, prefs.longitude),
        followDeviceGps = prefs.followDeviceGpsForAlerts,
        use12HourTime = prefs.use12HourTime,
        adhanStatusMessage = null,
        notificationStatusMessage = null,
        locationStatusMessage = null
      )
      refreshPrayerTimes()
    }
  }

  fun selectCityPreset(city: CityPreset) {
    viewModelScope.launch {
      val nextMethod = city.suggestedMethod ?: _uiState.value.calculationMethod
      prefsStore.updateLocation(
        city = city.nameAr,
        country = city.countryEn,
        lat = city.lat,
        lng = city.lng,
        timeZoneId = city.timeZoneId,
        followDeviceGps = false
      )
      if (city.suggestedMethod != null) {
        prefsStore.updatePrayerMethod(city.suggestedMethod, _uiState.value.asrSchool)
      }
      _uiState.value = _uiState.value.copy(
        cityLabel = city.nameAr,
        latitude = city.lat,
        longitude = city.lng,
        timeZoneId = city.timeZoneId,
        calculationMethod = nextMethod,
        followDeviceGps = false,
        locationStatusMessage = if (city.timeZoneId == MamoTimeZoneHelper.SYRIA_TIMEZONE_ID) {
          "تم التبديل إلى توقيت سوريا (${city.nameAr} • UTC+3) وجدولة الأذان لـ 48 ساعة"
        } else {
          "تم اختيار ${city.nameAr} وجدولة إشعارات الصلوات لـ 48 ساعة ✓"
        }
      )
      refreshPrayerTimes()
    }
  }

  fun selectSyriaAleppoPreset() {
    val aleppo = cityPresets.first { it.timeZoneId == MamoTimeZoneHelper.SYRIA_TIMEZONE_ID && it.nameEn == "Aleppo" }
    selectCityPreset(aleppo)
  }

  fun selectSyriaDamascusPreset() {
    val damascus = cityPresets.first { it.timeZoneId == MamoTimeZoneHelper.SYRIA_TIMEZONE_ID && it.nameEn == "Damascus" }
    selectCityPreset(damascus)
  }

  @SuppressLint("MissingPermission")
  fun fetchDeviceGpsLocation(silentIfUnavailable: Boolean = false) {
    val fused = LocationServices.getFusedLocationProviderClient(appContext)
    fused.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
      .addOnSuccessListener { currentLoc ->
        if (currentLoc != null) {
          applyGpsLocation(currentLoc)
        } else {
          fused.lastLocation
            .addOnSuccessListener { cachedLoc ->
              if (cachedLoc != null) {
                applyGpsLocation(cachedLoc)
              } else if (!silentIfUnavailable) {
                _uiState.value = _uiState.value.copy(
                  locationStatusMessage = "تعذر التقاط إشارة GPS حالياً؛ يمكنك اختيار المدينة يدوياً."
                )
              }
            }
            .addOnFailureListener {
              if (!silentIfUnavailable) {
                _uiState.value = _uiState.value.copy(
                  locationStatusMessage = "تعذر التقاط إشارة GPS حالياً؛ يمكنك اختيار المدينة يدوياً."
                )
              }
            }
        }
      }
      .addOnFailureListener {
        fused.lastLocation
          .addOnSuccessListener { cachedLoc ->
            if (cachedLoc != null) {
              applyGpsLocation(cachedLoc)
            } else if (!silentIfUnavailable) {
              _uiState.value = _uiState.value.copy(
                locationStatusMessage = "تعذر الوصول لخدمة الموقع على هذا الجهاز."
              )
            }
          }
          .addOnFailureListener {
            if (!silentIfUnavailable) {
              _uiState.value = _uiState.value.copy(
                locationStatusMessage = "تعذر الوصول لخدمة الموقع على هذا الجهاز."
              )
            }
          }
      }
  }

  private fun applyGpsLocation(location: android.location.Location) {
    viewModelScope.launch {
      val resolvedCity = withContext(Dispatchers.IO) {
        runCatching {
          @Suppress("DEPRECATION")
          Geocoder(appContext, Locale("ar")).getFromLocation(location.latitude, location.longitude, 1)
            ?.firstOrNull()?.let { addr ->
              addr.locality ?: addr.adminArea ?: addr.countryName
            }
        }.getOrNull() ?: String.format(Locale.US, "موقعي (%.2f, %.2f)", location.latitude, location.longitude)
      }
      val tzId = TimeZone.getDefault().id
      prefsStore.updateLocation(
        city = resolvedCity,
        country = "",
        lat = location.latitude,
        lng = location.longitude,
        timeZoneId = tzId,
        followDeviceGps = true
      )
      _uiState.value = _uiState.value.copy(
        cityLabel = resolvedCity,
        latitude = location.latitude,
        longitude = location.longitude,
        timeZoneId = tzId,
        followDeviceGps = true,
        locationStatusMessage = "تم تحديث الموقع عبر GPS ($resolvedCity) وجدولة تنبيهات الصلوات الخمس ✓"
      )
      refreshPrayerTimes()
    }
  }

  fun updateCalculationMethod(method: Int) {
    viewModelScope.launch {
      prefsStore.updatePrayerMethod(method, _uiState.value.asrSchool)
      if (Firebase.auth.currentUser != null) {
        firestoreRepo.updateUserPreferences(prayerMethod = method)
      }
      _uiState.value = _uiState.value.copy(calculationMethod = method)
      refreshPrayerTimes()
    }
  }

  fun updateAsrSchool(school: Int) {
    viewModelScope.launch {
      prefsStore.updatePrayerMethod(_uiState.value.calculationMethod, school)
      _uiState.value = _uiState.value.copy(asrSchool = school)
      refreshPrayerTimes()
    }
  }

  fun toggleAdhanNotifications(enabled: Boolean) {
    viewModelScope.launch {
      prefsStore.updateAdhan(enabled)
      if (Firebase.auth.currentUser != null) {
        firestoreRepo.updateUserPreferences(adhanEnabled = enabled)
      }
      _uiState.value = _uiState.value.copy(
        adhanEnabled = enabled,
        notificationStatusMessage = if (enabled) {
          "تم تفعيل وجدولة إشعارات الصلوات حسب ${_uiState.value.cityLabel}"
        } else {
          "تم إيقاف تنبيهات الأذان المجدولة"
        }
      )
      rescheduleReminders()
    }
  }

  fun testPrayerNotificationNow(playAdhanAudio: Boolean = true) {
    val st = _uiState.value
    val day = st.prayerTimes
    val rawNextTime = when (st.nextPrayerNameAr) {
      "الفجر" -> day?.fajr
      "الظهر" -> day?.dhuhr
      "العصر" -> day?.asr
      "المغرب" -> day?.maghrib
      "العشاء" -> day?.isha
      else -> day?.dhuhr
    } ?: "--:--"
    val nextTime = MamoTimeZoneHelper.formatDisplayTime(rawNextTime, st.use12HourTime, isArabic = true)

    val posted = PrayerNotificationScheduler.postPrayerNotification(
      context = appContext,
      prayerName = st.nextPrayerNameAr,
      timeStr = nextTime,
      cityLabel = st.cityLabel,
      isPreReminder = false,
      adhanSound = st.selectedAdhanSound
    )
    if (playAdhanAudio) {
      _uiState.value = _uiState.value.copy(
        isPreviewingAdhan = true,
        adhanStatusMessage = "جاري اختبار إشعار وصوت ${st.selectedAdhanSound.labelAr} بصوت عالٍ..."
      )
      AdhanAudioPlayer.playAdhan(
        context = appContext,
        option = st.selectedAdhanSound,
        isPreview = true,
        highVolumeBoost = st.highVolumeBoostEnabled,
        boostGainMb = st.audioBoostGainMb,
        onStatus = { msg -> _uiState.value = _uiState.value.copy(adhanStatusMessage = msg) },
        onStopped = { _uiState.value = _uiState.value.copy(isPreviewingAdhan = false) }
      )
    }
    _uiState.value = _uiState.value.copy(
      notificationStatusMessage = if (posted) {
        "تم إرسال إشعار تجريبي لصلاة ${st.nextPrayerNameAr} (${st.cityLabel}) ✓"
      } else {
        "يرجى منح صلاحية الإشعارات لعرض تنبيهات الصلاة على الشاشة."
      }
    )
  }

  fun toggleSinglePrayerAlert(prayerKey: String) {
    val current = _uiState.value.enabledPrayerKeys
    val updated = if (prayerKey in current) current - prayerKey else current + prayerKey
    _uiState.value = _uiState.value.copy(enabledPrayerKeys = updated)
    viewModelScope.launch {
      prefsStore.updatePerPrayerSettings(updated, _uiState.value.prePrayerReminderMinutes)
      rescheduleReminders()
    }
  }

  fun setPrePrayerReminderMinutes(minutes: Int) {
    val clean = minutes.coerceIn(0, 60)
    _uiState.value = _uiState.value.copy(prePrayerReminderMinutes = clean)
    viewModelScope.launch {
      prefsStore.updatePerPrayerSettings(_uiState.value.enabledPrayerKeys, clean)
      rescheduleReminders()
    }
  }

  fun selectAdhanSound(option: AdhanSoundOption) {
    val wasPreviewing = _uiState.value.isPreviewingAdhan
    _uiState.value = _uiState.value.copy(selectedAdhanSound = option, adhanStatusMessage = null)
    viewModelScope.launch {
      prefsStore.updateAdhan(_uiState.value.adhanEnabled, option.id)
      rescheduleReminders()
    }
    if (wasPreviewing) {
      AdhanAudioPlayer.playAdhan(
        context = appContext,
        option = option,
        isPreview = true,
        highVolumeBoost = _uiState.value.highVolumeBoostEnabled,
        boostGainMb = _uiState.value.audioBoostGainMb,
        onStatus = { msg -> _uiState.value = _uiState.value.copy(adhanStatusMessage = msg) },
        onStopped = { _uiState.value = _uiState.value.copy(isPreviewingAdhan = false) }
      )
    }
  }

  fun toggleHighVolumeBoost(enabled: Boolean, gainMb: Int = _uiState.value.audioBoostGainMb) {
    val clamped = gainMb.coerceIn(0, 2000)
    _uiState.value = _uiState.value.copy(
      highVolumeBoostEnabled = enabled,
      audioBoostGainMb = clamped
    )
    viewModelScope.launch {
      prefsStore.updateAudioBoost(enabled, clamped)
    }
    if (_uiState.value.isPreviewingAdhan) {
      AdhanAudioPlayer.playAdhan(
        context = appContext,
        option = _uiState.value.selectedAdhanSound,
        isPreview = true,
        highVolumeBoost = enabled,
        boostGainMb = clamped,
        onStatus = { msg -> _uiState.value = _uiState.value.copy(adhanStatusMessage = msg) },
        onStopped = { _uiState.value = _uiState.value.copy(isPreviewingAdhan = false) }
      )
    }
  }

  fun togglePreviewAdhan(option: AdhanSoundOption = _uiState.value.selectedAdhanSound) {
    if (_uiState.value.isPreviewingAdhan) {
      AdhanAudioPlayer.stop()
      _uiState.value = _uiState.value.copy(isPreviewingAdhan = false, adhanStatusMessage = null)
    } else {
      _uiState.value = _uiState.value.copy(
        isPreviewingAdhan = true,
        selectedAdhanSound = option,
        adhanStatusMessage = "جاري تجهيز وتشغيل ${option.labelAr} بصوت عالٍ..."
      )
      AdhanAudioPlayer.playAdhan(
        context = appContext,
        option = option,
        isPreview = true,
        highVolumeBoost = _uiState.value.highVolumeBoostEnabled,
        boostGainMb = _uiState.value.audioBoostGainMb,
        onStatus = { msg -> _uiState.value = _uiState.value.copy(adhanStatusMessage = msg) },
        onStopped = { _uiState.value = _uiState.value.copy(isPreviewingAdhan = false) }
      )
    }
  }

  fun cacheAllAdhansForOffline(silent: Boolean = false) {
    if (_uiState.value.isCachingAdhans) return
    viewModelScope.launch {
      if (!silent) {
        _uiState.value = _uiState.value.copy(
          isCachingAdhans = true,
          adhanStatusMessage = "جاري حفظ أصوات الأذان (بما فيها عبد الباسط) للعمل بدون إنترنت..."
        )
      }
      val count = AdhanAudioPlayer.prefetchAdhansForOffline(
        context = appContext,
        priorityOption = _uiState.value.selectedAdhanSound
      )
      val totalRemote = AdhanSoundOption.entries.count { it.fallbackAudioUrls.isNotEmpty() }
      val msg = if (!silent) {
        if (count > 0) {
          "تم حفظ $count من $totalRemote أصوات أذان محلياً للعمل بدون إنترنت ✓ (مع نغمة التنبيه المحلية دائماً)"
        } else {
          "أنت غير متصل حالياً؛ تم تفعيل منبه الأذان المحلي المدمج دون إنترنت، وسيتم حفظ الأصوات عند أول اتصال."
        }
      } else null
      _uiState.value = _uiState.value.copy(
        cachedAdhanCount = count,
        isCachingAdhans = false,
        adhanStatusMessage = msg ?: _uiState.value.adhanStatusMessage
      )
    }
  }

  private fun updateNextPrayerCountdown() {
    val st = _uiState.value
    val day = st.prayerTimes ?: return
    val prayers = listOf(
      "الفجر" to day.fajr,
      "الشروق" to day.sunrise,
      "الظهر" to day.dhuhr,
      "العصر" to day.asr,
      "المغرب" to day.maghrib,
      "العشاء" to day.isha
    )
    val cityTz = MamoTimeZoneHelper.resolveTimeZone(st.timeZoneId)
    val now = Calendar.getInstance(cityTz)
    val nowSecs = now.get(Calendar.HOUR_OF_DAY) * 3600 +
      now.get(Calendar.MINUTE) * 60 +
      now.get(Calendar.SECOND)

    var nextName = "الفجر"
    var diffSecs = -1
    for ((name, timeStr) in prayers) {
      val parts = timeStr.split(":")
      val h = parts.getOrNull(0)?.toIntOrNull() ?: continue
      val m = parts.getOrNull(1)?.toIntOrNull() ?: continue
      val pSecs = h * 3600 + m * 60
      if (pSecs > nowSecs) {
        nextName = name
        diffSecs = pSecs - nowSecs
        break
      }
    }
    if (diffSecs < 0) {
      val fajrParts = day.fajr.split(":")
      val fh = fajrParts.getOrNull(0)?.toIntOrNull() ?: 5
      val fm = fajrParts.getOrNull(1)?.toIntOrNull() ?: 0
      diffSecs = (24 * 3600 - nowSecs) + (fh * 3600 + fm * 60)
      nextName = "الفجر"
    }

    val hh = diffSecs / 3600
    val mm = (diffSecs % 3600) / 60
    val ss = diffSecs % 60
    val formatted = String.format(Locale.US, "%02d:%02d:%02d", hh, mm, ss)
    val cityClock = MamoTimeZoneHelper.formatCityClockNow(st.timeZoneId, st.use12HourTime, isArabic = true)
    _uiState.value = _uiState.value.copy(
      nextPrayerNameAr = nextName,
      countdownText = formatted,
      cityCurrentClockText = cityClock
    )
  }

  override fun onCleared() {
    AdhanAudioPlayer.stop()
    super.onCleared()
  }

  class Factory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      val appCtx = context.applicationContext
      val db = MamoDatabase.getInstance(appCtx)
      return PrayerQiblaViewModel(
        appContext = appCtx,
        prayerRepo = PrayerRepository(db.prayerCacheDao()),
        prefsStore = UserPreferencesStore(appCtx),
        firestoreRepo = FirestoreRepository(appCtx),
        qiblaHelper = QiblaSensorHelper(appCtx)
      ) as T
    }
  }
}
