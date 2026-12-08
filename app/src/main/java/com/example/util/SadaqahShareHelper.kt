package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/**
 * Central Sadaqah Jariyah identity constants and zero-permission APK / Dua sharing utilities
 * dedicated to the late Al-Hajjah Nafous Yousef Sheikho Al-Nabhan.
 */
object SadaqahShareHelper {

  const val DECEASED_FULL_NAME_AR = "الحجة نفّوس يوسف شيخو النبهان"
  const val DECEASED_FULL_NAME_EN = "Al-Hajjah Nafous Yousef Sheikho Al-Nabhan"

  const val SPLASH_DEDICATION_TITLE_AR =
    "هذا العمل لوجه الله ولروح المرحومة"
  const val SPLASH_DEDICATION_NAME_AR =
    "نفوس يوسف شيخو النبهان"
  const val SPLASH_DEDICATION_TITLE_EN =
    "This work is for the sake of Allah and the soul of the late"

  const val SPLASH_DEDICATION_DUA_AR =
    "اللهم اجعله نوراً وأجراً لا ينقطع"
  const val SPLASH_DEDICATION_DUA_EN =
    "O Allah, make it an everlasting light and unceasing reward for her."

  const val SPLASH_YASIN_VERSE_AR =
    "إِنَّا نَحْنُ نُحْىِ ٱلْمَوْتَىٰ وَنَكْتُبُ مَا قَدَّمُوا۟ وَءَاثَٰرَهُمْ ۚ وَكُلَّ شَىْءٍ أَحْصَيْنَٰهُ فِىٓ إِمَامٍۢ مُّبِينٍۢ"
  const val SPLASH_YASIN_REF_AR = "سورة يس • الآية ١٢"
  const val SPLASH_YASIN_RECITER_AR = "تلاوة الشيخ ياسر الدوسري"

  const val SHORT_CREDIT_AR =
    "صدقة جارية: $DECEASED_FULL_NAME_AR"
  const val SHORT_CREDIT_EN =
    "Sadaqah Jariyah: $DECEASED_FULL_NAME_EN"

  const val SHARE_REWARD_TEXT_AR =
    "ساهم في نشر هذا العمل الإسلامي، واجعل لنا ولك وللمرحومة الحجة نفّوس يوسف شيخو النبهان نصيباً من الدعاء والخير. رحمها الله رحمة واسعة"

  const val SHARE_REWARD_TEXT_EN =
    "Help share this Islamic charity app so we, you, and the late Al-Hajjah Nafous Yousef Sheikho Al-Nabhan receive a share of prayers and goodness. May Allah have vast mercy upon her."

  private const val SHARED_APK_DIR = "shared_apk"
  private const val SHARED_APK_FILENAME = "Noor-Wa-Rahma-Sadaqah-Jariyah.apk"
  private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

  fun buildShareApkIntent(context: Context, isArabic: Boolean = true): Intent {
    val shareMessage = if (isArabic) SHARE_REWARD_TEXT_AR else SHARE_REWARD_TEXT_EN
    val subject = if (isArabic) "تطبيق نور ورحمة — صدقة جارية" else "Noor Wa Rahma — Sadaqah Jariyah"

    val sourcePath = context.applicationInfo?.sourceDir
    val sourceFile = sourcePath?.takeIf { it.isNotBlank() }?.let(::File)

    if (sourceFile != null && sourceFile.exists() && sourceFile.canRead() && sourceFile.length() > 0L) {
      val sharedDir = File(context.cacheDir, SHARED_APK_DIR).apply { mkdirs() }
      val targetApk = File(sharedDir, SHARED_APK_FILENAME)
      val copied = runCatching {
        if (!targetApk.exists() || targetApk.length() != sourceFile.length()) {
          sourceFile.inputStream().use { input ->
            targetApk.outputStream().use { output ->
              input.copyTo(output)
            }
          }
        }
        targetApk.exists() && targetApk.length() > 0L
      }.getOrDefault(false)

      if (copied) {
        val apkUri = runCatching {
          FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            targetApk
          )
        }.getOrNull()

        if (apkUri != null) {
          return Intent(Intent.ACTION_SEND).apply {
            type = APK_MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, apkUri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, shareMessage)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
          }
        }
      }
    }

    // Safe fallback if APK file cannot be resolved in sandbox/emulator environments
    return Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, subject)
      putExtra(
        Intent.EXTRA_TEXT,
        "$shareMessage\n\nhttps://play.google.com/store/apps/details?id=${context.packageName}"
      )
    }
  }

  fun launchShareApkChooser(context: Context, isArabic: Boolean = true): Boolean {
    return runCatching {
      val baseIntent = buildShareApkIntent(context, isArabic)
      val title = if (isArabic) "شارك الأجر — تطبيق نور ورحمة" else "Share the Reward — Noor Wa Rahma"
      val chooser = Intent.createChooser(baseIntent, title).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(chooser)
      true
    }.getOrDefault(false)
  }

  fun buildShareTextIntent(
    context: Context,
    subject: String,
    text: String
  ): Intent {
    return Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, subject)
      putExtra(Intent.EXTRA_TEXT, text)
    }
  }

  fun launchShareTextChooser(
    context: Context,
    chooserTitle: String,
    subject: String,
    text: String
  ): Boolean {
    return runCatching {
      val baseIntent = buildShareTextIntent(context, subject, text)
      val chooser = Intent.createChooser(baseIntent, chooserTitle).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(chooser)
      true
    }.getOrDefault(false)
  }
}
