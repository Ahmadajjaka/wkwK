package com.example.ui.viewmodel

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.MamoDatabase
import com.example.data.local.UserPreferencesStore
import com.example.data.model.ActivationCodeItem
import com.example.data.model.AdminAudioTrackItem
import com.example.data.model.AdminInviteItem
import com.example.data.model.AdminMemberItem
import com.example.data.model.AdminReciterItem
import com.example.data.model.AppBootstrapStatus
import com.example.data.model.AppConfigItem
import com.example.data.model.LinkCheckResult
import com.example.data.model.TelemetryLogItem
import com.example.data.model.UserProfile
import com.example.data.repository.FirestoreRepository
import com.example.data.repository.QuranRepository
import com.example.util.AppSigningFingerprintHelper
import com.example.util.AppSigningFingerprintsInfo
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.security.SecureRandom

data class AdminDashboardUiState(
  val isLoading: Boolean = true,
  val isVerifiedAdmin: Boolean = false,
  val isOfflineMode: Boolean = false,
  val users: List<UserProfile> = emptyList(),
  val codes: List<ActivationCodeItem> = emptyList(),
  val reciters: List<AdminReciterItem> = emptyList(),
  val tracks: List<AdminAudioTrackItem> = emptyList(),
  val telemetryLogs: List<TelemetryLogItem> = emptyList(),
  val invites: List<AdminInviteItem> = emptyList(),
  val adminMembers: List<AdminMemberItem> = emptyList(),
  val appConfig: AppConfigItem? = null,
  val appBootstrap: AppBootstrapStatus? = null,
  val signingFingerprints: AppSigningFingerprintsInfo? = null,
  val linkCheckResult: LinkCheckResult? = null,
  val isCheckingLink: Boolean = false,
  val feedbackMessage: String? = null
)

class AdminViewModel(
  private val firestoreRepo: FirestoreRepository,
  private val quranRepo: QuranRepository,
  private val prefsStore: UserPreferencesStore? = null,
  private val initialFingerprints: AppSigningFingerprintsInfo? = null,
  private val appContext: Context? = null
) : ViewModel() {

  private val _uiState = MutableStateFlow(
    AdminDashboardUiState(signingFingerprints = initialFingerprints)
  )
  val uiState: StateFlow<AdminDashboardUiState> = _uiState.asStateFlow()

  init {
    loadDashboardData()
  }

  private fun isNetworkConnected(): Boolean {
    val ctx = appContext ?: return true
    return runCatching {
      val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
      val net = cm.activeNetwork ?: return false
      val caps = cm.getNetworkCapabilities(net) ?: return false
      caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(true)
  }

  fun loadDashboardData() {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isLoading = true, feedbackMessage = null)
      val verification = firestoreRepo.verifyAdminAccessDetailed()
      if (!verification.isVerifiedAdmin) {
        _uiState.value = _uiState.value.copy(
          isLoading = false,
          isVerifiedAdmin = false,
          isOfflineMode = false,
          feedbackMessage = "غير مصرح: صلاحيات الإدارة مقيدة للأدمن المعتمدين."
        )
        return@launch
      }

      val networkOnline = isNetworkConnected()
      val isOffline = verification.isOfflineFallback || !networkOnline

      val (users, codes, reciters, tracks, logs, invites, members, config, bootstrap) = coroutineScope {
        val usersDef = async { firestoreRepo.adminListAllUsers().getOrDefault(_uiState.value.users) }
        val codesDef = async { firestoreRepo.adminListActivationCodes().getOrDefault(_uiState.value.codes) }
        val recitersDef = async { firestoreRepo.adminListAllReciters().getOrDefault(_uiState.value.reciters) }
        val tracksDef = async { firestoreRepo.adminListAllAudioTracks().getOrDefault(_uiState.value.tracks) }
        val logsDef = async { firestoreRepo.adminListTelemetryLogs().getOrDefault(_uiState.value.telemetryLogs) }
        val invitesDef = async { firestoreRepo.adminListInvites().getOrDefault(_uiState.value.invites) }
        val membersDef = async { firestoreRepo.adminListMembers().getOrDefault(_uiState.value.adminMembers) }
        val configDef = async { firestoreRepo.getAppConfig() ?: _uiState.value.appConfig }
        val bootDef = async { firestoreRepo.getPublicBootstrapStatus() ?: _uiState.value.appBootstrap }

        AdminDataTuple(
          usersDef.await(),
          codesDef.await(),
          recitersDef.await(),
          tracksDef.await(),
          logsDef.await(),
          invitesDef.await(),
          membersDef.await(),
          configDef.await(),
          bootDef.await()
        )
      }

      _uiState.value = _uiState.value.copy(
        isLoading = false,
        isVerifiedAdmin = true,
        isOfflineMode = isOffline,
        users = users,
        codes = codes,
        reciters = reciters,
        tracks = tracks,
        telemetryLogs = logs,
        invites = invites,
        adminMembers = members,
        appConfig = config,
        appBootstrap = bootstrap
      )
    }
  }

  private data class AdminDataTuple(
    val users: List<UserProfile>,
    val codes: List<ActivationCodeItem>,
    val reciters: List<AdminReciterItem>,
    val tracks: List<AdminAudioTrackItem>,
    val telemetryLogs: List<TelemetryLogItem>,
    val invites: List<AdminInviteItem>,
    val members: List<AdminMemberItem>,
    val config: AppConfigItem?,
    val bootstrap: AppBootstrapStatus?
  )

  fun approveUser(uid: String, note: String? = null) {
    viewModelScope.launch {
      firestoreRepo.adminSetUserApprovalStatus(uid, "approved", note)
        .onSuccess {
          setFeedback("تمت الموافقة على دخول المستخدم بنجاح ✓")
          loadDashboardData()
        }
        .onFailure { setFeedback(it.localizedMessage ?: "تعذر قبول طلب المستخدم.") }
    }
  }

  fun rejectUser(uid: String, note: String? = null) {
    viewModelScope.launch {
      firestoreRepo.adminSetUserApprovalStatus(uid, "rejected", note)
        .onSuccess {
          setFeedback("تم رفض طلب المستخدم.")
          loadDashboardData()
        }
        .onFailure { setFeedback(it.localizedMessage ?: "تعذر رفض طلب المستخدم.") }
    }
  }

  fun updateBootstrapControls(requireApproval: Boolean, showLoginFingerprints: Boolean) {
    viewModelScope.launch {
      firestoreRepo.adminUpdateBootstrapSettings(requireApproval, showLoginFingerprints)
        .onSuccess {
          prefsStore?.updateAdminBootstrapPrefs(
            adminBootstrapped = true,
            requireApprovalAfterAdmin = requireApproval,
            showLoginFingerprints = showLoginFingerprints
          )
          setFeedback(
            if (showLoginFingerprints) {
              "تم تحديث الإعدادات (مع إظهار البصمات مؤقتاً في شاشة الدخول)."
            } else {
              "تم حفظ إعدادات القبول وإخفاء البصمات عن المستخدمين."
            }
          )
          loadDashboardData()
        }
        .onFailure { setFeedback(it.localizedMessage ?: "تعذر تحديث إعدادات القبول والبصمات.") }
    }
  }

  fun generateAdminApiKey(): String {
    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val rng = SecureRandom()
    val suffix = (1..20).map { chars[rng.nextInt(chars.length)] }.joinToString("")
    return "MAMO-ADM-$suffix"
  }

  fun saveAdminInvite(email: String, apiKey: String, labelAr: String?, isActive: Boolean = true) {
    viewModelScope.launch {
      firestoreRepo.adminSaveInvite(email, apiKey, labelAr, isActive)
        .onSuccess {
          setFeedback("تم حفظ بريد الأدمن ومفتاح API في قاعدة البيانات بنجاح.")
          loadDashboardData()
        }
        .onFailure { setFeedback(it.localizedMessage ?: "تعذر حفظ دعوة الأدمن.") }
    }
  }

  fun deleteAdminInvite(inviteId: String) {
    viewModelScope.launch {
      firestoreRepo.adminDeleteInvite(inviteId)
        .onSuccess {
          setFeedback("تم حذف دعوة الأدمن.")
          loadDashboardData()
        }
        .onFailure { setFeedback(it.localizedMessage ?: "تعذر حذف الدعوة.") }
    }
  }

  fun revokeAdminMember(adminUid: String, inviteId: String?) {
    viewModelScope.launch {
      firestoreRepo.adminRevokeMember(adminUid, inviteId)
        .onSuccess {
          setFeedback("تم إيقاف صلاحيات الأدمن المحدد.")
          loadDashboardData()
        }
        .onFailure { setFeedback(it.localizedMessage ?: "تعذر إيقاف صلاحيات الأدمن.") }
    }
  }

  fun toggleUserPro(uid: String, enablePro: Boolean, plan: String = "pro_admin_granted") {
    viewModelScope.launch {
      firestoreRepo.adminSetUserPro(uid, enablePro, plan)
        .onSuccess {
          setFeedback(if (enablePro) "تم تفعيل MAMO PRO للمستخدم." else "تم إيقاف MAMO PRO للمستخدم.")
          loadDashboardData()
        }
        .onFailure { setFeedback(it.localizedMessage ?: "تعذر تحديث حالة الاشتراك.") }
    }
  }

  fun createActivationCode(rawCode: String, planTier: String, durationDays: Int) {
    viewModelScope.launch {
      firestoreRepo.adminCreateActivationCode(rawCode, planTier, durationDays)
        .onSuccess { id ->
          setFeedback("تم إنشاء رمز التفعيل: $id")
          loadDashboardData()
        }
        .onFailure { setFeedback(it.localizedMessage ?: "تعذر إنشاء رمز التفعيل.") }
    }
  }

  fun publishIslamicContent(section: String, titleAr: String, bodyAr: String, sourceRef: String) {
    viewModelScope.launch {
      firestoreRepo.adminSaveIslamicContent(section, titleAr, bodyAr, sourceRef)
        .onSuccess { setFeedback("تم نشر المحتوى الإسلامي بنجاح.") }
        .onFailure { setFeedback(it.localizedMessage ?: "تعذر نشر المحتوى.") }
    }
  }

  fun publishAnnouncement(titleAr: String, bodyAr: String) {
    viewModelScope.launch {
      firestoreRepo.adminPublishAnnouncement(titleAr, bodyAr)
        .onSuccess { setFeedback("تم إرسال الإشعار/الإعلان للمستخدمين.") }
        .onFailure { setFeedback(it.localizedMessage ?: "تعذر نشر الإعلان.") }
    }
  }

  fun saveAppConfig(
    latestVersionName: String,
    latestVersionCode: Int,
    minSupportedVersionCode: Int,
    releaseNotesAr: String,
    maintenanceMode: Boolean,
    proTitleAr: String = _uiState.value.appConfig?.proTitleAr ?: "MAMO PRO",
    proMonthlyPriceLabel: String = _uiState.value.appConfig?.proMonthlyPriceLabel ?: "3.99 $ / شهر",
    proYearlyPriceLabel: String = _uiState.value.appConfig?.proYearlyPriceLabel ?: "24.99 $ / سنة",
    proRechargePriceAmount: Double = _uiState.value.appConfig?.proRechargePriceAmount ?: 10.0,
    proCurrency: String = _uiState.value.appConfig?.proCurrency ?: "USD",
    proFeaturesAr: List<String> = _uiState.value.appConfig?.proFeaturesAr ?: emptyList(),
    proRechargeNotesAr: String = _uiState.value.appConfig?.proRechargeNotesAr ?: ""
  ) {
    viewModelScope.launch {
      firestoreRepo.adminSaveAppConfig(
        latestVersionName = latestVersionName,
        latestVersionCode = latestVersionCode,
        minSupportedVersionCode = minSupportedVersionCode,
        releaseNotesAr = releaseNotesAr,
        maintenanceMode = maintenanceMode,
        proTitleAr = proTitleAr,
        proMonthlyPriceLabel = proMonthlyPriceLabel,
        proYearlyPriceLabel = proYearlyPriceLabel,
        proRechargePriceAmount = proRechargePriceAmount,
        proCurrency = proCurrency,
        proFeaturesAr = proFeaturesAr,
        proRechargeNotesAr = proRechargeNotesAr
      )
        .onSuccess {
          setFeedback("تم حفظ إعدادات البرو والتكلفة والإصدار بنجاح.")
          loadDashboardData()
        }
        .onFailure { setFeedback(it.localizedMessage ?: "تعذر حفظ الإعدادات.") }
    }
  }

  fun checkAudioLink(url: String) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isCheckingLink = true, linkCheckResult = null)
      val result = quranRepo.checkAudioLink(url)
      _uiState.value = _uiState.value.copy(isCheckingLink = false, linkCheckResult = result)
    }
  }

  fun saveAdminReciter(
    id: String?,
    nameAr: String,
    nameEn: String,
    riwayah: String,
    category: String,
    serverBaseUrl: String,
    imageUrl: String?,
    licenseNote: String,
    isActive: Boolean
  ) {
    viewModelScope.launch {
      firestoreRepo.adminSaveReciter(
        id, nameAr, nameEn, riwayah, category, serverBaseUrl, imageUrl, licenseNote, isActive
      )
        .onSuccess {
          setFeedback("تم حفظ القارئ بنجاح.")
          loadDashboardData()
        }
        .onFailure { setFeedback(it.localizedMessage ?: "تعذر حفظ بيانات القارئ.") }
    }
  }

  fun saveAdminAudioTrack(
    id: String?,
    reciterId: String,
    reciterNameAr: String,
    surahNumber: Int,
    surahNameAr: String,
    riwayah: String,
    category: String,
    qualityLabel: String,
    audioUrl: String,
    licenseVerified: Boolean,
    licenseSource: String,
    lastCheckedStatus: Int,
    isActive: Boolean
  ) {
    viewModelScope.launch {
      firestoreRepo.adminSaveAudioTrack(
        id, reciterId, reciterNameAr, surahNumber, surahNameAr, riwayah, category,
        qualityLabel, audioUrl, licenseVerified, licenseSource, lastCheckedStatus, isActive
      )
        .onSuccess {
          setFeedback("تم حفظ التلاوة الصوتية بنجاح.")
          loadDashboardData()
        }
        .onFailure { setFeedback(it.localizedMessage ?: "تعذر حفظ التلاوة.") }
    }
  }

  fun toggleTrackActive(trackId: String, active: Boolean) {
    viewModelScope.launch {
      firestoreRepo.adminToggleTrackActive(trackId, active)
        .onSuccess { loadDashboardData() }
        .onFailure { setFeedback(it.localizedMessage ?: "تعذر تحديث حالة التلاوة.") }
    }
  }

  fun clearFeedback() {
    _uiState.value = _uiState.value.copy(feedbackMessage = null)
  }

  private fun setFeedback(msg: String) {
    _uiState.value = _uiState.value.copy(feedbackMessage = msg)
  }

  class Factory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      val appCtx = context.applicationContext
      val db = MamoDatabase.getInstance(appCtx)
      return AdminViewModel(
        firestoreRepo = FirestoreRepository(appCtx),
        quranRepo = QuranRepository(db.quranCacheDao()),
        prefsStore = UserPreferencesStore(appCtx),
        initialFingerprints = AppSigningFingerprintHelper.extract(appCtx),
        appContext = appCtx
      ) as T
    }
  }
}
