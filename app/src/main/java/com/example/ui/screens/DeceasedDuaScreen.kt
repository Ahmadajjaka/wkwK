package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MamoThemeExtras
import com.example.ui.theme.SakinaOctagonMedallion
import com.example.ui.theme.WarmIvoryBackground
import com.example.ui.theme.sakinaCornerArabesqueBorder
import com.example.util.SadaqahShareHelper

data class DeceasedDuaItem(
  val id: String,
  val textAr: String,
  val textEn: String,
  val sourceAr: String,
  val sourceEn: String
)

object DeceasedDuaCatalog {
  val prayers: List<DeceasedDuaItem> = listOf(
    DeceasedDuaItem(
      id = "dua_maghfirah",
      textAr = "اللهم اغفر لها وارحمها وعافها واعف عنها، وأكرم نُزُلها ووسّع مُدخَلها، واغسلها بالماء والثلج والبرد، ونقِّها من الخطايا كما نقّيت الثوب الأبيض من الدنس.",
      textEn = "O Allah, forgive her, have mercy on her, pardon her, honor her abode, expand her grave, wash her with water, snow, and hail, and cleanse her of sins as a white garment is cleansed of stain.",
      sourceAr = "مستفاد من الدعاء النبوي الصحيح للميت (رواه مسلم: ٩٦٣)",
      sourceEn = "Based on the authentic Prophetic funeral supplication (Sahih Muslim 963)"
    ),
    DeceasedDuaItem(
      id = "dua_qabr_light",
      textAr = "اللهم آنس وحشتها ونوّر قبرها ووسّع مدخلها، وأبدلها داراً خيراً من دارها وأهلاً خيراً من أهلها.",
      textEn = "O Allah, comfort her loneliness, illuminate her grave, widen its entrance, and grant her a better home and family in the Hereafter.",
      sourceAr = "دعاء مشروع للمتوفاة (أصل الإبدال في صحيح مسلم: ٩٦٣)",
      sourceEn = "Permissible supplication for the deceased (Sahih Muslim 963)"
    ),
    DeceasedDuaItem(
      id = "dua_rawda",
      textAr = "اللهم اجعل قبرها روضة من رياض الجنة، ولا تجعله حفرة من حفر النار، وأفسح لها في قبرها مدّ بصرها.",
      textEn = "O Allah, make her grave a garden from the gardens of Paradise, not a pit of the Fire, and expand her grave as far as the eye can see.",
      sourceAr = "دعاء مبارك للمرحومة الحجة نفّوس يوسف شيخو النبهان",
      sourceEn = "Blessed supplication for Al-Hajjah Nafous Yousef Sheikho Al-Nabhan"
    ),
    DeceasedDuaItem(
      id = "dua_sadaqah_reward",
      textAr = "اللهم اجعل ما يُقرأ ويُذكر ويُنتفع به في هذا التطبيق في ميزان حسناتها، واجعل القرآن الكريم شفيعاً لها ونوراً لها في قبرها ويوم تلقاك.",
      textEn = "O Allah, place every verse recited, remembrance uttered, and benefit gained through this app in the scale of her good deeds, and make the Quran an intercessor and light for her.",
      sourceAr = "دعاء الصدقة الجارية والانتفاع بالذكر والقرآن",
      sourceEn = "Supplication of ongoing charity and Quranic benefit"
    ),
    DeceasedDuaItem(
      id = "dua_jannah",
      textAr = "اللهم اجمعنا بها في جنات النعيم مع النبيين والصديقين والشهداء والصالحين، وحسُن أولئك رفيقاً.",
      textEn = "O Allah, reunite us with her in the Gardens of Bliss alongside the prophets, truthful ones, martyrs, and righteous.",
      sourceAr = "دعاء جامع (مقتبس معناه من سورة النساء: ٦٩)",
      sourceEn = "Comprehensive supplication (inspired by Quran 4:69)"
    ),
    DeceasedDuaItem(
      id = "dua_dhimmah",
      textAr = "اللهم إن أمتك الحجة نفّوس يوسف شيخو النبهان في ذمتك وحبل جوارك، فقِها فتنة القبر وعذاب النار، وأنت أهل الوفاء والحق فاغفر لها وارحمها إنك أنت الغفور الرحيم.",
      textEn = "O Allah, Your servant Al-Hajjah Nafous Yousef Sheikho Al-Nabhan is under Your protection and mercy; safeguard her from the trial of the grave and the torment of the Fire, and forgive her, for You are the Most Forgiving, Most Merciful.",
      sourceAr = "أصل الدعاء في سنن أبي داود (٣٢٠٢) وابن ماجه (١٤٩٩)",
      sourceEn = "Based on the supplication recorded in Abu Dawud (3202) & Ibn Majah (1499)"
    )
  )

  fun formatSingleDuaShareText(item: DeceasedDuaItem, isArabic: Boolean): String {
    return if (isArabic) {
      "دعاء للمرحومة بإذن الله ${SadaqahShareHelper.DECEASED_FULL_NAME_AR}:\n\n«${item.textAr}»\n\n(${item.sourceAr})\n\n${SadaqahShareHelper.SPLASH_DEDICATION_TITLE_AR}"
    } else {
      "Supplication for the late ${SadaqahShareHelper.DECEASED_FULL_NAME_EN}:\n\n\"${item.textEn}\"\n\n(${item.sourceEn})\n\n${SadaqahShareHelper.SPLASH_DEDICATION_TITLE_EN}"
    }
  }

  fun formatAllDuasShareText(isArabic: Boolean): String {
    return if (isArabic) {
      val joined = prayers.joinToString("\n\n") { "• ${it.textAr}" }
      "أدعية للمرحومة ${SadaqahShareHelper.DECEASED_FULL_NAME_AR} رحمها الله:\n\n$joined\n\n${SadaqahShareHelper.SHARE_REWARD_TEXT_AR}"
    } else {
      val joined = prayers.joinToString("\n\n") { "• ${it.textEn}" }
      "Supplications for the late ${SadaqahShareHelper.DECEASED_FULL_NAME_EN}:\n\n$joined\n\n${SadaqahShareHelper.SHARE_REWARD_TEXT_EN}"
    }
  }
}

@Composable
fun DeceasedDuaScreen(
  isArabic: Boolean,
  onBack: () -> Unit,
  onShareApkReward: (() -> Unit)? = null
) {
  val context = LocalContext.current
  val extras = MamoThemeExtras.colors
  var ameenCount by remember { mutableIntStateOf(0) }
  var visible by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) { visible = true }

  val shareApkAction: () -> Unit = {
    if (onShareApkReward != null) {
      onShareApkReward()
    } else {
      SadaqahShareHelper.launchShareApkChooser(context, isArabic)
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("deceased_dua_screen")
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 680.dp)
        .align(Alignment.TopCenter)
        .fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Top Navigation Row
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            IconButton(
              onClick = onBack,
              modifier = Modifier
                .size(48.dp)
                .testTag("deceased_dua_back_button")
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = if (isArabic) "رجوع" else "Back",
                tint = MaterialTheme.colorScheme.primary
              )
            }
            Column {
              Text(
                text = if (isArabic) "الدعاء للمرحومة" else "Prayers for the Deceased",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
              )
              Text(
                text = if (isArabic) SadaqahShareHelper.DECEASED_FULL_NAME_AR else SadaqahShareHelper.DECEASED_FULL_NAME_EN,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.7f))
          ) {
            Text(
              text = if (isArabic) "آمين × $ameenCount" else "Ameen × $ameenCount",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
          }
        }
      }

      // Hero Dedication Card (Emerald + Gold Luxury)
      item {
        AnimatedVisibility(
          visible = visible,
          enter = fadeIn(tween(420)) + slideInVertically(tween(420)) { it / 8 }
        ) {
          Card(
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, ChampagneGold.copy(alpha = 0.8f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("deceased_dua_hero_card")
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .background(
                  Brush.verticalGradient(
                    colors = listOf(EmeraldDeep, EmeraldPrimary)
                  )
                )
                .sakinaCornerArabesqueBorder(
                  goldColor = ChampagneGoldBright.copy(alpha = 0.85f),
                  emeraldColor = ChampagneGold
                )
                .padding(horizontal = 20.dp, vertical = 22.dp)
            ) {
              Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                SakinaOctagonMedallion(
                  text = "✦",
                  size = 38.dp,
                  fillColor = EmeraldDeep,
                  borderColor = ChampagneGoldBright,
                  textColor = ChampagneGoldBright
                )
                Text(
                  text = if (isArabic) SadaqahShareHelper.SPLASH_DEDICATION_TITLE_AR else SadaqahShareHelper.SPLASH_DEDICATION_TITLE_EN,
                  fontFamily = if (isArabic) AmiriQuranFont else MaterialTheme.typography.titleLarge.fontFamily,
                  fontSize = if (isArabic) 22.sp else 18.sp,
                  fontWeight = FontWeight.Bold,
                  color = ChampagneGoldBright,
                  textAlign = TextAlign.Center
                )
                HorizontalDivider(
                  modifier = Modifier.fillMaxWidth(0.55f),
                  thickness = 0.9.dp,
                  color = ChampagneGold.copy(alpha = 0.65f)
                )
                Text(
                  text = if (isArabic) SadaqahShareHelper.SPLASH_DEDICATION_DUA_AR else SadaqahShareHelper.SPLASH_DEDICATION_DUA_EN,
                  fontFamily = if (isArabic) AmiriQuranFont else MaterialTheme.typography.bodyLarge.fontFamily,
                  fontSize = if (isArabic) 18.sp else 15.sp,
                  lineHeight = 29.sp,
                  color = WarmIvoryBackground,
                  textAlign = TextAlign.Center
                )

                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                  horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  Button(
                    onClick = shareApkAction,
                    colors = ButtonDefaults.buttonColors(
                      containerColor = ChampagneGoldBright,
                      contentColor = EmeraldDeep
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                      .weight(1f)
                      .defaultMinSize(minHeight = 48.dp)
                      .testTag("deceased_dua_share_apk_button")
                  ) {
                    Icon(
                      imageVector = Icons.Filled.VolunteerActivism,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = if (isArabic) "شارك الأجر" else "Share Reward",
                      fontWeight = FontWeight.Bold,
                      maxLines = 1
                    )
                  }

                  OutlinedButton(
                    onClick = {
                      SadaqahShareHelper.launchShareTextChooser(
                        context = context,
                        chooserTitle = if (isArabic) "مشاركة الأدعية للمرحومة" else "Share All Prayers",
                        subject = if (isArabic) "أدعية للمرحومة ${SadaqahShareHelper.DECEASED_FULL_NAME_AR}" else "Prayers for ${SadaqahShareHelper.DECEASED_FULL_NAME_EN}",
                        text = DeceasedDuaCatalog.formatAllDuasShareText(isArabic)
                      )
                    },
                    border = BorderStroke(1.dp, ChampagneGoldBright.copy(alpha = 0.85f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WarmIvoryBackground),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                      .weight(1f)
                      .defaultMinSize(minHeight = 48.dp)
                      .testTag("deceased_dua_share_all_button")
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Share,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = if (isArabic) "مشاركة الأدعية" else "Share Duas",
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Individual Prayers List with Share + Ameen actions
      itemsIndexed(DeceasedDuaCatalog.prayers, key = { _, item -> item.id }) { idx, dua ->
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.45f)),
          elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("deceased_dua_card_${dua.id}")
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.5f))
              ) {
                Text(
                  text = if (isArabic) "دعاء ${idx + 1}" else "Prayer ${idx + 1}",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
              }
              Text(
                text = if (isArabic) "رحمها الله" else "Mercy upon her",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.SemiBold
              )
            }

            Text(
              text = if (isArabic) dua.textAr else dua.textEn,
              fontFamily = if (isArabic) AmiriQuranFont else MaterialTheme.typography.bodyLarge.fontFamily,
              fontSize = if (isArabic) 20.sp else 16.sp,
              lineHeight = if (isArabic) 33.sp else 25.sp,
              color = MaterialTheme.colorScheme.onSurface
            )

            Text(
              text = if (isArabic) dua.sourceAr else dua.sourceEn,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(color = extras.goldAccent.copy(alpha = 0.25f))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              OutlinedButton(
                onClick = { ameenCount += 1 },
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                modifier = Modifier
                  .weight(1f)
                  .defaultMinSize(minHeight = 48.dp)
                  .testTag("deceased_dua_ameen_button_${dua.id}")
              ) {
                Icon(
                  imageVector = Icons.Filled.Favorite,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (isArabic) "آمين يا رب" else "Ameen",
                  fontWeight = FontWeight.Bold
                )
              }

              OutlinedButton(
                onClick = {
                  SadaqahShareHelper.launchShareTextChooser(
                    context = context,
                    chooserTitle = if (isArabic) "مشاركة الدعاء" else "Share Prayer",
                    subject = if (isArabic) "دعاء للمرحومة ${SadaqahShareHelper.DECEASED_FULL_NAME_AR}" else "Prayer for ${SadaqahShareHelper.DECEASED_FULL_NAME_EN}",
                    text = DeceasedDuaCatalog.formatSingleDuaShareText(dua, isArabic)
                  )
                },
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.7f)),
                modifier = Modifier
                  .weight(1f)
                  .defaultMinSize(minHeight = 48.dp)
                  .testTag("deceased_dua_share_button_${dua.id}")
              ) {
                Icon(
                  imageVector = Icons.Filled.Share,
                  contentDescription = if (isArabic) "مشاركة الدعاء" else "Share prayer",
                  tint = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (isArabic) "مشاركة الدعاء" else "Share Dua",
                  color = MaterialTheme.colorScheme.onSurface
                )
              }
            }
          }
        }
      }
    }
  }
}
