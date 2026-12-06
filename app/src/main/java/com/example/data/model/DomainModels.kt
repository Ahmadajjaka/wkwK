package com.example.data.model

enum class RecitationCategory(val labelAr: String, val labelEn: String) {
  ALL("الكل", "All"),
  MURATTAL("المصحف المرتل", "Murattal"),
  MUJAWWAD("المصحف المجود", "Mujawwad"),
  KHASHIAH("التلاوات الخاشعة", "Reverent"),
  RARE("التلاوات النادرة", "Rare"),
  HARAMAIN("تلاوات الحرمين", "Haramain"),
  TARAWEEH("تلاوات صلاة التراويح", "Taraweeh"),
  QIYAM("تلاوات صلاة القيام", "Qiyam"),
  SHORT_SURAHS("السور القصيرة", "Short Surahs"),
  FEATURED("تلاوات مختارة", "Featured")
}

enum class AudioQuality(val labelAr: String, val labelEn: String, val bitrateLabel: String) {
  HIGH("جودة عالية (128 kbps)", "High (128 kbps)", "128 kbps"),
  MEDIUM("جودة متوسطة (64 kbps)", "Medium (64 kbps)", "64 kbps"),
  DATA_SAVER("توفير البيانات (32 kbps)", "Data Saver (32 kbps)", "32 kbps")
}

enum class TafsirEdition(
  val labelAr: String,
  val labelEn: String,
  val cacheKey: String,
  val quranComId: Int?
) {
  MUYASSAR("التفسير الميسر", "Tafsir Al-Muyassar", "ar.muyassar", 16),
  IBN_KATHIR("تفسير ابن كثير", "Tafsir Ibn Kathir", "ar.ibnkathir", 14),
  SAADI("تفسير السعدي", "Tafsir Al-Sa'di", "ar.saadi", 91)
}

enum class TranslationLanguage(
  val label: String,
  val editionKey: String
) {
  EN("English • Saheeh International", "en.sahih"),
  FR("Français • Hamidullah", "fr.hamidullah"),
  TR("Türkçe • Diyanet İşleri", "tr.diyanet"),
  UR("اردو • جالندھری", "ur.jalandhry"),
  ID("Bahasa Indonesia • Kemenag", "id.indonesian")
}

enum class AdhanSoundOption(
  val id: String,
  val labelAr: String,
  val labelEn: String,
  val fallbackAudioUrls: List<String>
) {
  MAKKAH(
    id = "makkah",
    labelAr = "أذان الحرم المكي",
    labelEn = "Makkah Grand Mosque Adhan",
    fallbackAudioUrls = listOf(
      "https://cdn.aladhan.com/audio/adhans/a1.mp3",
      "https://cdn.aladhan.com/audio/adhans/a9.mp3",
      "https://www.islamcan.com/audio/adhan/azan1.mp3"
    )
  ),
  MADINAH(
    id = "madinah",
    labelAr = "أذان المسجد النبوي",
    labelEn = "Madinah Prophet's Mosque Adhan",
    fallbackAudioUrls = listOf(
      "https://cdn.aladhan.com/audio/adhans/a2.mp3",
      "https://cdn.aladhan.com/audio/adhans/a4.mp3",
      "https://www.islamcan.com/audio/adhan/azan2.mp3"
    )
  ),
  ALAFASY(
    id = "alafasy",
    labelAr = "أذان الشيخ مشاري العفاسي",
    labelEn = "Mishary Alafasy Adhan",
    fallbackAudioUrls = listOf(
      "https://cdn.aladhan.com/audio/adhans/a9.mp3",
      "https://cdn.aladhan.com/audio/adhans/a11-mansour-al-zahrani.mp3"
    )
  ),
  ABDUL_BASIT(
    id = "abdul_basit",
    labelAr = "أذان الشيخ عبد الباسط عبد الصمد",
    labelEn = "Abdul Basit Abdul Samad Adhan",
    fallbackAudioUrls = listOf(
      "https://cdn.aladhan.com/audio/adhans/a4.mp3",
      "https://archive.org/download/azan-abdul-basit/Azan%20Abdul%20Basit.mp3",
      "https://cdn.aladhan.com/audio/adhans/a1.mp3"
    )
  ),
  SYSTEM_GENTLE(
    id = "system_gentle",
    labelAr = "نغمة تنبيه محلية (دون إنترنت)",
    labelEn = "Local Offline Alert Tone",
    fallbackAudioUrls = emptyList()
  );

  val remoteAudioUrl: String?
    get() = fallbackAudioUrls.firstOrNull()

  companion object {
    fun fromId(id: String): AdhanSoundOption =
      entries.firstOrNull { it.id == id } ?: MAKKAH
  }
}

data class QuranProvenance(
  val source: String = "Tanzil / King Fahd Complex (alquran.cloud quran-uthmani)",
  val version: String = "1.0-uthmani-hafs",
  val riwayah: String = "حفص عن عاصم - مصحف المدينة المنورة",
  val sha256Prefix: String = "",
  val surahCount: Int = 114,
  val ayahCount: Int = 6236,
  val isVerified: Boolean = false
)

data class SurahSummary(
  val number: Int,
  val nameAr: String,
  val nameEn: String,
  val revelationTypeAr: String,
  val ayahCount: Int,
  val startPage: Int = 1,
  val startJuz: Int = 1
)

data class AyahItem(
  val surahNumber: Int,
  val numberInSurah: Int,
  val globalNumber: Int,
  val textUthmani: String,
  val tafsirText: String = "",
  val juz: Int = 1,
  val page: Int = 1,
  val hizbQuarter: Int = 1,
  val ruku: Int = 1,
  val sajdaType: Int = 0 // 0 = none, 1 = recommended, 2 = obligatory
)

data class JuzIndexEntry(
  val juzNumber: Int,
  val titleAr: String,
  val startSurah: Int,
  val startSurahNameAr: String,
  val startAyah: Int,
  val startPage: Int
)

data class HizbIndexEntry(
  val hizbNumber: Int,
  val juzNumber: Int,
  val startSurah: Int,
  val startSurahNameAr: String,
  val startAyah: Int,
  val startPage: Int
)

data class VerseTiming(
  val verseKey: String,
  val surahNumber: Int,
  val ayahNumber: Int,
  val startMs: Long,
  val endMs: Long
)

data class ReciterProfile(
  val id: String,
  val nameAr: String,
  val nameEn: String,
  val riwayah: String,
  val category: RecitationCategory,
  val serverBaseUrl: String,
  val availableSurahs: Set<Int>,
  val quranComReciterId: Int? = null,
  val imageUrl: String? = null,
  val sourceLabel: String = "MP3Quran.net",
  val isFromAdmin: Boolean = false,
  val everyAyahFolder: String? = null
)

enum class RecitationPortionScope(val labelAr: String, val labelEn: String) {
  SINGLE_AYAH("هذه الآية فقط", "This Ayah Only"),
  AYAH_RANGE("نطاق آيات محدد", "Custom Ayah Range"),
  CURRENT_PAGE("آيات هذه الصفحة فقط", "Current Page Only"),
  SELECTED_JUZ("الجزء المحدد فقط", "Selected Juz Only")
}

data class PortionBoundary(
  val surahNumber: Int,
  val startAyah: Int,
  val endAyah: Int,
  val startMs: Long = 0L,
  val endMs: Long = Long.MAX_VALUE,
  val titleAr: String = "",
  val repeatPortion: Boolean = false,
  val isPerAyahPlaylist: Boolean = false
)

data class AudioDownloadProgress(
  val reciterId: String,
  val surahNumber: Int,
  val surahNameAr: String,
  val bytesDownloaded: Long,
  val totalBytes: Long,
  val status: DownloadStatus,
  val localFilePath: String? = null,
  val errorMessage: String? = null
)

enum class DownloadStatus {
  NOT_DOWNLOADED,
  QUEUED,
  DOWNLOADING,
  PAUSED,
  COMPLETED,
  FAILED
}

data class PrayerTimesDay(
  val dateKey: String,
  val cityLabel: String,
  val fajr: String,
  val sunrise: String,
  val dhuhr: String,
  val asr: String,
  val maghrib: String,
  val isha: String,
  val hijriDateAr: String,
  val hijriDateEn: String,
  val methodName: String,
  val isOfflineCalculated: Boolean = false
)

data class DhikrEntry(
  val id: String,
  val categoryId: String,
  val textAr: String,
  val sourceAr: String,
  val targetCount: Int,
  val benefitAr: String = ""
)

data class HadithCollectionInfo(
  val id: String,
  val editionArabic: String,
  val titleAr: String,
  val titleEn: String,
  val compilerAr: String
)

data class HadithDisplayItem(
  val collectionId: String,
  val hadithNumber: Int,
  val textAr: String,
  val gradeAr: String,
  val referenceAr: String
)

data class LinkCheckResult(
  val url: String,
  val httpCode: Int,
  val contentLengthBytes: Long,
  val contentType: String?,
  val isReachable: Boolean,
  val error: String? = null
)
