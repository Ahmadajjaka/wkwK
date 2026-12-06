package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.util.AppSigningFingerprintsInfo

@Composable
fun SigningFingerprintsDialog(
  isArabic: Boolean,
  info: AppSigningFingerprintsInfo,
  onDismiss: () -> Unit,
  onProceedToSignIn: () -> Unit
) {
  val clipboard = LocalClipboardManager.current
  var copiedLabel by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("auth_fingerprints_dialog"),
    icon = {
      Icon(
        imageVector = Icons.Filled.Fingerprint,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(32.dp)
      )
    },
    title = {
      Text(
        text = if (isArabic) "بصمات Firebase (SHA-1 & SHA-256)" else "Firebase App Fingerprints",
        fontWeight = FontWeight.Bold
      )
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = if (isArabic) {
            "أضف هذه البصمات في Firebase Console ← Project Settings ← Your Android App لتفعيل تسجيل دخول Google، ثم اضغط متابعة:"
          } else {
            "Add these APK signing fingerprints in Firebase Console -> Project Settings -> Android App, then tap Continue:"
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        FingerprintFieldRow(
          label = "Package Name",
          value = info.packageName.ifBlank { "com.aistudio.mamoislam.k7m2nq" },
          copyTag = "copy_package_name_button",
          valueTag = "fingerprint_package_value",
          onCopy = {
            clipboard.setText(AnnotatedString(info.packageName))
            copiedLabel = "Package Name"
          }
        )

        val sha1Text = info.sha1List.joinToString("\n").ifBlank {
          if (isArabic) "غير متوفر في هذا الوضع (تأكّد على جهاز حقيقي من APK)" else "Unavailable in current environment"
        }
        FingerprintFieldRow(
          label = "SHA-1",
          value = sha1Text,
          copyTag = "copy_sha1_button",
          valueTag = "fingerprint_sha1_value",
          onCopy = {
            clipboard.setText(AnnotatedString(info.primarySha1.ifBlank { sha1Text }))
            copiedLabel = "SHA-1"
          }
        )

        val sha256Text = info.sha256List.joinToString("\n").ifBlank {
          if (isArabic) "غير متوفر في هذا الوضع (تأكّد على جهاز حقيقي من APK)" else "Unavailable in current environment"
        }
        FingerprintFieldRow(
          label = "SHA-256",
          value = sha256Text,
          copyTag = "copy_sha256_button",
          valueTag = "fingerprint_sha256_value",
          onCopy = {
            clipboard.setText(AnnotatedString(info.primarySha256.ifBlank { sha256Text }))
            copiedLabel = "SHA-256"
          }
        )

        if (!copiedLabel.isNullOrBlank()) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              Icons.Filled.Check,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp)
            )
            Text(
              text = if (isArabic) "تم نسخ $copiedLabel إلى الحافظة" else "Copied $copiedLabel",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary
            )
          }
        }

        OutlinedButton(
          onClick = {
            clipboard.setText(AnnotatedString(info.formatCombinedReport(isArabic)))
            copiedLabel = if (isArabic) "كافة البصمات" else "All Fingerprints"
          },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("copy_all_fingerprints_button")
        ) {
          Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (isArabic) "نسخ جميع البصمات دفعة واحدة" else "Copy All Fingerprints")
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onProceedToSignIn,
        modifier = Modifier.testTag("proceed_google_sign_in_button")
      ) {
        Text(if (isArabic) "متابعة تسجيل الدخول" else "Continue Sign-In")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("close_fingerprints_dialog_button")
      ) {
        Text(if (isArabic) "إغلاق" else "Close")
      }
    }
  )
}

@Composable
fun AdminSigningFingerprintsCard(
  isArabic: Boolean,
  info: AppSigningFingerprintsInfo
) {
  val clipboard = LocalClipboardManager.current
  var copiedLabel by remember { mutableStateOf<String?>(null) }

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("admin_fingerprints_card")
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (isArabic) "بصمات التوقيع للأدمن (Firebase SHA)" else "Admin APK Fingerprints (SHA-1 / SHA-256)",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold
        )
      }
      Text(
        text = if (isArabic) {
          "مخفية عن المستخدمين العاديين، ومتاحة للأدمن فقط لربط إصدارات GitHub APK بـ Firebase."
        } else {
          "Hidden from non-admin users; visible to admins only."
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      FingerprintFieldRow(
        label = "Package",
        value = info.packageName.ifBlank { "com.aistudio.mamoislam.k7m2nq" },
        copyTag = "admin_copy_package_button",
        valueTag = "admin_fingerprint_package_value",
        onCopy = {
          clipboard.setText(AnnotatedString(info.packageName))
          copiedLabel = "Package"
        }
      )
      FingerprintFieldRow(
        label = "SHA-1",
        value = info.primarySha1.ifBlank { "—" },
        copyTag = "admin_copy_sha1_button",
        valueTag = "admin_fingerprint_sha1_value",
        onCopy = {
          clipboard.setText(AnnotatedString(info.primarySha1))
          copiedLabel = "SHA-1"
        }
      )
      FingerprintFieldRow(
        label = "SHA-256",
        value = info.primarySha256.ifBlank { "—" },
        copyTag = "admin_copy_sha256_button",
        valueTag = "admin_fingerprint_sha256_value",
        onCopy = {
          clipboard.setText(AnnotatedString(info.primarySha256))
          copiedLabel = "SHA-256"
        }
      )

      if (!copiedLabel.isNullOrBlank()) {
        Text(
          text = if (isArabic) "✓ تم نسخ $copiedLabel" else "✓ Copied $copiedLabel",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary
        )
      }
    }
  }
}

@Composable
private fun FingerprintFieldRow(
  label: String,
  value: String,
  copyTag: String,
  valueTag: String,
  onCopy: () -> Unit
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(2.dp))
        SelectionContainer {
          Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.testTag(valueTag)
          )
        }
      }
      IconButton(
        onClick = onCopy,
        modifier = Modifier
          .size(48.dp)
          .testTag(copyTag)
      ) {
        Icon(
          imageVector = Icons.Filled.ContentCopy,
          contentDescription = "Copy $label",
          tint = MaterialTheme.colorScheme.primary
        )
      }
    }
  }
}
