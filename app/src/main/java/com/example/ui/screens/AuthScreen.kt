package com.example.ui.screens

import android.content.Context
import android.util.Log
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.ui.components.SigningFingerprintsDialog
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.IslamicGeometricBackground
import com.example.util.AppSigningFingerprintHelper
import com.example.util.AppSigningFingerprintsInfo
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun AuthScreen(
  isArabic: Boolean,
  isBusy: Boolean,
  errorMessage: String?,
  onSetBusy: (Boolean, String?) -> Unit,
  onSignedIn: (FirebaseUser) -> Unit,
  onContinueAsGuest: () -> Unit,
  onToggleLanguage: () -> Unit,
  showFingerprintsOnLogin: Boolean = false,
  allowGuestMode: Boolean = true,
  fingerprintsInfoOverride: AppSigningFingerprintsInfo? = null,
  enableSilentAutoSignIn: Boolean = true
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val fingerprintsInfo = remember(context, fingerprintsInfoOverride) {
    fingerprintsInfoOverride ?: AppSigningFingerprintHelper.extract(context)
  }
  var showFingerprintsDialog by remember { mutableStateOf(false) }

  LaunchedEffect(showFingerprintsOnLogin) {
    if (!showFingerprintsOnLogin) {
      showFingerprintsDialog = false
    }
  }

  // Silent authorized-account attempt on mount using GetGoogleIdOption only
  LaunchedEffect(enableSilentAutoSignIn) {
    if (enableSilentAutoSignIn && runCatching { Firebase.auth.currentUser }.getOrNull() == null) {
      attemptGoogleSignIn(
        context = context,
        silentOnly = true,
        onSetBusy = onSetBusy,
        onSignedIn = onSignedIn
      )
    }
  }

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
        .testTag("auth_language_button")
    ) {
      Icon(Icons.Filled.Language, contentDescription = null)
      Spacer(modifier = Modifier.size(8.dp))
      Text(if (isArabic) "English" else "العربية")
    }

    Card(
      modifier = Modifier
        .align(Alignment.Center)
        .widthIn(max = 520.dp)
        .fillMaxWidth(),
      shape = MaterialTheme.shapes.extraLarge,
      elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .clip(RoundedCornerShape(18.dp))
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_islamic_hero_banner),
            contentDescription = "MAMO ISLAM Banner",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(EmeraldDeep.copy(alpha = 0.2f), EmeraldDeep.copy(alpha = 0.85f))
                )
              )
          )
          Column(
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Text(
              text = if (isArabic) "سَكِينَة • SAKINA" else "SAKINA",
              style = MaterialTheme.typography.headlineMedium,
              color = ChampagneGoldBright,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = if (isArabic) {
                "صدقة جارية عن روح الحجة نفّوس يوسف شيخو النبهان"
              } else {
                "Sadaqah Jariyah: Al-Hajjah Nafous Yousef Sheikho Al-Nabhan"
              },
              style = MaterialTheme.typography.labelSmall,
              color = ChampagneGoldBright.copy(alpha = 0.9f),
              textAlign = TextAlign.Center
            )
          }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
          text = if (isArabic) "مرحباً بك في رحاب سَكِينَة" else "Welcome to Sakina",
          style = MaterialTheme.typography.titleLarge,
          textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = if (isArabic) {
            if (allowGuestMode) {
              "سجّل الدخول بحساب Google للمزامنة السحابية، أو ادخل كضيف للاستخدام المباشر وحفظ بياناتك محلياً على جهازك."
            } else {
              "الدخول إلى التطبيق مقيّد بحساب Google ويتطلب موافقة الأدمن بعد تسجيل الدخول."
            }
          } else {
            if (allowGuestMode) {
              "Sign in with Google for cloud sync, or continue as Guest for immediate local access."
            } else {
              "App access requires Google Sign-In and administrator approval."
            }
          },
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        if (!errorMessage.isNullOrBlank()) {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
              )
              if (showFingerprintsOnLogin) {
                TextButton(
                  onClick = { showFingerprintsDialog = true },
                  modifier = Modifier.testTag("show_fingerprints_after_error_button")
                ) {
                  Icon(Icons.Filled.Fingerprint, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.size(6.dp))
                  Text(if (isArabic) "عرض بصمات Firebase (SHA-1 / SHA-256)" else "Show Firebase SHA Fingerprints")
                }
              }
            }
          }
          Spacer(modifier = Modifier.height(14.dp))
        }

        Button(
          onClick = {
            if (showFingerprintsOnLogin) {
              showFingerprintsDialog = true
            } else {
              scope.launch {
                attemptGoogleSignIn(
                  context = context,
                  silentOnly = false,
                  onSetBusy = onSetBusy,
                  onSignedIn = onSignedIn
                )
              }
            }
          },
          enabled = !isBusy,
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("google_sign_in_button"),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary
          )
        ) {
          if (isBusy) {
            CircularProgressIndicator(
              modifier = Modifier.size(22.dp),
              color = MaterialTheme.colorScheme.onPrimary,
              strokeWidth = 2.5.dp
            )
          } else {
            Text(
              text = if (isArabic) "تسجيل الدخول عبر Google" else "Sign in with Google",
              style = MaterialTheme.typography.titleMedium
            )
          }
        }

        if (allowGuestMode) {
          Spacer(modifier = Modifier.height(10.dp))

          OutlinedButton(
            onClick = onContinueAsGuest,
            enabled = !isBusy,
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("guest_sign_in_button")
          ) {
            Text(
              text = if (isArabic) "فتح التطبيق بدون إنترنت (دخول كضيف)" else "Open Offline (Continue as Guest)",
              style = MaterialTheme.typography.titleMedium
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center
        ) {
          Icon(
            Icons.Filled.Security,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.size(6.dp))
          Text(
            text = if (isArabic) "حماية ومزامنة سحابية موثقة" else "Verified Cloud Auth & Sync",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }

    if (showFingerprintsOnLogin && showFingerprintsDialog) {
      SigningFingerprintsDialog(
        isArabic = isArabic,
        info = fingerprintsInfo,
        onDismiss = { showFingerprintsDialog = false },
        onProceedToSignIn = {
          showFingerprintsDialog = false
          scope.launch {
            attemptGoogleSignIn(
              context = context,
              silentOnly = false,
              onSetBusy = onSetBusy,
              onSignedIn = onSignedIn
            )
          }
        }
      )
    }
  }
}

private suspend fun attemptGoogleSignIn(
  context: Context,
  silentOnly: Boolean,
  onSetBusy: (Boolean, String?) -> Unit,
  onSignedIn: (FirebaseUser) -> Unit
) {
  val credentialManager = CredentialManager.create(context)
  val webClientId = context.getString(R.string.default_web_client_id)

  val request = if (silentOnly) {
    val googleIdOption = GetGoogleIdOption.Builder()
      .setFilterByAuthorizedAccounts(true)
      .setServerClientId(webClientId)
      .setAutoSelectEnabled(true)
      .build()
    GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
  } else {
    onSetBusy(true, null)
    val signInOption = GetSignInWithGoogleOption.Builder(webClientId).build()
    GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
  }

  try {
    val result = credentialManager.getCredential(context = context, request = request)
    val credential = result.credential
    if (credential is CustomCredential &&
      credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
      val googleTokenCred = GoogleIdTokenCredential.createFrom(credential.data)
      val firebaseCred = GoogleAuthProvider.getCredential(googleTokenCred.idToken, null)
      val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
      val user = authResult.user
      if (user != null) {
        onSignedIn(user)
      } else {
        onSetBusy(false, "تعذر إتمام تسجيل الدخول في Firebase.")
      }
    } else if (!silentOnly) {
      onSetBusy(false, "نوع بيانات الاعتماد غير مدعوم.")
    }
  } catch (e: GetCredentialCancellationException) {
    Log.i("MamoAuth", "User cancelled sign in.")
    onSetBusy(false, null)
  } catch (e: NoCredentialException) {
    if (!silentOnly) {
      onSetBusy(false, "لم يتم العثور على حساب Google مفعّل على الجهاز. أضف حساب Google من إعدادات الجهاز ثم أعد المحاولة.")
    }
  } catch (e: Exception) {
    Log.e("MamoAuth", "Google sign-in error", e)
    if (!silentOnly) {
      onSetBusy(false, e.localizedMessage ?: "حدث خطأ أثناء تسجيل الدخول.")
    }
  }
}
