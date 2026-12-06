package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SakinaCrescentLanternArtwork
import com.example.ui.theme.SakinaMosqueSkylineSilhouette
import com.example.ui.theme.SakinaOctagonMedallion
import com.example.ui.theme.WarmIvoryBackground
import com.example.ui.theme.sakinaCornerArabesqueBorder
import com.example.util.SakinaDailyDesignerMessages
import com.example.util.SakinaDesignerMessage

/**
 * Daily Sakina ("سَكِينَة") Welcome Greeting Screen modeled directly after the reference mockup:
 * - Warm ivory parchment with delicate corner gold/emerald geometric filigree
 * - Crescent & hanging golden lantern arch at top
 * - "أهلاً بك في سَكِينَة" masthead + ornamented gold star divider
 * - Daily rotating motivational message from designer Ahmed Nawar Al-Mamo ("أحمد نوار المامو")
 * - Deep forest emerald gold-trimmed "ابدأ يومك" CTA button
 * - Soft sage mosque silhouette & designer signature at the bottom
 */
@Composable
fun SakinaWelcomeScreen(
  isArabic: Boolean = true,
  designerMessage: SakinaDesignerMessage = SakinaDailyDesignerMessages.forDate(
    SakinaDailyDesignerMessages.currentDateKey()
  ),
  onToggleLanguage: () -> Unit = {},
  onStartDay: () -> Unit
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val btnScale by animateFloatAsState(
    targetValue = if (isPressed) 0.96f else 1f,
    animationSpec = spring(),
    label = "sakinaStartDayScale"
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(WarmIvoryBackground)
      .sakinaCornerArabesqueBorder(
        goldColor = ChampagneGold,
        emeraldColor = EmeraldPrimary
      )
      .statusBarsPadding()
      .navigationBarsPadding()
      .testTag("sakina_welcome_screen")
  ) {
    // Misty sage mosque domes skyline pinned to bottom
    SakinaMosqueSkylineSilhouette(
      modifier = Modifier
        .fillMaxWidth()
        .height(175.dp)
        .align(Alignment.BottomCenter)
        .padding(bottom = 52.dp),
      domeColor = EmeraldPrimary.copy(alpha = 0.22f),
      mistColor = WarmIvoryBackground
    )

    // Subtle language switch in corner
    IconButton(
      onClick = onToggleLanguage,
      modifier = Modifier
        .align(Alignment.TopEnd)
        .padding(12.dp)
        .size(48.dp)
        .testTag("sakina_welcome_language_toggle")
    ) {
      Icon(
        imageVector = Icons.Filled.Language,
        contentDescription = if (isArabic) "تغيير اللغة" else "Switch Language",
        tint = EmeraldPrimary
      )
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 540.dp)
        .align(Alignment.Center)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      Spacer(modifier = Modifier.height(6.dp))

      // Top Islamic Crescent + Hanging Lantern Arch + Title + Daily Designer Message + CTA
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
      ) {
        SakinaCrescentLanternArtwork(
          modifier = Modifier.size(width = 188.dp, height = 142.dp),
          emeraldColor = EmeraldPrimary,
          emeraldDeepColor = EmeraldDeep,
          goldColor = ChampagneGold,
          goldLightColor = ChampagneGoldBright
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
          text = if (isArabic) "أهلاً بك في" else "Welcome to",
          fontFamily = AmiriQuranFont,
          fontSize = 30.sp,
          fontWeight = FontWeight.Medium,
          color = EmeraldPrimary,
          textAlign = TextAlign.Center
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center
        ) {
          Text(
            text = "✦",
            color = ChampagneGold,
            fontSize = 18.sp,
            modifier = Modifier.padding(horizontal = 10.dp)
          )
          Text(
            text = if (isArabic) "سَكِينَة" else "SAKINA",
            fontFamily = AmiriQuranFont,
            fontSize = 48.sp,
            fontWeight = FontWeight.Bold,
            color = EmeraldPrimary,
            modifier = Modifier.testTag("sakina_welcome_brand_title")
          )
          Text(
            text = "✦",
            color = ChampagneGold,
            fontSize = 18.sp,
            modifier = Modifier.padding(horizontal = 10.dp)
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Gold divider with octagonal Rub el Hizb center star
        Row(
          modifier = Modifier.fillMaxWidth(0.76f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center
        ) {
          HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = ChampagneGold.copy(alpha = 0.7f)
          )
          SakinaOctagonMedallion(
            text = "✦",
            size = 28.dp,
            fillColor = EmeraldPrimary,
            borderColor = ChampagneGold,
            textColor = ChampagneGoldBright,
            modifier = Modifier.padding(horizontal = 10.dp)
          )
          HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = ChampagneGold.copy(alpha = 0.7f)
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Daily Advice Badge (#X / 10,000)
        Surface(
          shape = RoundedCornerShape(50),
          color = EmeraldPrimary.copy(alpha = 0.10f),
          border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.65f)),
          modifier = Modifier
            .semantics(mergeDescendants = true) {}
            .testTag("sakina_welcome_message_counter_badge")
        ) {
          val categorySuffix = if (isArabic && designerMessage.categoryAr.isNotBlank()) {
            " • ${designerMessage.categoryAr}"
          } else if (!isArabic && designerMessage.categoryEn.isNotBlank()) {
            " • ${designerMessage.categoryEn}"
          } else ""
          Text(
            text = if (isArabic) {
              "نصيحة يومية #${designerMessage.displayNumber} من 10,000$categorySuffix"
            } else {
              "Daily Advice #${designerMessage.displayNumber} of 10,000$categorySuffix"
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = EmeraldPrimary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Daily message from Designer Ahmed Nawar Al-Mamo
        Text(
          text = if (isArabic) designerMessage.messageAr else designerMessage.messageEn,
          fontFamily = if (isArabic) AmiriQuranFont else MaterialTheme.typography.bodyLarge.fontFamily,
          fontSize = if (isArabic) 21.sp else 17.sp,
          lineHeight = if (isArabic) 33.sp else 26.sp,
          color = Color(0xFF1F2B24),
          textAlign = TextAlign.Center,
          modifier = Modifier
            .padding(horizontal = 8.dp)
            .testTag("sakina_welcome_daily_message")
        )

        Spacer(modifier = Modifier.height(22.dp))

        // Gold-rimmed Forest Emerald Pill CTA: "ابدأ يومك"
        Surface(
          shape = RoundedCornerShape(50),
          color = EmeraldPrimary,
          border = BorderStroke(1.6.dp, ChampagneGold),
          shadowElevation = 6.dp,
          modifier = Modifier
            .scale(btnScale)
            .widthIn(min = 210.dp)
            .clickable(
              interactionSource = interactionSource,
              indication = null,
              onClick = onStartDay
            )
            .testTag("sakina_start_day_button")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            Text("✦", color = ChampagneGoldBright, fontSize = 14.sp)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
              text = if (isArabic) "ابدأ يومك" else "Begin Your Day",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = WarmIvoryBackground,
              fontSize = 19.sp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text("✦", color = ChampagneGoldBright, fontSize = 14.sp)
          }
        }
      }

      // Bottom Designer Signature
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 24.dp, bottom = 6.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(0.55f),
          verticalAlignment = Alignment.CenterVertically
        ) {
          HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 0.9.dp,
            color = ChampagneGold.copy(alpha = 0.6f)
          )
          Box(
            modifier = Modifier
              .padding(horizontal = 8.dp)
              .size(10.dp)
              .background(EmeraldPrimary, CircleShape)
          )
          HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 0.9.dp,
            color = ChampagneGold.copy(alpha = 0.6f)
          )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = if (isArabic) "تصميم: أحمد نوار المامو" else "Designed by Ahmed Nawar Al-Mamo",
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
          color = EmeraldPrimary,
          modifier = Modifier.testTag("sakina_welcome_designer_credit")
        )
      }
    }
  }
}
