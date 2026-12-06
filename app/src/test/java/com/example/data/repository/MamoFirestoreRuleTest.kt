package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.UUID

class MamoFirestoreRuleTest : FirestoreEmulatorTestBase() {

  @Test
  fun userProfile_createAndReadAndBookmark_succeedsForOwner() = runBlocking {
    val uid = signInTestUser("owner_${UUID.randomUUID().toString().take(8)}@test.com")
    val repo = FirestoreRepository(firestore, auth)

    val profileResult = withTimeout(TIMEOUT_MS) {
      repo.ensureUserProfile("المستخدم التجريبي", auth.currentUser?.email.orEmpty())
    }
    assertTrue(profileResult.isSuccess)
    assertFalse(profileResult.getOrThrow().isPro)

    val bmResult = withTimeout(TIMEOUT_MS) {
      repo.addBookmark("quran", "1_1", "الفاتحة ١", "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", 1, 1)
    }
    assertTrue(bmResult.isSuccess)

    val bookmarks = withTimeout(FLOW_TIMEOUT_MS) {
      repo.observeBookmarks(uid).first { it.isNotEmpty() }
    }
    assertTrue(bookmarks.any { it.refKey == "1_1" })
  }

  @Test
  fun userProfile_crossUserAccess_failsWithPermissionDenied() = runBlocking {
    val aliceUid = signInTestUser("alice_${UUID.randomUUID().toString().take(8)}@test.com")
    val aliceRepo = FirestoreRepository(firestore, auth)
    withTimeout(TIMEOUT_MS) {
      aliceRepo.ensureUserProfile("Alice", auth.currentUser?.email.orEmpty()).getOrThrow()
    }

    signInTestUser("bob_${UUID.randomUUID().toString().take(8)}@test.com")
    val bobRepo = FirestoreRepository(firestore, auth)
    try {
      withTimeout(FLOW_TIMEOUT_MS) {
        bobRepo.observeBookmarks(aliceUid).first()
      }
      fail("Expected PERMISSION_DENIED on cross-user bookmark read")
    } catch (e: Exception) {
      val fsErr = e.unwrapFirestoreException()
      assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsErr?.code)
    }
  }

  @Test
  fun unauthenticatedCaller_observeReciters_failsWithPermissionDenied() = runBlocking {
    auth.signOut()
    try {
      withTimeout(TIMEOUT_MS) {
        firestore.collection("reciters").whereEqualTo("isActive", true).get().await()
      }
      fail("Expected PERMISSION_DENIED for unauthenticated caller")
    } catch (e: Exception) {
      val fsErr = e.unwrapFirestoreException() ?: (e as? FirebaseFirestoreException)
      assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsErr?.code)
    }
  }

  @Test
  fun regularUser_cannotListUsersOrWriteReciter() = runBlocking {
    signInTestUser("regular_${UUID.randomUUID().toString().take(8)}@test.com")
    val repo = FirestoreRepository(firestore, auth)

    val listUsers = withTimeout(TIMEOUT_MS) { repo.adminListAllUsers() }
    assertTrue(listUsers.isFailure)
    assertEquals(
      FirebaseFirestoreException.Code.PERMISSION_DENIED,
      listUsers.exceptionOrNull()?.unwrapFirestoreException()?.code
    )

    val saveReciter = withTimeout(TIMEOUT_MS) {
      repo.adminSaveReciter(
        id = null,
        nameAr = "قارئ غير مصرح",
        nameEn = "Unauthorized",
        riwayah = "حفص",
        category = "المصحف المرتل",
        serverBaseUrl = "https://server8.mp3quran.net/afs/",
        imageUrl = null,
        licenseNote = "test",
        isActive = true
      )
    }
    assertTrue(saveReciter.isFailure)
    assertEquals(
      FirebaseFirestoreException.Code.PERMISSION_DENIED,
      saveReciter.exceptionOrNull()?.unwrapFirestoreException()?.code
    )
  }

  private companion object {
    const val TIMEOUT_MS = 6000L
    const val FLOW_TIMEOUT_MS = 4000L
  }
}
