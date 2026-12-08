package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookmarkItem
import com.example.data.model.DhikrEntry
import com.example.ui.components.ElectronicCounter3D
import com.example.ui.components.InlineVoiceMicButton
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.EmeraldContainerLight
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.KfgqpcUthmanicHafsFont
import com.example.ui.theme.MamoThemeExtras
import com.example.ui.theme.SakinaOctagonMedallion
import com.example.ui.theme.WarmIvoryBackground
import com.example.ui.theme.sakinaCornerArabesqueBorder
import com.example.util.AdhkarCategoryInfo
import com.example.util.AuthenticSeedData

private data class DuaCategoryTileSpec(
  val id: String,
  val titleAr: String,
  val subtitleAr: String,
  val titleEn: String,
  val subtitleEn: String,
  val bgColor: Color,
  val accentColor: Color,
  val icon: ImageVector,
  val testTag: String
)

private data class AuthenticDuaEntry(
  val id: String,
  val categoryId: String,
  val textAr: String,
  val sourceAr: String,
  val isQuranic: Boolean = false
)

private val DUA_CATEGORY_TILES = listOf(
  DuaCategoryTileSpec(
    id = "quran",
    titleAr = "أدعية القرآن",
    subtitleAr = "أدعية من كتاب الله العزيز",
    titleEn = "Quran Duas",
    subtitleEn = "Supplications from the Quran",
    bgColor = Color(0xFFE3F2E4),
    accentColor = Color(0xFF1B7D54),
    icon = Icons.AutoMirrored.Filled.MenuBook,
    testTag = "dua_category_quran"
  ),
  DuaCategoryTileSpec(
    id = "sunnah",
    titleAr = "أدعية السنة",
    subtitleAr = "أدعية من هدي النبي ﷺ",
    titleEn = "Sunnah Duas",
    subtitleEn = "Authentic Prophetic prayers",
    bgColor = Color(0xFFFAF0D7),
    accentColor = Color(0xFFB88625),
    icon = Icons.Filled.Mosque,
    testTag = "dua_category_sunnah"
  ),
  DuaCategoryTileSpec(
    id = "rizq",
    titleAr = "الرزق",
    subtitleAr = "أدعية لجلب الرزق والبركة",
    titleEn = "Provision & Rizq",
    subtitleEn = "Supplications for halal barakah",
    bgColor = Color(0xFFE2F0FA),
    accentColor = Color(0xFF2D7EC0),
    icon = Icons.Filled.VolunteerActivism,
    testTag = "dua_category_rizq"
  ),
  DuaCategoryTileSpec(
    id = "shifa",
    titleAr = "الشفاء",
    subtitleAr = "أدعية للشفاء والعافية",
    titleEn = "Healing & Shifa",
    subtitleEn = "Prayers for recovery and health",
    bgColor = Color(0xFFFBE7EA),
    accentColor = Color(0xFFC9445B),
    icon = Icons.Filled.HealthAndSafety,
    testTag = "dua_category_shifa"
  ),
  DuaCategoryTileSpec(
    id = "faraj",
    titleAr = "تفريج الكرب",
    subtitleAr = "أدعية لراحة القلب وزوال الهم",
    titleEn = "Relief & Ease",
    subtitleEn = "For easing distress and grief",
    bgColor = Color(0xFFECE6F8),
    accentColor = Color(0xFF6B42AD),
    icon = Icons.Filled.AutoAwesome,
    testTag = "dua_category_faraj"
  ),
  DuaCategoryTileSpec(
    id = "parents",
    titleAr = "الوالدان",
    subtitleAr = "أدعية لبر الوالدين ورضاهم",
    titleEn = "Parents",
    subtitleEn = "Prayers of mercy for parents",
    bgColor = Color(0xFFE0F4F2),
    accentColor = Color(0xFF157F85),
    icon = Icons.Filled.Favorite,
    testTag = "dua_category_parents"
  ),
  DuaCategoryTileSpec(
    id = "deceased",
    titleAr = "المتوفون",
    subtitleAr = "أدعية للرحمة والمغفرة لأمواتنا",
    titleEn = "For the Deceased",
    subtitleEn = "Mercy & forgiveness for departed loved ones",
    bgColor = Color(0xFFE4EBF5),
    accentColor = Color(0xFF3E638E),
    icon = Icons.Filled.NightsStay,
    testTag = "dua_category_deceased"
  ),
  DuaCategoryTileSpec(
    id = "maghfirah",
    titleAr = "المغفرة والرحمة",
    subtitleAr = "أدعية لمحو الذنوب والوصول إلى الجنة",
    titleEn = "Forgiveness & Mercy",
    subtitleEn = "Seeking pardon and Paradise",
    bgColor = Color(0xFFF8E5E8),
    accentColor = Color(0xFF9F3E52),
    icon = Icons.Filled.Favorite,
    testTag = "dua_category_maghfirah"
  )
)

private val AUTHENTIC_DUAS = listOf(
  AuthenticDuaEntry(
    id = "q_1",
    categoryId = "quran",
    textAr = "رَبَّنَآ ءَاتِنَا فِى ٱلدُّنْيَا حَسَنَةًۭ وَفِى ٱلْـَٔاخِرَةِ حَسَنَةًۭ وَقِنَا عَذَابَ ٱلنَّارِ",
    sourceAr = "سورة البقرة: ٢٠١",
    isQuranic = true
  ),
  AuthenticDuaEntry(
    id = "q_2",
    categoryId = "quran",
    textAr = "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِن لَّدُنكَ رَحْمَةً ۚ إِنَّكَ أَنتَ ٱلْوَهَّابُ",
    sourceAr = "سورة آل عمران: ٨",
    isQuranic = true
  ),
  AuthenticDuaEntry(
    id = "q_3",
    categoryId = "quran",
    textAr = "رَبَّنَا هَبْ لَنَا مِنْ أَزْوَٰجِنَا وَذُرِّيَّٰتِنَا قُرَّةَ أَعْيُنٍۢ وَٱجْعَلْنَا لِلْمُتَّقِينَ إِمَامًا",
    sourceAr = "سورة الفرقان: ٧٤",
    isQuranic = true
  ),
  AuthenticDuaEntry(
    id = "s_1",
    categoryId = "sunnah",
    textAr = "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْهُدَى وَالتُّقَى وَالْعَفَافَ وَالْغِنَى",
    sourceAr = "رواه مسلم (٢٧٢١)"
  ),
  AuthenticDuaEntry(
    id = "s_2",
    categoryId = "sunnah",
    textAr = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ",
    sourceAr = "رواه أبو داود (١٥٢٢) والنسائي"
  ),
  AuthenticDuaEntry(
    id = "s_3",
    categoryId = "sunnah",
    textAr = "يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ",
    sourceAr = "رواه الترمذي (٢١٤٠)"
  ),
  AuthenticDuaEntry(
    id = "r_1",
    categoryId = "rizq",
    textAr = "اللَّهُمَّ اكْفِنِي بِحَلَالِكَ عَنْ حَرَامِكَ، وَأَغْنِنِي بِفَضْلِكَ عَمَّنْ سِوَاكَ",
    sourceAr = "رواه الترمذي (٣٥٦٣)"
  ),
  AuthenticDuaEntry(
    id = "r_2",
    categoryId = "rizq",
    textAr = "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا، وَرِزْقًا طَيِّبًا، وَعَمَلًا مُتَقَبَّلًا",
    sourceAr = "رواه ابن ماجه (٩٢٥)"
  ),
  AuthenticDuaEntry(
    id = "sh_1",
    categoryId = "shifa",
    textAr = "اللَّهُمَّ رَبَّ النَّاسِ، أَذْهِبِ الْبَاسَ، اشْفِهِ وَأَنْتَ الشَّافِي، لَا شِفَاءَ إِلَّا شِفَاؤُكَ، شِفَاءً لَا يُغَادِرُ سَقَمًا",
    sourceAr = "رواه البخاري (٥٧٤٣) ومسلم (٢١٩١)"
  ),
  AuthenticDuaEntry(
    id = "sh_2",
    categoryId = "shifa",
    textAr = "أَسْأَلُ اللَّهَ الْعَظِيمَ رَبَّ الْعَرْشِ الْعَظِيمِ أَنْ يَشْفِيَكَ (سبع مرات)",
    sourceAr = "رواه أبو داود (٣١٠٦) والترمذي"
  ),
  AuthenticDuaEntry(
    id = "f_1",
    categoryId = "faraj",
    textAr = "لَّآ إِلَٰهَ إِلَّآ أَنتَ سُبْحَٰنَكَ إِنِّى كُنتُ مِنَ ٱلظَّٰلِمِينَ",
    sourceAr = "سورة الأنبياء: ٨٧",
    isQuranic = true
  ),
  AuthenticDuaEntry(
    id = "f_2",
    categoryId = "faraj",
    textAr = "اللَّهُمَّ رَحْمَتَكَ أَرْجُو فَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ، وَأَصْلِحْ لِي شَأْنِي كُلَّهُ، لَا إِلَهَ إِلَّا أَنْتَ",
    sourceAr = "رواه أبو داود (٥٠٩٠)"
  ),
  AuthenticDuaEntry(
    id = "p_1",
    categoryId = "parents",
    textAr = "رَّبِّ ٱرْحَمْهُمَا كَمَا رَبَّيَانِى صَغِيرًا",
    sourceAr = "سورة الإسراء: ٢٤",
    isQuranic = true
  ),
  AuthenticDuaEntry(
    id = "p_2",
    categoryId = "parents",
    textAr = "رَبَّنَا ٱغْفِرْ لِى وَلِوَٰلِدَىَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ ٱلْحِسَابُ",
    sourceAr = "سورة إبراهيم: ٤١",
    isQuranic = true
  ),
  AuthenticDuaEntry(
    id = "d_1",
    categoryId = "deceased",
    textAr = "اللَّهُمَّ اغْفِرْ لِلْحَجَّةِ نَفُّوسَ يُوسُفَ شَيْخُو النَّبْهَانِ وَارْحَمْهَا، وَعَافِهَا وَاعْفُ عَنْهَا، وَأَكْرِمْ نُزُلَهَا، وَوَسِّعْ مُدْخَلَهَا، وَاغْسِلْهَا بِالْمَاءِ وَالثَّلْجِ وَالْبَرَدِ",
    sourceAr = "من هدي السنة النبوية — رواه مسلم (٩٦٣)"
  ),
  AuthenticDuaEntry(
    id = "d_2",
    categoryId = "deceased",
    textAr = "اللَّهُمَّ اغْفِرْ لِحَيِّنَا وَمَيِّتِنَا، وَشَاهِدِنَا وَغَائِبِنَا، وَصَغِيرِنَا وَكَبِيرِنَا، وَذَكَرِنَا وَأُنْثَانَا",
    sourceAr = "رواه أبو داود (٣٢٠١) والترمذي"
  ),
  AuthenticDuaEntry(
    id = "m_1",
    categoryId = "maghfirah",
    textAr = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ لَكَ بِذَنْبِي فَاغْفِرْ لِي، فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
    sourceAr = "سيد الاستغفار — رواه البخاري (٦٣٠٦)"
  ),
  AuthenticDuaEntry(
    id = "m_2",
    categoryId = "maghfirah",
    textAr = "رَبَّنَا ظَلَمْنَآ أَنفُسَنَا وَإِن لَّمْ تَغْفِرْ لَنَا وَتَرْحَمْنَا لَنَكُونَنَّ مِنَ ٱلْخَٰسِرِينَ",
    sourceAr = "سورة الأعراف: ٢٣",
    isQuranic = true
  )
)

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
  isVoiceListeningHere: Boolean = false,
  bookmarks: List<BookmarkItem> = emptyList(),
  onToggleFavoriteDua: (String, String, String) -> Unit = { _, _, _ -> },
  onNavigateDeceasedDua: () -> Unit = {}
) {
  val context = LocalContext.current
  val effectiveCategories = categories.ifEmpty { AuthenticSeedData.adhkarCategories }
  val effectiveEntries = allEntries.ifEmpty { AuthenticSeedData.adhkarEntries }
  // 0 = الأدعية (Reference Image 1), 1 = الأذكار اليومية, 2 = التسبيح
  var selectedSection by remember { mutableIntStateOf(0) }
  var selectedCatId by remember(effectiveCategories) {
    mutableStateOf(effectiveCategories.firstOrNull()?.id ?: "morning")
  }
  var duaSearchQuery by remember { mutableStateOf("") }
  var activeDuaCategoryId by remember { mutableStateOf<String?>(null) }
  var showFavoritesOnly by remember { mutableStateOf(false) }

  LaunchedEffect(voiceSelectedCategoryId) {
    if (!voiceSelectedCategoryId.isNullOrBlank()) {
      selectedSection = 1
      selectedCatId = voiceSelectedCategoryId
    }
  }
  val haptics = LocalHapticFeedback.current
  val goldAccent = MamoThemeExtras.colors.goldAccent
  val favoriteDuaKeys = remember(bookmarks) {
    bookmarks.filter { it.itemType == "dua" }.map { it.refKey }.toSet()
  }

  val tasbeehPhrases = listOf(
    "سُبْحَانَ اللَّهِ",
    "الْحَمْدُ لِلَّهِ",
    "اللَّهُ أَكْبَرُ",
    "لَا إِلَٰهَ إِلَّا اللَّهُ",
    "أَسْتَغْفِرُ اللَّهَ"
  )
  var selectedPhraseIdx by remember { mutableIntStateOf(0) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    // Reference Image 1 Curved Dark Emerald Header Banner
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
        .background(
          Brush.verticalGradient(
            listOf(Color(0xFF05241A), EmeraldDeep, Color(0xFF0B4432))
          )
        )
        .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(horizontalAlignment = Alignment.Start, modifier = Modifier.weight(1f)) {
            Text(
              text = if (isArabic) "وما أوتيتم من خير\nفمن الله" else "Every good\nis from Allah",
              style = MaterialTheme.typography.labelSmall,
              color = WarmIvoryBackground.copy(alpha = 0.85f),
              lineHeight = 14.sp
            )
          }

          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.weight(1.4f)
          ) {
            Text(
              text = if (isArabic) "نور ورحمة" else "Noor Wa Rahma",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = ChampagneGoldBright
            )
            Text(
              text = if (isArabic) "مكتبة الأدعية والأذكار" else "Duas & Adhkar Library",
              style = MaterialTheme.typography.labelSmall,
              color = WarmIvoryBackground.copy(alpha = 0.88f)
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
            modifier = Modifier.weight(1f)
          ) {
            Text(
              text = if (isArabic) "طريقك إلى\nالطمأنينة والرضا" else "Path to peace",
              style = MaterialTheme.typography.labelSmall,
              color = WarmIvoryBackground.copy(alpha = 0.78f),
              textAlign = TextAlign.End,
              lineHeight = 14.sp
            )
            Spacer(modifier = Modifier.width(4.dp))
            InlineVoiceMicButton(
              tagSuffix = "adhkar",
              isListeningHere = isVoiceListeningHere,
              onClick = onVoiceMicClick,
              contentDescriptionText = if (isArabic) "أمر صوتي للأذكار" else "Adhkar Voice Command"
            )
          }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text("۞", color = ChampagneGold, fontSize = 14.sp)
          Text(
            text = when (selectedSection) {
              0 -> if (isArabic) "الأدعية" else "Supplications"
              1 -> if (isArabic) "الأذكار اليومية" else "Daily Adhkar"
              else -> if (isArabic) "التسبيح" else "Tasbeeh"
            },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = WarmIvoryBackground
          )
          Text("۞", color = ChampagneGold, fontSize = 14.sp)
        }
      }
    }

    // Section Switcher Pills (الأدعية | الأذكار اليومية | التسبيح)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      listOf(
        0 to (if (isArabic) "الأدعية" else "Duas"),
        1 to (if (isArabic) "الأذكار اليومية" else "Daily Adhkar"),
        2 to (if (isArabic) "التسبيح" else "Tasbeeh")
      ).forEach { (idx, label) ->
        val active = selectedSection == idx
        Surface(
          onClick = { selectedSection = idx },
          shape = RoundedCornerShape(50),
          color = if (active) EmeraldDeep else MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, if (active) ChampagneGold else ChampagneGold.copy(alpha = 0.35f)),
          modifier = Modifier
            .weight(1f)
            .testTag("adhkar_section_tab_$idx")
        ) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) ChampagneGoldBright else EmeraldDeep,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
          )
        }
      }
    }

    when (selectedSection) {
      // 1. Reference Image 1: Duas Library (Search Pill + 2x4 Pastel Category Cards + Favorites Card)
      0 -> {
        val trimmedQuery = duaSearchQuery.trim()
        val isBrowsingDuasList = trimmedQuery.isNotBlank() || activeDuaCategoryId != null || showFavoritesOnly

        LazyColumn(
          contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 84.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          item {
            OutlinedTextField(
              value = duaSearchQuery,
              onValueChange = { duaSearchQuery = it },
              placeholder = {
                Text(
                  text = if (isArabic) "ابحث عن دعاء أو موضوع..." else "Search dua or topic...",
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              },
              leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = null, tint = EmeraldDeep)
              },
              trailingIcon = {
                if (isBrowsingDuasList) {
                  IconButton(
                    onClick = {
                      duaSearchQuery = ""
                      activeDuaCategoryId = null
                      showFavoritesOnly = false
                    }
                  ) {
                    Icon(Icons.Filled.Close, contentDescription = null, tint = EmeraldDeep)
                  }
                } else {
                  Icon(Icons.Filled.Tune, contentDescription = null, tint = EmeraldDeep, modifier = Modifier.padding(end = 12.dp))
                }
              },
              singleLine = true,
              shape = RoundedCornerShape(50),
              colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = EmeraldDeep,
                unfocusedBorderColor = ChampagneGold.copy(alpha = 0.35f)
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("duas_search_field")
            )
          }

          if (!isBrowsingDuasList) {
            // 2x4 Pastel Category Grid matching Reference Image 1
            items(DUA_CATEGORY_TILES.chunked(2)) { pair ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                pair.forEach { tile ->
                  Card(
                    onClick = { activeDuaCategoryId = tile.id },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = tile.bgColor),
                    border = BorderStroke(1.dp, tile.accentColor.copy(alpha = 0.22f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                      .weight(1f)
                      .height(104.dp)
                      .testTag(tile.testTag)
                  ) {
                    Row(
                      modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                      Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = EmeraldDeep.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp)
                      )
                      Column(
                        modifier = Modifier
                          .weight(1f)
                          .padding(horizontal = 4.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.Center
                      ) {
                        Text(
                          text = if (isArabic) tile.titleAr else tile.titleEn,
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.Bold,
                          color = EmeraldDeep,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                          textAlign = TextAlign.End
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                          text = if (isArabic) tile.subtitleAr else tile.subtitleEn,
                          style = MaterialTheme.typography.labelSmall,
                          color = EmeraldDeep.copy(alpha = 0.72f),
                          maxLines = 2,
                          overflow = TextOverflow.Ellipsis,
                          textAlign = TextAlign.End,
                          lineHeight = 14.sp
                        )
                      }
                      Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(48.dp)
                      ) {
                        SakinaOctagonMedallion(
                          text = "",
                          size = 46.dp,
                          fillColor = tile.accentColor.copy(alpha = 0.16f),
                          borderColor = tile.accentColor.copy(alpha = 0.72f),
                          textColor = tile.accentColor
                        )
                        Icon(
                          imageVector = tile.icon,
                          contentDescription = tile.titleAr,
                          tint = tile.accentColor,
                          modifier = Modifier.size(22.dp)
                        )
                      }
                    }
                  }
                }
              }
            }

            // Full-width "مفضلتي" Card matching Reference Image 1
            item {
              Card(
                onClick = { showFavoritesOnly = true },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFAF1DC)),
                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.50f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("duas_favorites_card")
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = EmeraldDeep
                  )
                  Column(
                    modifier = Modifier
                      .weight(1f)
                      .padding(horizontal = 12.dp),
                    horizontalAlignment = Alignment.End
                  ) {
                    Text(
                      text = if (isArabic) "مفضلتي (${favoriteDuaKeys.size})" else "My Favorites (${favoriteDuaKeys.size})",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = EmeraldDeep
                    )
                    Text(
                      text = if (isArabic) "تصفح أدعيتك المفضلة بسرعة" else "Browse your saved supplications",
                      style = MaterialTheme.typography.labelSmall,
                      color = EmeraldDeep.copy(alpha = 0.75f)
                    )
                  }
                  Surface(
                    shape = CircleShape,
                    color = Color(0xFFB38D34),
                    modifier = Modifier.size(44.dp)
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                      )
                    }
                  }
                }
              }
            }
          } else {
            item {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                FilterChip(
                  selected = true,
                  onClick = {
                    activeDuaCategoryId = null
                    showFavoritesOnly = false
                    duaSearchQuery = ""
                  },
                  leadingIcon = {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                  },
                  label = { Text(if (isArabic) "العودة للأقسام" else "All Categories") }
                )
                if (activeDuaCategoryId == "deceased") {
                  Button(
                    onClick = onNavigateDeceasedDua,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                    modifier = Modifier.testTag("open_full_deceased_dua_button")
                  ) {
                    Text(if (isArabic) "دعاء الحجة نفّوس النبهان" else "Dedicated Dua Page")
                  }
                }
              }
            }

            val filteredDuas = AUTHENTIC_DUAS.filter { dua ->
              val matchesCat = activeDuaCategoryId == null || dua.categoryId == activeDuaCategoryId
              val matchesFav = !showFavoritesOnly || ("dua_${dua.id}" in favoriteDuaKeys)
              val matchesQuery = trimmedQuery.isBlank() ||
                dua.textAr.contains(trimmedQuery, ignoreCase = true) ||
                dua.sourceAr.contains(trimmedQuery, ignoreCase = true)
              matchesCat && matchesFav && matchesQuery
            }

            if (filteredDuas.isEmpty()) {
              item {
                Card(
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Text(
                    text = if (showFavoritesOnly) {
                      if (isArabic) "لا توجد أدعية في مفضلتك بعد. اضغط على أيقونة القلب بجانب أي دعاء لحفظه." else "No favorite duas yet."
                    } else {
                      if (isArabic) "لم يتم العثور على نتائج مطابقة." else "No matching duas."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(24.dp)
                  )
                }
              }
            } else {
              items(filteredDuas, key = { it.id }) { dua ->
                val isFav = "dua_${dua.id}" in favoriteDuaKeys
                Card(
                  shape = RoundedCornerShape(18.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.35f)),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Column(modifier = Modifier.padding(16.dp)) {
                    if (dua.isQuranic) {
                      Text(
                        text = dua.textAr,
                        fontFamily = KfgqpcUthmanicHafsFont,
                        fontSize = 22.sp,
                        lineHeight = 38.sp,
                        color = MaterialTheme.colorScheme.onSurface
                      )
                    } else {
                      Text(
                        text = dua.textAr,
                        style = MaterialTheme.typography.bodyLarge,
                        fontSize = 19.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                      )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Text(
                        text = dua.sourceAr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                      )
                      Row {
                        IconButton(
                          onClick = {
                            onToggleFavoriteDua(dua.id, dua.sourceAr, dua.textAr)
                          },
                          modifier = Modifier.size(48.dp)
                        ) {
                          Icon(
                            imageVector = if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = if (isArabic) "مفضلة" else "Favorite",
                            tint = if (isFav) Color(0xFFC9445B) else MaterialTheme.colorScheme.onSurfaceVariant
                          )
                        }
                        IconButton(
                          onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                              type = "text/plain"
                              putExtra(Intent.EXTRA_TEXT, "${dua.textAr}\n(${dua.sourceAr})\n\nتطبيق نور ورحمة — صدقة جارية عن روح الحجة نفّوس يوسف شيخو النبهان")
                            }
                            runCatching {
                              context.startActivity(Intent.createChooser(sendIntent, if (isArabic) "مشاركة الدعاء" else "Share Dua"))
                            }
                          },
                          modifier = Modifier.size(48.dp)
                        ) {
                          Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = if (isArabic) "مشاركة" else "Share",
                            tint = EmeraldDeep
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      // 2. Daily Adhkar Progress & Categories (Preserved Full Logic)
      1 -> {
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
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 84.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                        .height(106.dp)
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
                  text = "وَٱذْكُرُوا۟ ٱللَّهَ كَثِيرًۭا لَّعَلَّكُمْ تُفْلِحُونَ",
                  fontFamily = KfgqpcUthmanicHafsFont,
                  fontSize = 20.sp,
                  color = MaterialTheme.colorScheme.primary,
                  textAlign = TextAlign.Center
                )
                Text(
                  text = if (isArabic) "سورة الجمعة: ١٠ • اضغط على الذكر لحساب التقدم" else "Al-Jumu'ah 62:10 • Tap each Dhikr to track",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }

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
                  style = MaterialTheme.typography.bodyLarge,
                  fontSize = 19.sp,
                  lineHeight = 33.sp,
                  fontWeight = FontWeight.Medium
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
        }
      }

      // 3. Tasbeeh Counter (Preserved Full ElectronicCounter3D)
      else -> {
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
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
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
}
