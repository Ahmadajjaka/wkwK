package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.components.InlineVoiceMicButton
import com.example.ui.viewmodel.AdminDashboardUiState

@Composable
internal fun AdminInvitesAndKeysTab(
  state: AdminDashboardUiState,
  onGenerateApiKey: () -> String,
  onSaveInvite: (email: String, apiKey: String, labelAr: String?, isActive: Boolean) -> Unit,
  onDeleteInvite: (inviteId: String) -> Unit,
  onRevokeAdmin: (adminUid: String, inviteId: String?) -> Unit,
  externalInviteEmail: String? = null,
  onConsumeExternalInviteEmail: () -> Unit = {},
  onVoiceMicClick: () -> Unit = {},
  isVoiceListeningHere: Boolean = false
) {
  var emailInput by remember { mutableStateOf("") }
  var apiKeyInput by remember { mutableStateOf(onGenerateApiKey()) }
  var labelInput by remember { mutableStateOf("مشرف إضافي") }

  LaunchedEffect(externalInviteEmail) {
    if (!externalInviteEmail.isNullOrBlank()) {
      emailInput = externalInviteEmail
      onConsumeExternalInviteEmail()
    }
  }

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Key, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "إدراج إيميل الأدمن ومفتاح API في قاعدة البيانات",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
          }
          Text(
            text = "أدرج البريد الإلكتروني للأدمن ومفتاح API الخاص به؛ وعند تسجيل دخوله بحساب Google وإدخاله المفتاح تظهر له لوحة التحكم الشاملة.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          OutlinedTextField(
            value = emailInput,
            onValueChange = { emailInput = it },
            label = { Text("البريد الإلكتروني للأدمن (Gmail / Google)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            trailingIcon = {
              InlineVoiceMicButton(
                tagSuffix = "admin_email",
                isListeningHere = isVoiceListeningHere,
                onClick = onVoiceMicClick,
                contentDescriptionText = "إملاء بريد الأدمن"
              )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("admin_invite_email_input")
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            OutlinedTextField(
              value = apiKeyInput,
              onValueChange = { apiKeyInput = it },
              label = { Text("مفتاح API للأدمن (8 أحرف فأكثر)") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("admin_invite_apikey_input")
            )
            OutlinedButton(
              onClick = { apiKeyInput = onGenerateApiKey() },
              modifier = Modifier.testTag("admin_generate_apikey_button")
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("توليد")
            }
          }
          OutlinedTextField(
            value = labelInput,
            onValueChange = { labelInput = it },
            label = { Text("صفة المشرف (اختياري)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          Button(
            onClick = {
              onSaveInvite(emailInput, apiKeyInput, labelInput.ifBlank { null }, true)
              emailInput = ""
              apiKeyInput = onGenerateApiKey()
            },
            enabled = emailInput.contains("@") && apiKeyInput.trim().length >= 8,
            modifier = Modifier.fillMaxWidth().testTag("admin_save_invite_button")
          ) {
            Text("حفظ الأدمن ومفتاح API في القاعدة")
          }
        }
      }
    }

    item {
      Text(
        text = "دعوات الأدمن المسجلة (${state.invites.size})",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
      )
    }
    if (state.invites.isEmpty()) {
      item {
        Text(
          text = "لا توجد دعوات أدمن إضافية بعد.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    } else {
      items(state.invites, key = { it.id }) { inv ->
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(inv.email, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              if (!inv.labelAr.isNullOrBlank()) {
                Text(inv.labelAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
              }
              Text("API Key: ${inv.apiKey}", style = MaterialTheme.typography.bodySmall)
              val statusText = when {
                !inv.isActive -> "معطّل"
                !inv.claimedByUid.isNullOrBlank() -> "انضم وفعّل لوحة التحكم ✓"
                else -> "بانتظار دخول الأدمن وإدخال المفتاح"
              }
              Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = if (!inv.claimedByUid.isNullOrBlank() && inv.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              Switch(
                checked = inv.isActive,
                onCheckedChange = { active -> onSaveInvite(inv.email, inv.apiKey, inv.labelAr, active) }
              )
              IconButton(
                onClick = { onDeleteInvite(inv.id) },
                modifier = Modifier.size(48.dp)
              ) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete Invite", tint = MaterialTheme.colorScheme.error)
              }
            }
          }
        }
      }
    }

    item {
      Text(
        text = "الأدمن المنضمّون الفعليون (${state.adminMembers.size})",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
      )
    }
    items(state.adminMembers, key = { it.id }) { member ->
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(member.email, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Text("UID: ${member.uid.take(12)}...", style = MaterialTheme.typography.labelSmall)
            }
          }
          OutlinedButton(
            onClick = { onRevokeAdmin(member.uid, member.inviteId) },
            modifier = Modifier.testTag("admin_revoke_${member.uid}")
          ) {
            Text("سحب الصلاحية")
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(72.dp)) }
  }
}

@Composable
internal fun AdminProPricingAndUsersTab(
  state: AdminDashboardUiState,
  onToggleUserPro: (String, Boolean) -> Unit,
  onCreateActivationCode: (String, String, Int) -> Unit,
  onSaveProAndAppConfig: (
    latestVersionName: String,
    latestVersionCode: Int,
    minSupportedVersionCode: Int,
    releaseNotesAr: String,
    maintenanceMode: Boolean,
    proTitleAr: String,
    proMonthlyPriceLabel: String,
    proYearlyPriceLabel: String,
    proRechargePriceAmount: Double,
    proCurrency: String,
    proFeaturesAr: List<String>,
    proRechargeNotesAr: String
  ) -> Unit
) {
  val cfg = state.appConfig
  var proTitle by remember(cfg?.proTitleAr) { mutableStateOf(cfg?.proTitleAr ?: "MAMO PRO") }
  var rechargeAmount by remember(cfg?.proRechargePriceAmount) {
    mutableStateOf((cfg?.proRechargePriceAmount ?: 10.0).toString())
  }
  var currency by remember(cfg?.proCurrency) { mutableStateOf(cfg?.proCurrency ?: "USD") }
  var monthlyPrice by remember(cfg?.proMonthlyPriceLabel) {
    mutableStateOf(cfg?.proMonthlyPriceLabel ?: "3.99 $ / شهر")
  }
  var yearlyPrice by remember(cfg?.proYearlyPriceLabel) {
    mutableStateOf(cfg?.proYearlyPriceLabel ?: "24.99 $ / سنة")
  }
  var featuresText by remember(cfg?.proFeaturesAr) {
    mutableStateOf(
      if (!cfg?.proFeaturesAr.isNullOrEmpty()) cfg!!.proFeaturesAr.joinToString("\n")
      else listOf(
        "حزم التنزيل الكاملة للمصحف بجودات عالية وبدون إنترنت",
        "مساعد MAMO AI المتقدم ومزامنة ختمات غير محدودة",
        "رموز تفعيل فورية وأولوية الدعم السحابي"
      ).joinToString("\n")
    )
  }
  var rechargeNotes by remember(cfg?.proRechargeNotesAr) {
    mutableStateOf(cfg?.proRechargeNotesAr ?: "تواصل مع الإدارة لشحن رصيد MAMO PRO واستلام رمز التفعيل.")
  }

  var newCode by remember { mutableStateOf("") }
  var planTier by remember { mutableStateOf("pro_annual") }
  var durationDays by remember { mutableStateOf("365") }

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "تحديد ميزات البرو (MAMO PRO) وتكلفة الشحن",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
          }
          OutlinedTextField(
            value = proTitle,
            onValueChange = { proTitle = it },
            label = { Text("اسم باقة البرو") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("admin_pro_title_input")
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = rechargeAmount,
              onValueChange = { txt -> rechargeAmount = txt.filter { ch -> ch.isDigit() || ch == '.' } },
              label = { Text("تكلفة الشحن") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("admin_pro_recharge_amount_input")
            )
            OutlinedTextField(
              value = currency,
              onValueChange = { currency = it },
              label = { Text("العملة (USD/SYP/SAR)") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("admin_pro_currency_input")
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = monthlyPrice,
              onValueChange = { monthlyPrice = it },
              label = { Text("السعر الشهري") },
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
              value = yearlyPrice,
              onValueChange = { yearlyPrice = it },
              label = { Text("السعر السنوي") },
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
          }
          OutlinedTextField(
            value = featuresText,
            onValueChange = { featuresText = it },
            label = { Text("ميزات البرو (كل سطر ميزة)") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth().testTag("admin_pro_features_input")
          )
          OutlinedTextField(
            value = rechargeNotes,
            onValueChange = { rechargeNotes = it },
            label = { Text("ملاحظات / طريقة الشحن للمستخدمين") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
          )
          Button(
            onClick = {
              val features = featuresText.lines().map { it.trim() }.filter { it.isNotBlank() }
              onSaveProAndAppConfig(
                cfg?.latestVersionName ?: "1.0.0",
                cfg?.latestVersionCode ?: 1,
                cfg?.minSupportedVersionCode ?: 1,
                cfg?.releaseNotesAr.orEmpty(),
                cfg?.maintenanceMode ?: false,
                proTitle.ifBlank { "MAMO PRO" },
                monthlyPrice,
                yearlyPrice,
                rechargeAmount.toDoubleOrNull() ?: 10.0,
                currency.ifBlank { "USD" },
                features,
                rechargeNotes
              )
            },
            modifier = Modifier.fillMaxWidth().testTag("admin_save_pro_config_button")
          ) {
            Text("حفظ ميزات البرو وتكلفة الشحن")
          }
        }
      }
    }

    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("إنشاء رمز تفعيل / شحن MAMO PRO جديد", style = MaterialTheme.typography.titleMedium)
          OutlinedTextField(
            value = newCode,
            onValueChange = { newCode = it },
            label = { Text("الرمز (مثال: MAMO-PRO-2026)") },
            modifier = Modifier.fillMaxWidth().testTag("admin_new_code_input")
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = planTier,
              onValueChange = { planTier = it },
              label = { Text("الخطة") },
              modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
              value = durationDays,
              onValueChange = { durationDays = it },
              label = { Text("الأيام") },
              modifier = Modifier.weight(1f)
            )
          }
          Button(
            onClick = {
              onCreateActivationCode(newCode, planTier, durationDays.toIntOrNull() ?: 365)
              newCode = ""
            },
            modifier = Modifier.fillMaxWidth().testTag("admin_create_code_button")
          ) {
            Text("حفظ وتوليد الرمز")
          }
        }
      }
    }

    item { Text("قائمة المستخدمين (${state.users.size})", style = MaterialTheme.typography.titleMedium) }
    items(state.users, key = { it.id }) { user ->
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(user.displayName, style = MaterialTheme.typography.titleMedium)
            Text(user.email, style = MaterialTheme.typography.bodyMedium)
            Text("الخطة: ${user.proPlan}", style = MaterialTheme.typography.labelSmall)
          }
          Switch(
            checked = user.isPro,
            onCheckedChange = { enabled -> onToggleUserPro(user.id, enabled) }
          )
        }
      }
    }

    item { Text("رموز التفعيل (${state.codes.size})", style = MaterialTheme.typography.titleMedium) }
    items(state.codes, key = { it.id }) { code ->
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(12.dp)) {
          Text("${code.codeLabel} • ${code.durationDays} يوم", style = MaterialTheme.typography.titleMedium)
          Text(if (code.isUsed) "مستخدم بواسطة: ${code.usedByUid}" else "متاح للاستخدام", style = MaterialTheme.typography.labelSmall)
        }
      }
    }
    item { Spacer(modifier = Modifier.height(72.dp)) }
  }
}
