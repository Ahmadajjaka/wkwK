package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.example.data.local.LocalAppSettings
import com.example.data.local.UserPreferencesStore
import com.example.data.model.ActivationCodeItem
import com.example.data.model.AdhkarProgressItem
import com.example.data.model.AdminAudioTrackItem
import com.example.data.model.AdminInviteItem
import com.example.data.model.AdminMemberItem
import com.example.data.model.AdminReciterItem
import com.example.data.model.AnnouncementItem
import com.example.data.model.AppBootstrapStatus
import com.example.data.model.AppConfigItem
import com.example.data.model.BookmarkItem
import com.example.data.model.IslamicContentItem
import com.example.data.model.TelemetryLogItem
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class AdminVerificationStatus(
  val isVerifiedAdmin: Boolean,
  val isOfflineFallback: Boolean = false,
  val role: String = "user"
)

class FirestoreRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
  private val prefsStore: UserPreferencesStore? = null
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    ),
    Firebase.auth,
    UserPreferencesStore(context.applicationContext)
  )

  private suspend fun DocumentReference.getWithCacheFallback(timeoutMs: Long = 3500L): DocumentSnapshot {
    val defaultSnap = try {
      withTimeoutOrNull(timeoutMs) { get(Source.DEFAULT).await() }
    } catch (e: Exception) {
      if (e is CancellationException) throw e
      null
    }
    return defaultSnap ?: get(Source.CACHE).await()
  }

  private suspend fun Query.getWithCacheFallback(timeoutMs: Long = 4000L): QuerySnapshot {
    val defaultSnap = try {
      withTimeoutOrNull(timeoutMs) { get(Source.DEFAULT).await() }
    } catch (e: Exception) {
      if (e is CancellationException) throw e
      null
    }
    return defaultSnap ?: get(Source.CACHE).await()
  }

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  suspend fun ensureUserProfile(
    displayName: String,
    email: String,
    isVerifiedAdmin: Boolean = false
  ): Result<UserProfile> = runCatching {
    val uid = requireUserId()
    val docRef = db.collection("users").document(uid)
    val snap = runCatching { docRef.getWithCacheFallback() }.getOrNull()
    if (snap == null || !snap.exists()) {
      val safeName = displayName.ifBlank { "مستخدم MAMO" }.take(120)
      val initialRole = if (isVerifiedAdmin) "admin" else "user"
      val initialApproval = if (isVerifiedAdmin) "approved" else "pending"
      val payload = mapOf(
        "userId" to uid,
        "email" to email.take(254),
        "displayName" to safeName,
        "role" to initialRole,
        "isPro" to false,
        "proPlan" to "free",
        "approvalStatus" to initialApproval,
        "lastSurah" to 1,
        "lastAyah" to 1,
        "lastAudioReciterId" to "rec_afasy",
        "lastAudioSurah" to 1,
        "lastAudioPositionMs" to 0L,
        "tasbeehTotal" to 0L,
        "adhanEnabled" to true,
        "prayerMethod" to 4,
        "languageCode" to "ar",
        "darkTheme" to false,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
      )
      // Bound wait so offline Firestore write queues never freeze login/admin entry
      withTimeoutOrNull(2500L) {
        runCatching { docRef.set(payload).await() }
      }
      val fetched = runCatching {
        docRef.getWithCacheFallback(2000L).toObject(
          UserProfile::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        )
      }.getOrNull()
      fetched ?: UserProfile(
        id = uid,
        userId = uid,
        email = email,
        displayName = safeName,
        role = initialRole,
        approvalStatus = initialApproval
      )
    } else {
      val existing = snap.toObject(
        UserProfile::class.java,
        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
      ) ?: UserProfile(id = uid, userId = uid, email = email, displayName = displayName)
      if (isVerifiedAdmin && (existing.approvalStatus != "approved" || existing.role != "admin")) {
        withTimeoutOrNull(2500L) {
          runCatching {
            docRef.update(
              mapOf(
                "role" to "admin",
                "approvalStatus" to "approved",
                "updatedAt" to FieldValue.serverTimestamp()
              )
            ).await()
          }
        }
        existing.copy(role = "admin", approvalStatus = "approved")
      } else {
        existing
      }
    }
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}")
  }

  suspend fun refreshMyUserProfile(): Result<UserProfile?> = runCatching {
    val uid = requireUserId()
    db.collection("users").document(uid).getWithCacheFallback()
      .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.GET, "users/${auth.currentUser?.uid}")
  }

  suspend fun getPublicBootstrapStatus(): AppBootstrapStatus? = try {
    val snap = db.collection("appBootstrap").document("public").getWithCacheFallback()
    if (snap.exists()) {
      snap.toObject(AppBootstrapStatus::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    } else {
      null
    }
  } catch (e: Exception) {
    if (e is CancellationException) throw e
    null
  }

  fun observePublicBootstrapStatus(): Flow<AppBootstrapStatus?> = flow {
    val docRef = db.collection("appBootstrap").document("public")
    docRef.snapshots()
      .catch { error ->
        val fsErr = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        emit(null)
      }
      .collect { snap ->
        emit(
          if (snap.exists()) {
            snap.toObject(AppBootstrapStatus::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        )
      }
  }

  fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
    val docRef = db.collection("users").document(userId)
    docRef.snapshots()
      .catch { error ->
        val fsErr = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        val exToLog = fsErr ?: (error as? Exception)
        if (exToLog != null && auth.currentUser?.uid == userId) {
          handleFirestoreError(exToLog, OperationType.GET, docRef.path)
        }
        throw error
      }
      .collect { snap ->
        emit(
          snap.toObject(
            UserProfile::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          )
        )
      }
  }

  suspend fun updateUserPreferences(
    lastSurah: Int? = null,
    lastAyah: Int? = null,
    lastAudioReciterId: String? = null,
    lastAudioSurah: Int? = null,
    lastAudioPositionMs: Long? = null,
    tasbeehTotal: Long? = null,
    adhanEnabled: Boolean? = null,
    prayerMethod: Int? = null,
    languageCode: String? = null,
    darkTheme: Boolean? = null
  ): Result<Unit> = runCatching {
    val uid = requireUserId()
    val docRef = db.collection("users").document(uid)
    val updates = mutableMapOf<String, Any>(
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (lastSurah != null) updates["lastSurah"] = lastSurah.coerceIn(1, 114)
    if (lastAyah != null) updates["lastAyah"] = lastAyah.coerceIn(1, 286)
    if (lastAudioReciterId != null) updates["lastAudioReciterId"] = lastAudioReciterId.take(128)
    if (lastAudioSurah != null) updates["lastAudioSurah"] = lastAudioSurah.coerceIn(1, 114)
    if (lastAudioPositionMs != null) updates["lastAudioPositionMs"] = lastAudioPositionMs.coerceAtLeast(0L)
    if (tasbeehTotal != null) updates["tasbeehTotal"] = tasbeehTotal.coerceAtLeast(0L)
    if (adhanEnabled != null) updates["adhanEnabled"] = adhanEnabled
    if (prayerMethod != null) updates["prayerMethod"] = prayerMethod.coerceIn(0, 25)
    if (languageCode != null && (languageCode == "ar" || languageCode == "en")) {
      updates["languageCode"] = languageCode
    }
    if (darkTheme != null) updates["darkTheme"] = darkTheme
    docRef.update(updates).await()
    Unit
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
  }

  fun observeBookmarks(userId: String): Flow<List<BookmarkItem>> = flow {
    val colRef = db.collection("users").document(userId).collection("bookmarks")
    colRef.snapshots()
      .catch { error ->
        val fsErr = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        val exToLog = fsErr ?: (error as? Exception)
        if (exToLog != null && auth.currentUser?.uid == userId) {
          handleFirestoreError(exToLog, OperationType.LIST, colRef.path)
        }
        throw error
      }
      .collect { snap ->
        emit(
          snap.toObjects(
            BookmarkItem::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        )
      }
  }

  suspend fun addBookmark(
    itemType: String,
    refKey: String,
    title: String,
    subtitle: String? = null,
    surahNumber: Int = 0,
    ayahNumber: Int = 0
  ): Result<String> = runCatching {
    val uid = requireUserId()
    val safeId = "${itemType}_${refKey}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
    val docRef = db.collection("users").document(uid).collection("bookmarks").document(safeId)
    val payload = mapOf(
      "userId" to uid,
      "itemType" to itemType,
      "refKey" to refKey.take(128),
      "title" to title.take(200),
      "subtitle" to subtitle?.take(400),
      "surahNumber" to surahNumber.coerceIn(0, 114),
      "ayahNumber" to ayahNumber.coerceIn(0, 286),
      "createdAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
    docRef.set(payload).await()
    safeId
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.CREATE, "users/${auth.currentUser?.uid}/bookmarks")
  }

  suspend fun removeBookmark(bookmarkId: String): Result<Unit> = runCatching {
    val uid = requireUserId()
    val docRef = db.collection("users").document(uid).collection("bookmarks").document(bookmarkId)
    docRef.delete().await()
    Unit
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}/bookmarks/$bookmarkId")
  }

  fun observeAdhkarProgress(userId: String): Flow<List<AdhkarProgressItem>> = flow {
    val colRef = db.collection("users").document(userId).collection("adhkarProgress")
    colRef.snapshots()
      .catch { error ->
        val fsErr = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        val exToLog = fsErr ?: (error as? Exception)
        if (exToLog != null && auth.currentUser?.uid == userId) {
          handleFirestoreError(exToLog, OperationType.LIST, colRef.path)
        }
        throw error
      }
      .collect { snap ->
        emit(
          snap.toObjects(
            AdhkarProgressItem::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          )
        )
      }
  }

  suspend fun saveAdhkarProgress(
    categoryId: String,
    completedCount: Int,
    targetCount: Int,
    dateKey: String
  ): Result<Unit> = runCatching {
    val uid = requireUserId()
    val safeId = "${categoryId}_$dateKey".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
    val docRef = db.collection("users").document(uid).collection("adhkarProgress").document(safeId)
    val payload = mapOf(
      "userId" to uid,
      "categoryId" to categoryId.take(64),
      "completedCount" to completedCount.coerceIn(0, 100000),
      "targetCount" to targetCount.coerceIn(1, 100000),
      "dateKey" to dateKey.take(20),
      "updatedAt" to FieldValue.serverTimestamp()
    )
    docRef.set(payload).await()
    Unit
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/adhkarProgress")
  }

  // Atomic MAMO PRO code redemption validated by Firestore security rules
  suspend fun redeemActivationCode(rawCode: String): Result<UserProfile> = runCatching {
    val uid = requireUserId()
    val normalizedId = rawCode.trim().uppercase()
      .replace("-", "_")
      .replace(Regex("[^A-Z0-9_\\-]"), "")
      .take(128)
    require(normalizedId.isNotBlank()) { "الرجاء إدخال رمز تفعيل صالح." }

    val codeRef = db.collection("activationCodes").document(normalizedId)
    val codeSnap = codeRef.get().await()
    if (!codeSnap.exists()) {
      throw IllegalArgumentException("رمز التفعيل غير موجود أو غير صحيح.")
    }
    val codeItem = codeSnap.toObject(ActivationCodeItem::class.java)
      ?: throw IllegalArgumentException("تعذر قراءة بيانات رمز التفعيل.")
    if (!codeItem.isActive) {
      throw IllegalStateException("هذا الرمز موقوف حالياً من الإدارة.")
    }
    if (codeItem.isUsed) {
      throw IllegalStateException("تم استخدام رمز التفعيل هذا مسبقاً.")
    }

    val calendar = Calendar.getInstance().apply {
      time = Date()
      add(Calendar.DAY_OF_YEAR, codeItem.durationDays.coerceAtLeast(1))
    }
    val expiresAt = Timestamp(calendar.time)
    val userRef = db.collection("users").document(uid)

    db.runBatch { batch ->
      batch.update(
        codeRef,
        mapOf(
          "isUsed" to true,
          "usedByUid" to uid,
          "usedAt" to FieldValue.serverTimestamp()
        )
      )
      batch.update(
        userRef,
        mapOf(
          "isPro" to true,
          "proPlan" to codeItem.planTier,
          "redeemedCodeId" to normalizedId,
          "proExpiresAt" to expiresAt,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
    }.await()

    userRef.get().await().toObject(
      UserProfile::class.java,
      DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
    ) ?: throw IllegalStateException("تم التفعيل لكن تعذر تحديث الملف الشخصي.")
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.WRITE, "activationCodes/${rawCode.trim()}")
  }

  suspend fun restoreEntitlement(): Result<UserProfile?> = runCatching {
    val uid = requireUserId()
    val snap = db.collection("users").document(uid).get().await()
    snap.toObject(
      UserProfile::class.java,
      DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
    )
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.GET, "users/${auth.currentUser?.uid}")
  }

  fun observeActiveReciters(): Flow<List<AdminReciterItem>> = flow {
    val query = db.collection("reciters").whereEqualTo("isActive", true)
    query.snapshots()
      .catch { error ->
        val fsErr = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        handleFirestoreError(fsErr ?: error, OperationType.LIST, "reciters")
        emit(emptyList())
      }
      .collect { snap ->
        emit(
          snap.toObjects(
            AdminReciterItem::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          )
        )
      }
  }

  fun observeActiveAudioTracks(): Flow<List<AdminAudioTrackItem>> = flow {
    val query = db.collection("audioTracks").whereEqualTo("isActive", true)
    query.snapshots()
      .catch { error ->
        val fsErr = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        handleFirestoreError(fsErr ?: error, OperationType.LIST, "audioTracks")
        emit(emptyList())
      }
      .collect { snap ->
        emit(
          snap.toObjects(
            AdminAudioTrackItem::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          )
        )
      }
  }

  fun observePublishedIslamicContent(): Flow<List<IslamicContentItem>> = flow {
    val query = db.collection("islamicContent").whereEqualTo("isPublished", true)
    query.snapshots()
      .catch { error ->
        val fsErr = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        handleFirestoreError(fsErr ?: error, OperationType.LIST, "islamicContent")
        emit(emptyList())
      }
      .collect { snap ->
        emit(
          snap.toObjects(
            IslamicContentItem::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          )
        )
      }
  }

  fun observeActiveAnnouncements(): Flow<List<AnnouncementItem>> = flow {
    val query = db.collection("announcements").whereEqualTo("isActive", true)
    query.snapshots()
      .catch { error ->
        val fsErr = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        handleFirestoreError(fsErr ?: error, OperationType.LIST, "announcements")
        emit(emptyList())
      }
      .collect { snap ->
        emit(
          snap.toObjects(
            AnnouncementItem::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        )
      }
  }

  suspend fun getAppConfig(): AppConfigItem? = try {
    db.collection("appConfig").document("global").getWithCacheFallback()
      .toObject(AppConfigItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
  } catch (e: Exception) {
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.GET, "appConfig/global")
    null
  }

  fun observeAppConfig(): Flow<AppConfigItem?> = flow {
    val docRef = db.collection("appConfig").document("global")
    docRef.snapshots()
      .catch { error ->
        val fsErr = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        handleFirestoreError(fsErr ?: error, OperationType.GET, "appConfig/global")
        emit(null)
      }
      .collect { snap ->
        emit(snap.toObject(AppConfigItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
      }
  }

  suspend fun logTelemetry(eventType: String, moduleName: String, message: String) {
    val uid = auth.currentUser?.uid ?: return
    val id = UUID.randomUUID().toString()
    try {
      db.collection("telemetryLogs").document(id).set(
        mapOf(
          "userId" to uid,
          "eventType" to eventType,
          "moduleName" to moduleName.take(80),
          "message" to message.take(1000),
          "createdAt" to FieldValue.serverTimestamp()
        )
      ).await()
    } catch (e: Exception) {
      if (e is CancellationException) throw e
      handleFirestoreError(e, OperationType.CREATE, "telemetryLogs/$id")
    }
  }

  // ==================== ADMIN OPERATIONS (Enforced Server-Side + UID/Email Offline Attestation) ====================

  suspend fun verifyAdminAccessDetailed(): AdminVerificationStatus {
    val user = auth.currentUser ?: return AdminVerificationStatus(isVerifiedAdmin = false)
    val email = user.email.orEmpty()
    if (email.equals(ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified) {
      prefsStore?.setVerifiedAdminAttestation(
        uid = user.uid,
        email = email,
        role = "primary_admin"
      )
      return AdminVerificationStatus(
        isVerifiedAdmin = true,
        isOfflineFallback = false,
        role = "primary_admin"
      )
    }

    val adminDocRef = db.collection("admins").document(user.uid)
    val liveSnap = try {
      withTimeoutOrNull(3000L) { adminDocRef.get(Source.DEFAULT).await() }
    } catch (e: Exception) {
      if (e is CancellationException) throw e
      null
    }

    if (liveSnap != null) {
      if (liveSnap.exists()) {
        prefsStore?.setVerifiedAdminAttestation(
          uid = user.uid,
          email = email,
          role = "invited_admin"
        )
        return AdminVerificationStatus(
          isVerifiedAdmin = true,
          isOfflineFallback = liveSnap.metadata.isFromCache,
          role = "invited_admin"
        )
      } else if (!liveSnap.metadata.isFromCache) {
        // Authoritative online server response confirming admin access does not exist or was revoked
        prefsStore?.clearVerifiedAdminAttestation()
        return AdminVerificationStatus(isVerifiedAdmin = false)
      }
    }

    // Offline / timeout fallback using encrypted local Firestore cache or UID+Email-bound DataStore attestation
    val cacheExists = runCatching { adminDocRef.get(Source.CACHE).await().exists() }.getOrDefault(false)
    val localSettings = prefsStore?.let { runCatching { it.settingsFlow.first() }.getOrNull() }
    val attestedLocally = localSettings != null && evaluateOfflineAdminEligibility(
      currentUid = user.uid,
      currentEmail = email,
      isEmailVerified = user.isEmailVerified,
      settings = localSettings
    )
    return if (cacheExists || attestedLocally) {
      AdminVerificationStatus(
        isVerifiedAdmin = true,
        isOfflineFallback = true,
        role = "invited_admin"
      )
    } else {
      AdminVerificationStatus(isVerifiedAdmin = false)
    }
  }

  suspend fun verifyServerAdminAccess(): Boolean = verifyAdminAccessDetailed().isVerifiedAdmin

  suspend fun findMyPendingAdminInvite(): AdminInviteItem? {
    val user = auth.currentUser ?: return null
    val email = user.email?.trim()?.lowercase(Locale.US) ?: return null
    if (!user.isEmailVerified || email.isBlank()) return null
    return try {
      val byQuery = db.collection("adminInvites")
        .whereEqualTo("email", email)
        .getWithCacheFallback(2500L)
        .toObjects(AdminInviteItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        .firstOrNull { it.isActive && it.claimedByUid == null }
      if (byQuery != null) return byQuery
      val byDirectId = db.collection("adminInvites")
        .document(normalizeAdminInviteId(email))
        .getWithCacheFallback(2500L)
        .toObject(AdminInviteItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      byDirectId?.takeIf { it.isActive && it.claimedByUid == null }
    } catch (e: Exception) {
      if (e is CancellationException) throw e
      null
    }
  }

  suspend fun claimAdminWithApiKey(inviteId: String, enteredApiKey: String): Result<Unit> = runCatching {
    val user = auth.currentUser
      ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google الموثق أولاً.")
    val email = user.email?.trim()?.lowercase(Locale.US)
      ?: throw IllegalStateException("البريد الإلكتروني غير متوفر.")
    require(user.isEmailVerified) { "يجب أن يكون البريد الإلكتروني موثقاً." }
    val cleanKey = enteredApiKey.trim()
    require(cleanKey.length >= 8) { "مفتاح API غير صالح." }

    val inviteRef = db.collection("adminInvites").document(inviteId)
    val inviteSnap = inviteRef.get().await()
    val invite = inviteSnap.toObject(AdminInviteItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      ?: throw IllegalArgumentException("دعوة الأدمن غير موجودة.")
    require(invite.isActive) { "تم إيقاف دعوة الأدمن هذه." }
    require(invite.email.trim().lowercase(Locale.US) == email) { "هذا الحساب غير مطابق للإيميل المدرج." }
    require(invite.apiKey == cleanKey) { "مفتاح API غير صحيح؛ تأكد من المفتاح في قاعدة البيانات." }

    val adminRef = db.collection("admins").document(user.uid)
    db.runBatch { batch ->
      batch.set(
        adminRef,
        mapOf(
          "uid" to user.uid,
          "email" to email,
          "inviteId" to inviteId,
          "apiKey" to cleanKey,
          "createdAt" to FieldValue.serverTimestamp()
        )
      )
      batch.update(
        inviteRef,
        mapOf(
          "claimedByUid" to user.uid,
          "claimedAt" to FieldValue.serverTimestamp()
        )
      )
    }.await()
    prefsStore?.setVerifiedAdminAttestation(
      uid = user.uid,
      email = email,
      role = "invited_admin"
    )
    Unit
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.WRITE, "admins/${auth.currentUser?.uid}")
  }

  suspend fun adminListInvites(): Result<List<AdminInviteItem>> = runCatching {
    requireUserId()
    db.collection("adminInvites").getWithCacheFallback()
      .toObjects(AdminInviteItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.LIST, "adminInvites")
  }

  suspend fun adminListMembers(): Result<List<AdminMemberItem>> = runCatching {
    requireUserId()
    db.collection("admins").getWithCacheFallback()
      .toObjects(AdminMemberItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.LIST, "admins")
  }

  suspend fun adminSaveInvite(
    email: String,
    apiKey: String,
    labelAr: String?,
    isActive: Boolean = true
  ): Result<String> = runCatching {
    val adminUid = requireUserId()
    val cleanEmail = email.trim().lowercase(Locale.US).take(254)
    val cleanKey = apiKey.trim().take(128)
    require(cleanEmail.contains("@") && cleanEmail.length >= 3) { "يرجى إدخال بريد إلكتروني صحيح." }
    require(cleanKey.length >= 8) { "يجب أن يتكون مفتاح API من 8 أحرف على الأقل." }

    val inviteId = normalizeAdminInviteId(cleanEmail)
    val docRef = db.collection("adminInvites").document(inviteId)
    val existing = docRef.get().await()
    if (!existing.exists()) {
      val payload = mapOf(
        "email" to cleanEmail,
        "apiKey" to cleanKey,
        "labelAr" to labelAr?.trim()?.takeIf { it.isNotBlank() }?.take(120),
        "isActive" to isActive,
        "createdByUid" to adminUid,
        "createdAt" to FieldValue.serverTimestamp()
      ).filterValues { it != null } as Map<String, Any>
      docRef.set(payload).await()
    } else {
      val updates = mutableMapOf<String, Any>(
        "email" to cleanEmail,
        "apiKey" to cleanKey,
        "isActive" to isActive
      )
      val cleanLabel = labelAr?.trim()?.take(120)
      if (!cleanLabel.isNullOrBlank()) {
        updates["labelAr"] = cleanLabel
      }
      docRef.update(updates).await()
    }
    inviteId
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.WRITE, "adminInvites")
  }

  suspend fun adminDeleteInvite(inviteId: String): Result<Unit> = runCatching {
    requireUserId()
    db.collection("adminInvites").document(inviteId).delete().await()
    Unit
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.DELETE, "adminInvites/$inviteId")
  }

  suspend fun adminRevokeMember(adminUid: String, inviteId: String?): Result<Unit> = runCatching {
    requireUserId()
    db.collection("admins").document(adminUid).delete().await()
    if (!inviteId.isNullOrBlank()) {
      runCatching {
        db.collection("adminInvites").document(inviteId).update("isActive", false).await()
      }
    }
    Unit
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.DELETE, "admins/$adminUid")
  }

  suspend fun adminListAllUsers(): Result<List<UserProfile>> = runCatching {
    requireUserId()
    db.collection("users").getWithCacheFallback()
      .toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.LIST, "users")
  }

  suspend fun ensureAdminBootstrappedOnSignIn(): Result<AppBootstrapStatus> = runCatching {
    requireUserId()
    val docRef = db.collection("appBootstrap").document("public")
    val snap = runCatching { docRef.getWithCacheFallback() }.getOrNull()
    val existing = if (snap != null && snap.exists()) {
      snap.toObject(AppBootstrapStatus::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    } else null
    if (existing == null || !existing.adminBootstrapped) {
      val payload = mapOf(
        "adminBootstrapped" to true,
        "requireApproval" to (existing?.requireApproval ?: true),
        "showLoginFingerprints" to false,
        "updatedAt" to FieldValue.serverTimestamp()
      )
      withTimeoutOrNull(2500L) {
        runCatching { docRef.set(payload).await() }
      }
      AppBootstrapStatus(
        id = "public",
        adminBootstrapped = true,
        requireApproval = existing?.requireApproval ?: true,
        showLoginFingerprints = false
      )
    } else {
      existing
    }
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.WRITE, "appBootstrap/public")
  }

  suspend fun adminUpdateBootstrapSettings(
    requireApproval: Boolean,
    showLoginFingerprints: Boolean
  ): Result<Unit> = runCatching {
    requireUserId()
    db.collection("appBootstrap").document("public").set(
      mapOf(
        "adminBootstrapped" to true,
        "requireApproval" to requireApproval,
        "showLoginFingerprints" to showLoginFingerprints,
        "updatedAt" to FieldValue.serverTimestamp()
      )
    ).await()
    Unit
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.WRITE, "appBootstrap/public")
  }

  suspend fun adminSetUserApprovalStatus(
    targetUid: String,
    status: String,
    note: String? = null
  ): Result<Unit> = runCatching {
    val adminUid = requireUserId()
    require(status in setOf("pending", "approved", "rejected")) { "حالة موافقة غير صالحة." }
    val updates = mutableMapOf<String, Any>(
      "approvalStatus" to status,
      "reviewedByUid" to adminUid,
      "reviewedAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp()
    )
    val cleanNote = note?.trim()?.take(300)
    if (!cleanNote.isNullOrBlank()) {
      updates["approvalNote"] = cleanNote
    }
    db.collection("users").document(targetUid).update(updates).await()
    Unit
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
  }

  suspend fun adminSetUserPro(targetUid: String, enablePro: Boolean, plan: String): Result<Unit> = runCatching {
    requireUserId()
    val updates = mutableMapOf<String, Any>(
      "isPro" to enablePro,
      "proPlan" to if (enablePro) plan else "free",
      "updatedAt" to FieldValue.serverTimestamp()
    )
    db.collection("users").document(targetUid).update(updates).await()
    Unit
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
  }

  suspend fun adminCreateActivationCode(
    rawCode: String,
    planTier: String,
    durationDays: Int
  ): Result<String> = runCatching {
    val adminUid = requireUserId()
    val normalizedId = rawCode.trim().uppercase()
      .replace("-", "_")
      .replace(Regex("[^A-Z0-9_\\-]"), "")
      .take(128)
    require(normalizedId.length >= 4) { "يجب أن يتكون رمز التفعيل من 4 أحرف/أرقام على الأقل." }
    val payload = mapOf(
      "codeLabel" to rawCode.trim().uppercase().take(64),
      "planTier" to planTier.take(40),
      "durationDays" to durationDays.coerceIn(1, 3650),
      "isActive" to true,
      "isUsed" to false,
      "createdByUid" to adminUid,
      "createdAt" to FieldValue.serverTimestamp()
    )
    db.collection("activationCodes").document(normalizedId).set(payload).await()
    normalizedId
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.CREATE, "activationCodes")
  }

  suspend fun adminListActivationCodes(): Result<List<ActivationCodeItem>> = runCatching {
    requireUserId()
    db.collection("activationCodes").getWithCacheFallback()
      .toObjects(ActivationCodeItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.LIST, "activationCodes")
  }

  suspend fun adminListAllReciters(): Result<List<AdminReciterItem>> = runCatching {
    requireUserId()
    db.collection("reciters").getWithCacheFallback()
      .toObjects(AdminReciterItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.LIST, "reciters")
  }

  suspend fun adminSaveReciter(
    id: String?,
    nameAr: String,
    nameEn: String,
    riwayah: String,
    category: String,
    serverBaseUrl: String,
    imageUrl: String?,
    licenseNote: String,
    isActive: Boolean
  ): Result<String> = runCatching {
    requireUserId()
    val docId = id?.takeIf { it.isNotBlank() } ?: "rec_${UUID.randomUUID().toString().take(10)}"
    val docRef = db.collection("reciters").document(docId)
    val existing = docRef.get().await()
    if (!existing.exists()) {
      val payload = mapOf(
        "nameAr" to nameAr.take(120),
        "nameEn" to nameEn.take(120),
        "riwayah" to riwayah.take(80),
        "category" to category.take(80),
        "serverBaseUrl" to serverBaseUrl.take(500),
        "imageUrl" to imageUrl?.takeIf { it.isNotBlank() }?.take(500),
        "quranComId" to 0,
        "licenseNote" to licenseNote.take(300),
        "isActive" to isActive,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
      ).filterValues { it != null } as Map<String, Any>
      docRef.set(payload).await()
    } else {
      val updates = mutableMapOf<String, Any>(
        "nameAr" to nameAr.take(120),
        "nameEn" to nameEn.take(120),
        "riwayah" to riwayah.take(80),
        "category" to category.take(80),
        "serverBaseUrl" to serverBaseUrl.take(500),
        "licenseNote" to licenseNote.take(300),
        "isActive" to isActive,
        "updatedAt" to FieldValue.serverTimestamp()
      )
      if (!imageUrl.isNullOrBlank()) updates["imageUrl"] = imageUrl.take(500)
      docRef.update(updates).await()
    }
    docId
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.WRITE, "reciters")
  }

  suspend fun adminListAllAudioTracks(): Result<List<AdminAudioTrackItem>> = runCatching {
    requireUserId()
    db.collection("audioTracks").getWithCacheFallback()
      .toObjects(AdminAudioTrackItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.LIST, "audioTracks")
  }

  suspend fun adminSaveAudioTrack(
    id: String?,
    reciterId: String,
    reciterNameAr: String,
    surahNumber: Int,
    surahNameAr: String,
    riwayah: String,
    category: String,
    qualityLabel: String,
    audioUrl: String,
    licenseVerified: Boolean,
    licenseSource: String,
    lastCheckedStatus: Int,
    isActive: Boolean
  ): Result<String> = runCatching {
    requireUserId()
    val docId = id?.takeIf { it.isNotBlank() } ?: "trk_${UUID.randomUUID().toString().take(10)}"
    val docRef = db.collection("audioTracks").document(docId)
    val existing = docRef.get().await()
    if (!existing.exists()) {
      val payload = mapOf(
        "reciterId" to reciterId.take(128),
        "reciterNameAr" to reciterNameAr.take(120),
        "surahNumber" to surahNumber.coerceIn(1, 114),
        "surahNameAr" to surahNameAr.take(80),
        "riwayah" to riwayah.take(80),
        "category" to category.take(80),
        "qualityLabel" to qualityLabel.take(40),
        "audioUrl" to audioUrl.take(500),
        "licenseVerified" to licenseVerified,
        "licenseSource" to licenseSource.take(300),
        "lastCheckedStatus" to lastCheckedStatus,
        "isActive" to isActive,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
      )
      docRef.set(payload).await()
    } else {
      docRef.update(
        mapOf(
          "reciterId" to reciterId.take(128),
          "reciterNameAr" to reciterNameAr.take(120),
          "surahNumber" to surahNumber.coerceIn(1, 114),
          "surahNameAr" to surahNameAr.take(80),
          "riwayah" to riwayah.take(80),
          "category" to category.take(80),
          "qualityLabel" to qualityLabel.take(40),
          "audioUrl" to audioUrl.take(500),
          "licenseVerified" to licenseVerified,
          "licenseSource" to licenseSource.take(300),
          "lastCheckedStatus" to lastCheckedStatus,
          "isActive" to isActive,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
    }
    docId
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.WRITE, "audioTracks")
  }

  suspend fun adminToggleTrackActive(trackId: String, isActive: Boolean): Result<Unit> = runCatching {
    requireUserId()
    db.collection("audioTracks").document(trackId).update(
      mapOf(
        "isActive" to isActive,
        "updatedAt" to FieldValue.serverTimestamp()
      )
    ).await()
    Unit
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.UPDATE, "audioTracks/$trackId")
  }

  suspend fun adminSaveIslamicContent(
    section: String,
    titleAr: String,
    bodyAr: String,
    sourceRef: String
  ): Result<String> = runCatching {
    requireUserId()
    val docId = "cnt_${UUID.randomUUID().toString().take(10)}"
    db.collection("islamicContent").document(docId).set(
      mapOf(
        "section" to section,
        "titleAr" to titleAr.take(150),
        "bodyAr" to bodyAr.take(12000),
        "sourceRef" to sourceRef.take(250),
        "isPublished" to true,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
      )
    ).await()
    docId
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.CREATE, "islamicContent")
  }

  suspend fun adminPublishAnnouncement(titleAr: String, bodyAr: String): Result<String> = runCatching {
    val adminUid = requireUserId()
    val docId = "ann_${UUID.randomUUID().toString().take(10)}"
    db.collection("announcements").document(docId).set(
      mapOf(
        "titleAr" to titleAr.take(150),
        "bodyAr" to bodyAr.take(1500),
        "isActive" to true,
        "createdByUid" to adminUid,
        "createdAt" to FieldValue.serverTimestamp()
      )
    ).await()
    docId
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.CREATE, "announcements")
  }

  suspend fun adminSaveAppConfig(
    latestVersionName: String,
    latestVersionCode: Int,
    minSupportedVersionCode: Int,
    releaseNotesAr: String,
    maintenanceMode: Boolean,
    proTitleAr: String = "MAMO PRO",
    proMonthlyPriceLabel: String = "3.99 $ / شهر",
    proYearlyPriceLabel: String = "24.99 $ / سنة",
    proRechargePriceAmount: Double = 10.0,
    proCurrency: String = "USD",
    proFeaturesAr: List<String> = emptyList(),
    proRechargeNotesAr: String = ""
  ): Result<Unit> = runCatching {
    requireUserId()
    val cleanFeatures = proFeaturesAr
      .map { it.trim().take(180) }
      .filter { it.isNotBlank() }
      .take(15)
    val payload = mapOf(
      "latestVersionName" to latestVersionName.ifBlank { "1.0.0" }.take(40),
      "latestVersionCode" to latestVersionCode.coerceAtLeast(1),
      "minSupportedVersionCode" to minSupportedVersionCode.coerceAtLeast(1),
      "releaseNotesAr" to releaseNotesAr.take(1500),
      "maintenanceMode" to maintenanceMode,
      "proTitleAr" to proTitleAr.ifBlank { "MAMO PRO" }.take(80),
      "proMonthlyPriceLabel" to proMonthlyPriceLabel.take(80),
      "proYearlyPriceLabel" to proYearlyPriceLabel.take(80),
      "proRechargePriceAmount" to proRechargePriceAmount.coerceIn(0.0, 100000.0),
      "proCurrency" to proCurrency.ifBlank { "USD" }.take(16),
      "proFeaturesAr" to cleanFeatures,
      "proRechargeNotesAr" to proRechargeNotesAr.take(600),
      "updatedAt" to FieldValue.serverTimestamp()
    )
    db.collection("appConfig").document("global").set(payload).await()
    Unit
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.WRITE, "appConfig/global")
  }

  suspend fun adminListTelemetryLogs(): Result<List<TelemetryLogItem>> = runCatching {
    requireUserId()
    db.collection("telemetryLogs").getWithCacheFallback()
      .toObjects(TelemetryLogItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
      .take(100)
  }.onFailure { e ->
    if (e is CancellationException) throw e
    handleFirestoreError(e, OperationType.LIST, "telemetryLogs")
  }

  companion object {
    const val ADMIN_EMAIL = "Mohammedmamo2003@gmail.com"

    fun normalizeAdminInviteId(email: String): String {
      val clean = email.trim().lowercase(Locale.US)
        .replace(Regex("[^a-z0-9]"), "_")
        .take(110)
      return "adm_${clean.ifBlank { "invite" }}"
    }

    fun evaluateOfflineAdminEligibility(
      currentUid: String?,
      currentEmail: String?,
      isEmailVerified: Boolean,
      settings: LocalAppSettings
    ): Boolean {
      if (currentUid.isNullOrBlank()) return false
      if (!currentEmail.isNullOrBlank() &&
        currentEmail.trim().equals(ADMIN_EMAIL, ignoreCase = true) &&
        isEmailVerified
      ) {
        return true
      }
      return settings.isOfflineAdminAttestedFor(
        uid = currentUid,
        email = currentEmail,
        isEmailVerified = isEmailVerified
      )
    }
  }
}
