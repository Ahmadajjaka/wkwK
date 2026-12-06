package com.example.data.local

import android.content.Context
import com.example.data.model.AyahItem
import com.example.data.model.QuranProvenance
import com.example.data.model.SurahSummary
import com.example.util.QuranIntegrityException
import com.example.util.QuranIntegrityValidator
import org.json.JSONObject

data class VerifiedQuranCorpus(
  val provenance: QuranProvenance,
  val surahs: List<SurahSummary>,
  val ayahs: List<AyahItem>
)

/**
 * Loads the bundled Tanzil / King Fahd Complex Uthmani Hafs Mushaf asset,
 * validates its SHA-256 checksum and full 114-Surah / 6236-Ayah structural integrity,
 * and fails closed if tampering or corruption is detected.
 */
object QuranAssetLoader {

  private const val ASSET_FILE_NAME = "quran_uthmani_hafs.json"

  @Volatile
  private var cachedCorpus: VerifiedQuranCorpus? = null

  fun loadAndVerify(context: Context): VerifiedQuranCorpus {
    cachedCorpus?.let { return it }
    synchronized(this) {
      cachedCorpus?.let { return it }
      val rawBytes = context.assets.open(ASSET_FILE_NAME).use { it.readBytes() }
      val parsed = parseAndVerifyBytes(rawBytes)
      cachedCorpus = parsed
      return parsed
    }
  }

  fun parseAndVerifyBytes(rawBytes: ByteArray): VerifiedQuranCorpus {
    val actualSha256 = QuranIntegrityValidator.sha256Hex(rawBytes)
    if (!actualSha256.equals(QuranIntegrityValidator.EXPECTED_ASSET_SHA256, ignoreCase = true)) {
      throw QuranIntegrityException(
        "فشل التحقق التشفيري من سلامة نص المصحف الشريف (SHA-256 mismatch)."
      )
    }

    val root = JSONObject(rawBytes.toString(Charsets.UTF_8))
    val source = root.optString("source", "Tanzil / King Fahd Complex")
    val version = root.optString("version", "1.0-uthmani-hafs")
    val riwayah = root.optString("riwayah", "حفص عن عاصم")

    val surahsArr = root.getJSONArray("surahs")
    val surahs = ArrayList<SurahSummary>(surahsArr.length())
    val ayahs = ArrayList<AyahItem>(QuranIntegrityValidator.EXPECTED_AYAH_COUNT)

    for (i in 0 until surahsArr.length()) {
      val sObj = surahsArr.getJSONObject(i)
      val surahNum = sObj.getInt("n")
      val nameAr = sObj.getString("na")
      val nameEn = sObj.getString("ne")
      val revType = sObj.getString("rt")
      val revAr = if (revType.equals("Meccan", ignoreCase = true)) "مكية" else "مدنية"
      val ayArr = sObj.getJSONArray("ay")

      var firstPage = 1
      var firstJuz = 1

      for (j in 0 until ayArr.length()) {
        val aObj = ayArr.getJSONObject(j)
        val page = aObj.getInt("p")
        val juz = aObj.getInt("j")
        if (j == 0) {
          firstPage = page
          firstJuz = juz
        }
        ayahs.add(
          AyahItem(
            surahNumber = surahNum,
            numberInSurah = aObj.getInt("ns"),
            globalNumber = aObj.getInt("n"),
            textUthmani = aObj.getString("t"),
            tafsirText = "",
            juz = juz,
            page = page,
            hizbQuarter = aObj.optInt("h", 1),
            ruku = aObj.optInt("r", 1),
            sajdaType = aObj.optInt("s", 0)
          )
        )
      }

      surahs.add(
        SurahSummary(
          number = surahNum,
          nameAr = nameAr,
          nameEn = nameEn,
          revelationTypeAr = revAr,
          ayahCount = ayArr.length(),
          startPage = firstPage,
          startJuz = firstJuz
        )
      )
    }

    val report = QuranIntegrityValidator.verifyCorpus(surahs, ayahs)
    if (!report.isValid) {
      throw QuranIntegrityException(
        "فشل التحقق البنيوي من سلامة القرآن الكريم: ${report.failureReason}"
      )
    }

    return VerifiedQuranCorpus(
      provenance = QuranProvenance(
        source = source,
        version = version,
        riwayah = riwayah,
        sha256Prefix = actualSha256.take(12),
        surahCount = report.surahCount,
        ayahCount = report.ayahCount,
        isVerified = true
      ),
      surahs = surahs,
      ayahs = ayahs
    )
  }
}
