package com.example.util

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

data class AppSigningFingerprintsInfo(
  val packageName: String,
  val sha1List: List<String>,
  val sha256List: List<String>,
  val firebaseProjectId: String = "",
  val webClientId: String = ""
) {
  val primarySha1: String
    get() = sha1List.firstOrNull().orEmpty()

  val primarySha256: String
    get() = sha256List.firstOrNull().orEmpty()

  val hasFingerprints: Boolean
    get() = sha1List.isNotEmpty() || sha256List.isNotEmpty()

  fun formatCombinedReport(isArabic: Boolean): String {
    return buildString {
      appendLine(if (isArabic) "بيانات بصمات Firebase للتطبيق:" else "Firebase App Signing Fingerprints:")
      appendLine("Package Name: $packageName")
      if (sha1List.isNotEmpty()) {
        sha1List.forEachIndexed { idx, sha ->
          val suffix = if (sha1List.size > 1) " #${idx + 1}" else ""
          appendLine("SHA-1$suffix: $sha")
        }
      }
      if (sha256List.isNotEmpty()) {
        sha256List.forEachIndexed { idx, sha ->
          val suffix = if (sha256List.size > 1) " #${idx + 1}" else ""
          appendLine("SHA-256$suffix: $sha")
        }
      }
      if (firebaseProjectId.isNotBlank()) {
        appendLine("Firebase Project ID: $firebaseProjectId")
      }
    }.trim()
  }
}

object AppSigningFingerprintHelper {

  fun extract(context: Context): AppSigningFingerprintsInfo {
    val pkgName = context.packageName.orEmpty()
    val sha1Set = linkedSetOf<String>()
    val sha256Set = linkedSetOf<String>()

    runCatching {
      val pm = context.packageManager
      val rawSignatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val pkgInfo = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNING_CERTIFICATES)
        val signingInfo = pkgInfo.signingInfo
        when {
          signingInfo == null -> emptyArray()
          signingInfo.hasMultipleSigners() -> signingInfo.apkContentsSigners
          else -> signingInfo.signingCertificateHistory
        }
      } else {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(pkgName, PackageManager.GET_SIGNATURES).signatures
      }

      rawSignatures?.forEach { sig ->
        val certBytes = sig?.toByteArray() ?: return@forEach
        if (certBytes.isEmpty()) return@forEach
        sha1Set.add(computeHexDigest(certBytes, "SHA-1"))
        sha256Set.add(computeHexDigest(certBytes, "SHA-256"))
      }
    }

    val projectId = resolveStringResource(context, "project_id")
    val webClientId = resolveStringResource(context, "default_web_client_id")

    return AppSigningFingerprintsInfo(
      packageName = pkgName,
      sha1List = sha1Set.toList(),
      sha256List = sha256Set.toList(),
      firebaseProjectId = projectId,
      webClientId = webClientId
    )
  }

  fun computeHexDigest(bytes: ByteArray, algorithm: String): String {
    val digest = MessageDigest.getInstance(algorithm).digest(bytes)
    return formatFingerprintBytes(digest)
  }

  fun formatFingerprintBytes(digest: ByteArray): String {
    return digest.joinToString(":") { byte ->
      "%02X".format(byte.toInt() and 0xFF)
    }
  }

  private fun resolveStringResource(context: Context, name: String): String {
    return runCatching {
      val resId = context.resources.getIdentifier(name, "string", context.packageName)
      if (resId != 0) context.getString(resId) else ""
    }.getOrDefault("")
  }
}
