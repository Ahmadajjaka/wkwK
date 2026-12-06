package com.example.voice

import kotlin.math.min

/**
 * Normalizes MSA and colloquial Arabic transcripts, removes diacritics,
 * converts Arabic-Indic digits and spoken Arabic numerals (units, tens, hundreds, thousands)
 * into clean integers, and handles fuzzy Surah/city name matching.
 */
object ArabicVoiceNormalizer {

  private val unitsMap = mapOf(
    "صفر" to 0,
    "واحد" to 1, "واحده" to 1, "وحده" to 1, "احد" to 1, "اول" to 1, "الاول" to 1, "الاولي" to 1,
    "اثنان" to 2, "اثنين" to 2, "اتنين" to 2, "ثاني" to 2, "الثاني" to 2, "تاني" to 2, "اثنتان" to 2, "اثنتين" to 2,
    "ثلاث" to 3, "ثلاثه" to 3, "تلات" to 3, "تلاته" to 3, "ثالث" to 3, "الثالث" to 3,
    "اربع" to 4, "اربعه" to 4, "رابع" to 4, "الرابع" to 4,
    "خمس" to 5, "خمسه" to 5, "خامس" to 5, "الخامس" to 5,
    "ست" to 6, "سته" to 6, "سادس" to 6, "السادس" to 6,
    "سبع" to 7, "سبعه" to 7, "سابع" to 7, "السابع" to 7,
    "ثمان" to 8, "ثماني" to 8, "ثمانيه" to 8, "تمن" to 8, "تمانيه" to 8, "ثامن" to 8, "الثامن" to 8,
    "تسع" to 9, "تسعه" to 9, "تاسع" to 9, "التاسع" to 9,
    "عشر" to 10, "عشره" to 10, "عاشر" to 10, "العاشر" to 10
  )

  private val compoundTeensMap = mapOf(
    "احد عشر" to 11, "احدي عشر" to 11, "حداشر" to 11, "احداشر" to 11,
    "اثنا عشر" to 12, "اثني عشر" to 12, "اثنتا عشر" to 12, "اتناشر" to 12, "ثنعشر" to 12,
    "ثلاثه عشر" to 13, "ثلاث عشر" to 13, "تلاتاشر" to 13,
    "اربعه عشر" to 14, "اربع عشر" to 14, "اربعتاشر" to 14,
    "خمسه عشر" to 15, "خمس عشر" to 15, "خمستاشر" to 15,
    "سته عشر" to 16, "ست عشر" to 16, "ستاشر" to 16,
    "سبعه عشر" to 17, "سبع عشر" to 17, "سبعتاشر" to 17,
    "ثمانيه عشر" to 18, "ثمان عشر" to 18, "تمنتاشر" to 18,
    "تسعه عشر" to 19, "تسع عشر" to 19, "تسعتاشر" to 19
  )

  private val tensMap = mapOf(
    "عشرون" to 20, "عشرين" to 20,
    "ثلاثون" to 30, "ثلاثين" to 30, "تلاتين" to 30,
    "اربعون" to 40, "اربعين" to 40,
    "خمسون" to 50, "خمسين" to 50,
    "ستون" to 60, "ستين" to 60,
    "سبعون" to 70, "سبعين" to 70,
    "ثمانون" to 80, "ثمانين" to 80, "تمانين" to 80,
    "تسعون" to 90, "تسعين" to 90
  )

  private val hundredsMap = mapOf(
    "مئه" to 100, "مائه" to 100, "ميه" to 100,
    "مئتان" to 200, "مئتين" to 200, "مائتان" to 200, "مائتين" to 200, "ميتين" to 200,
    "ثلاثمئه" to 300, "ثلاثمائه" to 300, "تلاتميه" to 300, "تلتميه" to 300,
    "اربعمئه" to 400, "اربعمائه" to 400, "اربعميه" to 400,
    "خمسمئه" to 500, "خمسمائه" to 500, "خمسميه" to 500,
    "ستمئه" to 600, "ستمائه" to 600, "ستميه" to 600,
    "سبعمئه" to 700, "سبعمائه" to 700, "سبعميه" to 700,
    "ثمانمئه" to 800, "ثمانمائه" to 800, "تمنميه" to 800,
    "تسعمئه" to 900, "تسعمائه" to 900, "تسعميه" to 900
  )

  private val thousandsMap = mapOf(
    "الف" to 1000,
    "الفين" to 2000, "الفان" to 2000
  )

  fun convertArabicIndicDigits(raw: String): String {
    if (raw.isEmpty()) return raw
    val sb = StringBuilder(raw.length)
    for (ch in raw) {
      when (ch) {
        in '\u0660'..'\u0669' -> sb.append(('0'.code + (ch.code - '\u0660'.code)).toChar())
        in '\u06F0'..'\u06F9' -> sb.append(('0'.code + (ch.code - '\u06F0'.code)).toChar())
        else -> sb.append(ch)
      }
    }
    return sb.toString()
  }

  fun normalizeArabic(raw: String): String {
    val withAsciiDigits = convertArabicIndicDigits(raw.lowercase())
    val sb = StringBuilder(withAsciiDigits.length)
    for (ch in withAsciiDigits) {
      when {
        ch == '\uFEFF' || ch == '\u0640' -> Unit
        ch in '\u0610'..'\u061A' -> Unit
        ch in '\u064B'..'\u065F' -> Unit
        ch == '\u0670' -> sb.append('ا')
        ch in '\u06D6'..'\u06ED' -> Unit
        ch == 'أ' || ch == 'إ' || ch == 'آ' || ch == 'ٱ' -> sb.append('ا')
        ch == 'ة' -> sb.append('ه')
        ch == 'ى' -> sb.append('ي')
        ch == 'ؤ' -> sb.append('و')
        ch == 'ئ' -> sb.append('ي')
        ch == '،' || ch == '؟' || ch == '؛' -> sb.append(' ')
        else -> sb.append(ch)
      }
    }
    return sb.toString().replace(Regex("\\s+"), " ").trim()
  }

  /**
   * Normalizes spaced compound hundreds like "ثلاث ميه" -> "ثلاثمئه", "خمس مائه" -> "خمسمئه".
   */
  private fun preprocessSpokenNumberTokens(normalized: String): List<String> {
    var work = normalized
    // Replace multi-word and colloquial teens first (with optional joined 'و')
    compoundTeensMap.forEach { (phrase, value) ->
      val escaped = Regex.escape(phrase)
      work = work.replace(Regex("(?<=^|\\s)و$escaped(?=$|[\\s,.!;:])"), " و$value ")
      work = work.replace(Regex("(?<=^|\\s)$escaped(?=$|[\\s,.!;:])"), " $value ")
    }
    // Collapse "ثلاث ميه" / "خمس مائه" etc.
    val prefixes = listOf(
      "ثلاث" to "ثلاثمئه", "تلات" to "تلاتميه",
      "اربع" to "اربعمئه",
      "خمس" to "خمسمئه",
      "ست" to "ستمئه",
      "سبع" to "سبعمئه",
      "ثمان" to "ثمانمئه", "تمن" to "تمنميه",
      "تسع" to "تسعمئه"
    )
    for ((pfx, merged) in prefixes) {
      val escaped = Regex.escape(pfx)
      work = work.replace(Regex("(?<=^|\\s)و$escaped\\s+(?:مئه|مائه|ميه)(?=$|[\\s,.!;:])"), " و$merged ")
      work = work.replace(Regex("(?<=^|\\s)$escaped\\s+(?:مئه|مائه|ميه)(?=$|[\\s,.!;:])"), " $merged ")
    }
    return work.split(Regex("\\s+")).filter { it.isNotBlank() }
  }

  private fun tokenNumericValue(token: String): Int? {
    token.toIntOrNull()?.let { return it }
    unitsMap[token]?.let { return it }
    tensMap[token]?.let { return it }
    hundredsMap[token]?.let { return it }
    thousandsMap[token]?.let { return it }
    return null
  }

  /**
   * Extracts all numeric expressions (both digit runs and compound Arabic spoken numbers
   * such as "ميتين وثلاثة وتسعين" -> 293 or "خمسة وعشرين" -> 25).
   */
  fun extractSpokenNumbers(rawText: String): List<Int> {
    val norm = normalizeArabic(rawText)
    if (norm.isBlank()) return emptyList()
    val tokens = preprocessSpokenNumberTokens(norm)
    val results = mutableListOf<Int>()

    var idx = 0
    while (idx < tokens.size) {
      val cleanTok = tokens[idx].trim(',', '.', '!', ':', ';')
      val strippedWa = if (cleanTok.startsWith("و") && cleanTok.length >= 3) {
        val tail = cleanTok.substring(1)
        if (tokenNumericValue(tail) != null) tail else cleanTok
      } else cleanTok

      val directVal = tokenNumericValue(strippedWa) ?: run {
        idx++
        continue
      }

      // Accumulate compound spoken phrase e.g. "ميتين وثلاثه وتسعين"
      var currentSection: Int = directVal
      var total = 0
      var j = idx + 1
      while (j < tokens.size) {
        val nextRaw = tokens[j].trim(',', '.', '!', ':', ';')
        if (nextRaw == "و") {
          j++
          continue
        }
        val isWaJoined = nextRaw.startsWith("و") && nextRaw.length >= 3
        val candidate = if (isWaJoined) nextRaw.substring(1) else nextRaw
        val nextVal = tokenNumericValue(candidate)
        if (nextVal != null) {
          if (candidate == "الف" && currentSection in 1..999) {
            total += currentSection * 1000
            currentSection = 0
            j++
            continue
          }
          // Combine if they belong to decreasing or compatible magnitude within a compound phrase
          val prevWasWa = (j > idx + 1 && tokens[j - 1] == "و") || isWaJoined
          if (prevWasWa && nextVal < 1000 && nextVal != currentSection) {
            currentSection += nextVal
            j++
            continue
          }
          break
        }
        if (nextRaw == "الاف" && currentSection in 3..10) {
          total += currentSection * 1000
          currentSection = 0
          j++
          continue
        }
        break
      }
      results.add(total + currentSection)
      idx = j
    }
    return results
  }

  fun parseFirstNumber(rawText: String): Int? = extractSpokenNumbers(rawText).firstOrNull()

  fun levenshtein(a: String, b: String): Int {
    if (a == b) return 0
    if (a.isEmpty()) return b.length
    if (b.isEmpty()) return a.length
    val prev = IntArray(b.length + 1) { it }
    val curr = IntArray(b.length + 1)
    for (i in 1..a.length) {
      curr[0] = i
      for (j in 1..b.length) {
        val cost = if (a[i - 1] == b[j - 1]) 0 else 1
        curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
      }
      for (j in 0..b.length) prev[j] = curr[j]
    }
    return prev[b.length]
  }
}
