package com.example

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.Signature
import android.content.pm.SigningInfo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppBootstrapStatus
import com.example.data.model.UserProfile
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.ApprovalPendingScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.MamoIslamTheme
import com.example.ui.viewmodel.AdminDashboardUiState
import com.example.ui.viewmodel.MainUiState
import com.example.util.AppSigningFingerprintHelper
import com.example.util.AppSigningFingerprintsInfo
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h900dp")
class ApprovalAndFingerprintsRobolectricTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Before
  fun ensureFirebaseInit() {
    val ctx = ApplicationProvider.getApplicationContext<Context>()
    if (FirebaseApp.getApps(ctx).isEmpty()) {
      FirebaseApp.initializeApp(ctx)
    }
  }

  @Test
  fun `fingerprint helper formats colon separated uppercase hex and extracts package info`() {
    val formatted = AppSigningFingerprintHelper.formatFingerprintBytes(
      byteArrayOf(0x0A.toByte(), 0xFF.toByte(), 0x10.toByte(), 0x05.toByte())
    )
    assertEquals("0A:FF:10:05", formatted)

    val context = ApplicationProvider.getApplicationContext<Context>()
    val shadowPm = Shadows.shadowOf(context.packageManager)
    val pkgInfo = PackageInfo().apply {
      packageName = context.packageName
      val fakeCert = Signature(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8))
      @Suppress("DEPRECATION")
      signatures = arrayOf(fakeCert)
      signingInfo = SigningInfo()
    }
    shadowPm.installPackage(pkgInfo)

    val info = AppSigningFingerprintHelper.extract(context)
    assertEquals(context.packageName, info.packageName)
    assertTrue(info.formatCombinedReport(true).contains(context.packageName))
  }

  @Test
  fun `auth screen shows SHA-1 and SHA-256 fingerprints dialog on sign in click before admin bootstrap`() {
    val sampleFingerprints = AppSigningFingerprintsInfo(
      packageName = "com.aistudio.mamoislam.k7m2nq",
      sha1List = listOf("AA:BB:CC:11:22:33:44:55:66:77:88:99:00:11:22:33:44:55:66:77"),
      sha256List = listOf("11:22:33:44:55:66:77:88:99:AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99:AA:BB:CC:DD:EE:FF:00"),
      firebaseProjectId = "mamo-islam-test"
    )

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(412.dp, 900.dp)) {
          AuthScreen(
            isArabic = true,
            isBusy = false,
            errorMessage = null,
            onSetBusy = { _, _ -> },
            onSignedIn = {},
            onContinueAsGuest = {},
            onToggleLanguage = {},
            showFingerprintsOnLogin = true,
            allowGuestMode = true,
            fingerprintsInfoOverride = sampleFingerprints,
            enableSilentAutoSignIn = false
          )
        }
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("guest_sign_in_button").assertIsDisplayed()
    composeRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("auth_fingerprints_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("fingerprint_package_value")
      .assertTextContains("com.aistudio.mamoislam.k7m2nq")
    composeRule.onNodeWithTag("fingerprint_sha1_value")
      .assertTextContains("AA:BB:CC:11", substring = true)
    composeRule.onNodeWithTag("fingerprint_sha256_value")
      .assertTextContains("11:22:33:44", substring = true)
    composeRule.onNodeWithTag("copy_all_fingerprints_button").assertIsDisplayed()
    composeRule.onNodeWithTag("proceed_google_sign_in_button").assertIsDisplayed()
    composeRule.onNodeWithTag("close_fingerprints_dialog_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("auth_fingerprints_dialog").assertDoesNotExist()
  }

  @Test
  fun `auth screen hides fingerprints and guest button after admin lock`() {
    val sampleFingerprints = AppSigningFingerprintsInfo(
      packageName = "com.aistudio.mamoislam.k7m2nq",
      sha1List = listOf("AA:BB:CC:11"),
      sha256List = listOf("11:22:33:44")
    )

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(412.dp, 900.dp)) {
          AuthScreen(
            isArabic = true,
            isBusy = false,
            errorMessage = "خطأ تجريبي",
            onSetBusy = { _, _ -> },
            onSignedIn = {},
            onContinueAsGuest = {},
            onToggleLanguage = {},
            showFingerprintsOnLogin = false,
            allowGuestMode = false,
            fingerprintsInfoOverride = sampleFingerprints,
            enableSilentAutoSignIn = false
          )
        }
      }
    }
    composeRule.waitForIdle()

    // Neither error card fingerprint button nor guest entry should exist for subsequent users
    composeRule.onNodeWithTag("show_fingerprints_after_error_button").assertDoesNotExist()
    composeRule.onNodeWithTag("guest_sign_in_button").assertDoesNotExist()
    composeRule.onNodeWithTag("auth_fingerprints_dialog").assertDoesNotExist()
  }

  @Test
  fun `approval pending screen blocks non admin users without exposing fingerprints`() {
    var refreshClicked = false
    var signOutClicked = false

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(412.dp, 900.dp)) {
          ApprovalPendingScreen(
            isArabic = true,
            isLoading = false,
            userEmail = "second.user@gmail.com",
            userDisplayName = "مستخدم ثاني",
            userProfile = UserProfile(
              id = "u2",
              userId = "u2",
              email = "second.user@gmail.com",
              displayName = "مستخدم ثاني",
              role = "user",
              approvalStatus = "pending"
            ),
            onRefreshStatus = { refreshClicked = true },
            onSignOut = { signOutClicked = true },
            onToggleLanguage = {}
          )
        }
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("approval_pending_card").assertIsDisplayed()
    composeRule.onNodeWithTag("approval_status_title").assertTextContains("بانتظار موافقة الأدمن", substring = true)
    composeRule.onNodeWithTag("auth_fingerprints_dialog").assertDoesNotExist()
    composeRule.onNodeWithTag("admin_fingerprints_card").assertDoesNotExist()

    composeRule.onNodeWithTag("approval_refresh_button").performClick()
    composeRule.onNodeWithTag("approval_sign_out_button").performClick()
    composeRule.waitForIdle()

    assertTrue(refreshClicked)
    assertTrue(signOutClicked)
  }

  @Test
  fun `main ui state approval gate allows verified admin and approved user, blocks pending or rejected user`() {
    val pendingProfile = UserProfile(id = "u2", userId = "u2", role = "user", approvalStatus = "pending")
    val rejectedProfile = pendingProfile.copy(approvalStatus = "rejected")
    val approvedProfile = pendingProfile.copy(approvalStatus = "approved")
    val adminProfile = UserProfile(id = "adm1", userId = "adm1", role = "admin", approvalStatus = "approved")

    assertTrue(
      MainUiState.computeRequiresApprovalGate(
        hasSignedInUser = true,
        isVerifiedAdmin = false,
        isProfileLoading = true,
        userProfile = null,
        requireUserApproval = true
      )
    )
    assertTrue(
      MainUiState.computeRequiresApprovalGate(
        hasSignedInUser = true,
        isVerifiedAdmin = false,
        isProfileLoading = false,
        userProfile = pendingProfile,
        requireUserApproval = true
      )
    )
    assertTrue(
      MainUiState.computeRequiresApprovalGate(
        hasSignedInUser = true,
        isVerifiedAdmin = false,
        isProfileLoading = false,
        userProfile = rejectedProfile,
        requireUserApproval = true
      )
    )
    assertFalse(
      MainUiState.computeRequiresApprovalGate(
        hasSignedInUser = true,
        isVerifiedAdmin = false,
        isProfileLoading = false,
        userProfile = approvedProfile,
        requireUserApproval = true
      )
    )
    assertFalse(
      MainUiState.computeRequiresApprovalGate(
        hasSignedInUser = true,
        isVerifiedAdmin = true,
        isProfileLoading = false,
        userProfile = adminProfile,
        requireUserApproval = true
      )
    )
    assertFalse(
      MainUiState.computeRequiresApprovalGate(
        hasSignedInUser = false,
        isVerifiedAdmin = false,
        isProfileLoading = false,
        userProfile = null,
        requireUserApproval = true
      )
    )
  }

  @Test
  fun `admin dashboard approvals tab shows fingerprints, pending users, and triggers approve reject callbacks`() {
    var approvedUid = ""
    var rejectedUid = ""
    var updatedReqApproval: Boolean? = null
    var updatedShowFp: Boolean? = null

    val sampleFingerprints = AppSigningFingerprintsInfo(
      packageName = "com.aistudio.mamoislam.k7m2nq",
      sha1List = listOf("AA:BB:CC:DD"),
      sha256List = listOf("11:22:33:44")
    )

    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(412.dp, 900.dp)) {
          AdminDashboardScreen(
            isArabic = true,
            state = AdminDashboardUiState(
              isLoading = false,
              isVerifiedAdmin = true,
              users = listOf(
                UserProfile(
                  id = "u_pending",
                  userId = "u_pending",
                  email = "pending@gmail.com",
                  displayName = "طالب دخول",
                  role = "user",
                  approvalStatus = "pending"
                ),
                UserProfile(
                  id = "u_approved",
                  userId = "u_approved",
                  email = "ok@gmail.com",
                  displayName = "مستخدم مقبول",
                  role = "user",
                  approvalStatus = "approved"
                )
              ),
              appBootstrap = AppBootstrapStatus(
                id = "public",
                adminBootstrapped = true,
                requireApproval = true,
                showLoginFingerprints = false
              ),
              signingFingerprints = sampleFingerprints
            ),
            onBack = {},
            onRefresh = {},
            onToggleUserPro = { _, _ -> },
            onCreateActivationCode = { _, _, _ -> },
            onPublishContent = { _, _, _, _ -> },
            onPublishAnnouncement = { _, _ -> },
            onSaveAppConfig = { _, _, _, _, _ -> },
            onCheckAudioLink = {},
            onSaveReciter = { _, _, _, _, _, _, _, _, _ -> },
            onSaveTrack = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
            onToggleTrackActive = { _, _ -> },
            onApproveUser = { approvedUid = it },
            onRejectUser = { rejectedUid = it },
            onUpdateBootstrapControls = { req, fp ->
              updatedReqApproval = req
              updatedShowFp = fp
            }
          )
        }
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithText("طلبات الموافقة").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("admin_fingerprints_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("admin_fingerprint_sha1_value").assertTextContains("AA:BB:CC:DD")
    composeRule.onNodeWithTag("approve_user_u_pending").performScrollTo().performClick()
    composeRule.onNodeWithTag("reject_user_u_pending").performScrollTo().performClick()
    composeRule.onNodeWithTag("admin_show_login_fingerprints_switch").performScrollTo().performClick()
    composeRule.waitForIdle()

    assertEquals("u_pending", approvedUid)
    assertEquals("u_pending", rejectedUid)
    assertEquals(true, updatedReqApproval)
    assertEquals(true, updatedShowFp)
  }

  @Test
  fun `offline admin attestation verifies matching uid and verified email while rejecting mismatches`() {
    val emptyPrefs = com.example.data.local.LocalAppSettings()
    assertTrue(
      com.example.data.repository.FirestoreRepository.evaluateOfflineAdminEligibility(
        currentUid = "uid_primary",
        currentEmail = com.example.data.repository.FirestoreRepository.ADMIN_EMAIL.lowercase(),
        isEmailVerified = true,
        settings = emptyPrefs
      )
    )
    assertFalse(
      com.example.data.repository.FirestoreRepository.evaluateOfflineAdminEligibility(
        currentUid = "uid_primary",
        currentEmail = com.example.data.repository.FirestoreRepository.ADMIN_EMAIL,
        isEmailVerified = false,
        settings = emptyPrefs
      )
    )

    val attestedPrefs = emptyPrefs.copy(
      verifiedAdminUid = "uid_invited_77",
      verifiedAdminEmail = "co.admin@example.com",
      verifiedAdminRole = "invited_admin",
      verifiedAdminAtMs = 123456L
    )
    assertTrue(
      com.example.data.repository.FirestoreRepository.evaluateOfflineAdminEligibility(
        currentUid = "uid_invited_77",
        currentEmail = "CO.ADMIN@EXAMPLE.COM",
        isEmailVerified = true,
        settings = attestedPrefs
      )
    )
    assertFalse(
      com.example.data.repository.FirestoreRepository.evaluateOfflineAdminEligibility(
        currentUid = "uid_other_99",
        currentEmail = "co.admin@example.com",
        isEmailVerified = true,
        settings = attestedPrefs
      )
    )
    assertFalse(
      com.example.data.repository.FirestoreRepository.evaluateOfflineAdminEligibility(
        currentUid = "uid_invited_77",
        currentEmail = "attacker@example.com",
        isEmailVerified = true,
        settings = attestedPrefs
      )
    )
    assertFalse(
      com.example.data.repository.FirestoreRepository.evaluateOfflineAdminEligibility(
        currentUid = "uid_invited_77",
        currentEmail = "co.admin@example.com",
        isEmailVerified = false,
        settings = attestedPrefs
      )
    )
  }

  @Test
  fun `admin dashboard shows offline verified banner when opened without internet`() {
    composeRule.setContent {
      MamoIslamTheme(darkTheme = false, isArabic = true) {
        Box(modifier = Modifier.size(412.dp, 900.dp)) {
          AdminDashboardScreen(
            isArabic = true,
            state = AdminDashboardUiState(
              isLoading = false,
              isVerifiedAdmin = true,
              isOfflineMode = true
            ),
            onBack = {},
            onRefresh = {},
            onToggleUserPro = { _, _ -> },
            onCreateActivationCode = { _, _, _ -> },
            onPublishContent = { _, _, _, _ -> },
            onPublishAnnouncement = { _, _ -> },
            onSaveAppConfig = { _, _, _, _, _ -> },
            onCheckAudioLink = {},
            onSaveReciter = { _, _, _, _, _, _, _, _, _ -> },
            onSaveTrack = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
            onToggleTrackActive = { _, _ -> }
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_offline_verified_banner").assertIsDisplayed()
    composeRule.onNodeWithText("إدارة محققة بدون إنترنت ✓", substring = true).assertIsDisplayed()
  }
}
