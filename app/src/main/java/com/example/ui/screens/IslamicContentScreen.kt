package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.IslamicContentItem
import com.example.ui.components.HijriCalendarFullPanel
import com.example.ui.components.InlineVoiceMicButton
import com.example.ui.components.PropheticSunnahContentPanel
import com.example.ui.theme.AmiriQuranFont
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.MamoThemeExtras
import com.example.ui.theme.SakinaOctagonMedallion
import com.example.util.AuthenticSeedData
import com.example.util.IllustratedIslamicStory
import com.example.util.ProphetStoryPage
import com.example.util.ProphetsStoriesData
import com.example.util.QuranIntegrityValidator
import com.example.util.SeerahAndRuqyahData

@Composable
fun IslamicContentScreen(
  isArabic: Boolean,
  hijriDateAr: String,
  hijriDateEn: String,
  getSectionContent: (String) -> List<IslamicContentItem>,
  voiceSelectedSection: String? = null,
  onVoiceMicClick: () -> Unit = {},
  isVoiceListeningHere: Boolean = false,
  completedSunnahIds: Set<String> = emptySet(),
  onToggleSunnahCompleted: (String) -> Unit = {},
  prophetStoryProgress: Map<String, Int> = emptyMap(),
  onSaveProphetStoryPage: (String, Int) -> Unit = { _, _ -> }
) {
  val sections = listOf(
    "prophets" to (if (isArabic) "قصص الأنبياء" else "Prophets"),
    "seerah" to (if (isArabic) "السيرة النبوية" else "Seerah"),
    "sunnah" to (if (isArabic) "السنة النبوية" else "Prophetic Sunnah"),
    "names" to (if (isArabic) "أسماء الله الحسنى" else "Names of Allah"),
    "ruqyah" to (if (isArabic) "الرقية الشرعية" else "Ruqyah"),
    "hijri" to (if (isArabic) "التقويم الهجري" else "Hijri Calendar"),
    "ramadan" to (if (isArabic) "رمضانيات" else "Ramadan")
  )
  var selectedSection by remember { mutableStateOf("prophets") }
  var searchQuery by remember { mutableStateOf("") }
  val expandedStoryIds = remember { mutableStateMapOf<String, Boolean>() }
  val ruqyahCounts = remember { mutableStateMapOf<String, Int>() }
  val ramadanChecks = remember { mutableStateMapOf<String, Boolean>() }
  val listState = rememberLazyListState()

  LaunchedEffect(voiceSelectedSection) {
    if (!voiceSelectedSection.isNullOrBlank()) {
      selectedSection = voiceSelectedSection
    }
  }

  LaunchedEffect(selectedSection) {
    listState.scrollToItem(0)
  }

  Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
    Spacer(modifier = Modifier.height(12.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        SakinaOctagonMedallion(
          text = "✦",
          size = 38.dp
        )
        Text(
          text = if (isArabic) "المحتوى الإسلامي" else "Sakina Islamic Hub",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary
        )
      }
      InlineVoiceMicButton(
        tagSuffix = "islamic",
        isListeningHere = isVoiceListeningHere,
        onClick = onVoiceMicClick,
        contentDescriptionText = if (isArabic) "أمر صوتي للمحتوى الإسلامي" else "Islamic Hub Voice Command"
      )
    }
    Spacer(modifier = Modifier.height(8.dp))

    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.testTag("islamic_section_tabs")
    ) {
      items(sections) { (key, label) ->
        FilterChip(
          selected = selectedSection == key,
          onClick = {
            selectedSection = key
            searchQuery = ""
          },
          label = { Text(label) },
          modifier = Modifier.testTag("islamic_tab_$key")
        )
      }
    }

    if (selectedSection != "hijri") {
      Spacer(modifier = Modifier.height(8.dp))
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        singleLine = true,
        shape = RoundedCornerShape(50),
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        placeholder = {
          Text(if (isArabic) "ابحث في هذا القسم..." else "Search this section...")
        },
        modifier = Modifier.fillMaxWidth().testTag("islamic_search_field")
      )
    }

    Spacer(modifier = Modifier.height(8.dp))

    if (selectedSection == "sunnah") {
      PropheticSunnahContentPanel(
        isArabic = isArabic,
        completedSunnahIds = completedSunnahIds,
        onToggleSunnahCompleted = onToggleSunnahCompleted,
        externalSearchQuery = searchQuery,
        showInlineSearch = false
      )
    } else {
      LazyColumn(
        state = listState,
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag("islamic_content_list")
      ) {
        val q = searchQuery.trim()
        when (selectedSection) {
          "prophets", "seerah" -> {
            val baseStories = if (selectedSection == "prophets") {
              ProphetsStoriesData.prophets
            } else {
              SeerahAndRuqyahData.seerahChapters
            }
            val cloudExtras = getSectionContent(selectedSection).filter { cloud ->
              baseStories.none { it.id == cloud.id || it.titleAr == cloud.titleAr }
            }
            val filteredStories = baseStories.filter {
              q.isBlank() || it.titleAr.contains(q, ignoreCase = true) ||
                it.summaryAr.contains(q, ignoreCase = true) ||
                it.fullStoryAr.contains(q, ignoreCase = true) ||
                it.pages.any { pg ->
                  pg.chapterTitleAr.contains(q, ignoreCase = true) ||
                    pg.bodyAr.contains(q, ignoreCase = true)
                }
            }

            item {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
              ) {
                Text(
                  text = if (selectedSection == "prophets") {
                    "قصص جميع الأنبياء والمرسلين المذكورين في القرآن الكريم (${baseStories.size} نبياً • كل قصة في كتاب كامل من 10 صفحات موثقة من قصص الأنبياء لابن كثير والبداية والنهاية مع حفظ تقدمك تلقائياً)."
                  } else {
                    "السيرة النبوية الكاملة مرتبة زمنياً من المولد في عام الفيل إلى حجة الوداع (${baseStories.size} فصلاً مفصلاً)."
                  },
                  modifier = Modifier.padding(12.dp),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer
                )
              }
            }

            items(filteredStories, key = { it.id }) { story ->
              val expanded = expandedStoryIds[story.id] ?: false
              val savedPageIdx = prophetStoryProgress[story.id] ?: 0
              if (selectedSection == "seerah") {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                  horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  Column(
                    modifier = Modifier.fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally
                  ) {
                    SakinaOctagonMedallion(
                      text = "✦",
                      size = 28.dp
                    )
                    Box(
                      modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .padding(top = 4.dp)
                        .background(ChampagneGold.copy(alpha = 0.5f))
                    )
                  }
                  Box(modifier = Modifier.weight(1f)) {
                    IllustratedStoryCard(
                      story = story,
                      expanded = expanded,
                      savedPageIndex = savedPageIdx,
                      onPersistPage = { pageIdx -> onSaveProphetStoryPage(story.id, pageIdx) },
                      onToggleExpand = { expandedStoryIds[story.id] = !expanded }
                    )
                  }
                }
              } else {
                IllustratedStoryCard(
                  story = story,
                  expanded = expanded,
                  savedPageIndex = savedPageIdx,
                  onPersistPage = { pageIdx -> onSaveProphetStoryPage(story.id, pageIdx) },
                  onToggleExpand = { expandedStoryIds[story.id] = !expanded }
                )
              }
            }

            items(cloudExtras.filter {
              q.isBlank() || it.titleAr.contains(q, ignoreCase = true) || it.bodyAr.contains(q, ignoreCase = true)
            }, key = { it.id }) { item ->
              StandardCuratedItemCard(
                item = item,
                fallbackImageRes = if (selectedSection == "seerah") R.drawable.img_cartoon_madinah_courtyard else R.drawable.img_cartoon_ark_nature
              )
            }
          }

          "names" -> {
            val filteredNames = AuthenticSeedData.namesOfAllah.filter {
              q.isBlank() || it.nameAr.contains(q, ignoreCase = true) ||
                it.meaningAr.contains(q, ignoreCase = true) ||
                it.number.toString() == q
            }
            item {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
              ) {
                Text(
                  text = if (isArabic) {
                    "أسماء الله الحسنى كاملة (${AuthenticSeedData.namesOfAllah.size} اسماً) مع معانيها الموثوقة — «إن لله تسعة وتسعين اسماً مئة إلا واحداً من أحصاها دخل الجنة»."
                  } else {
                    "All ${AuthenticSeedData.namesOfAllah.size} Beautiful Names of Allah with Meanings"
                  },
                  modifier = Modifier.padding(12.dp),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer
                )
              }
            }
            val namePairs = filteredNames.chunked(2)
            items(namePairs, key = { pair -> pair.first().number }) { pair ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                pair.forEach { name ->
                  Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.4f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                      .weight(1f)
                      .testTag("name_of_allah_${name.number}")
                  ) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                      SakinaOctagonMedallion(
                        text = if (isArabic) {
                          QuranIntegrityValidator.toArabicIndicDigits(name.number)
                        } else {
                          name.number.toString()
                        },
                        size = 40.dp
                      )
                      Text(
                        text = name.nameAr,
                        fontFamily = AmiriQuranFont,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                      )
                      Text(
                        text = name.meaningAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                  }
                }
                if (pair.size == 1) {
                  Spacer(modifier = Modifier.weight(1f))
                }
              }
            }
          }

          "ruqyah" -> {
            val filteredRuqyah = SeerahAndRuqyahData.ruqyahEntries.filter {
              q.isBlank() || it.titleAr.contains(q, ignoreCase = true) || it.textAr.contains(q, ignoreCase = true)
            }
            item {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
              ) {
                Text(
                  text = "الرقية الشرعية الكاملة من القرآن الكريم والسنة الصحيحة دون اختصار، مع عدّاد تكرار تفاعلي لكل ذكر وآية.",
                  modifier = Modifier.padding(12.dp),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer
                )
              }
            }
            items(filteredRuqyah, key = { it.id }) { entry ->
              val currentCount = ruqyahCounts[entry.id] ?: 0
              val done = currentCount >= entry.targetCount
              Card(
                colors = CardDefaults.cardColors(
                  containerColor = if (done) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                  } else {
                    MaterialTheme.colorScheme.surface
                  }
                ),
                modifier = Modifier.fillMaxWidth().testTag("ruqyah_card_${entry.id}")
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text(
                    text = entry.titleAr,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    text = entry.textAr,
                    fontFamily = AmiriQuranFont,
                    fontSize = 20.sp,
                    lineHeight = 34.sp
                  )
                  Text(
                    text = entry.guidanceAr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  Text(
                    text = "المصدر: ${entry.sourceRef}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Button(
                      onClick = {
                        if (currentCount < entry.targetCount) {
                          ruqyahCounts[entry.id] = currentCount + 1
                        }
                      },
                      modifier = Modifier.testTag("ruqyah_counter_${entry.id}")
                    ) {
                      if (done) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                      }
                      Text(
                        if (done) {
                          "تمت ($currentCount/${entry.targetCount})"
                        } else {
                          "تكرار ($currentCount / ${entry.targetCount})"
                        }
                      )
                    }
                    if (currentCount > 0) {
                      IconButton(onClick = { ruqyahCounts[entry.id] = 0 }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "إعادة ضبط العد")
                      }
                    }
                  }
                }
              }
            }
          }

          "hijri" -> {
            item {
              HijriCalendarFullPanel(
                isArabic = isArabic,
                hijriDateAr = hijriDateAr,
                hijriDateEn = hijriDateEn
              )
            }
          }

          else -> {
            // Ramadan Complete Companion
            item {
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().testTag("ramadan_checklist_card")
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text(
                    text = if (isArabic) "المفكرة الرمضانية اليومية" else "Daily Ramadan Checklist",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                  )
                  SeerahAndRuqyahData.ramadanChecklistItems.forEach { chk ->
                    val checked = ramadanChecks[chk.id] ?: false
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier.fillMaxWidth()
                    ) {
                      Checkbox(
                        checked = checked,
                        onCheckedChange = { ramadanChecks[chk.id] = it },
                        modifier = Modifier.testTag("ramadan_checklist_${chk.id}")
                      )
                      Column(modifier = Modifier.weight(1f)) {
                        Text(chk.titleAr, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(chk.subtitleAr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                      }
                    }
                  }
                }
              }
            }
            val entries = getSectionContent(selectedSection).filter {
              q.isBlank() || it.titleAr.contains(q, ignoreCase = true) || it.bodyAr.contains(q, ignoreCase = true)
            }
            items(entries, key = { it.id }) { item ->
              StandardCuratedItemCard(
                item = item,
                fallbackImageRes = R.drawable.img_cartoon_madinah_courtyard
              )
            }
          }
        }
        item { Spacer(modifier = Modifier.height(76.dp)) }
      }
    }
  }
}

@Composable
private fun IllustratedStoryCard(
  story: IllustratedIslamicStory,
  expanded: Boolean,
  savedPageIndex: Int = 0,
  onPersistPage: (Int) -> Unit = {},
  onToggleExpand: () -> Unit
) {
  val maxPageIdx = (story.pages.size - 1).coerceAtLeast(0)
  var currentPageIndex by rememberSaveable(story.id) {
    mutableIntStateOf(savedPageIndex.coerceIn(0, maxPageIdx))
  }
  var showFullBookReader by rememberSaveable(story.id) { mutableStateOf(false) }

  LaunchedEffect(savedPageIndex, story.pages.size) {
    val clamped = savedPageIndex.coerceIn(0, maxPageIdx)
    if (currentPageIndex == 0 && clamped > 0) {
      currentPageIndex = clamped
    }
  }

  val updateAndSavePage: (Int) -> Unit = { idx ->
    val clamped = idx.coerceIn(0, maxPageIdx)
    currentPageIndex = clamped
    onPersistPage(clamped)
  }

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.36f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth().testTag("story_card_${story.id}")
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Image(
        painter = painterResource(id = story.illustrationRes),
        contentDescription = story.titleAr,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxWidth()
          .height(160.dp)
          .clip(RoundedCornerShape(14.dp))
          .testTag("story_image_${story.id}")
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = story.titleAr,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f)
        )
        if (story.pages.isNotEmpty()) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(50)
          ) {
            Text(
              text = "${story.pages.size} صفحات مفصلة",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
          }
        }
      }
      Text(
        text = story.subtitleAr,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.secondary
      )
      Text(
        text = story.summaryAr,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium
      )

      if (story.pages.isNotEmpty()) {
        val safeIdx = currentPageIndex.coerceIn(0, story.pages.lastIndex)
        val fraction = ((safeIdx + 1).toFloat() / story.pages.size.coerceAtLeast(1)).coerceIn(0f, 1f)
        val pct = (fraction * 100f).toInt()
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("story_progress_${story.id}"),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "مؤشر التقدم: صفحة ${safeIdx + 1} من ${story.pages.size}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary
            )
            Text(
              text = "$pct%",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.secondary
            )
          }
          LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(RoundedCornerShape(50))
          )
        }

        FilledTonalButton(
          onClick = { showFullBookReader = true },
          shape = RoundedCornerShape(50),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("story_open_book_${story.id}")
        ) {
          Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (safeIdx > 0) {
              "متابعة قراءة الكتاب (من صفحة ${safeIdx + 1})"
            } else {
              "فتح الكتاب الكامل (${story.pages.size} صفحات)"
            },
            fontWeight = FontWeight.Bold
          )
        }
      }

      if (expanded) {
        if (story.pages.isNotEmpty()) {
          val safeIdx = currentPageIndex.coerceIn(0, story.pages.lastIndex)
          val activePage = story.pages[safeIdx]
          PaginatedProphetBookBlock(
            story = story,
            activePage = activePage,
            currentIndex = safeIdx,
            totalPages = story.pages.size,
            onSelectPageIndex = { updateAndSavePage(it) },
            onOpenFullscreenReader = { showFullBookReader = true }
          )
        } else {
          Text(
            text = story.fullStoryAr,
            style = MaterialTheme.typography.bodyLarge,
            lineHeight = 26.sp
          )
        }
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = "الدروس المستفادة: ${story.lessonsAr}",
            modifier = Modifier.padding(10.dp),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = story.sourceRef,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.weight(1f)
        )
        TextButton(
          onClick = onToggleExpand,
          modifier = Modifier.testTag("story_expand_${story.id}")
        ) {
          Text(
            when {
              expanded -> "طي القصة"
              story.pages.isNotEmpty() -> "اقرأ الكتاب (${story.pages.size} صفحات)"
              else -> "اقرأ التفاصيل كاملة"
            }
          )
          Icon(
            imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            contentDescription = null
          )
        }
      }
    }
  }

  if (showFullBookReader && story.pages.isNotEmpty()) {
    ProphetFullScreenRealBookDialog(
      story = story,
      initialPageIndex = currentPageIndex.coerceIn(0, story.pages.lastIndex),
      onPageSettled = { updateAndSavePage(it) },
      onDismiss = { showFullBookReader = false }
    )
  }
}

@Composable
private fun ProphetFullScreenRealBookDialog(
  story: IllustratedIslamicStory,
  initialPageIndex: Int,
  onPageSettled: (Int) -> Unit,
  onDismiss: () -> Unit
) {
  val extras = MamoThemeExtras.colors
  val totalPages = story.pages.size.coerceAtLeast(1)
  val pagerState = rememberPagerState(
    initialPage = initialPageIndex.coerceIn(0, story.pages.lastIndex),
    pageCount = { story.pages.size }
  )
  val scope = rememberCoroutineScope()

  LaunchedEffect(pagerState.settledPage) {
    onPageSettled(pagerState.settledPage)
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false
    )
  ) {
    Surface(
      color = MaterialTheme.colorScheme.background,
      modifier = Modifier
        .fillMaxSize()
        .testTag("prophet_fullscreen_book_${story.id}")
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
      ) {
        // Book Spine Top Header
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
            .padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = story.titleAr,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary
            )
            Text(
              text = "الصفحة ${pagerState.currentPage + 1} من $totalPages • اسحب أفقياً لتقليب الصفحات",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.testTag("prophet_book_page_indicator_${story.id}")
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .size(48.dp)
              .testTag("prophet_fullscreen_close_${story.id}")
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "إغلاق الكتاب",
              tint = MaterialTheme.colorScheme.primary
            )
          }
        }

        LinearProgressIndicator(
          progress = { ((pagerState.currentPage + 1).toFloat() / totalPages).coerceIn(0f, 1f) },
          modifier = Modifier
            .fillMaxWidth()
            .height(5.dp)
        )

        // Quick-Jump Page Strip 1..10
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          items(story.pages, key = { it.pageNumber }) { p ->
            val idx = (p.pageNumber - 1).coerceIn(0, story.pages.lastIndex)
            FilterChip(
              selected = pagerState.currentPage == idx,
              onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
              label = { Text("${p.pageNumber}") },
              modifier = Modifier.testTag("prophet_book_pill_${story.id}_${p.pageNumber}")
            )
          }
        }

        // Physical Book Horizontal Pager
        HorizontalPager(
          state = pagerState,
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .testTag("prophet_book_pager_${story.id}")
        ) { pageIdx ->
          val page = story.pages[pageIdx]
          Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, extras.goldAccent.copy(alpha = 0.65f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            modifier = Modifier
              .fillMaxSize()
              .padding(vertical = 6.dp)
          ) {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = RoundedCornerShape(50)
                ) {
                  Text(
                    text = "ورقة ${page.pageNumber} من $totalPages",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                  )
                }
                SakinaOctagonMedallion(text = "${page.pageNumber}", size = 32.dp)
              }

              Text(
                text = page.chapterTitleAr,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
              )

              Text(
                text = page.bodyAr,
                style = MaterialTheme.typography.bodyLarge,
                fontSize = 18.sp,
                lineHeight = 32.sp,
                color = MaterialTheme.colorScheme.onSurface
              )

              if (page.scriptureQuoteAr.isNotBlank()) {
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                  border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.5f)),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Text(
                    text = page.scriptureQuoteAr,
                    fontFamily = AmiriQuranFont,
                    fontSize = 20.sp,
                    lineHeight = 34.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(14.dp)
                  )
                }
              }

              if (page.takeawayAr.isNotBlank()) {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Text(
                    text = "العبرة التربوية: ${page.takeawayAr}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp)
                  )
                }
              }

              if (page.classicalSourceAr.isNotBlank()) {
                Text(
                  text = "المرجع والمصدر الموثوق: ${page.classicalSourceAr}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.secondary
                )
              }
            }
          }
        }

        // Bottom Book Controls
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          OutlinedButton(
            onClick = {
              val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
              scope.launch { pagerState.animateScrollToPage(prev) }
            },
            enabled = pagerState.currentPage > 0,
            shape = RoundedCornerShape(50),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("prophet_book_prev_${story.id}")
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("الصفحة السابقة", fontWeight = FontWeight.SemiBold)
          }
          Button(
            onClick = {
              val next = (pagerState.currentPage + 1).coerceAtMost(story.pages.lastIndex)
              scope.launch { pagerState.animateScrollToPage(next) }
            },
            enabled = pagerState.currentPage < story.pages.lastIndex,
            shape = RoundedCornerShape(50),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("prophet_book_next_${story.id}")
          ) {
            Text("الصفحة التالية", fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun PaginatedProphetBookBlock(
  story: IllustratedIslamicStory,
  activePage: ProphetStoryPage,
  currentIndex: Int,
  totalPages: Int,
  onSelectPageIndex: (Int) -> Unit,
  onOpenFullscreenReader: (() -> Unit)?
) {
  val extras = MamoThemeExtras.colors
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f),
    border = BorderStroke(1.2.dp, extras.goldAccent.copy(alpha = 0.5f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("prophet_reader_panel_${story.id}")
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      // Header bar: Page indicator + full-screen reader launch
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(
            Icons.AutoMirrored.Filled.MenuBook,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
          )
          Text(
            text = "الصفحة ${currentIndex + 1} من $totalPages",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("prophet_page_indicator_${story.id}")
          )
        }
        if (onOpenFullscreenReader != null) {
          TextButton(
            onClick = onOpenFullscreenReader,
            modifier = Modifier.testTag("prophet_fullscreen_reader_${story.id}")
          ) {
            Icon(Icons.Filled.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("وضع القراءة")
          }
        }
      }

      LinearProgressIndicator(
        progress = { ((currentIndex + 1).toFloat() / totalPages.coerceAtLeast(1)).coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxWidth().height(6.dp)
      )

      // Quick Page Number Pills (1..5+)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(story.pages, key = { it.pageNumber }) { page ->
          val pageIdx = (page.pageNumber - 1).coerceIn(0, story.pages.lastIndex)
          FilterChip(
            selected = pageIdx == currentIndex,
            onClick = { onSelectPageIndex(pageIdx) },
            label = { Text("صفحة ${page.pageNumber}") },
            modifier = Modifier.testTag("prophet_page_pill_${story.id}_${page.pageNumber}")
          )
        }
      }

      Text(
        text = activePage.chapterTitleAr,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
      )

      Text(
        text = activePage.bodyAr,
        style = MaterialTheme.typography.bodyLarge,
        lineHeight = 29.sp,
        color = MaterialTheme.colorScheme.onSurface
      )

      if (activePage.scriptureQuoteAr.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
          border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = activePage.scriptureQuoteAr,
            fontFamily = AmiriQuranFont,
            fontSize = 18.sp,
            lineHeight = 31.sp,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(12.dp)
          )
        }
      }

      if (activePage.takeawayAr.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = "عبرة الصفحة: ${activePage.takeawayAr}",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(10.dp)
          )
        }
      }

      if (activePage.classicalSourceAr.isNotBlank()) {
        Text(
          text = "التوثيق العلمي: ${activePage.classicalSourceAr}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.secondary
        )
      }

      // Next / Previous pagination controls
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        OutlinedButton(
          onClick = { onSelectPageIndex(currentIndex - 1) },
          enabled = currentIndex > 0,
          modifier = Modifier
            .weight(1f)
            .testTag("prophet_prev_page_${story.id}")
        ) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("السابق")
        }
        FilledTonalButton(
          onClick = { onSelectPageIndex(currentIndex + 1) },
          enabled = currentIndex < totalPages - 1,
          modifier = Modifier
            .weight(1f)
            .testTag("prophet_next_page_${story.id}")
        ) {
          Text("التالي")
          Spacer(modifier = Modifier.width(6.dp))
          Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
        }
      }
    }
  }
}

@Composable
private fun StandardCuratedItemCard(
  item: IslamicContentItem,
  @DrawableRes fallbackImageRes: Int? = null
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.36f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      if (fallbackImageRes != null) {
        Image(
          painter = painterResource(id = fallbackImageRes),
          contentDescription = item.titleAr,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .clip(RoundedCornerShape(12.dp))
        )
      }
      Text(
        text = item.titleAr,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary
      )
      Text(
        text = item.bodyAr,
        style = MaterialTheme.typography.bodyLarge
      )
      Text(
        text = "المصدر: ${item.sourceRef}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.secondary
      )
    }
  }
}
