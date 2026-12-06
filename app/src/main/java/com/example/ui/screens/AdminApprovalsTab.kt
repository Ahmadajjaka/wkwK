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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfile
import com.example.ui.components.AdminSigningFingerprintsCard
import com.example.ui.viewmodel.AdminDashboardUiState
import com.example.util.AppSigningFingerprintHelper

@Composable
internal fun AdminApprovalsTab(
  isArabic: Boolean,
  state: AdminDashboardUiState,
  onApproveUser: (String) -> Unit,
  onRejectUser: (String) -> Unit,
  onUpdateBootstrapControls: (requireApproval: Boolean, showLoginFingerprints: Boolean) -> Unit
) {
  val context = LocalContext.current
  val fingerprints = remember(state.signingFingerprints, context) {
    state.signingFingerprints ?: AppSigningFingerprintHelper.extract(context)
  }
  val requireApproval = state.appBootstrap?.requireApproval ?: true
  val showLoginFingerprints = state.appBootstrap?.showLoginFingerprints ?: false

  val nonAdminUsers = state.users.filter { it.role != "admin" }
  val pendingUsers = nonAdminUsers.filter { it.approvalStatus == "pending" }
  val reviewedUsers = nonAdminUsers.filter { it.approvalStatus != "pending" }

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (isArabic) "بوابة الموافقة وإخفاء البصمات" else "Approval Gate & Fingerprints Visibility",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
              Text(
                text = if (isArabic) "طلب موافقة الأدمن لكل مستخدم بعدي" else "Require Admin Approval for All Users",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
              )
              Text(
                text = if (isArabic) {
                  "كل من يسجل الدخول بعد الأدمن ينتظر قبولك ولا يدخل التطبيق قبل الموافقة."
                } else {
                  "Users signing in must wait for admin approval."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Switch(
              checked = requireApproval,
              onCheckedChange = { checked -> onUpdateBootstrapControls(checked, showLoginFingerprints) },
              modifier = Modifier.testTag("admin_require_approval_switch")
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
              Text(
                text = if (isArabic) "إظهار البصمات عند تسجيل الدخول" else "Show Fingerprints on Sign-In",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
              )
              Text(
                text = if (isArabic) {
                  "معطّل تلقائياً بعد دخول الأدمن حتى لا تظهر البصمات لأي مستخدم آخر."
                } else {
                  "Automatically off after admin login so non-admins cannot view SHA keys."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Switch(
              checked = showLoginFingerprints,
              onCheckedChange = { checked -> onUpdateBootstrapControls(requireApproval, checked) },
              modifier = Modifier.testTag("admin_show_login_fingerprints_switch")
            )
          }
        }
      }
    }

    item {
      AdminSigningFingerprintsCard(isArabic = isArabic, info = fingerprints)
    }

    item {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.HowToReg, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
          text = if (isArabic) "طلبات الموافقة المعلقة (${pendingUsers.size})" else "Pending Approval Requests (${pendingUsers.size})",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold
        )
      }
    }

    if (pendingUsers.isEmpty()) {
      item {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
          Text(
            text = if (isArabic) "لا توجد طلبات موافقة معلقة حالياً." else "No pending approval requests right now.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(14.dp)
          )
        }
      }
    } else {
      items(pendingUsers, key = { "pending_${it.id}" }) { user ->
        UserApprovalRequestCard(
          isArabic = isArabic,
          user = user,
          onApprove = { onApproveUser(user.id) },
          onReject = { onRejectUser(user.id) }
        )
      }
    }

    if (reviewedUsers.isNotEmpty()) {
      item {
        Text(
          text = if (isArabic) "الحسابات التي تمت مراجعتها (${reviewedUsers.size})" else "Reviewed Accounts (${reviewedUsers.size})",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold
        )
      }
      items(reviewedUsers, key = { "reviewed_${it.id}" }) { user ->
        UserApprovalRequestCard(
          isArabic = isArabic,
          user = user,
          onApprove = { onApproveUser(user.id) },
          onReject = { onRejectUser(user.id) }
        )
      }
    }

    item { Spacer(modifier = Modifier.height(72.dp)) }
  }
}

@Composable
private fun UserApprovalRequestCard(
  isArabic: Boolean,
  user: UserProfile,
  onApprove: () -> Unit,
  onReject: () -> Unit
) {
  val isPending = user.approvalStatus == "pending"
  val isApproved = user.approvalStatus == "approved"

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(
      width = 1.dp,
      color = when {
        isPending -> MaterialTheme.colorScheme.secondary
        isApproved -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
        else -> MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
      }
    )
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = user.displayName.ifBlank { "مستخدم جديد" },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = user.email,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Surface(
          shape = MaterialTheme.shapes.small,
          color = when {
            isPending -> MaterialTheme.colorScheme.secondaryContainer
            isApproved -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.errorContainer
          }
        ) {
          Text(
            text = when {
              isPending && isArabic -> "بانتظار الموافقة"
              isPending -> "Pending"
              isApproved && isArabic -> "مقبول ✓"
              isApproved -> "Approved ✓"
              isArabic -> "مرفوض"
              else -> "Rejected"
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
          )
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        if (!isApproved) {
          Button(
            onClick = onApprove,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("approve_user_${user.id}")
          ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (isArabic) "قبول" else "Approve")
          }
        }
        if (isPending || isApproved) {
          OutlinedButton(
            onClick = onReject,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("reject_user_${user.id}")
          ) {
            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (isArabic) (if (isApproved) "إيقاف / رفض" else "رفض") else "Reject")
          }
        }
      }
    }
  }
}
