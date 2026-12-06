package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.theme.MamoThemeExtras
import com.example.util.PropheticSunnahData
import com.example.util.SunnahCategory
import com.example.util.SunnahPracticeEntry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PropheticSunnahScreen(
  isArabic: Boolean,
  completedSunnahIds: Set<String>,
  onToggleSunnahCompleted: (String) -> Unit,
  onBack: () -> Unit,
  onVoiceMicClick: () -> Unit = {},
  isVoiceListeningHere: Boolean = false
) {
  BackHandler(onBack = onBack)

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = if (isArabic) "السنة النبوية الشاملة" else "Prophetic Sunnah",
            fontWeight = FontWeight.Bold
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("sunnah_back_button")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = if (isArabic) "رجوع" else "Back"
            )
          }
        },
        actions = {
          InlineVoiceMicButton(
            tagSuffix = "sunnah",
            isListeningHere = isVoiceListeningHere,
            onClick = onVoiceMicClick,
            contentDescriptionText = if (isArabic) "أمر صوتي للسنة النبوية" else "Sunnah Voice Command"
          )
        }
      )
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(horizontal = 16.dp)
    ) {
      PropheticSunnahContentPanel(
        isArabic = isArabic,
        completedSunnahIds = completedSunnahIds,
        onToggleSunnahCompleted = onToggleSunnahCompleted,
        showInlineSearch = true
      )
    }
  }
}

@Composable
fun PropheticSunnahContentPanel(
  isArabic: Boolean,
  completedSunnahIds: Set<String>,
  onToggleSunnahCompleted: (String) -> Unit,
  externalSearchQuery: String = "",
  showInlineSearch: Boolean = false
) {
  var selectedCategoryId by remember { mutableStateOf("all") }
  var localSearchQuery by remember { mutableStateOf("") }
  val activeQuery = if (showInlineSearch) localSearchQuery else externalSearchQuery
  val q = activeQuery.trim()

  val rawatibEntries = remember {
    PropheticSunnahData.rawatibEntries.filter { it.rakahCount > 0 }
  }
  val completedRawatibRakahs = remember(completedSunnahIds, rawatibEntries) {
    rawatibEntries.filter { it.id in completedSunnahIds }.sumOf { it.rakahCount }.coerceAtMost(12)
  }

  val filteredItems = remember(selectedCategoryId, q) {
    PropheticSunnahData.allEntries.filter { entry ->
      val catMatch = selectedCategoryId == "all" || entry.category.id == selectedCategoryId
      val qMatch = q.isBlank() ||
        entry.titleAr.contains(q, ignoreCase = true) ||
        entry.hadithTextAr.contains(q, ignoreCase = true) ||
        entry.howToApplyAr.contains(q, ignoreCase = true) ||
        entry.sourceRef.contains(q, ignoreCase = true)
      catMatch && qMatch
    }
  }

  val categories = remember(isArabic) {
    listOf("all" to (if (isArabic) "الكل (${PropheticSunnahData.allEntries.size})" else "All")) +
      SunnahCategory.entries.map { cat ->
        cat.id to (if (isArabic) cat.titleAr else cat.titleEn)
      }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    if (showInlineSearch) {
      OutlinedTextField(
        value = localSearchQuery,
        onValueChange = { localSearchQuery = it },
        singleLine = true,
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        placeholder = { Text(if (isArabic) "ابحث في السنن والرواتب والأخلاق..." else "Search Sunnah...") },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("sunnah_search_field")
      )
      Spacer(modifier = Modifier.height(8.dp))
    }

    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.testTag("sunnah_category_chips")
    ) {
      items(categories) { (id, label) ->
        FilterChip(
          selected = selectedCategoryId == id,
          onClick = { selectedCategoryId = id },
          label = { Text(label) },
          modifier = Modifier.testTag("sunnah_filter_$id")
        )
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    LazyColumn(
      contentPadding = PaddingValues(vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier
        .fillMaxSize()
        .testTag("sunnah_list")
    ) {
      item {
        RawatibProgressBannerCard(
          isArabic = isArabic,
          completedRakahs = completedRawatibRakahs,
          totalCompletedCount = completedSunnahIds.size,
          totalEntries = PropheticSunnahData.allEntries.size
        )
      }

      items(filteredItems, key = { it.id }) { entry ->
        SunnahEntryCard(
          isArabic = isArabic,
          entry = entry,
          isCompleted = entry.id in completedSunnahIds,
          onToggleCompleted = { onToggleSunnahCompleted(entry.id) }
        )
      }

      item { Spacer(modifier = Modifier.height(72.dp)) }
    }
  }
}

@Composable
private fun RawatibProgressBannerCard(
  isArabic: Boolean,
  completedRakahs: Int,
  totalCompletedCount: Int,
  totalEntries: Int
) {
  val extras = MamoThemeExtras.colors
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)),
    border = BorderStroke(1.2.dp, extras.goldAccent.copy(alpha = 0.55f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("sunnah_rawatib_progress_card")
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text(
            text = if (isArabic) "تتبع السنن الرواتب اليومية (12 ركعة)" else "Daily 12-Rakah Rawatib Tracker",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
        }
        Surface(
          color = MaterialTheme.colorScheme.primary,
          shape = RoundedCornerShape(50)
        ) {
          Text(
            text = if (isArabic) "$completedRakahs / 12 ركعة" else "$completedRakahs / 12",
            color = MaterialTheme.colorScheme.onPrimary,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
          )
        }
      }

      LinearProgressIndicator(
        progress = { (completedRakahs / 12f).coerceIn(0f, 1f) },
        modifier = Modifier
          .fillMaxWidth()
          .height(7.dp)
      )

      Text(
        text = if (isArabic) {
          "«مَنْ صَلَّى اثْنَتَيْ عَشْرَةَ رَكْعَةً فِي يَوْمٍ وَلَيْلَةٍ بُنِيَ لَهُ بِهِنَّ بَيْتٌ فِي الْجَنَّةِ» — رواه مسلم • السنن المنجزة اليوم: $totalCompletedCount من $totalEntries"
        } else {
          "12 daily Rawatib rak'ahs (Sahih Muslim) • Completed today: $totalCompletedCount / $totalEntries"
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onPrimaryContainer
      )
    }
  }
}

@Composable
private fun SunnahEntryCard(
  isArabic: Boolean,
  entry: SunnahPracticeEntry,
  isCompleted: Boolean,
  onToggleCompleted: () -> Unit
) {
  val extras = MamoThemeExtras.colors
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (isCompleted) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
      } else {
        MaterialTheme.colorScheme.surface
      }
    ),
    border = BorderStroke(
      width = 1.dp,
      color = if (isCompleted) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else extras.goldAccent.copy(alpha = 0.35f)
    ),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("sunnah_card_${entry.id}")
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = entry.titleAr,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
          Spacer(modifier = Modifier.height(2.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(8.dp)
            ) {
              Text(
                text = if (isArabic) entry.category.titleAr else entry.category.titleEn,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
              )
            }
            Text(
              text = entry.timingOrRakahsAr,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.secondary,
              fontWeight = FontWeight.SemiBold
            )
          }
        }

        IconButton(
          onClick = onToggleCompleted,
          modifier = Modifier
            .size(48.dp)
            .testTag("sunnah_toggle_${entry.id}")
        ) {
          Icon(
            imageVector = if (isCompleted) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = if (isCompleted) "تم العمل بهذه السنة اليوم" else "تحديد السنة كمنجزة اليوم",
            tint = if (isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(28.dp)
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = entry.hadithTextAr,
          fontFamily = AmiriQuranFont,
          fontSize = 18.sp,
          lineHeight = 30.sp,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.padding(12.dp)
        )
      }

      Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Icon(
          imageVector = Icons.Filled.AutoAwesome,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp).padding(top = 2.dp)
        )
        Text(
          text = "التطبيق العملي: ${entry.howToApplyAr}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface
        )
      }

      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = "الثمرة والأجر: ${entry.rewardAr}",
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        )
      }

      Text(
        text = "المصدر: ${entry.sourceRef}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.secondary,
        fontWeight = FontWeight.Medium
      )
    }
  }
}
