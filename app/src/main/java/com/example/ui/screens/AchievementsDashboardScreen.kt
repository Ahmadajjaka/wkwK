package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.theme.WarmIvoryBackground
import com.example.util.WeeklyAiEvaluation

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AchievementsDashboardScreen(
  isArabic: Boolean,
  evaluation: WeeklyAiEvaluation,
  onBack: () -> Unit,
  onSetTodayPrayers: (Int) -> Unit,
  onToggleWorshipField: (String) -> Unit,
  onAddSalawat10: () -> Unit,
  onExecuteAiAction: (String) -> Unit
) {
  val extras = MamoThemeExtras.colors
  val today = evaluation.todayEntry

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("achievements_dashboard_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // 1. Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier
            .size(48.dp)
            .testTag("achievements_back_button")
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = if (isArabic) "رجوع" else "Back",
            tint = MaterialTheme.colorScheme.primary
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isArabic) "لوحة الإنجازات والالتزام الديني" else "Islamic Commitment & Achievements",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
          Text(
            text = if (isArabic) "تقييم الذكاء الاصطناعي المحلي الأسبوعي (بدون إنترنت)" else "100% Offline Local AI Weekly Evaluator",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Surface(
          shape = CircleShape,
          color = EmeraldPrimary.copy(alpha = 0.12f),
          modifier = Modifier.size(42.dp)
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.EmojiEvents,
              contentDescription = null,
              tint = extras.goldAccent
            )
          }
        }
      }
    }

    // 2. Hero Weekly Score Ring & Local AI Evaluation Card
    item {
      Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
        border = BorderStroke(1.5.dp, ChampagneGold.copy(alpha = 0.78f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("achievements_weekly_score_card")
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(EmeraldDeep, EmeraldPrimary)))
            .padding(18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
          ) {
            // Circular Gauge
            Box(
              modifier = Modifier.size(106.dp),
              contentAlignment = Alignment.Center
            ) {
              Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 10.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                drawArc(
                  color = Color.White.copy(alpha = 0.16f),
                  startAngle = 0f,
                  sweepAngle = 360f,
                  useCenter = false,
                  topLeft = topLeft,
                  size = arcSize,
                  style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawArc(
                  color = ChampagneGoldBright,
                  startAngle = -90f,
                  sweepAngle = (evaluation.weeklyScore.coerceIn(0, 100) / 100f) * 360f,
                  useCenter = false,
                  topLeft = topLeft,
                  size = arcSize,
                  style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
              }
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = "${evaluation.weeklyScore}",
                  style = MaterialTheme.typography.headlineMedium,
                  fontWeight = FontWeight.Bold,
                  color = ChampagneGoldBright
                )
                Text(
                  text = if (isArabic) "من ١٠٠" else "/ 100",
                  style = MaterialTheme.typography.labelSmall,
                  color = WarmIvoryBackground.copy(alpha = 0.85f)
                )
              }
            }

            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Surface(
                color = ChampagneGold.copy(alpha = 0.22f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, ChampagneGoldBright.copy(alpha = 0.7f))
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                  Icon(
                    imageVector = Icons.Filled.Psychology,
                    contentDescription = null,
                    tint = ChampagneGoldBright,
                    modifier = Modifier.size(14.dp)
                  )
                  Text(
                    text = if (isArabic) "تحليل الذكاء الاصطناعي المحلي" else "Local AI Weekly Grade",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = ChampagneGoldBright
                  )
                }
              }
              Text(
                text = if (isArabic) evaluation.tierTitleAr else evaluation.tierTitleEn,
                fontFamily = AmiriQuranFont,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = WarmIvoryBackground
              )
              Text(
                text = if (isArabic) {
                  "${evaluation.activeDaysInWeek}/7 أيام نشطة • ${evaluation.weeklyPrayersTotal} صلاة • ${evaluation.weeklyQuranPagesTotal} صفحة"
                } else {
                  "${evaluation.activeDaysInWeek}/7 active days • ${evaluation.weeklyPrayersTotal} prayers • ${evaluation.weeklyQuranPagesTotal} pages"
                },
                style = MaterialTheme.typography.bodySmall,
                color = WarmIvoryBackground.copy(alpha = 0.86f)
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.Black.copy(alpha = 0.24f),
            border = BorderStroke(0.8.dp, ChampagneGold.copy(alpha = 0.38f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = evaluation.weeklySummaryAr,
              style = MaterialTheme.typography.bodyMedium,
              color = WarmIvoryBackground,
              lineHeight = 22.sp,
              modifier = Modifier.padding(12.dp)
            )
          }
        }
      }
    }

    // 3. Today's Interactive Worship Check-In
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, extras.goldAccent.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("achievements_today_checkin_card")
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Text(
            text = if (isArabic) "سجل عباداتك اليومية" else "Today's Worship Check-In",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )

          Text(
            text = if (isArabic) {
              "الصلوات الخمس المكتوبة اليوم (${today.prayersCompleted} / 5):"
            } else {
              "Five Daily Prayers Today (${today.prayersCompleted} / 5):"
            },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            (1..5).forEach { count ->
              val filled = today.prayersCompleted >= count
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (filled) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(
                  1.dp,
                  if (filled) ChampagneGoldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    val target = if (today.prayersCompleted == count) count - 1 else count
                    onSetTodayPrayers(target)
                  }
                  .testTag("worship_prayers_count_$count")
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = "$count",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (filled) WarmIvoryBackground else MaterialTheme.colorScheme.onSurface
                  )
                }
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

          Text(
            text = if (isArabic) "الأوراد والتحصين والمنجيات اليومية:" else "Daily Protectors & Adhkar:",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
          )

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            WorshipCheckChip(
              label = if (isArabic) "آية الكرسي" else "Ayah Al-Kursi",
              checked = today.ayahAlKursiRead,
              tag = "worship_toggle_kursi",
              onClick = { onToggleWorshipField("kursi") }
            )
            WorshipCheckChip(
              label = if (isArabic) "سورة الملك" else "Surah Al-Mulk",
              checked = today.surahAlMulkRead,
              tag = "worship_toggle_mulk",
              onClick = { onToggleWorshipField("mulk") }
            )
            WorshipCheckChip(
              label = if (isArabic) "سورة الكهف" else "Surah Al-Kahf",
              checked = today.surahAlKahfRead,
              tag = "worship_toggle_kahf",
              onClick = { onToggleWorshipField("kahf") }
            )
            WorshipCheckChip(
              label = if (isArabic) "أذكار الصباح" else "Morning Adhkar",
              checked = today.morningAdhkarDone,
              tag = "worship_toggle_morning",
              onClick = { onToggleWorshipField("morning") }
            )
            WorshipCheckChip(
              label = if (isArabic) "أذكار المساء" else "Evening Adhkar",
              checked = today.eveningAdhkarDone,
              tag = "worship_toggle_evening",
              onClick = { onToggleWorshipField("evening") }
            )
          }

          OutlinedButton(
            onClick = onAddSalawat10,
            shape = RoundedCornerShape(50),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("worship_add_salawat_10")
          ) {
            Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (isArabic) {
                "عطر فمك: +10 صلوات على النبي ﷺ (اليوم: ${today.salawatCount})"
              } else {
                "+10 Salawat on Prophet ﷺ (Today: ${today.salawatCount})"
              },
              fontWeight = FontWeight.SemiBold
            )
          }
        }
      }
    }

    // 4. Category Breakdown Bars
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("achievements_categories_card")
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Text(
            text = if (isArabic) "تفصيل التزامك خلال 7 أيام" else "7-Day Commitment Breakdown",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )

          evaluation.categoryScores.forEach { cat ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = if (isArabic) cat.labelAr else cat.labelEn,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.weight(1f)
                )
                Text(
                  text = "${cat.scorePercent}%",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary
                )
              }
              LinearProgressIndicator(
                progress = { (cat.scorePercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(7.dp)
                  .clip(RoundedCornerShape(50))
              )
              Text(
                text = cat.detailAr,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }
    }

    // 5. Local AI Coach Recommendations ("كيف تزيد عبادتك")
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
        border = BorderStroke(1.2.dp, extras.goldAccent.copy(alpha = 0.6f)),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("achievements_ai_recommendations_card")
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.AutoAwesome,
              contentDescription = null,
              tint = extras.goldAccent
            )
            Text(
              text = if (isArabic) "اقتراحات الذكاء الاصطناعي المحلي لزيادة عبادتك" else "Local AI Worship Growth Suggestions",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary
            )
          }

          if (evaluation.strengthsAr.isNotEmpty()) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Text(
                  text = if (isArabic) "نقاط تميزك:" else "Your Strengths:",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = EmeraldPrimary
                )
                evaluation.strengthsAr.forEach { point ->
                  Text(
                    text = "✦ $point",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                  )
                }
              }
            }
          }

          evaluation.recommendations.forEach { rec ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.4f)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  text = rec.titleAr,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary
                )
                Text(
                  text = rec.reasonAr,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                  onClick = { onExecuteAiAction(rec.targetAction) },
                  shape = RoundedCornerShape(50),
                  colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_rec_action_${rec.id}")
                ) {
                  Text(
                    text = rec.actionLabelAr,
                    fontWeight = FontWeight.Bold,
                    color = WarmIvoryBackground
                  )
                }
              }
            }
          }
        }
      }
    }

    // 6. Islamic Badges Section
    item {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("achievements_badges_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = if (isArabic) "الأوسمة الإيمانية" else "Islamic Commitment Badges",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary
        )

        evaluation.badges.chunked(2).forEach { pair ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            pair.forEach { badge ->
              Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                  containerColor = if (badge.unlocked) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                  } else {
                    MaterialTheme.colorScheme.surface
                  }
                ),
                border = BorderStroke(
                  width = if (badge.unlocked) 1.4.dp else 1.dp,
                  color = if (badge.unlocked) ChampagneGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                ),
                modifier = Modifier
                  .weight(1f)
                  .testTag("achievement_badge_${badge.id}")
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Icon(
                    imageVector = if (badge.unlocked) Icons.Filled.WorkspacePremium else Icons.Filled.Star,
                    contentDescription = badge.titleAr,
                    tint = if (badge.unlocked) ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.size(28.dp)
                  )
                  Text(
                    text = badge.titleAr,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                  )
                  Text(
                    text = badge.subtitleAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                  )
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = if (badge.unlocked) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant
                  ) {
                    Text(
                      text = badge.progressLabelAr,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = if (badge.unlocked) WarmIvoryBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                  }
                }
              }
            }
            if (pair.size == 1) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
        Spacer(modifier = Modifier.height(72.dp))
      }
    }
  }
}

@Composable
private fun WorshipCheckChip(
  label: String,
  checked: Boolean,
  tag: String,
  onClick: () -> Unit
) {
  FilterChip(
    selected = checked,
    onClick = onClick,
    leadingIcon = if (checked) {
      {
        Icon(
          imageVector = Icons.Filled.CheckCircle,
          contentDescription = null,
          modifier = Modifier.size(16.dp)
        )
      }
    } else null,
    label = { Text(label, fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium) },
    colors = FilterChipDefaults.filterChipColors(
      selectedContainerColor = EmeraldPrimary,
      selectedLabelColor = WarmIvoryBackground,
      selectedLeadingIconColor = ChampagneGoldBright
    ),
    modifier = Modifier
      .height(48.dp)
      .testTag(tag)
  )
}
