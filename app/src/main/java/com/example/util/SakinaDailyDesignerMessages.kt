package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class SakinaDesignerMessage(
  val id: Int,
  val dateKey: String,
  val messageAr: String,
  val messageEn: String,
  val authorAr: String = "أحمد نوار المامو",
  val authorEn: String = "Ahmed Nawar Al-Mamo",
  val displayNumber: Int = id + 1,
  val totalMessages: Int = SakinaDailyDesignerMessages.TOTAL_MESSAGES,
  val categoryAr: String = "",
  val categoryEn: String = ""
)

/**
 * 10,000 distinct daily-rotating religious advice messages from designer Ahmed Nawar Al-Mamo
 * ("أحمد نوار المامو"). Uses a bijective coprime stride across 25 core Islamic themes ×
 * 20 motivational openings × 20 spiritual closings so consecutive days rotate across different
 * themes without repeating a single message for 10,000 consecutive days (~27.4 years).
 */
object SakinaDailyDesignerMessages {
  const val TOTAL_MESSAGES = 10_000
  private const val BIJECTIVE_STRIDE = 2_657L
  private const val BIJECTIVE_OFFSET = 1_021L

  private data class CoreCounsel(
    val categoryAr: String,
    val categoryEn: String,
    val bodyAr: String,
    val bodyEn: String
  )

  private val openings: List<Pair<String, String>> = listOf(
    "تذكّر في هذا اليوم المبارك:" to "Remember on this blessed day:",
    "نصيحة دينية لي ولك:" to "A sincere religious counsel for us today:",
    "من وصايا السكينة الإيمانية:" to "From the counsels of spiritual serenity:",
    "اجعل شعارك اليوم:" to "Make this your motto today:",
    "زادُ الروح في بداية يومك:" to "Nourishment for your soul as you begin:",
    "خطوة ثابتة نحو رضا الله:" to "A steady step toward Allah's pleasure:",
    "مفتاح البركة في ساعاتك:" to "The key to blessing throughout your hours:",
    "وقفة تأمّل وإصلاح قلب:" to "A moment of reflection to mend the heart:",
    "همسة إيمانية من القلب:" to "A heartfelt reminder of faith:",
    "نورٌ يضيء دربك اليوم:" to "A light to illuminate your path today:",
    "عهدٌ يوميّ مع نفسك:" to "A gentle daily covenant with yourself:",
    "بداية صالحة ليوم مطمئن:" to "A righteous start to a tranquil day:",
    "توجيهٌ يزكّي عملك ووقتك:" to "Guidance that purifies your deeds and time:",
    "سرّ الطمأنينة في زحام الحياة:" to "The secret of calm amidst life's rush:",
    "أثرٌ طيب ترفعه لآخرتك:" to "A lasting good deed sent ahead for eternity:",
    "تذكيرٌ يجدد إيمانك الآن:" to "A reminder to renew your faith right now:",
    "هديٌ مبارك يُصلح شأنك:" to "Blessed guidance that sets your affairs right:",
    "دعوة صادقة للعمل الصالح:" to "A sincere invitation to righteous action:",
    "رقّة قلب وسموّ روح:" to "Softness of heart and elevation of spirit:",
    "خير ما تبدأ به نهارك:" to "The finest way to begin your day:"
  )

  private val counsels: List<CoreCounsel> = listOf(
    CoreCounsel(
      "الصلاة على وقتها",
      "Prayer on Time",
      "حافظ على صلواتك الخمس في أول وقتها بخشوع وحضور قلب، فهي عمود الدين ومرساة الروح.",
      "Guard your five daily prayers at their earliest times with presence of heart, for prayer is the pillar of faith and anchor of the soul."
    ),
    CoreCounsel(
      "صلاة الفجر",
      "Fajr Prayer",
      "لا تفرّط في صلاة الفجر جماعة أو في وقتها، فركعتا الفجر خيرٌ من الدنيا وما فيها ومن صلاها فهو في ذمة الله.",
      "Never neglect Fajr prayer on time, for its two Sunnah rak'ahs are better than the world and whoever prays Fajr enters Allah's protection."
    ),
    CoreCounsel(
      "قيام الليل والوتر",
      "Night Prayer & Witr",
      "اجعل لنفسك ركعاتٍ في جوف الليل أو قبل النوم تُختم بالوتر، فإن سهام الدعاء في السحر لا تخطئ بإذن الله.",
      "Reserve quiet rak'ahs at night ending with Witr, for sincere supplications in the quiet hours never go unanswered by Allah's leave."
    ),
    CoreCounsel(
      "تدبّر القرآن الكريم",
      "Quran Reflection",
      "افتح مصحفك ولو لصفحة واحدة وتدبّر معاني آياته ببطء وخشوع، فإن كلام الله شفاء للصدور وهدى للحائرين.",
      "Open the Mushaf for even one mindful page today, for the words of Allah are healing for the chest and clarity for the perplexed."
    ),
    CoreCounsel(
      "أذكار الصباح والمساء",
      "Morning & Evening Adhkar",
      "تحصّن بأذكار الصباح والمساء كل يوم بقلب حاضر، فهي الحصن المنيع الذي يحفظك ويزرع السكينة في بيتك.",
      "Shield yourself daily with morning and evening remembrances with an attentive heart; they guard your day and bring peace to your home."
    ),
    CoreCounsel(
      "كثرة الاستغفار",
      "Frequent Istighfar",
      "أكثر من قول «أستغفر الله العظيم وأتوب إليه» في خلواتك وسيرك، فإن الاستغفار يفرّج الكرب ويجلب الرزق والانشراح.",
      "Repeat 'Astaghfirullah al-Azim' throughout your quiet moments and errands, for seeking forgiveness relieves distress and opens doors of grace."
    ),
    CoreCounsel(
      "الصلاة على النبي ﷺ",
      "Salawat on the Prophet",
      "أكثر من الصلاة والسلام على رسول الله ﷺ في يومك وليلتك، فإن من صلّى عليه صلاةً صلّى الله عليه بها عشراً.",
      "Send abundant peace and blessings upon the Messenger of Allah ﷺ today, for every single blessing brings tenfold mercy from Allah."
    ),
    CoreCounsel(
      "اليقين في الدعاء",
      "Sincere Supplication",
      "ارفع يديك بدعاء صادق وأنت موقن بالإجابة لا يملّ قلبك، فإن الله حييٌ كريم يستحيي أن يردّ يدي عبده صفراً.",
      "Raise your hands in sincere dua with firm certainty of an answer, for Allah is Generous and never turns away empty the hands of His servant."
    ),
    CoreCounsel(
      "برّ الوالدين",
      "Honoring Parents",
      "تفقّد والديك اليوم بكلمة حانية وابتسامة وخدمة صادقة أو دعاءٍ لهما، فبرّهما من أعظم أبواب التوفيق والجنة.",
      "Check on your parents today with gentle words, service, and heartfelt prayer for them, for honoring them is among the widest gates to Paradise."
    ),
    CoreCounsel(
      "صلة الرحم",
      "Family Ties",
      "بادر اليوم بالاتصال أو السؤال عن قريب غاب عنك لوجه الله، فمن أحبّ أن يُبسط له في رزقه ويُنسأ له في أثره فليصل رحمه.",
      "Reach out today to a relative solely for Allah's sake, for whoever wishes wider provision and blessed longevity should nurture family ties."
    ),
    CoreCounsel(
      "الصدقة الجارية والخفية",
      "Hidden Charity",
      "تصدّق اليوم بما تيسّر ولو بشيء قليل تُدخِل به سروراً على محتاج، فإن الصدقة تطفئ الخطيئة وتدفع البلاء وتنمو عند الله.",
      "Give even a modest charity today that brings relief to someone in need, for charity extinguishes sin, averts hardship, and multiplies with Allah."
    ),
    CoreCounsel(
      "حفظ اللسان وطيب القول",
      "Guarding the Tongue",
      "صُن لسانك عن الغيبة والجدال العقيم، ولا تنطق إلا بكلمة طيبة تجبر خاطراً أو تنفع سامعاً، فإن الكلمة الطيبة صدقة.",
      "Guard your tongue from backbiting and vain arguments, speaking only kind words that mend hearts or benefit listeners, for a kind word is charity."
    ),
    CoreCounsel(
      "الصبر وحسن الظن بالله",
      "Patience & Hope",
      "قابل تأخير الأماني بالصبر الجميل وحسن الظن بربك، واعلم أن تدبير الله لك أرحم وأحكم مما تتمنى لنفسك.",
      "Meet delayed hopes with gracious patience and good expectation of Allah, knowing His decree for you is wiser and more merciful than your plans."
    ),
    CoreCounsel(
      "التوكل على الله",
      "Reliance on Allah",
      "اعمل بالأسباب بإتقان ثم فوّض نتائجك كلها إلى الله بيقين، فمن توكل على الله كفاه همّه ويسّر له أموره.",
      "Take practical means diligently, then entrust every outcome entirely to Allah, for whoever relies upon Him finds sufficiency and ease."
    ),
    CoreCounsel(
      "شكر النعم",
      "Gratitude",
      "تأمّل نعم الله عليك في الصحة والأمن والبصر والأهل واحمده بقلبك ولسانك، فبالشكر تدوم النعم وتزداد البركات.",
      "Reflect on Allah's quiet gifts of health, safety, sight, and family and praise Him sincerely, for gratitude preserves blessings and multiplies them."
    ),
    CoreCounsel(
      "العفو والتسامح",
      "Forgiveness",
      "تجاوز عمّن أخطأ بحقك رجاء مغفرة الله لك، فما زاد الله عبداً بعفوٍ إلا عزّاً ورفعةً وطمأنينة في صدره.",
      "Pardon those who wronged you hoping for Allah's own pardon, for Allah only increases a forgiving servant in honor, elevation, and serenity."
    ),
    CoreCounsel(
      "إخلاص النية لله",
      "Purity of Intention",
      "جدّد نيتك في عملك ودراستك وخدمة أهلك واجعلها خالصة لوجه الله، لتتحول أعمالك العادية إلى عبادات مثقلة بالميزان.",
      "Renew your intention in daily work, study, and family care for Allah's sake alone, turning ordinary tasks into weighty acts of worship."
    ),
    CoreCounsel(
      "التواضع ولين الجانب",
      "Humility & Gentleness",
      "الزَم التواضع في مشيك وتعامل مع الصغير والكبير برفق ولين، فإن من تواضع لله رفعه الله وأحبّه الناس.",
      "Walk with humility and treat young and old with gentleness, for whoever humbles himself for Allah is elevated by Him and beloved by people."
    ),
    CoreCounsel(
      "الصدق والأمانة",
      "Honesty & Trust",
      "تحرَّ الصدق في وعودك وأدِّ الأمانات إلى أهلها كاملة غير منقوصة، فإن الصدق يهدي إلى البر والبر يهدي إلى الجنة.",
      "Be truthful in every promise and fulfill trusts completely, for truthfulness guides to righteousness and righteousness leads directly to Paradise."
    ),
    CoreCounsel(
      "إحياء السنن النبوية",
      "Living the Sunnah",
      "أحيِ اليوم سنّة نبوية يسيرة كالبدء باليمين وإفشاء السلام والسواك وذكر دخول المنزل، فاتباع النبي ﷺ سبب المحبة والمغفرة.",
      "Revive a gentle Prophetic Sunnah today such as greeting warmly with Salam and entering with remembrance, for following the Prophet ﷺ brings Allah's love."
    ),
    CoreCounsel(
      "قضاء حوائج الناس",
      "Serving Others",
      "كن عوناً لمن يحتاجك اليوم ولو بدلالة أو تفريج كربة أو جبر خاطر، فالله في عون العبد ما دام العبد في عون أخيه.",
      "Be a source of relief to someone today even through kind guidance or support, for Allah aids His servant so long as he aids his brother."
    ),
    CoreCounsel(
      "محاسبة النفس والتوبة",
      "Self-Reflection & Repentance",
      "خصّص دقائق قبل نومك لمحاسبة نفسك والتوبة الصادقة من كل تقصير، فإن التائب من الذنب كمن لا ذنب له.",
      "Spend a quiet few minutes before sleep taking account of yourself and repenting sincerely, for one who repents is like one without sin."
    ),
    CoreCounsel(
      "ذكر الله في كل حال",
      "Constant Dhikr",
      "رطّب لسانك بالتسبيح والتحميد والتهليل والتكبير في جميع أوقاتك، فأحبّ الكلام إلى الله الباقيات الصالحات.",
      "Keep your tongue moist with SubhanAllah, Alhamdulillah, La ilaha illa Allah, and Allahu Akbar, for these enduring praises purify every hour."
    ),
    CoreCounsel(
      "الإحسان والإتقان",
      "Excellence & Ihsan",
      "أتقن عملك وعبادتك كأنك ترى الله فإن لم تكن تراه فإنه يراك، فقد كتب الله الإحسان على كل شيء.",
      "Perform both your worship and your work with excellence as though you see Allah, for indeed He sees you and loves mastery in every deed."
    ),
    CoreCounsel(
      "سلامة الصدر",
      "Purity of Heart",
      "طهّر قلبك من الحسد والحقد وتمنَّ الخير للجميع كما تتمناه لنفسك، فصاحب القلب السليم أقرب الناس إلى راحة البال والجنة.",
      "Cleanse your heart from envy and resentment, wishing goodness for others as you wish for yourself, for a sound heart enjoys lasting peace."
    )
  )

  private val closings: List<Pair<String, String>> = listOf(
    "فبذلك تصفو الروح ويُبارَك في العمر والرزق." to
      "Through this, the soul grows clear and both lifespan and sustenance are blessed.",
    "واجعل ذلك عادةً يومية لا تتركها في يسرٍ ولا عسر." to
      "Make it a steady daily habit never abandoned in ease or hardship.",
    "واعلم أن القليل الدائم أحبّ الأعمال إلى الله تعالى." to
      "Remember that small, consistent deeds are the most beloved to Allah Almighty.",
    "فالسعادة الحقيقية تسكن القلوب المتصلة بخالقها." to
      "True happiness dwells only in hearts anchored to their Creator.",
    "وهكذا تنال معية الله وتوفيقه في أدق تفاصيل يومك." to
      "In this way you earn Allah's companionship and guidance in every detail of your day.",
    "فإن أثرها يمتد طمأنينةً في الدنيا ونوراً يوم القيامة." to
      "Its reward stretches as serenity in this life and radiant light on the Day of Judgment.",
    "وابدأ الآن ولا تؤجّل عمل الخير إلى الغد." to
      "Begin right now without postponing goodness until tomorrow.",
    "فكل لحظة تذكر فيها ربك تتحول إلى حياةٍ جديدة للقلب." to
      "Every moment you remember your Lord breathes fresh life into your heart.",
    "وتلك هي التجارة الرابحة التي لا تبور أبداً." to
      "That is the flourishing trade with Allah that never suffers loss.",
    "فيشرق صدرك بالرضا وتهدأ نفسك من كل قلق." to
      "Then your chest opens with contentment and every anxiety settles into calm.",
    "فما أُعطي عبدٌ خيراً أوسع من قلبٍ مطمئنٍ بذكر الله." to
      "No servant is granted a greater gift than a heart tranquil in Allah's remembrance.",
    "لتكن خطواتك اليوم شاهدةً لك بالخير والبركة." to
      "Let your footsteps today bear witness for you with goodness and grace.",
    "وتذكّر أن الله يرى سعيك الخفيّ ويجزيك عليه أضعافاً." to
      "Know that Allah sees your hidden striving and rewards it many times over.",
    "فبهذا تستقيم أحوالك وتنفتح لك أبواب التيسير." to
      "Through this your affairs align and unexpected doors of ease open before you.",
    "واطلب من الله الثبات والقبول في السرّ والعلانية." to
      "Ask Allah for steadfastness and acceptance in both private and public.",
    "فخير الناس أنفعهم للناس وأصدقهم إقبالاً على الله." to
      "The best of people are those most beneficial to others and most sincere toward Allah.",
    "فاجعل نهارك عامراً بالذكر وليلك شاهداً على القرب من الله." to
      "Fill your day with remembrance and let your night witness closeness to Allah.",
    "وسارع إليها بخفّة قلب قبل انشغال الأوقات." to
      "Hasten toward it with a light heart before distractions crowd the hours.",
    "فإن الله مع الذين اتقوا والذين هم محسنون." to
      "Truly Allah is with those who are mindful of Him and those who do good.",
    "دام قلبك عامراً بالإيمان والسكينة في كل حين." to
      "May your heart remain vibrant with faith and serenity at every hour."
  )

  fun currentDateKey(timeZoneId: String = "Asia/Riyadh"): String {
    val tz = runCatching { MamoTimeZoneHelper.resolveTimeZone(timeZoneId) }
      .getOrElse { TimeZone.getDefault() }
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
    return fmt.format(Date())
  }

  /**
   * Returns a specific religious advice entry by raw index [0 until TOTAL_MESSAGES].
   */
  fun forIndex(index: Int, dateKey: String = currentDateKey()): SakinaDesignerMessage {
    val safeIndex = ((index % TOTAL_MESSAGES) + TOTAL_MESSAGES) % TOTAL_MESSAGES
    val openingIdx = safeIndex % openings.size
    val counselIdx = (safeIndex / openings.size) % counsels.size
    val closingIdx = (safeIndex / (openings.size * counsels.size)) % closings.size

    val (openAr, openEn) = openings[openingIdx]
    val counsel = counsels[counselIdx]
    val (closeAr, closeEn) = closings[closingIdx]

    return SakinaDesignerMessage(
      id = safeIndex,
      dateKey = dateKey,
      messageAr = "$openAr ${counsel.bodyAr} $closeAr",
      messageEn = "$openEn ${counsel.bodyEn} $closeEn",
      displayNumber = safeIndex + 1,
      totalMessages = TOTAL_MESSAGES,
      categoryAr = counsel.categoryAr,
      categoryEn = counsel.categoryEn
    )
  }

  fun forDate(dateKey: String): SakinaDesignerMessage {
    val cleanDate = dateKey.trim().ifBlank { currentDateKey() }
    val epochDay = parseEpochDay(cleanDate)
    // Coprime bijective stride ensures 10,000 consecutive unique days without any repetition
    val mappedIndex = (((epochDay * BIJECTIVE_STRIDE) + BIJECTIVE_OFFSET) % TOTAL_MESSAGES + TOTAL_MESSAGES) % TOTAL_MESSAGES
    return forIndex(mappedIndex.toInt(), cleanDate)
  }

  private fun parseEpochDay(dateKey: String): Long {
    val parts = dateKey.split("-")
    if (parts.size == 3) {
      val y = parts[0].toIntOrNull()
      val m = parts[1].toIntOrNull()
      val d = parts[2].toIntOrNull()
      if (y != null && m != null && d != null) {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
          clear()
          set(y, (m - 1).coerceIn(0, 11), d.coerceIn(1, 31))
        }
        return cal.timeInMillis / 86_400_000L
      }
    }
    return dateKey.hashCode().toLong()
  }
}
