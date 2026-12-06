package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.InlineVoiceMicButton
import com.example.ui.viewmodel.AdminDashboardUiState

@Composable
fun AdminDashboardScreen(
  isArabic: Boolean,
  state: AdminDashboardUiState,
  onBack: () -> Unit,
  onRefresh: () -> Unit,
  onToggleUserPro: (String, Boolean) -> Unit,
  onCreateActivationCode: (String, String, Int) -> Unit,
  onPublishContent: (String, String, String, String) -> Unit,
  onPublishAnnouncement: (String, String) -> Unit,
  onSaveAppConfig: (String, Int, Int, String, Boolean) -> Unit,
  onCheckAudioLink: (String) -> Unit,
  onSaveReciter: (String?, String, String, String, String, String, String?, String, Boolean) -> Unit,
  onSaveTrack: (String?, String, String, Int, String, String, String, String, String, Boolean, String, Int, Boolean) -> Unit,
  onToggleTrackActive: (String, Boolean) -> Unit,
  onGenerateApiKey: () -> String = { "MAMO-ADM-KEY12345" },
  onSaveInvite: (String, String, String?, Boolean) -> Unit = { _, _, _, _ -> },
  onDeleteInvite: (String) -> Unit = {},
  onRevokeAdmin: (String, String?) -> Unit = { _, _ -> },
  onSaveProAndAppConfig: (
    String, Int, Int, String, Boolean, String, String, String, Double, String, List<String>, String
  ) -> Unit = { vName, vCode, mCode, notes, maint, _, _, _, _, _, _, _ ->
    onSaveAppConfig(vName, vCode, mCode, notes, maint)
  },
  onApproveUser: (String) -> Unit = {},
  onRejectUser: (String) -> Unit = {},
  onUpdateBootstrapControls: (Boolean, Boolean) -> Unit = { _, _ -> },
  externalInviteEmail: String? = null,
  onConsumeExternalInviteEmail: () -> Unit = {},
  externalAnnouncementBody: String? = null,
  onConsumeExternalAnnouncementBody: () -> Unit = {},
  onVoiceMicClick: () -> Unit = {},
  isVoiceListeningHere: Boolean = false
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  val tabs = listOf(
    if (isArabic) "الإحصائيات" else "Overview",
    if (isArabic) "طلبات الموافقة" else "Approvals",
    if (isArabic) "الأدمن ومفتاح API" else "Admins & API",
    if (isArabic) "البرو والتكلفة والمستخدمون" else "Pro & Users",
    if (isArabic) "الإشعارات والمحتوى" else "Notify & CMS",
    if (isArabic) "إدارة التلاوات" else "Audio CMS"
  )

  Column(modifier = Modifier.fillMaxSize()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = if (isArabic) "لوحة تحكم إدارة MAMO ISLAM" else "MAMO Admin Dashboard",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.primary
        )
        Text(
          text = if (state.isOfflineMode) {
            "إدارة محققة بدون إنترنت ✓ • بيانات محفوظة محلياً"
          } else {
            "إدارة شاملة • Verified Server Rules & API Key"
          },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.secondary
        )
      }
      InlineVoiceMicButton(
        tagSuffix = "admin",
        isListeningHere = isVoiceListeningHere,
        onClick = onVoiceMicClick,
        contentDescriptionText = if (isArabic) "أمر صوتي للأدمن" else "Admin Voice Command"
      )
      IconButton(onClick = onRefresh) {
        Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
      }
    }

    if (state.isOfflineMode && state.isVerifiedAdmin) {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 4.dp)
          .testTag("admin_offline_verified_banner")
      ) {
        Text(
          text = if (isArabic) {
            "تم التحقق من هويتك كمدير محلياً بدون إنترنت ✓ يمكنك تصفح البيانات المحفوظة؛ وستتم مزامنة التعديلات السحابية فور عودة الاتصال."
          } else {
            "Verified Admin Offline ✓ Viewing cached dashboard data."
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.padding(10.dp)
        )
      }
    }

    if (!state.feedbackMessage.isNullOrBlank()) {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
      ) {
        Text(state.feedbackMessage, modifier = Modifier.padding(12.dp))
      }
    }

    if (state.isLoading) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
      return
    }

    if (!state.isVerifiedAdmin) {
      Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(
          text = state.feedbackMessage ?: "الوصول مرفوض من الخادم.",
          color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.titleMedium
        )
      }
      return
    }

    ScrollableTabRow(selectedTabIndex = selectedTab) {
      tabs.forEachIndexed { idx, label ->
        Tab(
          selected = selectedTab == idx,
          onClick = { selectedTab = idx },
          text = { Text(label) },
          modifier = Modifier.testTag("admin_tab_$idx")
        )
      }
    }

    when (selectedTab) {
      0 -> AdminOverviewTab(state)
      1 -> AdminApprovalsTab(
        isArabic = isArabic,
        state = state,
        onApproveUser = onApproveUser,
        onRejectUser = onRejectUser,
        onUpdateBootstrapControls = onUpdateBootstrapControls
      )
      2 -> AdminInvitesAndKeysTab(
        state = state,
        onGenerateApiKey = onGenerateApiKey,
        onSaveInvite = onSaveInvite,
        onDeleteInvite = onDeleteInvite,
        onRevokeAdmin = onRevokeAdmin,
        externalInviteEmail = externalInviteEmail,
        onConsumeExternalInviteEmail = onConsumeExternalInviteEmail,
        onVoiceMicClick = onVoiceMicClick,
        isVoiceListeningHere = isVoiceListeningHere
      )
      3 -> AdminProPricingAndUsersTab(
        state = state,
        onToggleUserPro = onToggleUserPro,
        onCreateActivationCode = onCreateActivationCode,
        onSaveProAndAppConfig = onSaveProAndAppConfig
      )
      4 -> AdminCmsAndVersionTab(
        state = state,
        onPublishContent = onPublishContent,
        onPublishAnnouncement = onPublishAnnouncement,
        onSaveAppConfig = onSaveAppConfig,
        externalAnnouncementBody = externalAnnouncementBody,
        onConsumeExternalAnnouncementBody = onConsumeExternalAnnouncementBody,
        onVoiceMicClick = onVoiceMicClick,
        isVoiceListeningHere = isVoiceListeningHere
      )
      5 -> AdminAudioManagementTab(state, onCheckAudioLink, onSaveReciter, onSaveTrack, onToggleTrackActive)
    }
  }
}

@Composable
private fun AdminOverviewTab(state: AdminDashboardUiState) {
  val proCount = state.users.count { it.isPro }
  val pendingCount = state.users.count { it.role != "admin" && it.approvalStatus == "pending" }
  val cfg = state.appConfig
  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        StatBox("إجمالي المستخدمين", "${state.users.size}", Modifier.weight(1f))
        StatBox("طلبات بانتظار الموافقة", "$pendingCount", Modifier.weight(1f))
      }
    }
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        StatBox("مشتركو MAMO PRO", "$proCount", Modifier.weight(1f))
        StatBox(
          "تكلفة شحن البرو",
          "${cfg?.proRechargePriceAmount ?: 10.0} ${cfg?.proCurrency ?: "USD"}",
          Modifier.weight(1f)
        )
      }
    }
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        StatBox("الأدمن المنضمون", "${state.adminMembers.size + 1}", Modifier.weight(1f))
        StatBox("التلاوات المضافة", "${state.tracks.size}", Modifier.weight(1f))
      }
    }
    item {
      Text("أحدث سجلات الاستخدام والأعطال (${state.telemetryLogs.size})", style = MaterialTheme.typography.titleMedium)
    }
    items(state.telemetryLogs.take(20), key = { it.id }) { log ->
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(12.dp)) {
          Text("${log.eventType.uppercase()} • ${log.moduleName}", style = MaterialTheme.typography.labelLarge)
          Text(log.message, style = MaterialTheme.typography.bodyMedium)
        }
      }
    }
    item { Spacer(modifier = Modifier.height(72.dp)) }
  }
}

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
  Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
      Text(label, style = MaterialTheme.typography.bodyMedium)
    }
  }
}

@Composable
private fun AdminAudioManagementTab(
  state: AdminDashboardUiState,
  onCheckAudioLink: (String) -> Unit,
  onSaveReciter: (String?, String, String, String, String, String, String?, String, Boolean) -> Unit,
  onSaveTrack: (String?, String, String, Int, String, String, String, String, String, Boolean, String, Int, Boolean) -> Unit,
  onToggleTrackActive: (String, Boolean) -> Unit
) {
  var recNameAr by remember { mutableStateOf("") }
  var recNameEn by remember { mutableStateOf("") }
  var recRiwayah by remember { mutableStateOf("حفص عن عاصم") }
  var recCategory by remember { mutableStateOf("تلاوات مختارة") }
  var recServer by remember { mutableStateOf("https://") }
  var recImage by remember { mutableStateOf("") }
  var recLicense by remember { mutableStateOf("مصدر صوتي مرخص ومراجع") }

  var trkReciterId by remember { mutableStateOf("rec_afasy") }
  var trkReciterName by remember { mutableStateOf("مشاري راشد العفاسي") }
  var trkSurahNum by remember { mutableStateOf("1") }
  var trkSurahName by remember { mutableStateOf("الفاتحة") }
  var trkQuality by remember { mutableStateOf("128 kbps") }
  var trkUrl by remember { mutableStateOf("https://") }
  var trkLicenseVerified by remember { mutableStateOf(false) }

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("إضافة قارئ جديد لـ MAMO ISLAM", style = MaterialTheme.typography.titleMedium)
          OutlinedTextField(value = recNameAr, onValueChange = { recNameAr = it }, label = { Text("اسم القارئ بالعربية") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = recNameEn, onValueChange = { recNameEn = it }, label = { Text("الاسم بالإنجليزية") }, modifier = Modifier.fillMaxWidth())
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = recRiwayah, onValueChange = { recRiwayah = it }, label = { Text("الرواية") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = recCategory, onValueChange = { recCategory = it }, label = { Text("التصنيف") }, modifier = Modifier.weight(1f))
          }
          OutlinedTextField(value = recServer, onValueChange = { recServer = it }, label = { Text("رابط خادم السور (https://...)") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = recImage, onValueChange = { recImage = it }, label = { Text("رابط صورة القارئ (اختياري)") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = recLicense, onValueChange = { recLicense = it }, label = { Text("وثيقة الترخيص والمصدر") }, modifier = Modifier.fillMaxWidth())
          Button(
            onClick = {
              onSaveReciter(null, recNameAr, recNameEn, recRiwayah, recCategory, recServer, recImage.ifBlank { null }, recLicense, true)
            },
            modifier = Modifier.fillMaxWidth()
          ) { Text("حفظ القارئ") }
        }
      }
    }

    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("إضافة تلاوة وفحص الرابط (HTTP HEAD)", style = MaterialTheme.typography.titleMedium)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = trkReciterId, onValueChange = { trkReciterId = it }, label = { Text("معرف القارئ") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = trkReciterName, onValueChange = { trkReciterName = it }, label = { Text("اسم القارئ") }, modifier = Modifier.weight(1f))
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = trkSurahNum, onValueChange = { trkSurahNum = it }, label = { Text("رقم السورة") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = trkSurahName, onValueChange = { trkSurahName = it }, label = { Text("اسم السورة") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = trkQuality, onValueChange = { trkQuality = it }, label = { Text("الجودة") }, modifier = Modifier.weight(1f))
          }
          OutlinedTextField(value = trkUrl, onValueChange = { trkUrl = it }, label = { Text("رابط ملف التلاوة المباشر MP3") }, modifier = Modifier.fillMaxWidth())

          OutlinedButton(
            onClick = { onCheckAudioLink(trkUrl) },
            enabled = !state.isCheckingLink,
            modifier = Modifier.fillMaxWidth().testTag("admin_test_audio_link_button")
          ) {
            Icon(Icons.Filled.Link, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (state.isCheckingLink) "جارٍ الفحص..." else "فحص جاهزية الرابط المباشر")
          }

          state.linkCheckResult?.let { res ->
            Text(
              text = if (res.isReachable) {
                "الرابط يعمل ✓ (HTTP ${res.httpCode} • الحجم: ${res.contentLengthBytes / 1024} KB)"
              } else {
                "فشل الفحص ✗ (${res.error ?: "HTTP ${res.httpCode}"})"
              },
              color = if (res.isReachable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
              style = MaterialTheme.typography.bodyMedium
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = trkLicenseVerified, onCheckedChange = { trkLicenseVerified = it })
            Text("تمت مراجعة حقوق التلاوة ومصدرها الموثوق", style = MaterialTheme.typography.bodyMedium)
          }

          Button(
            onClick = {
              onSaveTrack(
                null,
                trkReciterId,
                trkReciterName,
                trkSurahNum.toIntOrNull() ?: 1,
                trkSurahName,
                recRiwayah,
                recCategory,
                trkQuality,
                trkUrl,
                trkLicenseVerified,
                recLicense,
                state.linkCheckResult?.httpCode ?: 0,
                true
              )
            },
            modifier = Modifier.fillMaxWidth()
          ) { Text("نشر التلاوة في التطبيق") }
        }
      }
    }

    item { Text("التلاوات المدارة (${state.tracks.size})", style = MaterialTheme.typography.titleMedium) }
    items(state.tracks, key = { it.id }) { track ->
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("${track.surahNameAr} • ${track.reciterNameAr}", style = MaterialTheme.typography.titleMedium)
            Text("${track.qualityLabel} • HTTP ${track.lastCheckedStatus}", style = MaterialTheme.typography.labelSmall)
          }
          Switch(checked = track.isActive, onCheckedChange = { onToggleTrackActive(track.id, it) })
        }
      }
    }
    item { Spacer(modifier = Modifier.height(72.dp)) }
  }
}

@Composable
private fun AdminCmsAndVersionTab(
  state: AdminDashboardUiState,
  onPublishContent: (String, String, String, String) -> Unit,
  onPublishAnnouncement: (String, String) -> Unit,
  onSaveAppConfig: (String, Int, Int, String, Boolean) -> Unit,
  externalAnnouncementBody: String? = null,
  onConsumeExternalAnnouncementBody: () -> Unit = {},
  onVoiceMicClick: () -> Unit = {},
  isVoiceListeningHere: Boolean = false
) {
  var cntSection by remember { mutableStateOf("prophets") }
  var cntTitle by remember { mutableStateOf("") }
  var cntBody by remember { mutableStateOf("") }
  var cntSource by remember { mutableStateOf("") }

  var annTitle by remember { mutableStateOf("") }
  var annBody by remember { mutableStateOf("") }

  LaunchedEffect(externalAnnouncementBody) {
    if (!externalAnnouncementBody.isNullOrBlank()) {
      annBody = externalAnnouncementBody
      if (annTitle.isBlank()) annTitle = "تنبيه من الإدارة"
      onConsumeExternalAnnouncementBody()
    }
  }

  var verName by remember { mutableStateOf(state.appConfig?.latestVersionName ?: "1.0.0") }
  var verCode by remember { mutableStateOf((state.appConfig?.latestVersionCode ?: 1).toString()) }
  var minCode by remember { mutableStateOf((state.appConfig?.minSupportedVersionCode ?: 1).toString()) }
  var verNotes by remember { mutableStateOf(state.appConfig?.releaseNotesAr.orEmpty()) }
  var maintenance by remember { mutableStateOf(state.appConfig?.maintenanceMode ?: false) }

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("إضافة محتوى إسلامي موثق", style = MaterialTheme.typography.titleMedium)
          OutlinedTextField(value = cntSection, onValueChange = { cntSection = it }, label = { Text("القسم (prophets/seerah/ruqyah/ramadan)") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = cntTitle, onValueChange = { cntTitle = it }, label = { Text("العنوان") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = cntBody, onValueChange = { cntBody = it }, label = { Text("النص الشرعي") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
          OutlinedTextField(value = cntSource, onValueChange = { cntSource = it }, label = { Text("المرجع والمصدر") }, modifier = Modifier.fillMaxWidth())
          Button(
            onClick = {
              onPublishContent(cntSection, cntTitle, cntBody, cntSource)
              cntTitle = ""; cntBody = ""; cntSource = ""
            },
            modifier = Modifier.fillMaxWidth()
          ) { Text("نشر المحتوى") }
        }
      }
    }

    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("إرسال إعلان / إشعار للمستخدمين", style = MaterialTheme.typography.titleMedium)
          OutlinedTextField(value = annTitle, onValueChange = { annTitle = it }, label = { Text("عنوان الإشعار") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(
            value = annBody,
            onValueChange = { annBody = it },
            label = { Text("نص الإشعار") },
            trailingIcon = {
              InlineVoiceMicButton(
                tagSuffix = "admin_announcement",
                isListeningHere = isVoiceListeningHere,
                onClick = onVoiceMicClick,
                contentDescriptionText = "إملاء نص الإشعار"
              )
            },
            modifier = Modifier.fillMaxWidth().testTag("admin_announcement_body_input")
          )
          Button(
            onClick = {
              onPublishAnnouncement(annTitle, annBody)
              annTitle = ""; annBody = ""
            },
            modifier = Modifier.fillMaxWidth()
          ) { Text("نشر الإعلان الآن") }
        }
      }
    }

    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("إدارة إصدارات التطبيق", style = MaterialTheme.typography.titleMedium)
          OutlinedTextField(value = verName, onValueChange = { verName = it }, label = { Text("رقم الإصدار") }, modifier = Modifier.fillMaxWidth())
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = verCode, onValueChange = { verCode = it }, label = { Text("أحدث Code") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = minCode, onValueChange = { minCode = it }, label = { Text("الحد الأدنى") }, modifier = Modifier.weight(1f))
          }
          OutlinedTextField(value = verNotes, onValueChange = { verNotes = it }, label = { Text("ملاحظات التحديث") }, modifier = Modifier.fillMaxWidth())
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("وضع الصيانة")
            Switch(checked = maintenance, onCheckedChange = { maintenance = it })
          }
          Button(
            onClick = {
              onSaveAppConfig(verName, verCode.toIntOrNull() ?: 1, minCode.toIntOrNull() ?: 1, verNotes, maintenance)
            },
            modifier = Modifier.fillMaxWidth()
          ) { Text("تحديث إعدادات الإصدار") }
        }
      }
      Spacer(modifier = Modifier.height(72.dp))
    }
  }
}
