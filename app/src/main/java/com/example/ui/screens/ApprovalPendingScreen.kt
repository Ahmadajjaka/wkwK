package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminInviteItem
import com.example.data.model.UserProfile
import com.example.ui.theme.IslamicGeometricBackground
import com.example.ui.theme.MamoThemeExtras

@Composable
fun ApprovalPendingScreen(
  isArabic: Boolean,
  isLoading: Boolean,
  userEmail: String,
  userDisplayName: String,
  userProfile: UserProfile?,
  pendingAdminInvite: AdminInviteItem? = null,
  isClaimingAdmin: Boolean = false,
  adminClaimError: String? = null,
  onClaimAdminInvite: (String) -> Unit = {},
  onRefreshStatus: () -> Unit,
  onSignOut: () -> Unit,
  onToggleLanguage: () -> Unit
) {
  BackHandler { onSignOut() }

  val extras = MamoThemeExtras.colors
  val status = userProfile?.approvalStatus ?: "pending"
  val isRejected = status == "rejected"

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .safeDrawingPadding()
      .padding(20.dp)
  ) {
    IslamicGeometricBackground()

    OutlinedButton(
      onClick = onToggleLanguage,
      modifier = Modifier
        .align(Alignment.TopEnd)
        .testTag("approval_language_button")
    ) {
      Icon(Icons.Filled.Language, contentDescription = null)
      Spacer(modifier = Modifier.width(8.dp))
      Text(if (isArabic) "English" else "العربية")
    }

    Column(
      modifier = Modifier
        .align(Alignment.Center)
        .widthIn(max = 520.dp)
        .fillMaxWidth()
        .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("approval_pending_card"),
        shape = MaterialTheme.shapes.extraLarge,
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = BorderStroke(
          1.dp,
          if (isRejected) MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
          else extras.goldAccent.copy(alpha = 0.6f)
        ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          if (isLoading && userProfile == null) {
            CircularProgressIndicator(modifier = Modifier.size(44.dp))
            Text(
              text = if (isArabic) "جارٍ التحقق من حالة موافقة الإدارة..." else "Checking admin approval status...",
              style = MaterialTheme.typography.titleMedium,
              textAlign = TextAlign.Center
            )
          } else {
            Surface(
              shape = CircleShape,
              color = if (isRejected) MaterialTheme.colorScheme.errorContainer
              else MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.size(68.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = if (isRejected) Icons.Filled.Block else Icons.Filled.HourglassTop,
                  contentDescription = null,
                  tint = if (isRejected) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(34.dp)
                )
              }
            }

            Text(
              text = when {
                isRejected && isArabic -> "تم رفض طلب الدخول"
                isRejected -> "Access Request Declined"
                isArabic -> "حسابك بانتظار موافقة الأدمن"
                else -> "Waiting for Admin Approval"
              },
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              color = if (isRejected) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
              textAlign = TextAlign.Center,
              modifier = Modifier.testTag("approval_status_title")
            )

            val resolvedName = userProfile?.displayName?.takeIf { it.isNotBlank() } ?: userDisplayName
            val resolvedEmail = userProfile?.email?.takeIf { it.isNotBlank() } ?: userEmail
            if (resolvedName.isNotBlank() || resolvedEmail.isNotBlank()) {
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  horizontalAlignment = Alignment.CenterHorizontally
                ) {
                  if (resolvedName.isNotBlank()) {
                    Text(
                      text = resolvedName,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold
                    )
                  }
                  if (resolvedEmail.isNotBlank()) {
                    Text(
                      text = resolvedEmail,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }
              }
            }

            Text(
              text = when {
                isRejected && isArabic ->
                  userProfile?.approvalNote?.takeIf { it.isNotBlank() }
                    ?: "تعذر تفعيل هذا الحساب حالياً من قبل الإدارة. يمكنك التواصل مع الأدمن أو تسجيل الخروج."
                isRejected ->
                  userProfile?.approvalNote?.takeIf { it.isNotBlank() }
                    ?: "Your sign-in request was declined by the administrator."
                isArabic ->
                  "تم إرسال طلب انضمامك إلى لوحة تحكم الأدمن. سيُفتح لك التطبيق تلقائياً فور موافقة الأدمن على طلبك."
                else ->
                  "Your access request has been sent to the admin dashboard. The app will unlock automatically once approved."
              },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center
            )

            if (!isRejected) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Icon(
                  Icons.Filled.VerifiedUser,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.size(16.dp)
                )
                Text(
                  text = if (isArabic) "تحديث فوري عند قبول الطلب" else "Live sync active",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.secondary
                )
              }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
              onClick = onRefreshStatus,
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("approval_refresh_button")
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(if (isArabic) "تحديث حالة الطلب" else "Refresh Approval Status")
            }

            OutlinedButton(
              onClick = onSignOut,
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("approval_sign_out_button")
            ) {
              Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(if (isArabic) "تسجيل الخروج" else "Sign Out")
            }
          }
        }
      }

      if (pendingAdminInvite != null) {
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
