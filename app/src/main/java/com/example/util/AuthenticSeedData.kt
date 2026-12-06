package com.example.util

import com.example.data.model.DhikrEntry
import com.example.data.model.HadithDisplayItem

data class AdhkarCategoryInfo(
  val id: String,
  val titleAr: String,
  val titleEn: String,
  val subtitleAr: String
)

data class NameOfAllah(
  val number: Int,
  val nameAr: String,
  val meaningAr: String
)

data class CuratedIslamicEntry(
  val id: String,
  val section: String,
  val titleAr: String,
  val bodyAr: String,
  val sourceRef: String
)

object AuthenticSeedData {

  val adhkarCategories = listOf(
    AdhkarCategoryInfo("morning", "أذكار الصباح", "Morning Adhkar", "من طلوع الفجر إلى الضحى"),
    AdhkarCategoryInfo("evening", "أذكار المساء", "Evening Adhkar", "من العصر إلى غروب الشمس"),
    AdhkarCategoryInfo("after_prayer", "أذكار بعد الصلاة", "Post-Prayer Adhkar", "الأذكار الثابتة بعد السلام"),
    AdhkarCategoryInfo("sleep", "أذكار النوم", "Sleep Adhkar", "الأذكار المأثورة عند النوم")
  )

  val adhkarEntries = listOf(
    DhikrEntry(
      id = "m_1",
      categoryId = "morning",
      textAr = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَنْ ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ.",
      sourceAr = "سورة البقرة: 255 • رواه النسائي وصححه الألباني",
      targetCount = 1,
      benefitAr = "من قالها حين يصبح أُجير من الجن حتى يمسي"
    ),
    DhikrEntry(
      id = "m_2",
      categoryId = "morning",
      textAr = "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُنْ لَهُ كُفُوًا أَحَدٌ.",
      sourceAr = "سورة الإخلاص • رواه أبو داود والترمذي",
      targetCount = 3,
      benefitAr = "مع المعوذتين ثلاثاً تكفيك من كل شيء"
    ),
    DhikrEntry(
      id = "m_3",
      categoryId = "morning",
      textAr = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
      sourceAr = "صحيح مسلم (2723)",
      targetCount = 1
    ),
    DhikrEntry(
      id = "m_4",
      categoryId = "morning",
      textAr = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَٰهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ.",
      sourceAr = "صحيح البخاري (6306) • سيد الاستغفار",
      targetCount = 1
    ),
    DhikrEntry(
      id = "m_5",
      categoryId = "morning",
      textAr = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ.",
      sourceAr = "صحيح مسلم (2692)",
      targetCount = 100
    ),
    DhikrEntry(
      id = "e_1",
      categoryId = "evening",
      textAr = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
      sourceAr = "صحيح مسلم (2723)",
      targetCount = 1
    ),
    DhikrEntry(
      id = "e_2",
      categoryId = "evening",
      textAr = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.",
      sourceAr = "سنن أبي داود (5088) والترمذي (3388)",
      targetCount = 3
    ),
    DhikrEntry(
      id = "e_3",
      categoryId = "evening",
      textAr = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ.",
      sourceAr = "صحيح مسلم (2709)",
      targetCount = 3
    ),
    DhikrEntry(
      id = "p_1",
      categoryId = "after_prayer",
      textAr = "أَسْتَغْفِرُ اللَّهَ (ثلاثاً) اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ.",
      sourceAr = "صحيح مسلم (591)",
      targetCount = 1
    ),
    DhikrEntry(
      id = "p_2",
      categoryId = "after_prayer",
      textAr = "سُبْحَانَ اللَّهِ (33)، وَالْحَمْدُ لِلَّهِ (33)، وَاللَّهُ أَكْبَرُ (33)، ثُمَّ لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ...",
      sourceAr = "صحيح مسلم (597)",
      targetCount = 33
    ),
    DhikrEntry(
      id = "s_1",
      categoryId = "sleep",
      textAr = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا.",
      sourceAr = "صحيح البخاري (6324)",
      targetCount = 1
    ),
    DhikrEntry(
      id = "s_2",
      categoryId = "sleep",
      textAr = "سُبْحَانَ اللَّهِ (33) وَالْحَمْدُ لِلَّهِ (33) وَاللَّهُ أَكْبَرُ (34).",
      sourceAr = "صحيح البخاري (3113) ومسلم (2727)",
      targetCount = 34
    )
  )

  val namesOfAllah: List<NameOfAllah>
    get() = IslamicNamesData.all99NamesOfAllah

  val curatedIslamicContent: List<CuratedIslamicEntry> by lazy {
    val prophetEntries = ProphetsStoriesData.prophets.map { story ->
      CuratedIslamicEntry(
        id = story.id,
        section = "prophets",
        titleAr = story.titleAr,
        bodyAr = "${story.summaryAr}\n\n${story.fullStoryAr}\n\nالدروس المستفادة: ${story.lessonsAr}",
        sourceRef = story.sourceRef
      )
    }
    val seerahEntries = SeerahAndRuqyahData.seerahChapters.map { story ->
      CuratedIslamicEntry(
        id = story.id,
        section = "seerah",
        titleAr = story.titleAr,
        bodyAr = "${story.summaryAr}\n\n${story.fullStoryAr}\n\nالعِبر المستفادة: ${story.lessonsAr}",
        sourceRef = story.sourceRef
      )
    }
    val ruqyahEntries = SeerahAndRuqyahData.ruqyahEntries.map { entry ->
      CuratedIslamicEntry(
        id = entry.id,
        section = "ruqyah",
        titleAr = entry.titleAr,
        bodyAr = "${entry.textAr}\n\nالتوجيه: ${entry.guidanceAr}",
        sourceRef = entry.sourceRef
      )
    }
    prophetEntries + seerahEntries + ruqyahEntries + SeerahAndRuqyahData.ramadanDetailedEntries
  }

  val offlineHadithsByCollection: Map<String, List<HadithDisplayItem>> = mapOf(
    "bukhari" to listOf(
      HadithDisplayItem(
        collectionId = "bukhari",
        hadithNumber = 1,
        textAr = "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى، فَمَنْ كَانَتْ هِجْرَتُهُ إِلَى دُنْيَا يُصِيبُهَا، أَوْ إِلَى امْرَأَةٍ يَنْكِحُهَا، فَهِجْرَتُهُ إِلَى مَا هَاجَرَ إِلَيْهِ.",
        gradeAr = "صحيح (متفق عليه • محفوظ للعمل دون إنترنت)",
        referenceAr = "صحيح البخاري • كتاب بدء الوحي (رقم 1)"
      ),
      HadithDisplayItem(
        collectionId = "bukhari",
        hadithNumber = 8,
        textAr = "بُنِيَ الإِسْلاَمُ عَلَى خَمْسٍ: شَهَادَةِ أَنْ لاَ إِلَهَ إِلَّا اللَّهُ وَأَنَّ مُحَمَّدًا رَسُولُ اللَّهِ، وَإِقَامِ الصَّلاَةِ، وَإِيتَاءِ الزَّكَاةِ، وَالحَجِّ، وَصَوْمِ رَمَضَانَ.",
        gradeAr = "صحيح (متفق عليه • محفوظ للعمل دون إنترنت)",
        referenceAr = "صحيح البخاري • كتاب الإيمان (رقم 8)"
      ),
      HadithDisplayItem(
        collectionId = "bukhari",
        hadithNumber = 13,
        textAr = "لاَ يُؤْمِنُ أَحَدُكُمْ، حَتَّى يُحِبَّ لأَخِيهِ مَا يُحِبُّ لِنَفْسِهِ.",
        gradeAr = "صحيح (متفق عليه • محفوظ للعمل دون إنترنت)",
        referenceAr = "صحيح البخاري • كتاب الإيمان (رقم 13)"
      ),
      HadithDisplayItem(
        collectionId = "bukhari",
        hadithNumber = 5027,
        textAr = "خَيْرُكُمْ مَنْ تَعَلَّمَ القُرْآنَ وَعَلَّمَهُ.",
        gradeAr = "صحيح (محفوظ للعمل دون إنترنت)",
        referenceAr = "صحيح البخاري • كتاب فضائل القرآن (رقم 5027)"
      ),
      HadithDisplayItem(
        collectionId = "bukhari",
        hadithNumber = 6412,
        textAr = "كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي المِيزَانِ، حَبِيبَتَانِ إِلَى الرَّحْمَنِ: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ العَظِيمِ.",
        gradeAr = "صحيح (متفق عليه • محفوظ للعمل دون إنترنت)",
        referenceAr = "صحيح البخاري • كتاب الدعوات / الرقاق (رقم 6406 / 7563)"
      )
    ),
    "muslim" to listOf(
      HadithDisplayItem(
        collectionId = "muslim",
        hadithNumber = 55,
        textAr = "الدِّينُ النَّصِيحَةُ. قُلْنَا: لِمَنْ؟ قَالَ: لِلَّهِ وَلِكِتَابِهِ وَلِرَسُولِهِ وَلِأَئِمَّةِ الْمُسْلِمِينَ وَعَامَّتِهِمْ.",
        gradeAr = "صحيح (محفوظ للعمل دون إنترنت)",
        referenceAr = "صحيح مسلم • كتاب الإيمان (رقم 55)"
      ),
      HadithDisplayItem(
        collectionId = "muslim",
        hadithNumber = 223,
        textAr = "الطُّهُورُ شَطْرُ الإِيمَانِ، وَالْحَمْدُ لِلَّهِ تَمْلَأُ الْمِيزَانَ، وَسُبْحَانَ اللَّهِ وَالْحَمْدُ لِلَّهِ تَمْلَآنِ مَا بَيْنَ السَّمَاوَاتِ وَالأَرْضِ، وَالصَّلَاةُ نُورٌ، وَالصَّدَقَةُ بُرْهَانٌ، وَالصَّبْرُ ضِيَاءٌ، وَالْقُرْآنُ حُجَّةٌ لَكَ أَوْ عَلَيْكَ.",
        gradeAr = "صحيح (محفوظ للعمل دون إنترنت)",
        referenceAr = "صحيح مسلم • كتاب الطهارة (رقم 223)"
      ),
      HadithDisplayItem(
        collectionId = "muslim",
        hadithNumber = 2564,
        textAr = "إِنَّ اللَّهَ لاَ يَنْظُرُ إِلَى صُوَرِكُمْ وَأَمْوَالِكُمْ، وَلَكِنْ يَنْظُرُ إِلَى قُلُوبِكُمْ وَأَعْمَالِكُمْ.",
        gradeAr = "صحيح (محفوظ للعمل دون إنترنت)",
        referenceAr = "صحيح مسلم • كتاب البر والصلة والآداب (رقم 2564)"
      ),
      HadithDisplayItem(
        collectionId = "muslim",
        hadithNumber = 2699,
        textAr = "مَنْ نَفَّسَ عَنْ مُؤْمِنٍ كُرْبَةً مِنْ كُرَبِ الدُّنْيَا، نَفَّسَ اللَّهُ عَنْهُ كُرْبَةً مِنْ كُرَبِ يَوْمِ الْقِيَامَةِ، وَمَنْ يَسَّرَ عَلَى مُعْسِرٍ، يَسَّرَ اللَّهُ عَلَيْهِ فِي الدُّنْيَا وَالآخِرَةِ... وَاللَّهُ فِي عَوْنِ الْعَبْدِ مَا كَانَ الْعَبْدُ فِي عَوْنِ أَخِيهِ.",
        gradeAr = "صحيح (محفوظ للعمل دون إنترنت)",
        referenceAr = "صحيح مسلم • كتاب الذكر والدعاء (رقم 2699)"
      )
    ),
    "abudawud" to listOf(
      HadithDisplayItem(
        collectionId = "abudawud",
        hadithNumber = 4941,
        textAr = "الرَّاحِمُونَ يَرْحَمُهُمُ الرَّحْمَنُ، ارْحَمُوا مَنْ فِي الأَرْضِ يَرْحَمْكُمْ مَنْ فِي السَّمَاءِ.",
        gradeAr = "صحيح (محفوظ للعمل دون إنترنت)",
        referenceAr = "سنن أبي داود • كتاب الأدب (رقم 4941)"
      ),
      HadithDisplayItem(
        collectionId = "abudawud",
        hadithNumber = 4681,
        textAr = "مَنْ أَحَبَّ لِلَّهِ، وَأَبْغَضَ لِلَّهِ، وَأَعْطَى لِلَّهِ، وَمَنَعَ لِلَّهِ، فَقَدِ اسْتَكْمَلَ الإِيمَانَ.",
        gradeAr = "صحيح (محفوظ للعمل دون إنترنت)",
        referenceAr = "سنن أبي داود • كتاب السنة (رقم 4681)"
      ),
      HadithDisplayItem(
        collectionId = "abudawud",
        hadithNumber = 5088,
        textAr = "مَا مِنْ عَبْدٍ يَقُولُ فِي صَبَاحِ كُلِّ يَوْمٍ وَمَسَاءِ كُلِّ لَيْلَةٍ: بِسْمِ اللَّهِ الَّذِي لاَ يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الأَرْضِ وَلاَ فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ ثَلاَثَ مَرَّاتٍ فَيَضُرُّهُ شَيْءٌ.",
        gradeAr = "صحيح (محفوظ للعمل دون إنترنت)",
        referenceAr = "سنن أبي داود • كتاب الأدب (رقم 5088)"
      )
    ),
    "tirmidhi" to listOf(
      HadithDisplayItem(
        collectionId = "tirmidhi",
        hadithNumber = 1987,
        textAr = "اتَّقِ اللَّهَ حَيْثُمَا كُنْتَ، وَأَتْبِعِ السَّيِّئَةَ الْحَسَنَةَ تَمْحُهَا، وَخَالِقِ النَّاسَ بِخُلُقٍ حَسَنٍ.",
        gradeAr = "حسن صحيح (محفوظ للعمل دون إنترنت)",
        referenceAr = "جامع الترمذي • كتاب البر والصلة (رقم 1987)"
      ),
      HadithDisplayItem(
        collectionId = "tirmidhi",
        hadithNumber = 2317,
        textAr = "مِنْ حُسْنِ إِسْلَامِ الْمَرْءِ تَرْكُهُ مَا لَا يَعْنِيهِ.",
        gradeAr = "صحيح (محفوظ للعمل دون إنترنت)",
        referenceAr = "جامع الترمذي • كتاب الزهد (رقم 2317)"
      ),
      HadithDisplayItem(
        collectionId = "tirmidhi",
        hadithNumber = 2516,
        textAr = "يَا غُلَامُ إِنِّي أُعَلِّمُكَ كَلِمَاتٍ: احْفَظِ اللَّهَ يَحْفَظْكَ، احْفَظِ اللَّهَ تَجِدْهُ تُجَاهَكَ، إِذَا سَأَلْتَ فَاسْأَلِ اللَّهَ، وَإِذَا اسْتَعَنْتَ فَاسْتَعِنْ بِاللَّهِ.",
        gradeAr = "حسن صحيح (محفوظ للعمل دون إنترنت)",
        referenceAr = "جامع الترمذي • كتاب صفة القيامة والرقائق (رقم 2516)"
      )
    ),
    "nasai" to listOf(
      HadithDisplayItem(
        collectionId = "nasai",
        hadithNumber = 4996,
        textAr = "الْمُسْلِمُ مَنْ سَلِمَ الْمُسْلِمُونَ مِنْ لِسَانِهِ وَيَدِهِ، وَالْمُؤْمِنُ مَنْ أَمِنَهُ النَّاسُ عَلَى دِمَائِهِمْ وَأَمْوَالِهِمْ.",
        gradeAr = "صحيح (محفوظ للعمل دون إنترنت)",
        referenceAr = "سنن النسائي • كتاب الإيمان وشرائعه (رقم 4996)"
      ),
      HadithDisplayItem(
        collectionId = "nasai",
        hadithNumber = 1305,
        textAr = "أَسْأَلُكَ خَشْيَتَكَ فِي الْغَيْبِ وَالشَّهَادَةِ، وَأَسْأَلُكَ كَلِمَةَ الْحَقِّ فِي الرِّضَا وَالْغَضَبِ، وَأَسْأَلُكَ الْقَصْدَ فِي الْفَقْرِ وَالْغِنَى.",
        gradeAr = "صحيح (محفوظ للعمل دون إنترنت)",
        referenceAr = "سنن النسائي • كتاب السهو (رقم 1305)"
      )
    ),
    "ibnmajah" to listOf(
      HadithDisplayItem(
        collectionId = "ibnmajah",
        hadithNumber = 224,
        textAr = "طَلَبُ الْعِلْمِ فَرِيضَةٌ عَلَى كُلِّ مُسْلِمٍ.",
        gradeAr = "صحيح لغيره (محفوظ للعمل دون إنترنت)",
        referenceAr = "سنن ابن ماجه • المقدمة (رقم 224)"
      ),
      HadithDisplayItem(
        collectionId = "ibnmajah",
        hadithNumber = 4102,
        textAr = "ازْهَدْ فِي الدُّنْيَا يُحِبَّكَ اللَّهُ، وَازْهَدْ فِيمَا فِي أَيْدِي النَّاسِ يُحِبَّكَ النَّاسُ.",
        gradeAr = "حسن صحيح (محفوظ للعمل دون إنترنت)",
        referenceAr = "سنن ابن ماجه • كتاب الزهد (رقم 4102)"
      ),
      HadithDisplayItem(
        collectionId = "ibnmajah",
        hadithNumber = 4251,
        textAr = "كُلُّ بَنِي آدَمَ خَطَّاءٌ، وَخَيْرُ الْخَطَّائِينَ التَّوَّابُونَ.",
        gradeAr = "حسن (محفوظ للعمل دون إنترنت)",
        referenceAr = "سنن ابن ماجه • كتاب الزهد (رقم 4251)"
      )
    )
  )

  val offlineTafsirMuyassar: Map<String, String> = mapOf(
    "1:1" to "أبتدئ قراءة القرآن باسم الله مستعيناً به، (اللهِ) علم على الرب تبارك وتعالى المعبود بحق دون سواه، (الرَّحْمَـٰنِ) ذي الرحمة العامة التي وسعت جميع الخلق، (الرَّحِيمِ) بالمؤمنين.",
    "1:2" to "الثناء على الله بصفاته التي كلُّها أوصاف كمال، وبنعمه الظاهرة والباطنة، الدينية والدنيوية، وهو سبحانه رب العالمين أي مالكهم ومربيهم ومدبر أمورهم.",
    "1:3" to "(الرَّحْمَـٰنِ) الذي وسعت رحمته كل شيء، (الرَّحِيمِ) بعباده المؤمنين، وهما اسمان دالان على ثبوت صفة الرحمة لله تعالى كما يليق بجلاله.",
    "1:4" to "هو سبحانه وحده مالك يوم القيامة، وهو يوم الجزاء والحساب على الأعمال، وفي قراءة المسلم لهذه الآية تذكير باليوم الآخر ليستعد له بالعمل الصالح.",
    "1:5" to "إنا نخصك وحدك بالعبادة، ونستعين بك وحدك في جميع أمورنا؛ فالأمر كله بيدك لا يملك أحد منه مثقال ذرة.",
    "1:6" to "دُلَّنا وأرشدنا ووفقنا إلى الطريق المستقيم، وثبّتنا عليه حتى نلقاك، وهو الإسلام الذي يبلغ رضوانك وجنتك.",
    "1:7" to "طريق الذين أنعمت عليهم من النبيين والصديقين والشهداء والصالحين، غير طريق المغضوب عليهم الذين عرفوا الحق ولم يعملوا به، ولا طريق الضالين الذين حادوا عن الحق جهلاً.",
    "2:255" to "آية الكرسي وهي أعظم آية في القرآن: الله الذي لا معبود بحق سواه، الحيّ الكامل الحياة، القيوم القائم بنفسه والمقيم لغيره، لا تأخذه سِنة (نعاس) ولا نوم، له ملك السماوات والأرض، لا يشفع أحد عنده إلا بإذنه، علمه محيط بالماضي والحاضر والمستقبل، وسع كرسيه السماوات والأرض، ولا يثقله حفظهما، وهو العلي بذاته وصفاته، العظيم في ملكه وسلطانه.",
    "112:1" to "قل أيها الرسول: هو الله الواحد الأحد المتفرد بالربوبية والألوهية والأسماء والصفات، لا شريك له.",
    "112:2" to "الله الصمد الذي يُقصد في الحوائج والرغائب، الكامل في صفاته، الذي افتقرت إليه جميع المخلوقات.",
    "112:3" to "لم يلد أحداً وليس له ولد، ولم يُولد فلا أصل له ولا مثيل، سبحانه وتعالى عما يصفون.",
    "112:4" to "ولم يكن له مكافئاً ولا مماثلاً ولا مشابهاً أحدٌ من خلقه لا في أسمائه ولا في صفاته ولا في أفعاله.",
    "113:1" to "قل أيها الرسول: أعتصم وألتجئ برب الصبح الذي يفلق ظلمة الليل بضياء الصباح.",
    "114:1" to "قل أيها الرسول: أعتصم وأتحصن برب الناس القادر وحده على رد شر الوسواس."
  )
}
