package com.example.util

import com.example.data.model.AyahItem
import com.example.data.model.SurahSummary
import java.security.MessageDigest

class QuranIntegrityException(message: String) : IllegalStateException(message)

data class QuranIntegrityReport(
  val isValid: Boolean,
  val surahCount: Int,
  val ayahCount: Int,
  val sajdaCount: Int,
  val failureReason: String? = null
)

/**
 * Cryptographic & structural verifier for the Noble Quran (Hafs 'an Asim, Madinah Mushaf).
 * Guarantees fail-closed behavior: if any Surah or Ayah is missing, duplicated, reordered,
 * stripped of Arabic script, or tampered with, verification fails and no unverified text is shown.
 */
object QuranIntegrityValidator {

  const val EXPECTED_SURAH_COUNT = 114
  const val EXPECTED_AYAH_COUNT = 6236
  const val EXPECTED_PAGE_COUNT = 604
  const val EXPECTED_JUZ_COUNT = 30
  const val EXPECTED_SAJDA_COUNT = 15
  const val EXPECTED_ASSET_SHA256 = "f635109a17093a00834fc2ed6159dfac5b34dcf849fb6f322f6d61c65fe02cd4"

  private const val BASMALA_STANDARD = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
  private const val BASMALA_IDGHAM = "بِّسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"

  /**
   * Canonical ayah count per Surah (1..114) per Kufan / Madinah Mushaf count (sum = 6236).
   */
  val CANONICAL_AYAH_COUNTS = intArrayOf(
    7, 286, 200, 176, 120, 165, 206, 75, 129, 109,
    123, 111, 43, 52, 99, 128, 111, 110, 98, 135,
    112, 78, 118, 64, 77, 227, 93, 88, 69, 60,
    34, 30, 73, 54, 45, 83, 182, 88, 75, 85,
    54, 53, 89, 59, 37, 35, 38, 29, 18, 45,
    60, 49, 62, 55, 78, 96, 29, 22, 24, 13,
    14, 11, 11, 18, 12, 12, 30, 52, 52, 44,
    28, 28, 20, 56, 40, 31, 50, 40, 46, 42,
    29, 19, 36, 25, 22, 17, 19, 26, 30, 20,
    15, 21, 11, 8, 8, 19, 5, 8, 8, 11,
    11, 8, 3, 9, 5, 4, 7, 3, 6, 3,
    5, 4, 5, 6
  )

  fun sha256Hex(bytes: ByteArray): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
    return digest.joinToString("") { "%02x".format(it) }
  }

  fun verifyAssetSha256(bytes: ByteArray): Boolean =
    sha256Hex(bytes).equals(EXPECTED_ASSET_SHA256, ignoreCase = true)

  fun verifyCorpus(
    surahs: List<SurahSummary>,
    ayahs: List<AyahItem>
  ): QuranIntegrityReport {
    if (surahs.size != EXPECTED_SURAH_COUNT) {
      return QuranIntegrityReport(
        isValid = false,
        surahCount = surahs.size,
        ayahCount = ayahs.size,
        sajdaCount = 0,
        failureReason = "Surah count mismatch: expected 114, got ${surahs.size}"
      )
    }

    if (ayahs.size != EXPECTED_AYAH_COUNT) {
      return QuranIntegrityReport(
        isValid = false,
        surahCount = surahs.size,
        ayahCount = ayahs.size,
        sajdaCount = 0,
        failureReason = "Ayah count mismatch: expected 6236, got ${ayahs.size}"
      )
    }

    val grouped = ayahs.groupBy { it.surahNumber }
    var expectedGlobal = 1
    var sajdaCount = 0

    for (idx in 0 until EXPECTED_SURAH_COUNT) {
      val surahNumber = idx + 1
      val surah = surahs[idx]
      if (surah.number != surahNumber) {
        return QuranIntegrityReport(
          isValid = false,
          surahCount = surahs.size,
          ayahCount = ayahs.size,
          sajdaCount = sajdaCount,
          failureReason = "Surah order mismatch at index $idx: got ${surah.number}"
        )
      }
      val expectedCount = CANONICAL_AYAH_COUNTS[idx]
      if (surah.ayahCount != expectedCount) {
        return QuranIntegrityReport(
          isValid = false,
          surahCount = surahs.size,
          ayahCount = ayahs.size,
          sajdaCount = sajdaCount,
          failureReason = "Canonical ayah count mismatch for surah $surahNumber"
        )
      }

      val list = grouped[surahNumber].orEmpty()
      if (list.size != expectedCount) {
        return QuranIntegrityReport(
          isValid = false,
          surahCount = surahs.size,
          ayahCount = ayahs.size,
          sajdaCount = sajdaCount,
          failureReason = "Missing/extra ayahs in surah $surahNumber: expected $expectedCount, got ${list.size}"
        )
      }

      for (aIdx in list.indices) {
        val ayah = list[aIdx]
        val expectedInSurah = aIdx + 1
        if (ayah.numberInSurah != expectedInSurah) {
          return QuranIntegrityReport(
            isValid = false,
            surahCount = surahs.size,
            ayahCount = ayahs.size,
            sajdaCount = sajdaCount,
            failureReason = "Ayah numbering gap at $surahNumber:$expectedInSurah"
          )
        }
        if (ayah.globalNumber != expectedGlobal) {
          return QuranIntegrityReport(
            isValid = false,
            surahCount = surahs.size,
            ayahCount = ayahs.size,
            sajdaCount = sajdaCount,
            failureReason = "Global ayah numbering mismatch at $surahNumber:$expectedInSurah"
          )
        }
        expectedGlobal++

        val text = ayah.textUthmani
        if (text.isBlank() || text.contains('<') || text.contains('>') || !text.any { it in '\u0600'..'\u06FF' }) {
          return QuranIntegrityReport(
            isValid = false,
            surahCount = surahs.size,
            ayahCount = ayahs.size,
            sajdaCount = sajdaCount,
            failureReason = "Corrupted or non-Arabic ayah text at $surahNumber:$expectedInSurah"
          )
        }
        if (ayah.page !in 1..EXPECTED_PAGE_COUNT || ayah.juz !in 1..EXPECTED_JUZ_COUNT) {
          return QuranIntegrityReport(
            isValid = false,
            surahCount = surahs.size,
            ayahCount = ayahs.size,
            sajdaCount = sajdaCount,
            failureReason = "Invalid Mushaf page/juz bounds at $surahNumber:$expectedInSurah"
          )
        }

        // Verify Basmala presence/omission rules on Ayah 1 of each Surah
        if (expectedInSurah == 1) {
          val normAyah = normalizeArabicForSearch(text)
          val hasBasmala = normAyah.startsWith("بسم الله الرحمن الرحيم")
          if (surahNumber == 9 && hasBasmala) {
            return QuranIntegrityReport(
              isValid = false,
              surahCount = surahs.size,
              ayahCount = ayahs.size,
              sajdaCount = sajdaCount,
              failureReason = "Surah At-Tawbah (9) must not contain Basmala"
            )
          }
          if (surahNumber != 9 && !hasBasmala) {
            return QuranIntegrityReport(
              isValid = false,
              surahCount = surahs.size,
              ayahCount = ayahs.size,
              sajdaCount = sajdaCount,
              failureReason = "Missing Basmala at start of surah $surahNumber"
            )
          }
        }

        if (ayah.sajdaType > 0) sajdaCount++
      }
    }

    if (sajdaCount != EXPECTED_SAJDA_COUNT) {
      return QuranIntegrityReport(
        isValid = false,
        surahCount = surahs.size,
        ayahCount = ayahs.size,
        sajdaCount = sajdaCount,
        failureReason = "Sajda count mismatch: expected 15, got $sajdaCount"
      )
    }

    return QuranIntegrityReport(
      isValid = true,
      surahCount = surahs.size,
      ayahCount = ayahs.size,
      sajdaCount = sajdaCount
    )
  }

  /**
   * Separates the leading Basmala ONLY for display when the UI renders a centered Basmala header
   * above Surahs 2..8 and 10..114. Does NOT alter the underlying stored Uthmani text.
   */
  fun displayTextWithoutRepeatedBasmala(
    surahNumber: Int,
    numberInSurah: Int,
    rawUthmaniText: String
  ): String {
    if (surahNumber == 1 || surahNumber == 9 || numberInSurah != 1) return rawUthmaniText
    return when {
      rawUthmaniText.startsWith("$BASMALA_STANDARD ") ->
        rawUthmaniText.removePrefix("$BASMALA_STANDARD ").trimStart()
      rawUthmaniText.startsWith("$BASMALA_IDGHAM ") ->
        rawUthmaniText.removePrefix("$BASMALA_IDGHAM ").trimStart()
      else -> rawUthmaniText
    }
  }

  /**
   * Strips Arabic Tashkeel, small superscript Alef, and Quranic stop/annotation marks
   * solely for search indexing/matching while preserving original Uthmani text intact.
   */
  fun normalizeArabicForSearch(
    input: String,
    expandDaggerAlef: Boolean = false,
    imlaeiWawAlef: Boolean = false
  ): String {
    val prepared = if (imlaeiWawAlef) {
      input
        .replace("و\u0670", "ا")
        .replace("ي\u0670", "ي")
    } else {
      input
    }
    val sb = StringBuilder(prepared.length)
    for (ch in prepared) {
      when {
        ch == '\uFEFF' -> Unit
        ch in '\u0610'..'\u061A' -> Unit
        ch in '\u064B'..'\u065F' -> Unit
        ch == '\u0670' -> if (expandDaggerAlef || imlaeiWawAlef) sb.append('ا')
        ch in '\u06D6'..'\u06ED' -> Unit // Quranic pause & annotation marks
        ch == '\u0640' -> Unit // Tatweel
        ch == 'ٱ' || ch == 'أ' || ch == 'إ' || ch == 'آ' -> sb.append('ا')
        ch == 'ة' -> sb.append('ه')
        ch == 'ى' -> sb.append('ي')
        ch == 'ؤ' -> sb.append('و')
        ch == 'ئ' -> sb.append('ي')
        else -> sb.append(ch)
      }
    }
    return sb.toString().trim().replace(Regex("\\s+"), " ")
  }

  /**
   * Builds a composite search index string containing Uthmani-stripped, dagger-alef-expanded,
   * and common Imlaei variants so users searching with standard Arabic keyboards always find exact Ayahs.
   */
  fun buildCompositeSearchText(rawUthmani: String): String {
    val stripped = normalizeArabicForSearch(rawUthmani, expandDaggerAlef = false)
    val expanded = normalizeArabicForSearch(rawUthmani, expandDaggerAlef = true)
    val imlaei = normalizeArabicForSearch(rawUthmani, expandDaggerAlef = true, imlaeiWawAlef = true)
    return buildString {
      append(stripped)
      if (expanded != stripped) {
        append(" | ")
        append(expanded)
      }
      if (imlaei != expanded && imlaei != stripped) {
        append(" | ")
        append(imlaei)
      }
    }
  }

  fun matchesArabicSearch(rawUthmani: String, rawQuery: String): Boolean {
    val trimmed = rawQuery.trim()
    if (trimmed.length < 2) return false
    if (rawUthmani.contains(trimmed, ignoreCase = true)) return true
    val normQuery = normalizeArabicForSearch(trimmed, expandDaggerAlef = true)
    if (normQuery.length < 2) return false
    return buildCompositeSearchText(rawUthmani).contains(normQuery)
  }

  fun toArabicIndicDigits(number: Int): String {
    val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return number.toString().map { ch ->
      if (ch in '0'..'9') digits[ch - '0'] else ch
    }.joinToString("")
  }
}
