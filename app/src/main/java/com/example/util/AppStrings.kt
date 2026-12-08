package com.example.util

/**
 * Bilingual string lookup for Sakina ("سَكِينَة"), dedicated as Sadaqah Jariyah
 * for the late Al-Hajjah Nafous Yousef Sheikho Al-Nabhan.
 */
object AppStrings {
  fun appBrand(isAr: Boolean) = if (isAr) "نور ورحمة" else "Noor Wa Rahma"
  fun appTagline(isAr: Boolean) = if (isAr) "طريقك إلى الطمأنينة" else "Your Path to Serenity"
  fun managerCredit(isAr: Boolean) =
    if (isAr) SadaqahShareHelper.SHORT_CREDIT_AR else SadaqahShareHelper.SHORT_CREDIT_EN

  fun deceasedDuaTitle(isAr: Boolean) =
    if (isAr) "الدعاء للمرحومة" else "Prayers for the Deceased"

  fun shareRewardTitle(isAr: Boolean) =
    if (isAr) "شارك الأجر" else "Share Reward"

  fun navHome(isAr: Boolean) = if (isAr) "الرئيسية" else "Home"
  fun navQuran(isAr: Boolean) = if (isAr) "القرآن" else "Quran"
  fun navAudio(isAr: Boolean) = if (isAr) "التلاوات" else "Recitations"
  fun navAdhkar(isAr: Boolean) = if (isAr) "الأذكار" else "Adhkar"
  fun navPrayers(isAr: Boolean) = if (isAr) "الصلاة" else "Prayers"
  fun navMore(isAr: Boolean) = if (isAr) "المزيد" else "More"

  fun nextPrayer(isAr: Boolean) = if (isAr) "الصلاة القادمة" else "Next Prayer"
  fun resumeReading(isAr: Boolean) = if (isAr) "متابعة القراءة" else "Resume Reading"
  fun resumeListening(isAr: Boolean) = if (isAr) "متابعة الاستماع" else "Resume Listening"
  fun adhanAlerts(isAr: Boolean) = if (isAr) "تنبيهات الأذان" else "Adhan Alerts"
  fun qiblaCompass(isAr: Boolean) = if (isAr) "اتجاه القبلة" else "Qibla Compass"
  fun adhkarTasbeeh(isAr: Boolean) = if (isAr) "الأذكار والتسبيح" else "Adhkar & Tasbeeh"
  fun hadithLibrary(isAr: Boolean) = if (isAr) "الحديث الشريف" else "Hadith Library"
  fun mamoAiTitle(isAr: Boolean) = if (isAr) "المساعد الإسلامي الذكي" else "Islamic AI Assistant"
  fun islamicContent(isAr: Boolean) = if (isAr) "المكتبة الإسلامية" else "Islamic Hub"
  fun mamoPro(isAr: Boolean) = if (isAr) "اشتراك النسخة المميزة" else "Sakina PRO"
  fun adminDashboard(isAr: Boolean) = if (isAr) "لوحة تحكم الإدارة" else "Admin Dashboard"
}
