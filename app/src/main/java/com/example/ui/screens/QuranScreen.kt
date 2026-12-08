package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.example.data.model.AyahItem
import com.example.data.model.BookmarkItem
import com.example.data.model.RecitationPortionScope
import com.example.data.model.ReciterProfile
import com.example.data.model.SurahSummary
import com.example.data.model.TafsirEdition
import com.example.data.model.TranslationLanguage
import com.example.ui.components.AyahRecitationPickerSheet
import com.example.ui.components.InlineVoiceMicButton
import com.example.ui.components.MushafAppearanceSettingsSheet
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.KfgqpcUthmanicHafsFont
import com.example.ui.theme.MamoAppThemeStyle
import com.example.ui.theme.MamoThemeExtras
import com.example.ui.theme.MushafFontStyle
import com.example.ui.theme.MushafInkColor
import com.example.ui.theme.MushafLineSpacing
import com.example.ui.theme.MushafPaperTheme
import com.example.ui.theme.SakinaOctagonMedallion
import com.example.ui.theme.WarmIvoryBackground
import com.example.ui.theme.drawRubElHizb
import com.example.ui.theme.resolveMushafPalette
import com.example.ui.viewmodel.AudioPlayerUiState
import com.example.ui.viewmodel.QuranUiState
import com.example.util.QuranIntegrityValidator

@Composable
fun QuranScreen(
  isArabic: Boolean,
  quranState: QuranUiState,
  audioState: AudioPlayerUiState,
  bookmarks: List<BookmarkItem>,
  lastSurah: Int,
  lastAyah: Int,
  lastPage: Int,
  onSearchChange: (String) -> Unit,
  onRetrySurahs: () -> Unit,
  onOpenSurah: (Int) -> Unit,
  onOpenPage: (Int) -> Unit,
  onPlaySurahAudio: (SurahSummary) -> Unit,
  onPlayJuzPortion: (ReciterProfile, Int, Boolean) -> Unit = { _, _, _ -> },
  onPlayAyahOrRangePortion: (ReciterProfile, Int, Int, Int, Boolean) -> Unit = { _, _, _, _, _ -> },
  onPlayPagePortion: (ReciterProfile, Int, Boolean) -> Unit = { _, _, _ -> },
  selectedAppTheme: MamoAppThemeStyle = MamoAppThemeStyle.EMERALD_GOLD_LIGHT,
  onSelectMushafFontStyle: (MushafFontStyle) -> Unit = {},
  onSelectMushafPaperTheme: (MushafPaperTheme) -> Unit = {},
  onSelectMushafInkColor: (MushafInkColor) -> Unit = {},
  onSelectMushafLineSpacing: (MushafLineSpacing) -> Unit = {},
  onAdjustFontSize: (Float) -> Unit = {},
  onToggleAutoPlayMujawwad: (Boolean) -> Unit = {},
  onSelectAppTheme: (MamoAppThemeStyle) -> Unit = {},
  onVoiceMicClick: () -> Unit = {},
  isVoiceListeningHere: Boolean = false
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  var pickerJuzNumber by remember { mutableStateOf<Int?>(null) }
  var showAppearanceSheet by remember { mutableStateOf(false) }
  val quranBookmarks = remember(bookmarks) { bookmarks.filter { it.itemType == "quran" } }
  val goldAccent = MamoThemeExtras.colors.goldAccent
  val lastSurahName = remember(quranState.surahs, lastSurah) {
    quranState.surahs.firstOrNull { it.number == lastSurah }?.nameAr ?: "سورة الفاتحة"
  }

  Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
    Spacer(modifier = Modifier.height(10.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      IconButton(
        onClick = { showAppearanceSheet = true },
        modifier = Modifier.size(48.dp).testTag("quran_appearance_button")
      ) {
        Icon(
          Icons.Filled.Palette,
          contentDescription = if (isArabic) "إعدادات ألوان المصحف والخط" else "Mushaf Style",
          tint = MaterialTheme.colorScheme.primary
        )
      }
      Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Text(
          text = if (isArabic) "القرآن الكريم" else "The Noble Quran",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (quranState.provenance.isVerified) {
            Icon(
              Icons.Filled.Verified,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
          }
          Text(
            text = if (quranState.provenance.isVerified) {
              if (isArabic) "مصحف المدينة • 114 سورة" else "Verified Uthmani • 114 Surahs"
            } else {
              if (isArabic) "جاري التحقق..." else "Verifying..."
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
      InlineVoiceMicButton(
        tagSuffix = "quran",
        isListeningHere = isVoiceListeningHere,
        onClick = onVoiceMicClick,
        contentDescriptionText = if (isArabic) "بحث صوتي في القرآن" else "Voice Search Quran"
      )
    }

    Spacer(modifier = Modifier.height(10.dp))

    OutlinedTextField(
      value = quranState.searchQuery,
      onValueChange = onSearchChange,
      modifier = Modifier.fillMaxWidth().testTag("quran_search_field"),
      placeholder = {
        Text(
          if (isArabic) "ابحث عن سورة أو آية..." else "Search Surah or Ayah..."
        )
      },
      leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
      trailingIcon = {
        SakinaOctagonMedallion(
          text = "۞",
          size = 28.dp,
          fillColor = MaterialTheme.colorScheme.primaryContainer,
          borderColor = goldAccent,
          textColor = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(end = 6.dp)
        )
      },
      singleLine = true,
      shape = RoundedCornerShape(50)
    )

    Spacer(modifier = Modifier.height(10.dp))

    // Deep Forest Emerald Full-Width Continue Reading Card (Mockup 2)
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = EmeraldPrimary),
      border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.65f)),
      elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("quran_continue_reading_button")
        .clickable { onOpenPage(lastPage) }
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        SakinaOctagonMedallion(
          text = if (isArabic) QuranIntegrityValidator.toArabicIndicDigits(lastPage) else "$lastPage",
          size = 40.dp,
          fillColor = EmeraldDeep,
          borderColor = ChampagneGoldBright,
          textColor = ChampagneGoldBright
        )
        Column(
          modifier = Modifier
            .weight(1f)
            .padding(horizontal = 12.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(
            text = if (isArabic) "متابعة القراءة" else "Continue Reading",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = WarmIvoryBackground
          )
          Text(
            text = if (isArabic) "$lastSurahName • صفحة $lastPage" else "$lastSurahName • Page $lastPage",
            style = MaterialTheme.typography.labelMedium,
            color = ChampagneGoldBright,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        Icon(
          imageVector = Icons.AutoMirrored.Filled.MenuBook,
          contentDescription = null,
          tint = ChampagneGoldBright,
          modifier = Modifier.size(26.dp)
        )
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
    TabRow(selectedTabIndex = selectedTab) {
      Tab(
        selected = selectedTab == 0,
        onClick = { selectedTab = 0 },
        text = { Text(if (isArabic) "السور" else "Surahs") }
      )
      Tab(
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        text = { Text(if (isArabic) "الأجزاء" else "Juz/Hizb") }
      )
      Tab(
        selected = selectedTab == 2,
        onClick = { selectedTab = 2 },
        text = { Text(if (isArabic) "الصفحات" else "Pages") }
      )
      Tab(
        selected = selectedTab == 3,
        onClick = { selectedTab = 3 },
        text = { Text(if (isArabic) "العلامات (${quranBookmarks.size})" else "Saved (${quranBookmarks.size})") }
      )
    }

    // Fail-closed guard: never show unverified Surah/Ayah content on integrity failure
    if (!quranState.surahListError.isNullOrBlank()) {
      Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
      ) {
        Text(
          text = quranState.surahListError,
          textAlign = TextAlign.Center,
          color = MaterialTheme.colorScheme.error
        )
        Spacer(modifier = Modifier.height(12.dp))
        Button(onClick = onRetrySurahs) {
          Text(if (isArabic) "إعادة التحقق والتحميل" else "Retry Verification")
        }
      }
      return
    }

    if (quranState.isLoadingSurahs) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
      return
    }

    when (selectedTab) {
      0 -> {
        val query = quranState.searchQuery.trim()
        val normQuery = remember(query) { QuranIntegrityValidator.normalizeArabicForSearch(query) }
        val filteredSurahs = remember(quranState.surahs, query, normQuery) {
          if (query.isBlank()) quranState.surahs
          else quranState.surahs.filter {
            it.nameAr.contains(query, ignoreCase = true) ||
              QuranIntegrityValidator.normalizeArabicForSearch(it.nameAr).contains(normQuery) ||
              it.nameEn.contains(query, ignoreCase = true) ||
              it.number.toString() == query
          }
        }

        LazyColumn(
          contentPadding = PaddingValues(vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          if (quranState.ayahSearchResults.isNotEmpty()) {
            item {
              Text(
                text = if (isArabic) {
                  "نتائج البحث في القرآن الكريم (${quranState.ayahSearchResults.size})"
                } else {
                  "Matching Verses (${quranState.ayahSearchResults.size})"
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.secondary
              )
            }
            items(quranState.ayahSearchResults, key = { "search_${it.globalNumber}" }) { ayah ->
              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { onOpenPage(ayah.page) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.35f))
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Text(
                    text = ayah.textUthmani,
                    fontFamily = KfgqpcUthmanicHafsFont,
                    fontSize = 21.sp,
                    lineHeight = 36.sp
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = if (isArabic) {
                      "سورة ${ayah.surahNumber} • آية ${ayah.numberInSurah} • صفحة ${ayah.page}"
                    } else {
                      "Surah ${ayah.surahNumber}:${ayah.numberInSurah} • Page ${ayah.page}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                  )
                }
              }
            }
          }

          items(filteredSurahs, key = { it.number }) { surah ->
            val isCurrentlyPlayingSurah = audioState.isPlaying && audioState.currentSurahNumber == surah.number
            val primaryColor = MaterialTheme.colorScheme.primary
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("surah_card_${surah.number}")
                .clickable { onOpenSurah(surah.number) },
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.32f)),
              elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                SakinaOctagonMedallion(
                  text = if (isArabic) QuranIntegrityValidator.toArabicIndicDigits(surah.number) else "${surah.number}",
                  size = 44.dp,
                  fillColor = primaryColor.copy(alpha = 0.10f),
                  borderColor = goldAccent,
                  textColor = primaryColor
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = surah.nameAr,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                  )
                  Text(
                    text = "${surah.revelationTypeAr} • ${surah.ayahCount} آية • ص ${surah.startPage}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                IconButton(
                  onClick = { onPlaySurahAudio(surah) },
                  modifier = Modifier.size(48.dp).testTag("play_surah_audio_${surah.number}")
                ) {
                  Icon(
                    imageVector = if (isCurrentlyPlayingSurah) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isArabic) "تشغيل السورة" else "Play Surah",
                    tint = MaterialTheme.colorScheme.primary
                  )
                }
              }
            }
          }
          item { Spacer(modifier = Modifier.height(72.dp)) }
        }
      }

      1 -> JuzAndHizbIndexList(
        isArabic = isArabic,
        juzList = quranState.juzIndex,
        hizbList = quranState.hizbIndex,
        onOpenPage = onOpenPage,
        onPlayJuz = { juzNum -> pickerJuzNumber = juzNum }
      )

      2 -> MushafPageJumpIndex(
        isArabic = isArabic,
        currentPage = lastPage,
        onOpenPage = onOpenPage
      )

      3 -> {
        LazyColumn(
          contentPadding = PaddingValues(vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          if (quranBookmarks.isEmpty()) {
            item {
              Text(
                text = if (isArabic) {
                  "لا توجد علامات مرجعية بعد. اضغط على أيقونة العلامة بجانب أي آية لحفظها."
                } else {
                  "No bookmarks yet."
                },
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(24.dp)
              )
            }
          } else {
            items(quranBookmarks, key = { it.id }) { bm ->
              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { onOpenSurah(bm.surahNumber.coerceAtLeast(1)) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.35f))
              ) {
                Column(modifier = Modifier.padding(14.dp)) {
                  Text(bm.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                  if (!bm.subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(bm.subtitle, fontFamily = KfgqpcUthmanicHafsFont, fontSize = 19.sp)
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  val targetJuz = pickerJuzNumber
  if (targetJuz != null) {
    val juzEntry = quranState.juzIndex.firstOrNull { it.juzNumber == targetJuz }
    AyahRecitationPickerSheet(
      isArabic = isArabic,
      anchorAyah = null,
      surahNumber = juzEntry?.startSurah ?: 1,
      surahNameAr = juzEntry?.startSurahNameAr ?: "الجزء $targetJuz",
      maxAyahInSurah = 1,
      pageNumber = juzEntry?.startPage ?: 1,
      initialJuzNumber = targetJuz,
      initialScope = RecitationPortionScope.SELECTED_JUZ,
      reciters = audioState.reciters,
      activeReciter = audioState.currentReciter,
      onDismiss = { pickerJuzNumber = null },
      onStartAyahOrRangePortion = onPlayAyahOrRangePortion,
      onStartPagePortion = onPlayPagePortion,
      onStartJuzPortion = onPlayJuzPortion
    )
  }

  if (showAppearanceSheet) {
    MushafAppearanceSettingsSheet(
      isArabic = isArabic,
      fontStyle = quranState.mushafFontStyle,
      paperTheme = quranState.mushafPaperTheme,
      inkColor = quranState.mushafInkColor,
      lineSpacing = quranState.mushafLineSpacing,
      fontSizeSp = quranState.fontSizeSp,
      autoPlayMujawwadOnTap = quranState.autoPlayMujawwadOnTap,
      selectedAppTheme = selectedAppTheme,
      onSelectFontStyle = onSelectMushafFontStyle,
      onSelectPaperTheme = onSelectMushafPaperTheme,
      onSelectInkColor = onSelectMushafInkColor,
      onSelectLineSpacing = onSelectMushafLineSpacing,
      onAdjustFontSize = onAdjustFontSize,
      onToggleAutoPlayMujawwad = onToggleAutoPlayMujawwad,
      onSelectAppTheme = onSelectAppTheme,
      onDismiss = { showAppearanceSheet = false }
    )
  }
}

@Composable
fun SurahReaderScreen(
  isArabic: Boolean,
  surahNumber: Int,
  quranState: QuranUiState,
  audioState: AudioPlayerUiState,
  bookmarks: List<BookmarkItem>,
  counterCount: Int = 0,
  counterTarget: Int = 3,
  dailyPagesRead: Int = 0,
  onIncrementCounter: () -> Unit = {},
  onDecrementCounter: () -> Unit = {},
  onResetCounter: () -> Unit = {},
  onSelectCounterTarget: (Int) -> Unit = {},
  onBack: () -> Unit,
  onOpenPage: (Int) -> Unit,
  onToggleMushafPageMode: (Boolean) -> Unit,
  onAdjustFontSize: (Float) -> Unit,
  onMarkPageRead: (Int, Int) -> Unit,
  onSaveLastPosition: (Int, Int, Int?) -> Unit,
  onToggleBookmark: (Int, Int, String, String) -> Unit,
  onShowTafsir: (AyahItem?) -> Unit,
  onSelectTafsirEdition: (TafsirEdition) -> Unit,
  onSelectTranslationLang: (TranslationLanguage) -> Unit,
  onPlaySurah: (Int, Int?) -> Unit,
  onTogglePlayPause: () -> Unit,
  onSeekToAyah: (Int) -> Unit,
  onToggleRepeatAyah: (Int) -> Unit,
  onSetAyahRangeLoop: (Int?, Int?) -> Unit,
  onSwitchReciter: (ReciterProfile) -> Unit,
  onPlayAyahOrRangePortion: (ReciterProfile, Int, Int, Int, Boolean) -> Unit = { _, _, _, _, _ -> },
  onPlayPagePortion: (ReciterProfile, Int, Boolean) -> Unit = { _, _, _ -> },
  onPlayJuzPortion: (ReciterProfile, Int, Boolean) -> Unit = { _, _, _ -> },
  onAutoPlayAyahMujawwad: (Int, Int) -> Unit = { _, _ -> },
  selectedAppTheme: MamoAppThemeStyle = MamoAppThemeStyle.EMERALD_GOLD_LIGHT,
  onSelectMushafFontStyle: (MushafFontStyle) -> Unit = {},
  onSelectMushafPaperTheme: (MushafPaperTheme) -> Unit = {},
  onSelectMushafInkColor: (MushafInkColor) -> Unit = {},
  onSelectMushafLineSpacing: (MushafLineSpacing) -> Unit = {},
  onToggleAutoPlayMujawwad: (Boolean) -> Unit = {},
  onSelectAppTheme: (MamoAppThemeStyle) -> Unit = {},
  onClearAudioError: () -> Unit = {},
  focusMode: Boolean = false,
  onToggleFocusMode: (Boolean) -> Unit = {},
  onStopAudio: () -> Unit = {},
  onLoadPageAyahs: (suspend (Int) -> List<AyahItem>)? = null,
  onVoiceMicClick: () -> Unit = {},
  isVoiceListeningHere: Boolean = false
) {
  val surahName = quranState.selectedSurah?.nameAr ?: "سورة رقم $surahNumber"
  val listState = rememberLazyListState()
  var isIndexDrawerOpen by remember { mutableStateOf(false) }
  var drawerTab by rememberSaveable { mutableIntStateOf(0) }
  var drawerSearch by remember { mutableStateOf("") }
  var reciterMenuOpen by remember { mutableStateOf(false) }
  var showRangeLoopDialog by remember { mutableStateOf(false) }
  var pickerAnchorAyah by remember { mutableStateOf<AyahItem?>(null) }
  var showReciterPortionPicker by remember { mutableStateOf(false) }
  var showAppearanceSheet by remember { mutableStateOf(false) }
  var showCounter by rememberSaveable { mutableStateOf(true) }
  val resolvedMushafPalette = resolveMushafPalette(quranState.mushafPaperTheme, quranState.mushafInkColor)

  val isSyncActive = audioState.currentSurahNumber == surahNumber &&
    audioState.activeVerseTimings.isNotEmpty()
  val highlightedAyah = if (isSyncActive) audioState.currentHighlightedAyah else null
  val hasAudioSession = audioState.isPlaying || audioState.hasActivePlaybackSession

  BackHandler(enabled = isIndexDrawerOpen) {
    isIndexDrawerOpen = false
  }

  LaunchedEffect(highlightedAyah, quranState.ayahs.size, quranState.mushafPageMode) {
    if (highlightedAyah != null && quranState.ayahs.isNotEmpty()) {
      val targetAyah = quranState.ayahs.firstOrNull { it.numberInSurah == highlightedAyah }
      if (quranState.mushafPageMode && targetAyah != null && targetAyah.page != quranState.currentPageNumber) {
        onOpenPage(targetAyah.page)
      } else if (!quranState.mushafPageMode) {
        val idx = quranState.ayahs.indexOfFirst { it.numberInSurah == highlightedAyah }
        if (idx >= 0) {
          listState.animateScrollToItem((idx + 1).coerceAtLeast(0))
        }
      }
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(
          if (focusMode && quranState.mushafPageMode) resolvedMushafPalette.paperColor
          else MaterialTheme.colorScheme.background
        )
    ) {
      if (focusMode && quranState.mushafPageMode) {
        val currentSurah = quranState.selectedSurah
          ?: quranState.surahs.firstOrNull { it.number == surahNumber }
        val revelationMeta = if (currentSurah != null) {
          "${currentSurah.revelationTypeAr} • ${currentSurah.ayahCount} آية"
        } else {
          "ص ${QuranIntegrityValidator.toArabicIndicDigits(quranState.currentPageNumber)}"
        }

        // Reference Image 3: Curved Dark Emerald Noor Wa Rahma Header + Ornamental Cream Surah Pill
        Surface(
          color = EmeraldDeep,
          shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
          shadowElevation = 4.dp,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("mushaf_focus_hud")
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp).testTag("reader_back_button")
              ) {
                Icon(
                  Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = if (isArabic) "رجوع" else "Back",
                  tint = ChampagneGoldBright
                )
              }
              IconButton(
                onClick = { onToggleFocusMode(false) },
                modifier = Modifier.size(48.dp).testTag("mushaf_focus_mode_toggle")
              ) {
                Icon(
                  Icons.Filled.Tune,
                  contentDescription = if (isArabic) "إظهار الأدوات" else "Show Controls",
                  tint = WarmIvoryBackground.copy(alpha = 0.85f)
                )
              }
            }

            Column(
              modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Text(
                text = if (isArabic) "نور ورحمة" else "Noor Wa Rahma",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = ChampagneGoldBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = if (isArabic) "طريقك إلى الطمأنينة" else "Your path to serenity",
                style = MaterialTheme.typography.labelSmall,
                color = WarmIvoryBackground.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              InlineVoiceMicButton(
                tagSuffix = "reader",
                isListeningHere = isVoiceListeningHere,
                onClick = onVoiceMicClick,
                contentDescriptionText = if (isArabic) "أمر صوتي للمصحف" else "Mushaf Voice Command"
              )
              IconButton(
                onClick = { isIndexDrawerOpen = true },
                modifier = Modifier.size(48.dp).testTag("mushaf_side_index_button")
              ) {
                Icon(
                  Icons.Filled.Search,
                  contentDescription = if (isArabic) "الفهرس والبحث" else "Index & Search",
                  tint = WarmIvoryBackground
                )
              }
            }
          }
        }

        // Cream Pill Surah Selector matching Reference Image 3
        Surface(
          onClick = { isIndexDrawerOpen = true },
          shape = RoundedCornerShape(22.dp),
          color = Color(0xFFFBF7EE),
          border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
          shadowElevation = 2.dp,
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag("mushaf_surah_pill_selector")
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Icon(
              imageVector = Icons.Filled.KeyboardArrowDown,
              contentDescription = null,
              tint = EmeraldDeep,
              modifier = Modifier.size(22.dp)
            )
            Column(
              modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Text(
                  text = "۞",
                  color = ChampagneGold,
                  fontSize = 15.sp
                )
                Text(
                  text = "$surahName • ص ${QuranIntegrityValidator.toArabicIndicDigits(quranState.currentPageNumber)}",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = EmeraldDeep,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = "۞",
                  color = ChampagneGold,
                  fontSize = 15.sp
                )
              }
              Text(
                text = revelationMeta,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            Spacer(modifier = Modifier.size(22.dp))
          }
        }
      } else {
        // Full Reader Toolbar
        Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically
            ) {
              IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("reader_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (quranState.mushafPageMode) {
                    "$surahName • ص ${quranState.currentPageNumber}"
                  } else {
                    surahName
                  },
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = audioState.currentReciter?.nameAr ?: "",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              Box {
                OutlinedButton(
                  onClick = { reciterMenuOpen = true },
                  modifier = Modifier.testTag("reader_reciter_switcher")
                ) {
                  Text(if (isArabic) "القارئ" else "Reciter")
                }
                DropdownMenu(expanded = reciterMenuOpen, onDismissRequest = { reciterMenuOpen = false }) {
                  audioState.reciters.forEach { rec ->
                    DropdownMenuItem(
                      text = { Text(rec.nameAr) },
                      onClick = {
                        reciterMenuOpen = false
                        onSwitchReciter(rec)
                      }
                    )
                  }
                }
              }
              Spacer(modifier = Modifier.width(4.dp))
              InlineVoiceMicButton(
                tagSuffix = "reader",
                isListeningHere = isVoiceListeningHere,
                onClick = onVoiceMicClick,
                contentDescriptionText = if (isArabic) "أمر صوتي للمصحف" else "Mushaf Voice Command"
              )
              Spacer(modifier = Modifier.width(4.dp))
              // Audio Play/Pause Icon with 'توقيف التسجيل' directly underneath it
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                  onClick = {
                    if (audioState.currentSurahNumber == surahNumber && audioState.isPlaying) {
                      onTogglePlayPause()
                    } else {
                      onPlaySurah(surahNumber, highlightedAyah)
                    }
                  },
                  modifier = Modifier.size(48.dp).testTag("reader_play_toggle")
                ) {
                  Icon(
                    imageVector = if (audioState.currentSurahNumber == surahNumber && audioState.isPlaying) {
                      Icons.Filled.Pause
                    } else Icons.Filled.PlayArrow,
                    contentDescription = "Play or Pause",
                    tint = MaterialTheme.colorScheme.primary
                  )
                }
                if (hasAudioSession) {
                  Surface(
                    onClick = onStopAudio,
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                      .defaultMinSize(minWidth = 48.dp, minHeight = 32.dp)
                      .testTag("reader_stop_audio_button")
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                      Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = "توقيف التسجيل",
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(12.dp)
                      )
                      Text(
                        text = if (isArabic) "توقيف التسجيل" else "Stop",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onErrorContainer
                      )
                    }
                  }
                }
              }
            }

            // Reader Display, Focus Mode, Side Index, & Font Controls
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              AssistChip(
                onClick = { isIndexDrawerOpen = true },
                leadingIcon = { Icon(Icons.Filled.Menu, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(if (isArabic) "الفهرس" else "Index") },
                modifier = Modifier.testTag("mushaf_side_index_button")
              )
              FilterChip(
                selected = focusMode,
                onClick = { onToggleFocusMode(true) },
                leadingIcon = { Icon(Icons.Filled.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(if (isArabic) "وضع التركيز" else "Focus Mode") },
                modifier = Modifier.testTag("mushaf_focus_mode_toggle")
              )
              FilterChip(
                selected = quranState.mushafPageMode,
                onClick = { onToggleMushafPageMode(true) },
                label = { Text(if (isArabic) "صفحة المصحف" else "Mushaf Page") },
                modifier = Modifier.testTag("reader_mode_page")
              )
              FilterChip(
                selected = !quranState.mushafPageMode,
                onClick = { onToggleMushafPageMode(false) },
                label = { Text(if (isArabic) "آيات متتابعة" else "Verse List") },
                modifier = Modifier.testTag("reader_mode_list")
              )
              FilterChip(
                selected = showCounter,
                onClick = { showCounter = !showCounter },
                label = { Text(if (isArabic) "العدّادة" else "Counter") },
                modifier = Modifier.testTag("reader_counter_toggle")
              )
              OutlinedButton(
                onClick = { onAdjustFontSize(-2f) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.testTag("reader_font_minus")
              ) {
                Text("A-")
              }
              OutlinedButton(
                onClick = { onAdjustFontSize(+2f) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.testTag("reader_font_plus")
              ) {
                Text("A+")
              }
              AssistChip(
                onClick = { showAppearanceSheet = true },
                label = { Text(if (isArabic) "الألوان والخط" else "Colors & Font") },
                leadingIcon = { Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("reader_appearance_chip")
              )
              AssistChip(
                onClick = {
                  pickerAnchorAyah = quranState.pageAyahs.firstOrNull() ?: quranState.ayahs.firstOrNull()
                  showReciterPortionPicker = true
                },
                label = { Text(if (isArabic) "استماع لجزء محدد" else "Play Portion") },
                leadingIcon = { Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("reader_pick_portion_chip")
              )
              if (isSyncActive) {
                AssistChip(
                  onClick = { showRangeLoopDialog = true },
                  label = {
                    val rStart = audioState.repeatRangeStartAyah
                    val rEnd = audioState.repeatRangeEndAyah
                    Text(
                      if (rStart != null && rEnd != null) {
                        if (isArabic) "تكرار $rStart..$rEnd" else "Loop $rStart..$rEnd"
                      } else {
                        if (isArabic) "تكرار نطاق" else "Range Loop"
                      }
                    )
                  },
                  leadingIcon = { Icon(Icons.Filled.Repeat, contentDescription = null, modifier = Modifier.size(16.dp)) },
                  modifier = Modifier.testTag("reader_range_loop_chip")
                )
              }
            }
          }
        }
      }

      if (!audioState.audioPlaybackError.isNullOrBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clickable { onClearAudioError() },
          shape = RoundedCornerShape(12.dp)
        ) {
          Text(
            text = audioState.audioPlaybackError,
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(10.dp)
          )
        }
      }

      if (quranState.isLoadingAyahs && quranState.pageAyahs.isEmpty() && !quranState.mushafPageMode) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      } else if (!quranState.ayahLoadError.isNullOrBlank()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
          Text(
            text = quranState.ayahLoadError,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.error
          )
        }
      } else if (quranState.mushafPageMode) {
        val pagerState = rememberPagerState(
          initialPage = (quranState.currentPageNumber - 1).coerceIn(0, 603),
          pageCount = { 604 }
        )

        LaunchedEffect(quranState.currentPageNumber) {
          val targetIdx = (quranState.currentPageNumber - 1).coerceIn(0, 603)
          if (pagerState.currentPage != targetIdx && !pagerState.isScrollInProgress) {
            pagerState.scrollToPage(targetIdx)
          }
        }

        LaunchedEffect(pagerState.settledPage) {
          val settledPageNum = pagerState.settledPage + 1
          if (settledPageNum != quranState.currentPageNumber) {
            onOpenPage(settledPageNum)
            val lead = quranState.pageAyahs.firstOrNull()
            if (lead != null) {
              onSaveLastPosition(lead.surahNumber, lead.numberInSurah, settledPageNum)
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
          HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 0,
            modifier = Modifier.fillMaxSize().testTag("mushaf_horizontal_pager")
          ) { pageIdx ->
            val pageNum = pageIdx + 1
            val pageAyahs by produceState(
              initialValue = if (pageNum == quranState.currentPageNumber) quranState.pageAyahs else emptyList(),
              key1 = pageNum,
              key2 = quranState.pageAyahs,
              key3 = onLoadPageAyahs
            ) {
              if (pageNum == quranState.currentPageNumber && quranState.pageAyahs.isNotEmpty()) {
                value = quranState.pageAyahs
              } else if (onLoadPageAyahs != null) {
                val loaded = onLoadPageAyahs(pageNum)
                if (loaded.isNotEmpty()) {
                  value = loaded
                }
              }
            }

            if (pageAyahs.isEmpty() && pageNum == quranState.currentPageNumber && quranState.isLoadingAyahs) {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
              }
            } else {
              MushafPageView(
                isArabic = isArabic,
                pageNumber = pageNum,
                pageAyahs = pageAyahs,
                surahs = quranState.surahs,
                fontSizeSp = quranState.fontSizeSp,
                audioState = audioState,
                bookmarks = bookmarks,
                counterCount = counterCount,
                counterTarget = counterTarget,
                dailyPagesRead = dailyPagesRead,
                showCounter = showCounter && (pageNum == pagerState.currentPage + 1),
                onIncrementCounter = onIncrementCounter,
                onDecrementCounter = onDecrementCounter,
                onResetCounter = onResetCounter,
                onSelectCounterTarget = onSelectCounterTarget,
                onPrevPage = { onOpenPage((pageNum - 1).coerceAtLeast(1)) },
                onNextPage = { onOpenPage((pageNum + 1).coerceAtMost(604)) },
                onMarkPageRead = onMarkPageRead,
                onSavePosition = onSaveLastPosition,
                onShowCommentary = onShowTafsir,
                onToggleBookmark = onToggleBookmark,
                onPlayAyah = { sNum, aNum ->
                  if (audioState.currentSurahNumber == sNum && audioState.activeVerseTimings.isNotEmpty()) {
                    onSeekToAyah(aNum)
                  } else {
                    onPlaySurah(sNum, aNum)
                  }
                },
                onToggleRepeatAyah = onToggleRepeatAyah,
                onOpenReciterPicker = { ayah ->
                  pickerAnchorAyah = ayah
                  showReciterPortionPicker = true
                },
                mushafFontStyle = quranState.mushafFontStyle,
                mushafPaperTheme = quranState.mushafPaperTheme,
                mushafInkColor = quranState.mushafInkColor,
                mushafLineSpacing = quranState.mushafLineSpacing,
                autoPlayMujawwadOnTap = quranState.autoPlayMujawwadOnTap,
                onAutoPlayAyahMujawwad = onAutoPlayAyahMujawwad,
                focusMode = focusMode
              )
            }
          }

          // Subtle side edge handle so the Side Index Drawer is always one tap away in Focus Mode
          if (focusMode) {
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f),
              border = BorderStroke(1.dp, resolvedMushafPalette.ornamentGold.copy(alpha = 0.8f)),
              shape = RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp),
              shadowElevation = 4.dp,
              modifier = Modifier
                .align(Alignment.CenterStart)
                .clickable { isIndexDrawerOpen = true }
                .testTag("mushaf_side_index_edge_handle")
            ) {
              Icon(
                imageVector = Icons.Filled.Menu,
                contentDescription = if (isArabic) "فهرس المصحف" else "Open Index",
                tint = resolvedMushafPalette.borderColor,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 14.dp).size(18.dp)
              )
            }
          }
        }

        // Reference Image 3: Bottom 5-control strip (Prev Surah · Play Recitation · Aa · Bookmark · Next Surah)
        if (focusMode) {
          val activeSurahIdx = quranState.surahs.indexOfFirst { it.number == surahNumber }
          val prevSurah = if (activeSurahIdx > 0) quranState.surahs[activeSurahIdx - 1] else null
          val nextSurah = if (activeSurahIdx >= 0 && activeSurahIdx + 1 < quranState.surahs.size) {
            quranState.surahs[activeSurahIdx + 1]
          } else null
          val leadAyah = quranState.pageAyahs.firstOrNull() ?: quranState.ayahs.firstOrNull()
          val isPageBookmarked = leadAyah != null && bookmarks.any {
            it.refKey == "quran_${leadAyah.surahNumber}_${leadAyah.numberInSurah}"
          }

          Surface(
            color = resolvedMushafPalette.paperColor,
            tonalElevation = 1.dp,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("mushaf_bottom_5_bar")
          ) {
            Column(modifier = Modifier.fillMaxWidth()) {
              HorizontalDivider(color = ChampagneGold.copy(alpha = 0.25f))
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
              ) {
                // 1. Previous Surah
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier = Modifier
                    .defaultMinSize(minWidth = 54.dp, minHeight = 48.dp)
                    .clickable(enabled = prevSurah != null) {
                      if (prevSurah != null) onOpenPage(prevSurah.startPage)
                    }
                    .testTag("reader_prev_surah_button")
                ) {
                  Text(
                    text = ">",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (prevSurah != null) EmeraldDeep else Color.Gray
                  )
                  Text(
                    text = if (isArabic) "السورة السابقة" else "Prev Surah",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (prevSurah != null) EmeraldDeep else Color.Gray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = prevSurah?.nameAr.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }

                // 2. Play/Pause Recitation + Stop pill when playing
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Surface(
                    onClick = {
                      if (audioState.currentSurahNumber == surahNumber && audioState.isPlaying) {
                        onTogglePlayPause()
                      } else {
                        onPlaySurah(surahNumber, highlightedAyah)
                      }
                    },
                    shape = CircleShape,
                    color = EmeraldDeep,
                    modifier = Modifier
                      .size(48.dp)
                      .testTag("reader_play_toggle")
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = if (audioState.currentSurahNumber == surahNumber && audioState.isPlaying) {
                          Icons.Filled.Pause
                        } else Icons.Filled.PlayArrow,
                        contentDescription = if (isArabic) "تشغيل التلاوة" else "Play Recitation",
                        tint = WarmIvoryBackground
                      )
                    }
                  }
                  Text(
                    text = if (isArabic) "تشغيل التلاوة" else "Listen",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldDeep,
                    maxLines = 1
                  )
                  if (hasAudioSession) {
                    Surface(
                      onClick = onStopAudio,
                      color = MaterialTheme.colorScheme.errorContainer,
                      shape = RoundedCornerShape(10.dp),
                      modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 28.dp)
                        .padding(top = 2.dp)
                        .testTag("reader_stop_audio_button")
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                      ) {
                        Icon(
                          imageVector = Icons.Filled.Stop,
                          contentDescription = "توقيف التسجيل",
                          tint = MaterialTheme.colorScheme.onErrorContainer,
                          modifier = Modifier.size(11.dp)
                        )
                        Text(
                          text = if (isArabic) "توقيف التسجيل" else "Stop",
                          style = MaterialTheme.typography.labelSmall,
                          fontSize = 10.sp,
                          color = MaterialTheme.colorScheme.onErrorContainer
                        )
                      }
                    }
                  }
                }

                // 3. Font Size Aa (opens Appearance & Font Sheet)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Surface(
                    onClick = { showAppearanceSheet = true },
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFEFECE4),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.4f)),
                    modifier = Modifier
                      .size(48.dp)
                      .testTag("reader_appearance_chip")
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Text(
                        text = "Aa",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldDeep
                      )
                    }
                  }
                  Text(
                    text = if (isArabic) "حجم الخط" else "Font",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldDeep,
                    maxLines = 1
                  )
                }

                // 4. Add Bookmark
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Surface(
                    onClick = {
                      if (leadAyah != null) {
                        onToggleBookmark(
                          leadAyah.surahNumber,
                          leadAyah.numberInSurah,
                          surahName,
                          leadAyah.textUthmani
                        )
                      }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFEFECE4),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.4f)),
                    modifier = Modifier
                      .size(48.dp)
                      .testTag("reader_bookmark_page_button")
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = if (isPageBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = if (isArabic) "إضافة إشارة" else "Bookmark",
                        tint = if (isPageBookmarked) ChampagneGold else EmeraldDeep
                      )
                    }
                  }
                  Text(
                    text = if (isArabic) "إضافة إشارة" else "Bookmark",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldDeep,
                    maxLines = 1
                  )
                }

                // 5. Next Surah
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier = Modifier
                    .defaultMinSize(minWidth = 54.dp, minHeight = 48.dp)
                    .clickable(enabled = nextSurah != null) {
                      if (nextSurah != null) onOpenPage(nextSurah.startPage)
                    }
                    .testTag("reader_next_surah_button")
                ) {
                  Text(
                    text = "<",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (nextSurah != null) EmeraldDeep else Color.Gray
                  )
                  Text(
                    text = if (isArabic) "السورة التالية" else "Next Surah",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (nextSurah != null) EmeraldDeep else Color.Gray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = nextSurah?.nameAr.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
            }
          }
        }
      } else {
      LazyColumn(
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        if (showCounter) {
          item(key = "verse_list_counter") {
            MushafCounterBar(
              isArabic = isArabic,
              count = counterCount,
              target = counterTarget,
              dailyPagesRead = dailyPagesRead,
              onIncrement = onIncrementCounter,
              onDecrement = onDecrementCounter,
              onReset = onResetCounter,
              onSelectTarget = onSelectCounterTarget
            )
          }
        }
        if (surahNumber != 1 && surahNumber != 9) {
          item {
            Text(
              text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
              fontFamily = KfgqpcUthmanicHafsFont,
              fontSize = (quranState.fontSizeSp + 2f).sp,
              color = MaterialTheme.colorScheme.primary,
              textAlign = TextAlign.Center,
              modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            )
          }
        }

        items(quranState.ayahs, key = { it.globalNumber }) { ayah ->
          val isHighlighted = highlightedAyah == ayah.numberInSurah
          val bgColor by animateColorAsState(
            targetValue = if (isHighlighted) {
              resolvedMushafPalette.ayahHighlight
            } else {
              resolvedMushafPalette.paperColor
            },
            label = "ayahHighlight"
          )
          val isBookmarked = bookmarks.any {
            it.refKey == "quran_${ayah.surahNumber}_${ayah.numberInSurah}"
          }
          val isRepeatingThisAyah = audioState.repeatAyahNumber == ayah.numberInSurah
          val displayVerse = QuranIntegrityValidator.displayTextWithoutRepeatedBasmala(
            surahNumber = ayah.surahNumber,
            numberInSurah = ayah.numberInSurah,
            rawUthmaniText = ayah.textUthmani
          )
          val sajdaMark = if (ayah.sajdaType > 0) " ۩" else ""

          Card(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                onSaveLastPosition(ayah.surahNumber, ayah.numberInSurah, ayah.page)
                if (quranState.autoPlayMujawwadOnTap) {
                  onAutoPlayAyahMujawwad(ayah.surahNumber, ayah.numberInSurah)
                } else if (isSyncActive) {
                  onSeekToAyah(ayah.numberInSurah)
                }
              },
            colors = CardDefaults.cardColors(containerColor = bgColor),
            border = BorderStroke(1.dp, resolvedMushafPalette.ornamentGold.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(16.dp)
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text(
                text = "$displayVerse\u00A0\u06DD${QuranIntegrityValidator.toArabicIndicDigits(ayah.numberInSurah)}$sajdaMark",
                fontFamily = quranState.mushafFontStyle.fontFamily,
                fontSize = quranState.fontSizeSp.sp,
                lineHeight = (quranState.fontSizeSp * quranState.mushafLineSpacing.multiplier).sp,
                color = resolvedMushafPalette.inkColor
              )
              if (ayah.sajdaType > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = if (isArabic) "۩ موضع سجدة تلاوة" else "۩ Sajdah al-Tilawah",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.secondary
                )
              }
              Spacer(modifier = Modifier.height(10.dp))
              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
              Spacer(modifier = Modifier.height(6.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                  AssistChip(
                    onClick = {
                      pickerAnchorAyah = ayah
                      showReciterPortionPicker = true
                    },
                    label = { Text(if (isArabic) "استماع (اختر قارئاً)" else "Recite") },
                    leadingIcon = {
                      Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("verse_pick_reciter_${ayah.numberInSurah}")
                  )
                  AssistChip(
                    onClick = { onShowTafsir(ayah) },
                    label = { Text(if (isArabic) "التفسير" else "Tafsir") },
                    leadingIcon = {
                      Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                  )
                  if (isSyncActive) {
                    IconButton(onClick = { onToggleRepeatAyah(ayah.numberInSurah) }, modifier = Modifier.size(48.dp)) {
                      Icon(
                        Icons.Filled.RepeatOne,
                        contentDescription = "Repeat Ayah",
                        tint = if (isRepeatingThisAyah) MaterialTheme.colorScheme.secondary else Color.Gray
                      )
                    }
                  }
                }
                IconButton(
                  onClick = {
                    onToggleBookmark(ayah.surahNumber, ayah.numberInSurah, surahName, ayah.textUthmani)
                  },
                  modifier = Modifier.size(48.dp)
                ) {
                  Icon(
                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = "Bookmark",
                    tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }
          }
        }
        item { Spacer(modifier = Modifier.height(80.dp)) }
      }
    }
    }

    if (isIndexDrawerOpen) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = 0.42f))
          .clickable { isIndexDrawerOpen = false }
      )
      ModalDrawerSheet(
        modifier = Modifier
          .align(Alignment.CenterStart)
          .fillMaxHeight()
          .widthIn(max = 330.dp)
          .testTag("mushaf_side_index_drawer")
      ) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = if (isArabic) "فهرس المصحف" else "Mushaf Index",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary
            )
            IconButton(
              onClick = { isIndexDrawerOpen = false },
              modifier = Modifier.size(48.dp)
            ) {
              Icon(Icons.Filled.Close, contentDescription = if (isArabic) "إغلاق الفهرس" else "Close Index")
            }
          }

          TabRow(selectedTabIndex = drawerTab) {
            Tab(
              selected = drawerTab == 0,
              onClick = { drawerTab = 0 },
              text = { Text(if (isArabic) "السور" else "Surahs") }
            )
            Tab(
              selected = drawerTab == 1,
              onClick = { drawerTab = 1 },
              text = { Text(if (isArabic) "الأجزاء" else "Juz") }
            )
            Tab(
              selected = drawerTab == 2,
              onClick = { drawerTab = 2 },
              text = { Text(if (isArabic) "الصفحات" else "Pages") }
            )
          }

          when (drawerTab) {
            0 -> {
              OutlinedTextField(
                value = drawerSearch,
                onValueChange = { drawerSearch = it },
                placeholder = { Text(if (isArabic) "ابحث عن سورة..." else "Filter Surah...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
              )
              val q = drawerSearch.trim()
              val normQ = remember(q) { QuranIntegrityValidator.normalizeArabicForSearch(q) }
              val filtered = remember(quranState.surahs, q, normQ) {
                if (q.isBlank()) quranState.surahs
                else quranState.surahs.filter {
                  it.nameAr.contains(q, true) ||
                    QuranIntegrityValidator.normalizeArabicForSearch(it.nameAr).contains(normQ) ||
                    it.nameEn.contains(q, true) ||
                    it.number.toString() == q
                }
              }
              LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                items(filtered, key = { "drawer_surah_${it.number}" }) { surah ->
                  Card(
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("drawer_surah_${surah.number}")
                      .clickable {
                        onOpenPage(surah.startPage)
                        isIndexDrawerOpen = false
                      }
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = "${QuranIntegrityValidator.toArabicIndicDigits(surah.number)}. ${surah.nameAr}",
                          style = MaterialTheme.typography.titleMedium,
                          fontSize = 17.sp,
                          fontWeight = FontWeight.Bold
                        )
                        Text(
                          text = "${surah.revelationTypeAr} • ${surah.ayahCount} آية",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                      }
                      Text(
                        text = if (isArabic) "ص ${QuranIntegrityValidator.toArabicIndicDigits(surah.startPage)}" else "P.${surah.startPage}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                      )
                    }
                  }
                }
              }
            }
            1 -> {
              Box(modifier = Modifier.weight(1f)) {
                JuzAndHizbIndexList(
                  isArabic = isArabic,
                  juzList = quranState.juzIndex,
                  hizbList = quranState.hizbIndex,
                  onOpenPage = { page ->
                    onOpenPage(page)
                    isIndexDrawerOpen = false
                  }
                )
              }
            }
            2 -> {
              Box(modifier = Modifier.weight(1f)) {
                MushafPageJumpIndex(
                  isArabic = isArabic,
                  currentPage = quranState.currentPageNumber,
                  onOpenPage = { page ->
                    onOpenPage(page)
                    isIndexDrawerOpen = false
                  }
                )
              }
            }
          }
        }
      }
    }
  }

  val tafsirAyah = quranState.selectedTafsirAyah
  if (tafsirAyah != null) {
    val ayahSurahName = quranState.surahs.firstOrNull { it.number == tafsirAyah.surahNumber }?.nameAr ?: surahName
    AyahCommentaryBottomSheet(
      isArabic = isArabic,
      ayah = tafsirAyah,
      surahName = ayahSurahName,
      quranState = quranState,
      onDismiss = { onShowTafsir(null) },
      onSelectTafsirEdition = onSelectTafsirEdition,
      onSelectTranslationLang = onSelectTranslationLang
    )
  }

  if (showRangeLoopDialog) {
    AyahRangeLoopDialog(
      isArabic = isArabic,
      totalAyahsInSurah = quranState.selectedSurah?.ayahCount ?: quranState.ayahs.size.coerceAtLeast(1),
      currentStart = audioState.repeatRangeStartAyah,
      currentEnd = audioState.repeatRangeEndAyah,
      onDismiss = { showRangeLoopDialog = false },
      onConfirmRange = onSetAyahRangeLoop
    )
  }

  if (showReciterPortionPicker) {
    val anchor = pickerAnchorAyah
    val pickerSurahNum = anchor?.surahNumber ?: surahNumber
    val pickerSurah = quranState.surahs.firstOrNull { it.number == pickerSurahNum } ?: quranState.selectedSurah
    AyahRecitationPickerSheet(
      isArabic = isArabic,
      anchorAyah = anchor,
      surahNumber = pickerSurahNum,
      surahNameAr = pickerSurah?.nameAr ?: surahName,
      maxAyahInSurah = pickerSurah?.ayahCount ?: quranState.ayahs.size.coerceAtLeast(1),
      pageNumber = anchor?.page ?: quranState.currentPageNumber,
      initialJuzNumber = anchor?.juz ?: quranState.pageAyahs.firstOrNull()?.juz ?: 1,
      initialScope = if (anchor != null) RecitationPortionScope.SINGLE_AYAH else RecitationPortionScope.CURRENT_PAGE,
      reciters = audioState.reciters,
      activeReciter = audioState.currentReciter,
      onDismiss = { showReciterPortionPicker = false },
      onStartAyahOrRangePortion = onPlayAyahOrRangePortion,
      onStartPagePortion = onPlayPagePortion,
      onStartJuzPortion = onPlayJuzPortion
    )
  }

  if (showAppearanceSheet) {
    MushafAppearanceSettingsSheet(
      isArabic = isArabic,
      fontStyle = quranState.mushafFontStyle,
      paperTheme = quranState.mushafPaperTheme,
      inkColor = quranState.mushafInkColor,
      lineSpacing = quranState.mushafLineSpacing,
      fontSizeSp = quranState.fontSizeSp,
      autoPlayMujawwadOnTap = quranState.autoPlayMujawwadOnTap,
      selectedAppTheme = selectedAppTheme,
      onSelectFontStyle = onSelectMushafFontStyle,
      onSelectPaperTheme = onSelectMushafPaperTheme,
      onSelectInkColor = onSelectMushafInkColor,
      onSelectLineSpacing = onSelectMushafLineSpacing,
      onAdjustFontSize = onAdjustFontSize,
      onToggleAutoPlayMujawwad = onToggleAutoPlayMujawwad,
      onSelectAppTheme = onSelectAppTheme,
      onDismiss = { showAppearanceSheet = false }
    )
  }
}
