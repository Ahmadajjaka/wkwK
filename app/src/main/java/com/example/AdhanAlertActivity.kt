package com.example

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.model.AdhanSoundOption
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MamoIslamTheme
import com.example.ui.theme.SakinaCrescentLanternArtwork
import com.example.ui.theme.SakinaMosqueSkylineSilhouette
import com.example.ui.theme.WarmIvoryBackground
import com.example.ui.theme.sakinaCornerArabesqueBorder
import com.example.util.AdhanForegroundService
import com.example.util.StopAdhanReceiver

/**
 * Full-screen lock-screen Adhan Alert Activity triggered via high-priority fullScreenIntent
 * so the user sees prayer details and can stop Adhan immediately above the lock screen.
 */
class AdhanAlertActivity : ComponentActivity() {

  private var stopBroadcastReceiver: BroadcastReceiver? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    configureLockScreenWakeFlags()

    val receiver = object : BroadcastReceiver() {
      override fun onReceive(context: Context?, intent: Intent?) {
        finishAndRemoveTaskSafely()
      }
    }
    stopBroadcastReceiver = receiver
    ContextCompat.registerReceiver(
      this,
      receiver,
      IntentFilter(AdhanForegroundService.ACTION_ADHAN_STOPPED_UI),
      ContextCompat.RECEIVER_NOT_EXPORTED
    )

    renderContentForIntent(intent)
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    renderContentForIntent(intent)
  }

  override fun onDestroy() {
    stopBroadcastReceiver?.let { runCatching { unregisterReceiver(it) } }
    stopBroadcastReceiver = null
    super.onDestroy()
  }

  private fun configureLockScreenWakeFlags() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
      setShowWhenLocked(true)
      setTurnScreenOn(true)
    } else {
      @Suppress("DEPRECATION")
      window.addFlags(
        WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
          WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
          WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
      )
    }
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
  }

  private fun renderContentForIntent(sourceIntent: Intent?) {
    val prayerName = sourceIntent?.getStringExtra(EXTRA_PRAYER_NAME)?.takeIf { it.isNotBlank() } ?: "الصلاة"
    val prayerTime = sourceIntent?.getStringExtra(EXTRA_PRAYER_TIME).orEmpty()
    val cityLabel = sourceIntent?.getStringExtra(EXTRA_CITY_LABEL).orEmpty()
    val soundId = sourceIntent?.getStringExtra(EXTRA_ADHAN_SOUND_ID) ?: AdhanSoundOption.MAKKAH.id
    val notifId = sourceIntent?.getIntExtra(EXTRA_NOTIFICATION_ID, -1) ?: -1
    val soundOption = AdhanSoundOption.fromId(soundId)

    setContent {
      MamoIslamTheme(darkTheme = true, isArabic = true) {
        FullScreenAdhanContent(
          isArabic = true,
          prayerName = prayerName,
          prayerTime = prayerTime,
          cityLabel = cityLabel,
          adhanLabel = soundOption.labelAr,
          onStopAdhan = {
            sendBroadcast(
              Intent(this, StopAdhanReceiver::class.java).apply {
                action = StopAdhanReceiver.ACTION_STOP_ADHAN
                putExtra(StopAdhanReceiver.EXTRA_NOTIFICATION_ID, notifId)
              }
            )
            finishAndRemoveTaskSafely()
          },
          onOpenApp = {
            val openMain = Intent(this, MainActivity::class.java).apply {
              flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
              val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
              if (km?.isKeyguardLocked == true) {
                runCatching {
                  km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() {
                      startActivity(openMain)
                      finishAndRemoveTaskSafely()
                    }
                  })
                }
                return@FullScreenAdhanContent
              }
            }
            startActivity(openMain)
            finishAndRemoveTaskSafely()
          }
        )
      }
    }
  }

  private fun finishAndRemoveTaskSafely() {
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
        finishAndRemoveTask()
      } else {
        finish()
      }
    }.onFailure { finish() }
  }

  companion object {
    const val EXTRA_PRAYER_NAME = "extra_prayer_name"
    const val EXTRA_PRAYER_TIME = "extra_prayer_time"
    const val EXTRA_CITY_LABEL = "extra_city_label"
    const val EXTRA_ADHAN_SOUND_ID = "extra_adhan_sound_id"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
  }
}

@Composable
fun FullScreenAdhanContent(
  isArabic: Boolean,
  prayerName: String,
  prayerTime: String,
  cityLabel: String,
  adhanLabel: String,
  onStopAdhan: () -> Unit,
  onOpenApp: () -> Unit
) {
  val infiniteTransition = rememberInfiniteTransition(label = "adhanHalo")
  val haloScale by infiniteTransition.animateFloat(
    initialValue = 0.96f,
    targetValue = 1.06f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1800),
      repeatMode = RepeatMode.Reverse
    ),
    label = "adhanHaloScale"
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(Color(0xFF041E17), EmeraldDeep, EmeraldPrimary)
        )
      )
      .sakinaCornerArabesqueBorder(
        goldColor = ChampagneGoldBright,
        emeraldColor = EmeraldPrimary
      )
      .statusBarsPadding()
      .navigationBarsPadding()
      .testTag("adhan_fullscreen_screen")
  ) {
    SakinaMosqueSkylineSilhouette(
      modifier = Modifier
        .fillMaxWidth()
        .height(175.dp)
        .align(Alignment.BottomCenter),
      domeColor = Color.White.copy(alpha = 0.08f),
      mistColor = Color(0xFF041E17)
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 540.dp)
        .align(Alignment.Center)
        .padding(horizontal = 24.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = ChampagneGold.copy(alpha = 0.16f),
          border = BorderStroke(1.2.dp, ChampagneGoldBright.copy(alpha = 0.75f))
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.Mosque,
              contentDescription = null,
              tint = ChampagneGoldBright,
              modifier = Modifier.size(18.dp)
            )
            Text(
              text = if (isArabic) "سَكِينَة • نداء الصلاة الآن" else "SAKINA • Prayer Call Now",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = ChampagneGoldBright
            )
          }
        }

        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier.scale(haloScale)
        ) {
          Surface(
            shape = CircleShape,
            color = ChampagneGold.copy(alpha = 0.12f),
            border = BorderStroke(1.5.dp, ChampagneGoldBright.copy(alpha = 0.5f)),
            modifier = Modifier.size(168.dp)
          ) {}
          SakinaCrescentLanternArtwork(
            modifier = Modifier.size(width = 148.dp, height = 122.dp),
            emeraldColor = EmeraldPrimary,
            emeraldDeepColor = Color(0xFF04261D),
            goldColor = ChampagneGold,
            goldLightColor = ChampagneGoldBright
          )
        }

        Text(
          text = if (isArabic) "الله أكبر • حان الآن وقت صلاة" else "Allahu Akbar • Time for",
          style = MaterialTheme.typography.titleMedium,
          color = ChampagneGoldBright,
          textAlign = TextAlign.Center
        )

        Text(
          text = prayerName,
          fontFamily = AmiriQuranFont,
          fontSize = 50.sp,
          fontWeight = FontWeight.Bold,
          color = WarmIvoryBackground,
          textAlign = TextAlign.Center,
          modifier = Modifier.testTag("adhan_fullscreen_prayer_name")
        )

        Surface(
          shape = RoundedCornerShape(20.dp),
          color = Color.Black.copy(alpha = 0.25f),
          border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f))
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            if (prayerTime.isNotBlank()) {
              Text(
                text = prayerTime,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = ChampagneGoldBright,
                modifier = Modifier.testTag("adhan_fullscreen_prayer_time")
              )
            }
            if (cityLabel.isNotBlank()) {
              Text(
                text = cityLabel,
                style = MaterialTheme.typography.titleMedium,
                color = WarmIvoryBackground,
                modifier = Modifier.testTag("adhan_fullscreen_city")
              )
            }
            if (adhanLabel.isNotBlank()) {
              Text(
                text = adhanLabel,
                style = MaterialTheme.typography.bodySmall,
                color = ChampagneGoldBright.copy(alpha = 0.85f)
              )
            }
          }
        }

        Text(
          text = if (isArabic) "حي على الصلاة • حي على الفلاح" else "Hayya 'ala as-Salah • Hayya 'ala al-Falah",
          fontFamily = AmiriQuranFont,
          fontSize = 20.sp,
          color = WarmIvoryBackground.copy(alpha = 0.9f),
          textAlign = TextAlign.Center
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Button(
          onClick = onStopAdhan,
          shape = RoundedCornerShape(50),
          colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFB3261E),
            contentColor = Color.White
          ),
          border = BorderStroke(1.5.dp, ChampagneGoldBright.copy(alpha = 0.75f)),
          modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .testTag("adhan_fullscreen_stop_button")
        ) {
          Icon(
            imageVector = Icons.Filled.NotificationsOff,
            contentDescription = null,
            modifier = Modifier.size(22.dp)
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = if (isArabic) "إيقاف الأذان" else "Stop Adhan",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
          )
        }

        OutlinedButton(
          onClick = onOpenApp,
          shape = RoundedCornerShape(50),
          border = BorderStroke(1.2.dp, ChampagneGoldBright),
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("adhan_fullscreen_open_app_button")
        ) {
          Icon(
            imageVector = Icons.Filled.OpenInNew,
            contentDescription = null,
            tint = ChampagneGoldBright,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (isArabic) "فتح تطبيق سَكِينَة" else "Open Sakina",
            color = ChampagneGoldBright,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }
  }
}
