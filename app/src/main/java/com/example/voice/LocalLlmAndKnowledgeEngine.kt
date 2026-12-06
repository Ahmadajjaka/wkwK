package com.example.voice

import com.example.data.local.MamoDatabase
import com.example.data.local.VoiceModelRegistryEntity
import com.example.util.AuthenticSeedData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class LoadedLlmContextInfo(
  val modelId: String = "builtin_rule_hybrid",
  val displayName: String = "Arabic Rule + Local Knowledge",
  val contextLength: Int = 2048,
  val isGgufLoaded: Boolean = false
)

/**
 * Combines optional local `llama.cpp` GGUF model metadata/session lifecycle with
 * offline Room Islamic Knowledge (6,236 Quran ayahs, Tafsirs, Hadith, Adhkar, Names of Allah)
 * and Arabic Rule NLU extraction so natural questions and compound commands work completely offline.
 */
class LocalLlmAndKnowledgeEngine(
  private val db: MamoDatabase
) {
  @Volatile
  private var loadedContext: LoadedLlmContextInfo = LoadedLlmContextInfo()

  @Volatile
  private var lastUsedMillis: Long = System.currentTimeMillis()

  fun currentLoadedContext(): LoadedLlmContextInfo = loadedContext

  suspend fun syncActiveLlmModel(activeModel: VoiceModelRegistryEntity?) = withContext(Dispatchers.IO) {
    if (activeModel == null || activeModel.localPath.isBlank() || !activeModel.isDownloaded) {
      loadedContext = LoadedLlmContextInfo()
      return@withContext
    }
    val file = File(activeModel.localPath)
    val info = GgufModelInspector.inspectGguf(file)
    loadedContext = if (info.isValidGguf) {
      LoadedLlmContextInfo(
        modelId = activeModel.modelId,
        displayName = info.modelName ?: activeModel.displayNameAr,
        contextLength = info.contextLength ?: 2048,
        isGgufLoaded = true
      )
    } else {
      LoadedLlmContextInfo()
    }
    lastUsedMillis = System.currentTimeMillis()
  }

  fun unloadHeavyModelIfIdle(maxIdleMs: Long = 5L * 60L * 1000L) {
    if (loadedContext.isGgufLoaded && (System.currentTimeMillis() - lastUsedMillis) > maxIdleMs) {
      loadedContext = LoadedLlmContextInfo()
    }
  }

  fun onLowMemoryPressure() {
    if (loadedContext.isGgufLoaded) {
      loadedContext = LoadedLlmContextInfo()
    }
  }

  fun extractIntent(
    transcript: String,
    session: VoiceSessionContextMemory
  ): VoiceIntentEnvelope {
    lastUsedMillis = System.currentTimeMillis()
    return ArabicVoiceNluParser.parse(transcript, session)
  }

  suspend fun answerNaturalQuestionOffline(
    question: String,
    isArabic: Boolean = true
  ): String = withContext(Dispatchers.IO) {
    lastUsedMillis = System.currentTimeMillis()
    val norm = ArabicVoiceNormalizer.normalizeArabic(question)

    return@withContext when {
      containsAny(norm, "السلام عليكم") ->
        if (isArabic) "وعليكم السلام ورحمة الله وبركاته! أنا مساعدك الصوتي المحلي، كيف أخدمك اليوم؟"
        else "Wa alaykum as-salam! How can I help you offline today?"

      containsAny(norm, "مرحبا", "اهلا", "صباح الخير", "مساء الخير") ->
        if (isArabic) "أهلاً بك في MAMO ISLAM! يمكنك أن تطلب مني فتح أي سورة أو البحث في القرآن والأحاديث أو معرفة مواقيت الصلاة."
        else "Welcome to MAMO ISLAM!"

      containsAny(norm, "شكرا", "جزاك الله") ->
        if (isArabic) "وإياكم، بارك الله فيكم وجعلنا وإياكم من أهل القرآن."
        else "You are welcome."

      containsAny(norm, "اركان الاسلام") ->
        "أركان الإسلام خمسة: شهادة أن لا إله إلا الله وأن محمداً رسول الله، وإقام الصلاة، وإيتاء الزكاة، وصوم رمضان، وحج البيت لمن استطاع إليه سبيلاً."

      containsAny(norm, "اركان الايمان") ->
        "أركان الإيمان ستة: الإيمان بالله، وملائكته، وكتبه، ورسله، واليوم الآخر، وبالقدر خيره وشره."

      containsAny(norm, "عدد سور القران", "كم سوره") ->
        "عدد سور القرآن الكريم ١١٤ سورة، وعدد آياته ٦٢٣٦ آية في مصحف المدينة المنورة على ٦٠٤ صفحات."

      containsAny(norm, "عدد اجزاء القران", "كم جزء") ->
        "ينقسم القرآن الكريم إلى ٣٠ جزءاً و٦٠ حزباً."

      containsAny(norm, "ايه الكرسي") -> {
        val kursi = db.quranCacheDao().getAyahsForSurah(2).firstOrNull { it.numberInSurah == 255 }
        val preview = kursi?.textUthmani?.take(140) ?: "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ"
        "آية الكرسي هي الآية ٢٥٥ من سورة البقرة، وهي أعظم آية في كتاب الله: «$preview...». من قرأها دبر كل صلاة لم يمنعه من دخول الجنة إلا أن يموت."
      }

      containsAny(norm, "الاذكار", "اذكار الصباح") -> {
        val sample = AuthenticSeedData.adhkarEntries.firstOrNull { it.categoryId == "morning" }
        "من أذكار الصباح الصحيحة: ${sample?.textAr?.take(120) ?: "أصبحنا وأصبح الملك لله والحمد لله"}. يمكنك قول «أذكار الصباح» لفتحها كاملة."
      }

      containsAny(norm, "اسماء الله") -> {
        val firstFive = AuthenticSeedData.namesOfAllah.take(5).joinToString("، ") { "${it.nameAr} (${it.meaningAr})" }
        "لله تسعة وتسعون اسماً من أحصاها دخل الجنة، منها: $firstFive. قل «أسماء الله الحسنى» لعرضها جميعاً."
      }

      else -> {
        // Search local offline Quran & Hadith databases to give a real grounded offline answer
        val cleanTerms = norm.split(" ").filter { it.length >= 3 && it !in stopWords }.take(2)
        val mainTerm = cleanTerms.firstOrNull().orEmpty()
        if (mainTerm.isNotBlank()) {
          val ayahHits = db.quranCacheDao().searchAyahs(mainTerm, mainTerm).take(2)
          if (ayahHits.isNotEmpty()) {
            val first = ayahHits.first()
            return@withContext "وجدت في المصحف المحلي عن «$mainTerm» قوله تعالى (سورة ${first.surahNumber} آية ${first.numberInSurah}): ${first.textUthmani.take(150)}"
          }
          val hadithHits = db.hadithCacheDao().searchHadiths("bukhari", mainTerm).take(1)
          if (hadithHits.isNotEmpty()) {
            val h = hadithHits.first()
            return@withContext "وجدت في صحيح البخاري المحلي (${h.referenceAr}): ${h.textAr.take(160)}"
          }
        }
        "أعمل الآن محلياً دون إنترنت. يمكنك أن تطلب مني فتح سورة أو صفحة من المصحف، البحث عن آية أو حديث، تشغيل تلاوة، معرفة مواقيت الصلاة، أو استخدام العدادة الإلكترونية."
      }
    }
  }

  private fun containsAny(norm: String, vararg terms: String): Boolean =
    terms.any { norm.contains(ArabicVoiceNormalizer.normalizeArabic(it)) }

  private val stopWords = setOf(
    "ما", "هو", "هي", "من", "في", "على", "عن", "الي", "هل", "كيف", "لماذا", "اذكر", "حدثني", "لي"
  )
}
