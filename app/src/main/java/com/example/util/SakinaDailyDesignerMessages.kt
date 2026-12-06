package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class SakinaDesignerMessage(
  val id: Int,
  val dateKey: String,
  val messageAr: String,
  val messageEn: String,
  val authorAr: String = "أحمد نوار المامو",
  val authorEn: String = "Ahmed Nawar Al-Mamo"
)

/**
 * Daily-renewing messages from designer Ahmed Nawar Al-Mamo ("أحمد نوار المامو")
 * shown consistently on both the Daily Welcome Screen and the Home Screen card.
 */
object SakinaDailyDesignerMessages {
  private val pool = listOf(
    "إبدأ يومك بقلب مطمئن، وخطوة صغيرة نحو الخير؛ فكل نية صادقة بداية جميلة." to
      "Begin your day with a peaceful heart and a gentle step toward goodness; every sincere intention is a beautiful start.",
    "اجعل للقرآن نصيباً من صدر نهارك، فبركة اليوم تبدأ بآية تتلوها بتدبّر وسكينة." to
      "Give the Quran a place at the start of your day; true blessing begins with a verse reflected upon in calm.",
    "السكينة الحقيقية لا تأتي من زوال المشاغل، بل من طمأنينة قلبك بذكر الله في وسطها." to
      "True serenity comes not from the absence of duties, but from a heart anchored in remembrance of Allah.",
    "أحيِ سنّة صغيرة كل يوم، فالقليل الدائم أحبّ إلى الله وأبقى أثراً في الروح." to
      "Revive a gentle Prophetic Sunnah every day; small consistent deeds bring lasting light to the soul.",
    "كلمة طيبة وابتسامة صادقة قد تكونان سبب سعادة قلبٍ أثقلته هموم الحياة اليوم." to
      "A kind word and sincere smile may brighten a weary heart today more than you imagine.",
    "صلاتك على وقتها هي المرساة التي تعيد لروحك توازنها مهما تسارعت ساعات اليوم." to
      "Praying on time is the anchor that restores balance to your soul no matter how busy the day becomes.",
    "استغفر الله في خلواتك، فإن الاستغفار يفتح أبواب الرزق والسكينة من حيث لا تحتسب." to
      "Seek forgiveness in quiet moments; it opens doors of peace and provision you never expected.",
    "لا تستصغر دعاءً ترفعه بيقين، فربّ دعوة في جوف السكون تبدّل مجرى حياتك." to
      "Never underestimate a sincere prayer; one quiet supplication can transform an entire chapter of life.",
    "اجعل نيتك في عملك وتعلّمك خالصةً لله، تتحوّل ساعات تعبك إلى عبادةٍ وميزان حسنات." to
      "Purify your intention in daily work and learning, and ordinary effort becomes cherished worship.",
    "تذكّر أن مع كل عُسرٍ يُسرين؛ اصبر بجميل الظن بالله وواصل السعي بثبات." to
      "Remember that ease is promised alongside hardship; stay patient with hopeful trust in Allah.",
    "برّ والديك ولو برسالة شوقٍ أو دعاءٍ صادق يرفع عنهما التعب ويشرح صدرك." to
      "Honor your parents today with a caring message or sincere prayer that warms both their hearts and yours.",
    "أذكار الصباح والمساء حصنٌ حصين يقي قلبك القلق ويزرع في يومك طمأنينة لا تزول." to
      "Morning and evening remembrances guard your heart from anxiety and plant lasting tranquility in your day.",
    "سامح من أساء إليك رجاء عفو الله، فالعفو يورث القلب خفّةً وصفاءً لا يضاهيه انتصار." to
      "Forgive hoping for Allah's mercy; letting go leaves the heart lighter and purer than any argument.",
    "اقرأ سورةً أو صفحةً من المصحف بتأنٍّ، فحروف القرآن نورٌ يهديك في قراراتك كلها." to
      "Read even a single page of the Mushaf mindfully; Quranic light guides every choice ahead.",
    "اشكر الله على نِعَمٍ اعتدت وجودها كالعافية والأمان، فبالشكر تدوم النعم وتزداد." to
      "Thank Allah for quiet blessings you are used to—health, safety, family—for gratitude multiplies them.",
    "خصّص لحظاتٍ للسكينة بعيداً عن ضجيج الشاشات، واستمع لتلاوةٍ تردّدها الروح." to
      "Take a quiet pause away from screens today and listen to a recitation that softens the soul.",
    "أحسن الظن بالله في كل تأخير، فخيرة الله لك أجمل دائماً مما تخطّطه لنفسك." to
      "Trust Allah's timing in every delay; His wisdom always unfolds better than our own plans.",
    "تفقّد جيرانك أو صديقاً غاب عنك، فالسؤال عن الناس من أجمل ما يُصلح القلوب." to
      "Check in on a friend or neighbor today; genuine care mends hearts and builds loving community.",
    "اجعل صدقةً خفيّةً ولو بشربة ماء أو إماطة أذى، فخبيئة الخير تحفظك في الشدائد." to
      "Offer a hidden act of kindness—even small—for quiet charity shields the soul in hard times.",
    "حافظ على أذكار بعد الصلاة، فهي الدقائق التي تغسل القلب خمس مراتٍ كل يوم." to
      "Keep the brief remembrances after prayer; those calm minutes cleanse the heart five times a day.",
    "اطلب العلم النافع وأفِد غيرك بما تعلّمت، فالعلم يزكو بالبذل والنصح الصادق." to
      "Seek beneficial knowledge and share what you learn; wisdom grows whenever it serves others.",
    "نم على طهارةٍ وذكرٍ ومسامحة، ليستيقظ قلبك في الغد نقياً مستعداً ليومٍ مبارك." to
      "Sleep with a clean heart, remembrance, and forgiveness so tomorrow greets you refreshed and blessed."
  )

  fun currentDateKey(timeZoneId: String = "Asia/Riyadh"): String {
    val tz = runCatching { MamoTimeZoneHelper.resolveTimeZone(timeZoneId) }
      .getOrElse { TimeZone.getDefault() }
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
    return fmt.format(Date())
  }

  fun forDate(dateKey: String): SakinaDesignerMessage {
    val cleanDate = dateKey.trim().ifBlank { currentDateKey() }
    val parts = cleanDate.split("-")
    val dayHash = if (parts.size == 3) {
      val y = parts[0].toIntOrNull() ?: 2026
      val m = parts[1].toIntOrNull() ?: 1
      val d = parts[2].toIntOrNull() ?: 1
      ((y * 366) + (m * 31) + d)
    } else {
      cleanDate.hashCode()
    }
    val idx = ((dayHash % pool.size) + pool.size) % pool.size
    val (ar, en) = pool[idx]
    return SakinaDesignerMessage(
      id = idx,
      dateKey = cleanDate,
      messageAr = ar,
      messageEn = en
    )
  }
}
