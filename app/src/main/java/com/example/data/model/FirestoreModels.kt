package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val email: String = "",
  val displayName: String = "",
  val role: String = "user",
  @get:PropertyName("isPro")
  @PropertyName("isPro")
  val isPro: Boolean = false,
  val proPlan: String = "free",
  val redeemedCodeId: String? = null,
  val proExpiresAt: Timestamp? = null,
  val lastSurah: Int = 1,
  val lastAyah: Int = 1,
  val lastAudioReciterId: String = "rec_afasy",
  val lastAudioSurah: Int = 1,
  val lastAudioPositionMs: Long = 0L,
  val tasbeehTotal: Long = 0L,
  val adhanEnabled: Boolean = true,
  val prayerMethod: Int = 4,
  val languageCode: String = "ar",
  val darkTheme: Boolean = false,
  val approvalStatus: String = "pending",
  val approvalNote: String? = null,
  val reviewedByUid: String? = null,
  val reviewedAt: Timestamp? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class BookmarkItem(
  @DocumentId val id: String = "",
  val userId: String = "",
  val itemType: String = "quran",
  val refKey: String = "",
  val title: String = "",
  val subtitle: String? = null,
  val surahNumber: Int = 0,
  val ayahNumber: Int = 0,
  @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class AdhkarProgressItem(
  @DocumentId val id: String = "",
  val userId: String = "",
  val categoryId: String = "",
  val completedCount: Int = 0,
  val targetCount: Int = 1,
  val dateKey: String = "",
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class AdminReciterItem(
  @DocumentId val id: String = "",
  val nameAr: String = "",
  val nameEn: String = "",
  val riwayah: String = "حفص عن عاصم",
  val category: String = "المصحف المرتل",
  val serverBaseUrl: String = "",
  val imageUrl: String? = null,
  val quranComId: Int = 0,
  val licenseNote: String = "",
  val isActive: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class AdminAudioTrackItem(
  @DocumentId val id: String = "",
  val reciterId: String = "",
  val reciterNameAr: String = "",
  val surahNumber: Int = 1,
  val surahNameAr: String = "",
  val riwayah: String = "حفص عن عاصم",
  val category: String = "تلاوات مختارة",
  val qualityLabel: String = "128 kbps",
  val audioUrl: String = "",
  val licenseVerified: Boolean = false,
  val licenseSource: String = "",
  val lastCheckedStatus: Int = 0,
  val isActive: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class IslamicContentItem(
  @DocumentId val id: String = "",
  val section: String = "prophets",
  val titleAr: String = "",
  val titleEn: String? = null,
  val bodyAr: String = "",
  val bodyEn: String? = null,
  val sourceRef: String = "",
  val isPublished: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class ActivationCodeItem(
  @DocumentId val id: String = "",
  val codeLabel: String = "",
  val planTier: String = "pro_annual",
  val durationDays: Int = 365,
  val isActive: Boolean = true,
  val isUsed: Boolean = false,
  val usedByUid: String? = null,
  val createdByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val usedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class AnnouncementItem(
  @DocumentId val id: String = "",
  val titleAr: String = "",
  val bodyAr: String = "",
  val isActive: Boolean = true,
  val createdByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class AppConfigItem(
  @DocumentId val id: String = "",
  val latestVersionName: String = "1.0.0",
  val latestVersionCode: Int = 1,
  val minSupportedVersionCode: Int = 1,
  val releaseNotesAr: String? = null,
  val maintenanceMode: Boolean = false,
  val proTitleAr: String? = null,
  val proMonthlyPriceLabel: String? = null,
  val proYearlyPriceLabel: String? = null,
  val proRechargePriceAmount: Double? = null,
  val proCurrency: String? = null,
  val proFeaturesAr: List<String> = emptyList(),
  val proRechargeNotesAr: String? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class TelemetryLogItem(
  @DocumentId val id: String = "",
  val userId: String = "",
  val eventType: String = "usage",
  val moduleName: String = "",
  val message: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class AdminInviteItem(
  @DocumentId val id: String = "",
  val email: String = "",
  val apiKey: String = "",
  val labelAr: String? = null,
  @get:PropertyName("isActive")
  @PropertyName("isActive")
  val isActive: Boolean = true,
  val claimedByUid: String? = null,
  val createdByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val claimedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class AdminMemberItem(
  @DocumentId val id: String = "",
  val uid: String = "",
  val email: String = "",
  val inviteId: String = "",
  val apiKey: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class AppBootstrapStatus(
  @DocumentId val id: String = "public",
  val adminBootstrapped: Boolean = false,
  val requireApproval: Boolean = true,
  val showLoginFingerprints: Boolean = true,
  @ServerTimestamp val updatedAt: Timestamp? = null
)
