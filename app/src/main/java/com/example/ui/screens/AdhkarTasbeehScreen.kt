package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DhikrEntry
import com.example.ui.components.ElectronicCounter3D
import com.example.ui.components.InlineVoiceMicButton
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.EmeraldContainerLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MamoThemeExtras
import com.example.ui.theme.SakinaOctagonMedallion
import com.example.ui.theme.WarmIvoryBackground
import com.example.ui.theme.sakinaCornerArabesqueBorder
import com.example.util.AdhkarCategoryInfo
import com.example.util.AuthenticSeedData

@Composable
fun AdhkarTasbeehScreen(
  isArabic: Boolean,
  tasbeehTotal: Long,
  todayCategoryCount: (String) -> Int,
  onCompleteDhikr: (String, Int) -> Unit,
  onIncrementTasbeeh: () -> Unit,
  onResetTasbeeh: () -> Unit,
  categories: List<AdhkarCategoryInfo> = AuthenticSeedData.adhkarCategories,
  allEntries: List<DhikrEntry> = AuthenticSeedData.adhkarEntries,
  voiceSelectedCategoryId: String? = null,
  onVoiceMicClick: () -> Unit = {},
  isVoiceListeningHere: Boolean = false
) {
  val effectiveCategories = categories.ifEmpty { AuthenticSeedData.adhkarCategories }
  val effectiveEntries = allEntries.ifEmpty { AuthenticSeedData.adhkarEntries }
  var selectedTab by remember { mutableIntStateOf(0) }
  var selectedCatId by remember(effectiveCategories) {
    mutableStateOf(effectiveCategories.firstOrNull()?.id ?: "morning")
  }
  LaunchedEffect(voiceSelectedCategoryId) {
    if (!voiceSelectedCategoryId.isNullOrBlank()) {
      selectedTab = 0
      selectedCatId = voiceSelectedCategoryId
    }
  }
  val haptics = LocalHapticFeedback.current
  val goldAccent = MamoThemeExtras.colors.goldAccent

  val tasbeehPhrases = listOf(
    "سُبْحَانَ اللَّهِ",
    "الْحَمْدُ لِلَّهِ",
    "اللَّهُ أَكْبَرُ",
    "لَا إِلَٰهَ إِلَّا اللَّهُ",
    "أَسْتَغْفِرُ اللَّهَ"
  )
  var selectedPhraseIdx by remember { mutableIntStateOf(0) }

  Column(modifier = Modifier.fillMaxSize()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      SakinaOctagonMedallion(
        text = "۞",
        size = 34.dp,
        fillColor = EmeraldPrimary,
        borderColor = goldAccent,
        textColor = ChampagneGoldBright
      )
      Text(
        text = if (isArabic) "الأذكار والتسبيح" else "Adhkar & Tasbeeh",
        fontFamily = AmiriQuranFont,
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
      )
      InlineVoiceMicButton(
        tagSuffix = "adhkar",
        isListeningHere = isVoiceListeningHere,
        onClick = onVoiceMicClick,
        contentDescriptionText = if (isArabic) "أمر صوتي للأذكار والتسبيح" else "Adhkar Voice Command"
      )
    }

    TabRow(selectedTabIndex = selectedTab) {
      Tab(
        selected = selectedTab == 0,
        onClick = { selectedTab = 0 },
        text = { Text(if (isArabic) "الأذكار اليومية" else "Daily Adhkar") }
      )
      Tab(
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        text = { Text(if (isArabic) "عداد التسبيح" else "Tasbeeh Counter") }
      )
    }

    if (selectedTab == 0) {
      val gridCategories = effectiveCategories.take(4)
      val completedCats = gridCategories.count { cat ->
        val catTarget = effectiveEntries.count { it.categoryId == cat.id }.coerceAtLeast(1)
        todayCategoryCount(cat.id) >= catTarget
      }
      val totalCats = gridCategories.size.coerceAtLeast(1)
      val entries = remember(selectedCatId, effectiveEntries) {
        effectiveEntries.filter { it.categoryId == selectedCatId }
      }
      val doneCount = todayCategoryCount(selectedCatId)

      LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // 1. Daily Mission Progress Ring Card (Mockup 2 right)
        item {
          Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.45f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier
              .fillMaxWidth()
              .sakinaCornerArabesqueBorder(goldColor = goldAccent, emeraldColor = EmeraldPrimary)
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.size(72.dp)) {
                CircularProgressIndicator(
                  progress = { (completedCats.toFloat() / totalCats).coerceIn(0f, 1f) },
                  modifier = Modifier.fillMaxSize(),
                  strokeWidth = 6.dp,
                  color = EmeraldPrimary,
                  trackColor = EmeraldContainerLight
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text(
                    text = "$completedCats/$totalCats",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                  )
                  Text(
                    text = if (isArabic) "مكتمل" else "Done",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
              Column(
                modifier = Modifier
                  .weight(1f)
                  .padding(start = 14.dp),
                horizontalAlignment = Alignment.End
              ) {
                Text(
                  text = if (isArabic) "مهمتك اليوم" else "Today's Goal",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary
                )
                Text(
                  text = if (isArabic) "أكمل أذكارك اليومية • ورد $doneCount/${entries.size}" else "Complete daily Adhkar • $doneCount/${entries.size}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }
        }

        // 2. 2x2 Category Grid alternating Emerald & Cream/Sage (Mockup 2 right)
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            gridCategories.chunked(2).forEachIndexed { rowIdx, pair ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                pair.forEachIndexed { colIdx, cat ->
                  val isDarkTile = (rowIdx == 0 && colIdx == 1) || (rowIdx == 1 && colIdx == 0)
                  val isSelected = selectedCatId == cat.id
                  val iconVec = when {
                    cat.id.contains("morning") -> Icons.Filled.WbSunny
                    cat.id.contains("evening") -> Icons.Filled.NightsStay
                    cat.id.contains("sleep") -> Icons.Filled.Bedtime
                    else -> Icons.Filled.Mosque
                  }
                  val container = when {
                    isDarkTile -> EmeraldPrimary
                    colIdx == 0 && rowIdx == 1 -> EmeraldContainerLight
                    else -> MaterialTheme.colorScheme.surface
                  }
                  val contentColor = if (isDarkTile) WarmIvoryBackground else MaterialTheme.colorScheme.primary
                  Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = container),
                    border = BorderStroke(
                      width = if (isSelected) 2.2.dp else 1.dp,
                      color = if (isSelected) ChampagneGold else goldAccent.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                      .weight(1f)
                      .height(112.dp)
                      .clickable { selectedCatId = cat.id }
                  ) {
                    Column(
                      modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.Center
                    ) {
                      Icon(
                        imageVector = iconVec,
                        contentDescription = cat.titleAr,
                        tint = if (isDarkTile) ChampagneGoldBright else EmeraldPrimary,
                        modifier = Modifier.size(28.dp)
                      )
                      Spacer(modifier = Modifier.height(6.dp))
                      Text(
                        text = if (isArabic) cat.titleAr else cat.titleEn,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                      )
                    }
                  }
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
              }
            }

            if (effectiveCategories.size > 4) {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(effectiveCategories.drop(4), key = { it.id }) { cat ->
                  FilterChip(
                    selected = selectedCatId == cat.id,
                    onClick = { selectedCatId = cat.id },
                    label = { Text(if (isArabic) cat.titleAr else cat.titleEn) }
                  )
                }
              }
            }
          }
        }

        // Quranic Verse Ribbon
        item {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Text(
                text = "﴿ وَاذْكُرُوا اللَّهَ كَثِيرًا لَّعَلَّكُمْ تُفْلِحُونَ ﴾",
                fontFamily = AmiriQuranFont,
                fontSize = 19.sp,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
              )
              Text(
                text = if (isArabic) "سورة الجمعة - الآية ١٠ • اضغط على الذكر لحساب التقدم" else "Al-Jumu'ah 62:10 • Tap each Dhikr to track",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }

        // Selected Category Dhikr Cards
        items(entries, key = { it.id }) { dhikr ->
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.35f)),
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCompleteDhikr(selectedCatId, entries.size)
              }
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text(
                text = dhikr.textAr,
                fontFamily = AmiriQuranFont,
                fontSize = 21.sp,
                lineHeight = 36.sp
              )
              Spacer(modifier = Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = dhikr.sourceAr,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.weight(1f)
                )
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = RoundedCornerShape(50)
                ) {
                  Text(
                    text = "${dhikr.targetCount}×",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                  )
                }
              }
            }
          }
        }
        item { Spacer(modifier = Modifier.height(76.dp)) }
      }
    } else {
      var selectedGoal by remember { mutableIntStateOf(33) }
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(tasbeehPhrases.indices.toList()) { idx ->
            FilterChip(
              selected = selectedPhraseIdx == idx,
              onClick = { selectedPhraseIdx = idx },
              label = { Text(tasbeehPhrases[idx]) }
            )
          }
        }

        Text(
          text = tasbeehPhrases[selectedPhraseIdx],
          fontFamily = AmiriQuranFont,
          fontSize = 28.sp,
          color = MaterialTheme.colorScheme.primary,
          textAlign = TextAlign.Center
        )

        ElectronicCounter3D(
          isArabic = isArabic,
          count = tasbeehTotal,
          target = selectedGoal,
          phraseTitle = tasbeehPhrases[selectedPhraseIdx],
          onIncrement = onIncrementTasbeeh,
          onReset = onResetTasbeeh,
          onSelectTarget = { selectedGoal = it },
          tapButtonTestTag = "tasbeeh_tap_circle",
          resetButtonTestTag = "tasbeeh_reset_button"
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(listOf(33, 99, 100, 1000, 0)) { goal ->
            FilterChip(
              selected = selectedGoal == goal,
              onClick = { selectedGoal = goal },
              label = {
                Text(
                  if (goal == 0) (if (isArabic) "مفتوح" else "Open")
                  else if (isArabic) "هدف $goal" else "Goal $goal"
                )
              }
            )
          }
        }
        Spacer(modifier = Modifier.height(72.dp))
      }
    }
  }
}
