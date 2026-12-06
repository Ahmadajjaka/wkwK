package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.example.data.model.AppConfigItem
import com.example.data.model.UserProfile
import com.example.ui.components.InlineVoiceMicButton

@Composable
fun ProSubscriptionScreen(
  isArabic: Boolean,
  userProfile: UserProfile?,
  isBusy: Boolean,
  statusMessage: String?,
  onRedeemCode: (String) -> Unit,
  onRestoreEntitlement: () -> Unit,
  appConfig: AppConfigItem? = null,
  externalCode: String? = null,
  onConsumeExternalCode: () -> Unit = {},
  onVoiceMicClick: () -> Unit = {},
  isVoiceListeningHere: Boolean = false
) {
  var codeInput by remember { mutableStateOf("") }
  LaunchedEffect(externalCode) {
    if (!externalCode.isNullOrBlank()) {
      codeInput = externalCode
      onConsumeExternalCode()
    }
  }
  val isPro = userProfile?.isPro == true
  val proTitle = appConfig?.proTitleAr?.takeIf { it.isNotBlank() } ?: "MAMO PRO"
  val rechargeAmount = appConfig?.proRechargePriceAmount ?: 10.0
  val currency = appConfig?.proCurrency?.takeIf { it.isNotBlank() } ?: "USD"
  val monthlyPrice = appConfig?.proMonthlyPriceLabel?.takeIf { it.isNotBlank() }
  val yearlyPrice = appConfig?.proYearlyPriceLabel?.takeIf { it.isNotBlank() }
  val proFeatures = appConfig?.proFeaturesAr?.takeIf { it.isNotEmpty() } ?: listOf(
    "حزم التنزيل الكاملة للمصحف بجودات متعددة",
    "أولوية المزامنة السحابية ومزايا المتابعة المتقدمة لـ MAMO AI",
    "إدارة التفعيل الفوري عبر رموز التفعيل أو الشحن المباشر من الإدارة"
  )

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    item {
      Card(
        colors = CardDefaults.cardColors(
          containerColor = if (isPro) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer
        )
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Filled.WorkspacePremium,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(proTitle, style = MaterialTheme.typography.headlineMedium)
              Text(
                text = if (isPro) {
                  if (isArabic) "الحساب مفعّل (${userProfile?.proPlan})" else "Active (${userProfile?.proPlan})"
                } else {
                  if (isArabic) "النسخة المجانية الكاملة للقرآن والأذكار" else "Free Core Plan"
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
              )
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(
              onClick = {},
              label = {
                Text(
                  text = if (isArabic) "تكلفة الشحن: $rechargeAmount $currency" else "Recharge: $rechargeAmount $currency",
                  fontWeight = FontWeight.Bold
                )
              },
              modifier = Modifier.testTag("pro_recharge_price_chip")
            )
            if (monthlyPrice != null) {
              AssistChip(onClick = {}, label = { Text(monthlyPrice) })
            }
            if (yearlyPrice != null) {
              AssistChip(onClick = {}, label = { Text(yearlyPrice) })
            }
          }
          if (!appConfig?.proRechargeNotesAr.isNullOrBlank()) {
            Text(
              text = appConfig!!.proRechargeNotesAr!!,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer
            )
          }
        }
      }
    }

    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = if (isArabic) "النسخة المجانية (متاحة دائماً للجميع):" else "Free Forever Core:",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
          )
          ProBullet("قراءة القرآن الكريم كاملاً بالرسم العثماني والتفسير الميسر")
          ProBullet("جميع الأذكار الصحيحة والسبحة الإلكترونية ومواقيت الصلاة والقبلة")
          ProBullet("الاستماع لتلاوات 15+ قارئاً وتنزيل السور الأساسية")

          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = if (isArabic) "مزايا $proTitle الإضافية:" else "$proTitle Extras:",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary
          )
          proFeatures.forEach { feat ->
            ProBullet(feat)
          }
        }
      }
    }

    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = if (isArabic) "تفعيل عبر رمز MAMO PRO" else "Redeem Activation Code",
            style = MaterialTheme.typography.titleMedium
          )
          OutlinedTextField(
            value = codeInput,
            onValueChange = { codeInput = it },
            modifier = Modifier.fillMaxWidth().testTag("pro_code_input"),
            label = { Text(if (isArabic) "أدخل رمز التفعيل" else "Enter activation code") },
            trailingIcon = {
              InlineVoiceMicButton(
                tagSuffix = "pro",
                isListeningHere = isVoiceListeningHere,
                onClick = onVoiceMicClick,
                contentDescriptionText = if (isArabic) "إملاء رمز التفعيل" else "Dictate Activation Code"
              )
            },
            singleLine = true
          )
          if (!statusMessage.isNullOrBlank()) {
            Text(
              text = statusMessage,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.primary
            )
          }
          Button(
            onClick = { onRedeemCode(codeInput) },
            enabled = !isBusy && codeInput.isNotBlank(),
            modifier = Modifier.fillMaxWidth().testTag("pro_redeem_button")
          ) {
            if (isBusy) CircularProgressIndicator(modifier = Modifier.size(20.dp))
            else Text(if (isArabic) "تفعيل الرمز الآن" else "Activate Code")
          }
          OutlinedButton(
            onClick = onRestoreEntitlement,
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth().testTag("pro_restore_button")
          ) {
            Icon(Icons.Filled.Restore, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (isArabic) "استعادة المشتريات / مزامنة الاشتراك" else "Restore Purchases / Sync")
          }
        }
      }
      Spacer(modifier = Modifier.height(76.dp))
    }
  }
}

@Composable
private fun ProBullet(text: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Icon(
      Icons.Filled.CheckCircle,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(18.dp)
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(text, style = MaterialTheme.typography.bodyMedium)
  }
}
