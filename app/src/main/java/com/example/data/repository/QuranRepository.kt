package com.example.data.repository

import android.content.Context
import androidx.core.text.HtmlCompat
import com.example.data.local.CachedAyahEntity
import com.example.data.local.CachedReciterEntity
import com.example.data.local.CachedSurahEntity
import com.example.data.local.CachedTafsirEntity
import com.example.data.local.CachedTranslationEntity
import com.example.data.local.CachedVerseTimingEntity
import com.example.data.local.QuranAssetLoader
import com.example.data.local.QuranCacheDao
import com.example.data.local.VerifiedQuranCorpus
import com.example.data.model.AdminReciterItem
import com.example.data.model.AyahItem
import com.example.data.model.HizbIndexEntry
import com.example.data.model.JuzIndexEntry
import com.example.data.model.LinkCheckResult
import com.example.data.model.QuranProvenance
import com.example.data.model.RecitationCategory
import com.example.data.model.ReciterProfile
import com.example.data.model.SurahSummary
import com.example.data.model.TafsirEdition
import com.example.data.model.TranslationLanguage
import com.example.data.model.VerseTiming
import com.example.data.remote.AlQuranCloudApi
import com.example.data.remote.Mp3QuranApi
import com.example.data.remote.NetworkClients
import com.example.data.remote.QuranComApi
import com.example.util.QuranIntegrityException
import com.example.util.QuranIntegrityValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.Locale

class QuranRepository(
  private val dao: QuranCacheDao,
  private val appContext: Context? = null,
  private val alQuranApi: AlQuranCloudApi = NetworkClients.alQuranCloudApi,
  private val quranComApi: QuranComApi = NetworkClients.quranComApi,
  private val mp3QuranApi: Mp3QuranApi = NetworkClients.mp3QuranApi
) {

  @Volatile
  private var verifiedProvenance: QuranProvenance = QuranProvenance()

  fun currentProvenance(): QuranProvenance = verifiedProvenance

  fun observeSurahs(): Flow<List<SurahSummary>> =
    dao.observeSurahs().map { entities ->
      entities.map {
        SurahSummary(
          number = it.number,
          nameAr = it.nameAr,
          nameEn = it.nameEn,
          revelationTypeAr = it.revelationTypeAr,
          ayahCount = it.ayahCount,
          startPage = it.startPage,
          startJuz = it.startJuz
        )
      }
    }

  /**
   * Loads and cryptographically + structurally verifies all 114 Surahs and 6236 Ayahs.
   * Refuses to return unverified Quranic text if integrity fails.
   */
  suspend fun ensureVerifiedCorpusLoaded(): Result<VerifiedQuranCorpus?> = withContext(Dispatchers.IO) {
    runCatching {
      val ctx = appContext ?: return@runCatching null
      val corpus = QuranAssetLoader.loadAndVerify(ctx)
      verifiedProvenance = corpus.provenance

      val cachedSurahCount = dao.getSurahs().size
      val cachedAyahCount = dao.getTotalAyahCount()
      if (cachedSurahCount != QuranIntegrityValidator.EXPECTED_SURAH_COUNT ||
        cachedAyahCount != QuranIntegrityValidator.EXPECTED_AYAH_COUNT
      ) {
        dao.insertSurahs(
          corpus.surahs.map {
            CachedSurahEntity(
              number = it.number,
              nameAr = it.nameAr,
              nameEn = it.nameEn,
              revelationTypeAr = it.revelationTypeAr,
              ayahCount = it.ayahCount,
              startPage = it.startPage,
              startJuz = it.startJuz
            )
          }
        )
        // Batch insert in chunks to respect SQLite bind limits
        corpus.ayahs.chunked(500).forEach { chunk ->
          dao.insertAyahs(
            chunk.map { a ->
              CachedAyahEntity(
                surahNumber = a.surahNumber,
                numberInSurah = a.numberInSurah,
                globalNumber = a.globalNumber,
                textUthmani = a.textUthmani,
                tafsirText = a.tafsirText,
                juz = a.juz,
                page = a.page,
                hizbQuarter = a.hizbQuarter,
                ruku = a.ruku,
                sajdaType = a.sajdaType,
                normalizedText = QuranIntegrityValidator.buildCompositeSearchText(a.textUthmani)
              )
            }
          )
        }
      }
      corpus
    }
  }

  suspend fun ensureOfflineTafsirSeeded(): Int = withContext(Dispatchers.IO) {
    val existing = dao.getTafsirCount()
    val seedMap = com.example.util.AuthenticSeedData.offlineTafsirMuyassar
    if (existing < seedMap.size) {
      val entities = seedMap.mapNotNull { (key, textAr) ->
        val parts = key.split(":")
        val s = parts.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
        val a = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
        CachedTafsirEntity(
          editionKey = TafsirEdition.MUYASSAR.cacheKey,
          surahNumber = s,
          ayahNumber = a,
          textAr = textAr
        )
      }
      if (entities.isNotEmpty()) {
        dao.insertTafsirs(entities)
      }
    }
    dao.getTafsirCount()
  }

  suspend fun ensureOfflineRecitersSeeded(): Int = withContext(Dispatchers.IO) {
    val existing = dao.getCachedReciters()
    if (existing.size < DEFAULT_OFFLINE_RECITERS.size) {
      val merged = (existing.map { it.toDomain() } + DEFAULT_OFFLINE_RECITERS).distinctBy { it.id }
      cacheReciterProfiles(merged)
    }
    dao.getReciterCount()
  }

  suspend fun ensureSurahsLoaded(): Result<List<SurahSummary>> = withContext(Dispatchers.IO) {
    runCatching {
      val corpus = ensureVerifiedCorpusLoaded().getOrElse { throw it }
      if (corpus != null) {
        return@runCatching corpus.surahs
      }
      val cached = dao.getSurahs()
      if (cached.size == QuranIntegrityValidator.EXPECTED_SURAH_COUNT) {
        return@runCatching cached.map {
          SurahSummary(it.number, it.nameAr, it.nameEn, it.revelationTypeAr, it.ayahCount, it.startPage, it.startJuz)
        }
      }
      val remote = alQuranApi.getSurahs().data
      if (remote.size != QuranIntegrityValidator.EXPECTED_SURAH_COUNT) {
        throw QuranIntegrityException("فشل التحقق من عدد السور (114 سورة).")
      }
      val entities = remote.map {
        CachedSurahEntity(
          number = it.number,
          nameAr = it.name,
          nameEn = it.englishName,
          revelationTypeAr = if (it.revelationType.equals("Meccan", true)) "مكية" else "مدنية",
          ayahCount = it.numberOfAyahs
        )
      }
      dao.insertSurahs(entities)
      entities.map {
        SurahSummary(it.number, it.nameAr, it.nameEn, it.revelationTypeAr, it.ayahCount, it.startPage, it.startJuz)
      }
    }
  }

  suspend fun getSurahAyahs(surahNumber: Int): Result<List<AyahItem>> = withContext(Dispatchers.IO) {
    runCatching {
      val corpus = ensureVerifiedCorpusLoaded().getOrElse { throw it }
      if (corpus != null) {
        val list = corpus.ayahs.filter { it.surahNumber == surahNumber }
        if (list.isEmpty()) throw QuranIntegrityException("سورة غير صالحة: $surahNumber")
        return@runCatching list
      }
      val cached = dao.getAyahsForSurah(surahNumber)
      if (cached.isNotEmpty()) {
        return@runCatching cached.map { it.toDomain() }
      }
      val detail = alQuranApi.getSurahWithTafsir(surahNumber)
      val uthmani = detail.data.getOrNull(0)?.ayahs.orEmpty()
      val tafsir = detail.data.getOrNull(1)?.ayahs.orEmpty().associateBy { it.numberInSurah }
      val entities = uthmani.map { ayah ->
        CachedAyahEntity(
          surahNumber = surahNumber,
          numberInSurah = ayah.numberInSurah,
          globalNumber = ayah.number,
          textUthmani = ayah.text,
          tafsirText = tafsir[ayah.numberInSurah]?.text.orEmpty(),
          juz = ayah.juz,
          page = ayah.page,
          normalizedText = QuranIntegrityValidator.buildCompositeSearchText(ayah.text)
        )
      }
      if (entities.isNotEmpty()) dao.insertAyahs(entities)
      entities.map { it.toDomain() }
    }
  }

  suspend fun getPageAyahs(pageNumber: Int): Result<List<AyahItem>> = withContext(Dispatchers.IO) {
    runCatching {
      val targetPage = pageNumber.coerceIn(1, QuranIntegrityValidator.EXPECTED_PAGE_COUNT)
      val corpus = ensureVerifiedCorpusLoaded().getOrElse { throw it }
      if (corpus != null) {
        return@runCatching corpus.ayahs.filter { it.page == targetPage }
      }
      dao.getAyahsForPage(targetPage).map { it.toDomain() }
    }
  }

  suspend fun getJuzIndex(): List<JuzIndexEntry> = withContext(Dispatchers.IO) {
    val corpus = ensureVerifiedCorpusLoaded().getOrNull() ?: return@withContext emptyList()
    val surahNames = corpus.surahs.associateBy { it.number }
    (1..QuranIntegrityValidator.EXPECTED_JUZ_COUNT).mapNotNull { juz ->
      val first = corpus.ayahs.firstOrNull { it.juz == juz } ?: return@mapNotNull null
      val sName = surahNames[first.surahNumber]?.nameAr ?: "سورة ${first.surahNumber}"
      JuzIndexEntry(
        juzNumber = juz,
        titleAr = "الجزء ${QuranIntegrityValidator.toArabicIndicDigits(juz)}",
        startSurah = first.surahNumber,
        startSurahNameAr = sName,
        startAyah = first.numberInSurah,
        startPage = first.page
      )
    }
  }

  /**
   * Returns exact ordered (surahNumber, startAyah, endAyah) segments for a single Juz (1..30)
   * strictly from the verified offline Uthmani corpus so Juz playback stops cleanly at the Juz boundary.
   */
  suspend fun getJuzSurahSegments(juzNumber: Int): List<Triple<Int, Int, Int>> = withContext(Dispatchers.IO) {
    val corpus = ensureVerifiedCorpusLoaded().getOrNull() ?: return@withContext emptyList()
    val inJuz = corpus.ayahs.filter { it.juz == juzNumber }
    if (inJuz.isEmpty()) return@withContext emptyList()
    inJuz.groupBy { it.surahNumber }
      .toSortedMap()
      .map { (surahNum, list) ->
        Triple(surahNum, list.minOf { it.numberInSurah }, list.maxOf { it.numberInSurah })
      }
  }

  /**
   * Returns exact ordered (surahNumber, startAyah, endAyah) segments for a single Mushaf page (1..604).
   */
  suspend fun getPageSurahSegments(pageNumber: Int): List<Triple<Int, Int, Int>> = withContext(Dispatchers.IO) {
    val corpus = ensureVerifiedCorpusLoaded().getOrNull() ?: return@withContext emptyList()
    val onPage = corpus.ayahs.filter { it.page == pageNumber.coerceIn(1, 604) }
    if (onPage.isEmpty()) return@withContext emptyList()
    onPage.groupBy { it.surahNumber }
      .toSortedMap()
      .map { (surahNum, list) ->
        Triple(surahNum, list.minOf { it.numberInSurah }, list.maxOf { it.numberInSurah })
      }
  }

  suspend fun getHizbIndex(): List<HizbIndexEntry> = withContext(Dispatchers.IO) {
    val corpus = ensureVerifiedCorpusLoaded().getOrNull() ?: return@withContext emptyList()
    val surahNames = corpus.surahs.associateBy { it.number }
    (1..60).mapNotNull { hizb ->
      val firstQuarter = (hizb - 1) * 4 + 1
      val first = corpus.ayahs.firstOrNull { it.hizbQuarter >= firstQuarter } ?: return@mapNotNull null
      val sName = surahNames[first.surahNumber]?.nameAr ?: "سورة ${first.surahNumber}"
      HizbIndexEntry(
        hizbNumber = hizb,
        juzNumber = first.juz,
        startSurah = first.surahNumber,
        startSurahNameAr = sName,
        startAyah = first.numberInSurah,
        startPage = first.page
      )
    }
  }

  suspend fun searchCachedAyahs(query: String): List<AyahItem> = withContext(Dispatchers.IO) {
    val trimmed = query.trim()
    if (trimmed.length < 2) return@withContext emptyList()
    val normalized = QuranIntegrityValidator.normalizeArabicForSearch(trimmed, expandDaggerAlef = true)
    val corpus = ensureVerifiedCorpusLoaded().getOrNull()
    if (corpus != null) {
      return@withContext corpus.ayahs.asSequence()
        .filter { ayah -> QuranIntegrityValidator.matchesArabicSearch(ayah.textUthmani, trimmed) }
        .take(80)
        .toList()
    }
    dao.searchAyahs(trimmed, normalized).map { it.toDomain() }
  }

  suspend fun getAyahTafsir(
    surahNumber: Int,
    ayahNumber: Int,
    edition: TafsirEdition
  ): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
      val cached = dao.getTafsir(edition.cacheKey, surahNumber, ayahNumber)
      if (cached != null && cached.textAr.isNotBlank()) {
        return@runCatching cached.textAr
      }

      val verseKey = "$surahNumber:$ayahNumber"
      val fetchedText = runCatching {
        when (edition) {
          TafsirEdition.MUYASSAR -> {
            val aq = runCatching {
              alQuranApi.getAyahEditions(verseKey, "ar.muyassar").data.firstOrNull()?.text.orEmpty()
            }.getOrDefault("")
            if (aq.isNotBlank()) aq else {
              val rawHtml = quranComApi.getTafsirByAyah(16, verseKey).tafsir?.text.orEmpty()
              stripHtmlSafely(rawHtml)
            }
          }
          TafsirEdition.IBN_KATHIR, TafsirEdition.SAADI -> {
            val id = edition.quranComId ?: 14
            val rawHtml = quranComApi.getTafsirByAyah(id, verseKey).tafsir?.text.orEmpty()
            stripHtmlSafely(rawHtml)
          }
        }.trim()
      }.getOrDefault("")

      if (fetchedText.isBlank()) {
        val offlineMuyassar = com.example.util.AuthenticSeedData.offlineTafsirMuyassar[verseKey]
        if (!offlineMuyassar.isNullOrBlank()) {
          return@runCatching if (edition == TafsirEdition.MUYASSAR) {
            offlineMuyassar
          } else {
            "التفسير الميسر (محفوظ دون إنترنت):\n$offlineMuyassar"
          }
        }
        throw IllegalStateException("التفسير السحابي لهذه الآية غير محفوظ محلياً بعد؛ كامل المصحف والبحث يعملان دون إنترنت.")
      }

      dao.insertTafsir(
        CachedTafsirEntity(
          editionKey = edition.cacheKey,
          surahNumber = surahNumber,
          ayahNumber = ayahNumber,
          textAr = fetchedText
        )
      )
      fetchedText
    }
  }

  suspend fun getAyahTranslation(
    surahNumber: Int,
    ayahNumber: Int,
    language: TranslationLanguage
  ): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
      val cached = dao.getTranslation(language.editionKey, surahNumber, ayahNumber)
      if (cached != null && cached.text.isNotBlank()) {
        return@runCatching cached.text
      }
      val verseKey = "$surahNumber:$ayahNumber"
      val resp = alQuranApi.getAyahEditions(verseKey, language.editionKey)
      val text = resp.data.firstOrNull()?.text?.trim().orEmpty()
      if (text.isBlank()) {
        throw IllegalStateException("Translation currently unavailable offline.")
      }
      dao.insertTranslation(
        CachedTranslationEntity(
          editionKey = language.editionKey,
          surahNumber = surahNumber,
          ayahNumber = ayahNumber,
          text = text
        )
      )
      text
    }
  }

  private fun stripHtmlSafely(html: String): String {
    if (html.isBlank()) return ""
    return runCatching {
      HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_COMPACT).toString()
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
    }.getOrElse {
      html.replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").trim()
    }
  }

  private fun CachedAyahEntity.toDomain(): AyahItem = AyahItem(
    surahNumber = surahNumber,
    numberInSurah = numberInSurah,
    globalNumber = globalNumber,
    textUthmani = textUthmani,
    tafsirText = tafsirText,
    juz = juz,
    page = page,
    hizbQuarter = hizbQuarter,
    ruku = ruku,
    sajdaType = sajdaType
  )

  /**
   * Loads the verified reciters (including Abdul Basit Abdul Samad Murattal & Mujawwad)
   * from MP3Quran API v3 + Quran.com, with Room cache and verified offline catalog fallback
   * so reciters and already-downloaded Surahs always appear offline.
   */
  suspend fun loadVerifiedReciters(adminReciters: List<AdminReciterItem>): Result<List<ReciterProfile>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val cached = dao.getCachedReciters()
        val remoteMp3 = runCatching { mp3QuranApi.getReciters("ar").reciters }.getOrNull()
        val remoteQuranCom = runCatching { quranComApi.getChapterReciters().reciters }.getOrNull().orEmpty()

        val coreProfiles = if (!remoteMp3.isNullOrEmpty()) {
          val built = REQUIRED_RECITERS.mapNotNull { spec ->
            val matchedMp3 = findBestMp3ReciterMatch(remoteMp3, spec.mp3MatchKeywords)
            val matchedMoshaf = matchedMp3?.moshaf?.firstOrNull { m ->
              when (spec.id) {
                "rec_basit" -> m.name.contains("مجود", true) || m.server.contains("Mojawwad", true)
                "rec_basit_murattal" -> !m.name.contains("مجود", true) && m.surahTotal >= 114
                else -> m.surahTotal >= 114 || m.name.contains("حفص", true)
              }
            } ?: matchedMp3?.moshaf?.firstOrNull()

            val matchedQc = spec.qcMatchKeywords.firstNotNullOfOrNull { kw ->
              remoteQuranCom.firstOrNull { qc ->
                val ar = qc.arabicName.orEmpty()
                val en = qc.name.orEmpty()
                ar.contains(kw, true) || en.contains(kw, true)
              }
            }

            if (matchedMoshaf != null && matchedMoshaf.server.startsWith("https://")) {
              val surahSet = matchedMoshaf.surahList.split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .toSet()
                .ifEmpty { (1..114).toSet() }
              val safeUrl = if (spec.id == "rec_dosari" && !matchedMoshaf.server.contains("yasser", ignoreCase = true)) {
                "https://server11.mp3quran.net/yasser/"
              } else if (matchedMoshaf.server.endsWith("/")) {
                matchedMoshaf.server
              } else {
                "${matchedMoshaf.server}/"
              }
              ReciterProfile(
                id = spec.id,
                nameAr = spec.nameAr,
                nameEn = spec.nameEn,
                riwayah = matchedMoshaf.name.ifBlank { "حفص عن عاصم" },
                category = spec.defaultCategory,
                serverBaseUrl = safeUrl,
                availableSurahs = surahSet,
                quranComReciterId = matchedQc?.id ?: spec.fallbackQuranComId,
                sourceLabel = "MP3Quran.net" + if ((matchedQc?.id ?: spec.fallbackQuranComId) != null) " + Quran.com" else "",
                everyAyahFolder = spec.everyAyahFolder
              )
            } else {
              DEFAULT_OFFLINE_RECITERS.firstOrNull { it.id == spec.id }
            }
          }

          if (built.isNotEmpty()) {
            cacheReciterProfiles(built)
          }
          built
        } else if (cached.size >= DEFAULT_OFFLINE_RECITERS.size) {
          val healed = cached.map { entity ->
            val domain = entity.toDomain()
            if (domain.id == "rec_dosari" && !domain.serverBaseUrl.contains("yasser", ignoreCase = true)) {
              DEFAULT_OFFLINE_RECITERS.first { it.id == "rec_dosari" }
            } else {
              domain
            }
          }
          if (healed.any { it.id == "rec_dosari" } &&
            cached.firstOrNull { it.id == "rec_dosari" }?.serverBaseUrl?.contains("yasser", ignoreCase = true) == false
          ) {
            cacheReciterProfiles(healed)
          }
          healed
        } else {
          // Ensure built-in verified catalog (with Abdul Basit Murattal + Mujawwad & Yasser Al-Dosari) is cached for offline use
          val cachedMap = cached.map { entity ->
            val domain = entity.toDomain()
            if (domain.id == "rec_dosari" && !domain.serverBaseUrl.contains("yasser", ignoreCase = true)) {
              DEFAULT_OFFLINE_RECITERS.first { it.id == "rec_dosari" }
            } else {
              domain
            }
          }
          val merged = (cachedMap + DEFAULT_OFFLINE_RECITERS).distinctBy { it.id }
          cacheReciterProfiles(merged)
          merged
        }

        val adminProfiles = adminReciters.filter { it.isActive }.map { admin ->
          val cat = RecitationCategory.entries.firstOrNull {
            it.labelAr == admin.category || it.name.equals(admin.category, true)
          } ?: RecitationCategory.FEATURED
          val base = if (admin.serverBaseUrl.endsWith("/")) admin.serverBaseUrl else "${admin.serverBaseUrl}/"
          ReciterProfile(
            id = admin.id,
            nameAr = admin.nameAr,
            nameEn = admin.nameEn,
            riwayah = admin.riwayah,
            category = cat,
            serverBaseUrl = base,
            availableSurahs = (1..114).toSet(),
            quranComReciterId = admin.quranComId.takeIf { it > 0 },
            imageUrl = admin.imageUrl,
            sourceLabel = admin.licenseNote,
            isFromAdmin = true
          )
        }

        (coreProfiles + adminProfiles).distinctBy { it.id }
      }
    }

  private suspend fun cacheReciterProfiles(list: List<ReciterProfile>) {
    dao.insertReciters(
      list.map {
        CachedReciterEntity(
          id = it.id,
          nameAr = it.nameAr,
          nameEn = it.nameEn,
          riwayah = it.riwayah,
          categoryName = it.category.name,
          serverBaseUrl = it.serverBaseUrl,
          availableSurahsCsv = it.availableSurahs.joinToString(","),
          quranComReciterId = it.quranComReciterId,
          sourceLabel = it.sourceLabel
        )
      }
    )
  }

  private fun CachedReciterEntity.toDomain(): ReciterProfile = ReciterProfile(
    id = id,
    nameAr = nameAr,
    nameEn = nameEn,
    riwayah = riwayah,
    category = runCatching { RecitationCategory.valueOf(categoryName) }
      .getOrDefault(RecitationCategory.MURATTAL),
    serverBaseUrl = serverBaseUrl,
    availableSurahs = availableSurahsCsv.split(",")
      .mapNotNull { it.trim().toIntOrNull() }.toSet().ifEmpty { (1..114).toSet() },
    quranComReciterId = quranComReciterId,
    sourceLabel = sourceLabel,
    everyAyahFolder = REQUIRED_RECITERS.firstOrNull { it.id == id }?.everyAyahFolder
  )

  fun buildSurahMp3Url(reciter: ReciterProfile, surahNumber: Int): String {
    val padded = String.format(Locale.US, "%03d", surahNumber.coerceIn(1, 114))
    val base = if (reciter.serverBaseUrl.endsWith("/")) reciter.serverBaseUrl else "${reciter.serverBaseUrl}/"
    return "${base}${padded}.mp3"
  }

  fun buildAyahMp3Url(reciter: ReciterProfile, surahNumber: Int, ayahNumber: Int): String? {
    val folder = reciter.everyAyahFolder
      ?: REQUIRED_RECITERS.firstOrNull { it.id == reciter.id }?.everyAyahFolder
      ?: return null
    val s = String.format(Locale.US, "%03d", surahNumber.coerceIn(1, 114))
    val a = String.format(Locale.US, "%03d", ayahNumber.coerceAtLeast(1))
    return "https://everyayah.com/data/$folder/$s$a.mp3"
  }

  suspend fun getVerifiedVerseTimings(
    quranComReciterId: Int?,
    surahNumber: Int
  ): List<VerseTiming> = withContext(Dispatchers.IO) {
    if (quranComReciterId == null || quranComReciterId <= 0) return@withContext emptyList()
    val cached = dao.getTimings(quranComReciterId, surahNumber)
    if (cached.isNotEmpty()) {
      return@withContext cached.map {
        VerseTiming(
          verseKey = "${it.surahNumber}:${it.ayahNumber}",
          surahNumber = it.surahNumber,
          ayahNumber = it.ayahNumber,
          startMs = it.startMs,
          endMs = it.endMs
        )
      }
    }
    return@withContext runCatching {
      val resp = quranComApi.getChapterAudioWithSegments(quranComReciterId, surahNumber)
      val timestamps = resp.audioFile?.timestamps.orEmpty()
      val entities = timestamps.mapNotNull { ts ->
        val parts = ts.verseKey.split(":")
        val ayah = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
        CachedVerseTimingEntity(
          quranComReciterId = quranComReciterId,
          surahNumber = surahNumber,
          ayahNumber = ayah,
          startMs = ts.timestampFrom,
          endMs = ts.timestampTo
        )
      }
      if (entities.isNotEmpty()) dao.insertTimings(entities)
      entities.map {
        VerseTiming(
          verseKey = "${it.surahNumber}:${it.ayahNumber}",
          surahNumber = it.surahNumber,
          ayahNumber = it.ayahNumber,
          startMs = it.startMs,
          endMs = it.endMs
        )
      }
    }.getOrDefault(emptyList())
  }

  suspend fun checkAudioLink(url: String): LinkCheckResult = withContext(Dispatchers.IO) {
    try {
      val (code, length) = NetworkClients.verifyAudioUrl(url)
      LinkCheckResult(
        url = url,
        httpCode = code,
        contentLengthBytes = length,
        contentType = "audio/mpeg",
        isReachable = code in 200..399
      )
    } catch (e: Exception) {
      LinkCheckResult(
        url = url,
        httpCode = 0,
        contentLengthBytes = -1L,
        contentType = null,
        isReachable = false,
        error = e.localizedMessage
      )
    }
  }

  private data class ReciterSpec(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val defaultCategory: RecitationCategory,
    val mp3MatchKeywords: List<String>,
    val qcMatchKeywords: List<String>,
    val fallbackQuranComId: Int? = null,
    val everyAyahFolder: String? = null
  )

  companion object {
    internal fun findBestMp3ReciterMatch(
      reciters: List<com.example.data.remote.Mp3QuranReciterDto>,
      orderedKeywords: List<String>
    ): com.example.data.remote.Mp3QuranReciterDto? {
      val normalize = { s: String ->
        s.replace(Regex("[أإآ]"), "ا")
          .replace("ى", "ي")
          .replace("ة", "ه")
          .replace(Regex("\\s+"), " ")
          .trim()
      }
      return orderedKeywords.firstNotNullOfOrNull { kw ->
        val normKw = normalize(kw)
        reciters.firstOrNull { dto ->
          normalize(dto.name).contains(normKw, ignoreCase = true)
        }
      }
    }

    private val REQUIRED_RECITERS = listOf(
      ReciterSpec("rec_basit_murattal", "عبد الباسط عبد الصمد (المرتل)", "Abdul Basit Abdul Samad (Murattal)", RecitationCategory.MURATTAL, listOf("عبد الباسط عبد الصمد", "عبد الباسط", "عبدالباسط"), listOf("AbdulBaset", "عبد الباسط"), 2, "Abdul_Basit_Murattal_192kbps"),
      ReciterSpec("rec_basit", "عبد الباسط عبد الصمد (المجود)", "Abdul Basit Abdul Samad (Mujawwad)", RecitationCategory.MUJAWWAD, listOf("عبد الباسط عبد الصمد", "عبد الباسط", "عبدالباسط"), listOf("AbdulBaset", "عبد الباسط"), 1, "Abdul_Basit_Mujawwad_128kbps"),
      ReciterSpec("rec_afasy", "مشاري راشد العفاسي", "Mishary Rashid Alafasy", RecitationCategory.MURATTAL, listOf("مشاري راشد العفاسي", "مشاري العفاسي", "العفاسي"), listOf("Alafasy", "العفاسي"), 7, "Alafasy_128kbps"),
      ReciterSpec("rec_maher", "ماهر المعيقلي", "Maher Al Muaiqly", RecitationCategory.HARAMAIN, listOf("ماهر المعيقلي", "ماهر حمد المعيقلي", "المعيقلي"), listOf("Muaiqly", "المعيقلي"), null, "MaherAlMuaiqly128kbps"),
      ReciterSpec("rec_sudais", "عبد الرحمن السديس", "Abdul Rahman Al-Sudais", RecitationCategory.HARAMAIN, listOf("عبدالرحمن السديس", "عبد الرحمن السديس", "السديس"), listOf("Sudais", "السديس"), 3, "Abdurrahmaan_As-Sudais_192kbps"),
      ReciterSpec("rec_shuraim", "سعود الشريم", "Saud Al-Shuraim", RecitationCategory.HARAMAIN, listOf("سعود الشريم", "الشريم"), listOf("Shuraim", "الشريم"), 10, "Saood_ash-Shuraym_128kbps"),
      ReciterSpec("rec_ghamdi", "سعد الغامدي", "Saad Al-Ghamdi", RecitationCategory.MURATTAL, listOf("سعد الغامدي"), listOf("Saad Al-Ghamdi", "سعد الغامدي"), null, "Ghamadi_40kbps"),
      ReciterSpec("rec_dosari", "ياسر الدوسري", "Yasser Al-Dosari", RecitationCategory.KHASHIAH, listOf("ياسر الدوسري", "ياسر بن راشد الدوسري", "Yasser Al-Dosari"), listOf("ياسر الدوسري", "Yasser", "Ad-Dussary"), 20, "Yasser_Ad-Dussary_128kbps"),
      ReciterSpec("rec_husary", "محمود خليل الحصري", "Mahmoud Khalil Al-Husary", RecitationCategory.MURATTAL, listOf("محمود خليل الحصري", "الحصري"), listOf("Husary", "الحصري"), 6, "Husary_128kbps"),
      ReciterSpec("rec_minshawi", "محمد صديق المنشاوي", "Mohamed Siddiq Al-Minshawi", RecitationCategory.MUJAWWAD, listOf("محمد صديق المنشاوي", "المنشاوي"), listOf("Minshawi", "المنشاوي"), 9, "Minshawy_Mujawwad_192kbps"),
      ReciterSpec("rec_shatri", "أبو بكر الشاطري", "Abu Bakr Al-Shatri", RecitationCategory.TARAWEEH, listOf("أبو بكر الشاطري", "ابو بكر الشاطري", "شيخ أبو بكر الشاطري"), listOf("Shatri", "أبو بكر الشاطري"), 4, "Abu_Bakr_Ash-Shaatree_128kbps"),
      ReciterSpec("rec_faris", "فارس عباد", "Fares Abbad", RecitationCategory.KHASHIAH, listOf("فارس عباد"), listOf("Fares Abbad", "فارس عباد"), null, "Fares_Abbad_64kbps"),
      ReciterSpec("rec_hazza", "هزاع البلوشي", "Hazza Al-Balushi", RecitationCategory.SHORT_SURAHS, listOf("هزاع البلوشي"), listOf("Hazza", "هزاع البلوشي"), null, null),
      ReciterSpec("rec_qatami", "ناصر القطامي", "Nasser Al-Qatami", RecitationCategory.QIYAM, listOf("ناصر القطامي"), listOf("Qatami", "ناصر القطامي"), null, "Nasser_Alqatami_128kbps"),
      ReciterSpec("rec_alijaber", "علي جابر", "Ali Jaber", RecitationCategory.RARE, listOf("علي جابر", "علي بن عبد الله جابر"), listOf("Ali Jaber", "علي جابر"), null, "Ali_Jaber_64kbps"),
      ReciterSpec("rec_idris", "إدريس أبكر", "Idrees Abkar", RecitationCategory.FEATURED, listOf("إدريس أبكر", "ادريس ابكر"), listOf("Idrees Abkar", "إدريس أبكر"), null, null)
    )

    private val ALL_SURAHS = (1..114).toSet()

    val DEFAULT_OFFLINE_RECITERS = listOf(
      ReciterProfile("rec_basit_murattal", "عبد الباسط عبد الصمد (المرتل)", "Abdul Basit Abdul Samad (Murattal)", "حفص عن عاصم - المرتل", RecitationCategory.MURATTAL, "https://server7.mp3quran.net/basit/", ALL_SURAHS, 2, sourceLabel = "MP3Quran.net + Quran.com", everyAyahFolder = "Abdul_Basit_Murattal_192kbps"),
      ReciterProfile("rec_basit", "عبد الباسط عبد الصمد (المجود)", "Abdul Basit Abdul Samad (Mujawwad)", "حفص عن عاصم - المجود", RecitationCategory.MUJAWWAD, "https://server7.mp3quran.net/basit/Almusshaf-Al-Mojawwad/", ALL_SURAHS, 1, sourceLabel = "MP3Quran.net + Quran.com", everyAyahFolder = "Abdul_Basit_Mujawwad_128kbps"),
      ReciterProfile("rec_afasy", "مشاري راشد العفاسي", "Mishary Rashid Alafasy", "حفص عن عاصم", RecitationCategory.MURATTAL, "https://server8.mp3quran.net/afs/", ALL_SURAHS, 7, sourceLabel = "MP3Quran.net + Quran.com", everyAyahFolder = "Alafasy_128kbps"),
      ReciterProfile("rec_maher", "ماهر المعيقلي", "Maher Al Muaiqly", "حفص عن عاصم", RecitationCategory.HARAMAIN, "https://server12.mp3quran.net/maher/", ALL_SURAHS, sourceLabel = "MP3Quran.net", everyAyahFolder = "MaherAlMuaiqly128kbps"),
      ReciterProfile("rec_sudais", "عبد الرحمن السديس", "Abdul Rahman Al-Sudais", "حفص عن عاصم", RecitationCategory.HARAMAIN, "https://server11.mp3quran.net/sds/", ALL_SURAHS, 3, sourceLabel = "MP3Quran.net + Quran.com", everyAyahFolder = "Abdurrahmaan_As-Sudais_192kbps"),
      ReciterProfile("rec_shuraim", "سعود الشريم", "Saud Al-Shuraim", "حفص عن عاصم", RecitationCategory.HARAMAIN, "https://server7.mp3quran.net/shur/", ALL_SURAHS, 10, sourceLabel = "MP3Quran.net + Quran.com", everyAyahFolder = "Saood_ash-Shuraym_128kbps"),
      ReciterProfile("rec_ghamdi", "سعد الغامدي", "Saad Al-Ghamdi", "حفص عن عاصم", RecitationCategory.MURATTAL, "https://server7.mp3quran.net/s_gmd/", ALL_SURAHS, sourceLabel = "MP3Quran.net", everyAyahFolder = "Ghamadi_40kbps"),
      ReciterProfile("rec_dosari", "ياسر الدوسري", "Yasser Al-Dosari", "حفص عن عاصم", RecitationCategory.KHASHIAH, "https://server11.mp3quran.net/yasser/", ALL_SURAHS, 20, sourceLabel = "MP3Quran.net + Quran.com", everyAyahFolder = "Yasser_Ad-Dussary_128kbps"),
      ReciterProfile("rec_husary", "محمود خليل الحصري", "Mahmoud Khalil Al-Husary", "حفص عن عاصم", RecitationCategory.MURATTAL, "https://server13.mp3quran.net/husr/", ALL_SURAHS, 6, sourceLabel = "MP3Quran.net + Quran.com", everyAyahFolder = "Husary_128kbps"),
      ReciterProfile("rec_minshawi", "محمد صديق المنشاوي", "Mohamed Siddiq Al-Minshawi", "حفص عن عاصم - المجود", RecitationCategory.MUJAWWAD, "https://server10.mp3quran.net/minsh/", ALL_SURAHS, 9, sourceLabel = "MP3Quran.net + Quran.com", everyAyahFolder = "Minshawy_Mujawwad_192kbps"),
      ReciterProfile("rec_shatri", "أبو بكر الشاطري", "Abu Bakr Al-Shatri", "حفص عن عاصم", RecitationCategory.TARAWEEH, "https://server11.mp3quran.net/shatri/", ALL_SURAHS, 4, sourceLabel = "MP3Quran.net + Quran.com", everyAyahFolder = "Abu_Bakr_Ash-Shaatree_128kbps"),
      ReciterProfile("rec_faris", "فارس عباد", "Fares Abbad", "حفص عن عاصم", RecitationCategory.KHASHIAH, "https://server8.mp3quran.net/frs_a/", ALL_SURAHS, sourceLabel = "MP3Quran.net", everyAyahFolder = "Fares_Abbad_64kbps"),
      ReciterProfile("rec_hazza", "هزاع البلوشي", "Hazza Al-Balushi", "حفص عن عاصم", RecitationCategory.SHORT_SURAHS, "https://server11.mp3quran.net/hazza/", ALL_SURAHS, sourceLabel = "MP3Quran.net"),
      ReciterProfile("rec_qatami", "ناصر القطامي", "Nasser Al-Qatami", "حفص عن عاصم", RecitationCategory.QIYAM, "https://server6.mp3quran.net/qtm/", ALL_SURAHS, sourceLabel = "MP3Quran.net", everyAyahFolder = "Nasser_Alqatami_128kbps"),
      ReciterProfile("rec_alijaber", "علي جابر", "Ali Jaber", "حفص عن عاصم", RecitationCategory.RARE, "https://server11.mp3quran.net/a_jbr/", ALL_SURAHS, sourceLabel = "MP3Quran.net", everyAyahFolder = "Ali_Jaber_64kbps"),
      ReciterProfile("rec_idris", "إدريس أبكر", "Idrees Abkar", "حفص عن عاصم", RecitationCategory.FEATURED, "https://server6.mp3quran.net/abkr/", ALL_SURAHS, sourceLabel = "MP3Quran.net")
    )
  }
}
