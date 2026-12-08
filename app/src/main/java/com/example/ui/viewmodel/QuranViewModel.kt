package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.MamoDatabase
import com.example.data.local.UserPreferencesStore
import com.example.data.model.AyahItem
import com.example.data.model.HizbIndexEntry
import com.example.data.model.JuzIndexEntry
import com.example.data.model.QuranProvenance
import com.example.data.model.SurahSummary
import com.example.data.model.TafsirEdition
import com.example.data.model.TranslationLanguage
import com.example.data.repository.QuranRepository
import com.example.ui.theme.MushafFontStyle
import com.example.ui.theme.MushafInkColor
import com.example.ui.theme.MushafLineSpacing
import com.example.ui.theme.MushafPaperTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class QuranUiState(
  val provenance: QuranProvenance = QuranProvenance(),
  val surahs: List<SurahSummary> = emptyList(),
  val juzIndex: List<JuzIndexEntry> = emptyList(),
  val hizbIndex: List<HizbIndexEntry> = emptyList(),
  val isLoadingSurahs: Boolean = true,
  val surahListError: String? = null,
  val searchQuery: String = "",
  val ayahSearchResults: List<AyahItem> = emptyList(),
  val selectedSurah: SurahSummary? = null,
  val ayahs: List<AyahItem> = emptyList(),
  val currentPageNumber: Int = 1,
  val pageAyahs: List<AyahItem> = emptyList(),
  val isLoadingAyahs: Boolean = false,
  val ayahLoadError: String? = null,
  val mushafPageMode: Boolean = true,
  val fontSizeSp: Float = 24f,
  val mushafFontStyle: MushafFontStyle = MushafFontStyle.KFGQPC_UTHMANIC_HAFS,
  val mushafPaperTheme: MushafPaperTheme = MushafPaperTheme.FOLLOW_APP_THEME,
  val mushafInkColor: MushafInkColor = MushafInkColor.AUTO,
  val mushafLineSpacing: MushafLineSpacing = MushafLineSpacing.BALANCED,
  val autoPlayMujawwadOnTap: Boolean = true,
  val selectedTafsirAyah: AyahItem? = null,
  val selectedTafsirEdition: TafsirEdition = TafsirEdition.MUYASSAR,
  val tafsirText: String = "",
  val isLoadingTafsir: Boolean = false,
  val tafsirError: String? = null,
  val selectedTranslationLang: TranslationLanguage = TranslationLanguage.EN,
  val translationText: String = "",
  val isLoadingTranslation: Boolean = false,
  val translationError: String? = null
)

class QuranViewModel(
  private val repo: QuranRepository,
  private val prefsStore: UserPreferencesStore
) : ViewModel() {

  private val _uiState = MutableStateFlow(QuranUiState())
  val uiState: StateFlow<QuranUiState> = _uiState.asStateFlow()

  private val pageAyahsCache = mutableMapOf<Int, List<AyahItem>>()

  init {
    loadSavedReaderPreferences()
    loadSurahs()
  }

  suspend fun loadPageAyahs(pageNumber: Int): List<AyahItem> {
    val target = pageNumber.coerceIn(1, 604)
    pageAyahsCache[target]?.let { return it }
    val loaded = repo.getPageAyahs(target).getOrDefault(emptyList())
    if (loaded.isNotEmpty()) {
      pageAyahsCache[target] = loaded
    }
    return loaded
  }

  private fun loadSavedReaderPreferences() {
    viewModelScope.launch(Dispatchers.IO) {
      val prefs = prefsStore.settingsFlow.first()
      val tafsir = runCatching { TafsirEdition.valueOf(prefs.preferredTafsirKey) }
        .getOrDefault(TafsirEdition.MUYASSAR)
      val trans = runCatching { TranslationLanguage.valueOf(prefs.preferredTranslationKey) }
        .getOrDefault(TranslationLanguage.EN)
      _uiState.value = _uiState.value.copy(
        fontSizeSp = prefs.quranFontSizeSp,
        mushafPageMode = prefs.mushafPageMode,
        mushafFontStyle = MushafFontStyle.fromId(prefs.mushafFontStyleId),
        mushafPaperTheme = MushafPaperTheme.fromId(prefs.mushafPaperThemeId),
        mushafInkColor = MushafInkColor.fromId(prefs.mushafInkColorId),
        mushafLineSpacing = MushafLineSpacing.fromId(prefs.mushafLineSpacingId),
        autoPlayMujawwadOnTap = prefs.autoPlayMujawwadOnTap,
        currentPageNumber = prefs.lastPage,
        selectedTafsirEdition = tafsir,
        selectedTranslationLang = trans
      )
    }
  }

  fun loadSurahs() {
    viewModelScope.launch(Dispatchers.IO) {
      _uiState.value = _uiState.value.copy(isLoadingSurahs = true, surahListError = null)
      repo.ensureSurahsLoaded()
        .onSuccess { list ->
          val juz = repo.getJuzIndex()
          val hizb = repo.getHizbIndex()
          _uiState.value = _uiState.value.copy(
            provenance = repo.currentProvenance(),
            surahs = list,
            juzIndex = juz,
            hizbIndex = hizb,
            isLoadingSurahs = false
          )
        }
        .onFailure { err ->
          _uiState.value = _uiState.value.copy(
            provenance = repo.currentProvenance().copy(isVerified = false),
            isLoadingSurahs = false,
            surahListError = err.localizedMessage ?: "تعذر التحقق من نص المصحف الشريف وتحميل السور."
          )
        }
    }
  }

  fun updateSearchQuery(query: String) {
    _uiState.value = _uiState.value.copy(searchQuery = query)
    viewModelScope.launch {
      val matches = if (query.trim().length >= 2) {
        repo.searchCachedAyahs(query)
      } else {
        emptyList()
      }
      _uiState.value = _uiState.value.copy(ayahSearchResults = matches)
    }
  }

  fun openSurah(surahNumber: Int) {
    viewModelScope.launch {
      if (_uiState.value.surahs.isEmpty()) {
        repo.ensureSurahsLoaded().onSuccess { list ->
          _uiState.value = _uiState.value.copy(
            provenance = repo.currentProvenance(),
            surahs = list
          )
        }
      }
      val summary = _uiState.value.surahs.firstOrNull { it.number == surahNumber }
        ?: SurahSummary(surahNumber, "سورة رقم $surahNumber", "Surah $surahNumber", "مكية", 0)
      _uiState.value = _uiState.value.copy(
        selectedSurah = summary,
        isLoadingAyahs = true,
        ayahLoadError = null
      )
      repo.getSurahAyahs(surahNumber)
        .onSuccess { list ->
          val firstPage = list.firstOrNull()?.page ?: summary.startPage
          val pageList = loadPageAyahs(firstPage)
          _uiState.value = _uiState.value.copy(
            provenance = repo.currentProvenance(),
            ayahs = list,
            currentPageNumber = firstPage,
            pageAyahs = pageList,
            isLoadingAyahs = false
          )
        }
        .onFailure { err ->
          _uiState.value = _uiState.value.copy(
            isLoadingAyahs = false,
            ayahLoadError = err.localizedMessage ?: "تعذر التحقق من آيات السورة."
          )
        }
    }
  }

  fun openPage(pageNumber: Int) {
    val targetPage = pageNumber.coerceIn(1, 604)
    val cachedPage = pageAyahsCache[targetPage]
    if (cachedPage != null) {
      val leadSurahNum = cachedPage.firstOrNull()?.surahNumber ?: 1
      val summary = _uiState.value.surahs.firstOrNull { it.number == leadSurahNum }
      _uiState.value = _uiState.value.copy(
        selectedSurah = summary ?: _uiState.value.selectedSurah,
        currentPageNumber = targetPage,
        pageAyahs = cachedPage,
        isLoadingAyahs = false,
        ayahLoadError = null
      )
      return
    }
    viewModelScope.launch {
      if (_uiState.value.surahs.isEmpty()) {
        repo.ensureSurahsLoaded().onSuccess { list ->
          _uiState.value = _uiState.value.copy(
            provenance = repo.currentProvenance(),
            surahs = list
          )
        }
      }
      val shouldShowSpinner = _uiState.value.pageAyahs.isEmpty()
      _uiState.value = _uiState.value.copy(
        currentPageNumber = targetPage,
        isLoadingAyahs = shouldShowSpinner,
        ayahLoadError = null
      )
      repo.getPageAyahs(targetPage)
        .onSuccess { pageList ->
          if (pageList.isNotEmpty()) {
            pageAyahsCache[targetPage] = pageList
          }
          val leadSurahNum = pageList.firstOrNull()?.surahNumber ?: 1
          val summary = _uiState.value.surahs.firstOrNull { it.number == leadSurahNum }
          val surahAyahs = if (_uiState.value.selectedSurah?.number == leadSurahNum && _uiState.value.ayahs.isNotEmpty()) {
            _uiState.value.ayahs
          } else {
            repo.getSurahAyahs(leadSurahNum).getOrDefault(emptyList())
          }
          _uiState.value = _uiState.value.copy(
            provenance = repo.currentProvenance(),
            selectedSurah = summary ?: _uiState.value.selectedSurah,
            ayahs = surahAyahs,
            currentPageNumber = targetPage,
            pageAyahs = pageList,
            isLoadingAyahs = false
          )
        }
        .onFailure { err ->
          _uiState.value = _uiState.value.copy(
            isLoadingAyahs = false,
            ayahLoadError = err.localizedMessage ?: "تعذر تحميل صفحة المصحف."
          )
        }
    }
  }

  fun toggleMushafPageMode(enabled: Boolean) {
    val st = _uiState.value
    _uiState.value = st.copy(mushafPageMode = enabled)
    viewModelScope.launch {
      prefsStore.updateReaderPreferences(st.fontSizeSp, enabled)
      if (enabled && st.pageAyahs.isEmpty()) {
        openPage(st.currentPageNumber)
      }
    }
  }

  fun adjustFontSize(deltaSp: Float) {
    val st = _uiState.value
    val next = (st.fontSizeSp + deltaSp).coerceIn(18f, 38f)
    _uiState.value = st.copy(fontSizeSp = next)
    viewModelScope.launch {
      prefsStore.updateReaderPreferences(next, st.mushafPageMode)
    }
  }

  fun selectMushafFontStyle(style: MushafFontStyle) {
    _uiState.value = _uiState.value.copy(mushafFontStyle = style)
    viewModelScope.launch { prefsStore.updateMushafAppearance(fontStyleId = style.id) }
  }

  fun selectMushafPaperTheme(theme: MushafPaperTheme) {
    _uiState.value = _uiState.value.copy(mushafPaperTheme = theme)
    viewModelScope.launch { prefsStore.updateMushafAppearance(paperThemeId = theme.id) }
  }

  fun selectMushafInkColor(ink: MushafInkColor) {
    _uiState.value = _uiState.value.copy(mushafInkColor = ink)
    viewModelScope.launch { prefsStore.updateMushafAppearance(inkColorId = ink.id) }
  }

  fun selectMushafLineSpacing(spacing: MushafLineSpacing) {
    _uiState.value = _uiState.value.copy(mushafLineSpacing = spacing)
    viewModelScope.launch { prefsStore.updateMushafAppearance(lineSpacingId = spacing.id) }
  }

  fun setAutoPlayMujawwadOnTap(enabled: Boolean) {
    _uiState.value = _uiState.value.copy(autoPlayMujawwadOnTap = enabled)
    viewModelScope.launch { prefsStore.updateMushafAppearance(autoPlayMujawwadOnTap = enabled) }
  }

  fun showTafsir(ayah: AyahItem?) {
    if (ayah == null) {
      _uiState.value = _uiState.value.copy(
        selectedTafsirAyah = null,
        tafsirText = "",
        tafsirError = null,
        translationText = "",
        translationError = null
      )
      return
    }
    _uiState.value = _uiState.value.copy(selectedTafsirAyah = ayah)
    loadCommentaryForAyah(
      ayah = ayah,
      edition = _uiState.value.selectedTafsirEdition,
      lang = _uiState.value.selectedTranslationLang
    )
  }

  fun selectTafsirEdition(edition: TafsirEdition) {
    _uiState.value = _uiState.value.copy(selectedTafsirEdition = edition)
    viewModelScope.launch { prefsStore.updatePreferredTafsir(edition.name) }
    val ayah = _uiState.value.selectedTafsirAyah ?: return
    loadTafsirOnly(ayah, edition)
  }

  fun selectTranslationLanguage(language: TranslationLanguage) {
    _uiState.value = _uiState.value.copy(selectedTranslationLang = language)
    viewModelScope.launch { prefsStore.updatePreferredTranslation(language.name) }
    val ayah = _uiState.value.selectedTafsirAyah ?: return
    loadTranslationOnly(ayah, language)
  }

  private fun loadCommentaryForAyah(
    ayah: AyahItem,
    edition: TafsirEdition,
    lang: TranslationLanguage
  ) {
    loadTafsirOnly(ayah, edition)
    loadTranslationOnly(ayah, lang)
  }

  private fun loadTafsirOnly(ayah: AyahItem, edition: TafsirEdition) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isLoadingTafsir = true, tafsirError = null)
      repo.getAyahTafsir(ayah.surahNumber, ayah.numberInSurah, edition)
        .onSuccess { text ->
          _uiState.value = _uiState.value.copy(tafsirText = text, isLoadingTafsir = false)
        }
        .onFailure { err ->
          _uiState.value = _uiState.value.copy(
            tafsirText = ayah.tafsirText,
            isLoadingTafsir = false,
            tafsirError = err.localizedMessage ?: "يتطلب تحميل ${edition.labelAr} اتصالاً بالإنترنت لأول مرة."
          )
        }
    }
  }

  private fun loadTranslationOnly(ayah: AyahItem, lang: TranslationLanguage) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isLoadingTranslation = true, translationError = null)
      repo.getAyahTranslation(ayah.surahNumber, ayah.numberInSurah, lang)
        .onSuccess { text ->
          _uiState.value = _uiState.value.copy(translationText = text, isLoadingTranslation = false)
        }
        .onFailure { err ->
          _uiState.value = _uiState.value.copy(
            translationText = "",
            isLoadingTranslation = false,
            translationError = err.localizedMessage ?: "يتطلب تحميل الترجمة اتصالاً بالإنترنت لأول مرة."
          )
        }
    }
  }

  class Factory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      val appCtx = context.applicationContext
      val db = MamoDatabase.getInstance(appCtx)
      return QuranViewModel(
        repo = QuranRepository(db.quranCacheDao(), appCtx),
        prefsStore = UserPreferencesStore(appCtx)
      ) as T
    }
  }
}
