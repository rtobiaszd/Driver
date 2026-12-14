package com.example.data

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import com.example.BuildConfig
import com.example.firebase.FirestoreAppRelease
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class AvailableAppUpdate(
  val versionCode: Int,
  val versionName: String,
  val apkUrl: String,
  val releaseNotes: String,
  val sourceLabel: String,
  val autoDownload: Boolean,
  val remoteSha256: String = "",
)

data class RemoteApkHead(
  val etagSha256: String = "",
  val contentLength: Long = -1L,
)

object AppUpdater {

  const val DEFAULT_GIT_REPO = "rtobiaszd/Driver"
  const val DEFAULT_APK_RAW_URL = "https://raw.githubusercontent.com/rtobiaszd/Driver/main/ubertinho-motorista-cliente.apk"

  @Volatile
  private var cachedLocalApkSha256: String? = null

  fun parseGitRepoSlug(rawInput: String): String {
    val trimmed = rawInput.trim().removeSuffix("/")
    if (trimmed.isEmpty()) return ""
    if (trimmed.startsWith("https://github.com/", ignoreCase = true) ||
      trimmed.startsWith("http://github.com/", ignoreCase = true)
    ) {
      val path = Uri.parse(trimmed).path?.trim('/') ?: return ""
      val parts = path.split("/").filter { it.isNotBlank() }
      return if (parts.size >= 2) "${parts[0]}/${parts[1]}" else ""
    }
    val parts = trimmed.split("/").filter { it.isNotBlank() }
    return if (parts.size == 2 && !trimmed.contains("://")) "${parts[0]}/${parts[1]}" else ""
  }

  fun parseVersionParts(versionStr: String): List<Int> {
    val cleaned = versionStr.trim()
      .removePrefix("v")
      .removePrefix("V")
      .substringBefore("-")
      .substringBefore("+")
    val nums = Regex("\\d+").findAll(cleaned).mapNotNull { it.value.toIntOrNull() }.toList()
    return if (nums.isEmpty()) listOf(0) else nums
  }

  fun extractBuildCodeFromTag(tag: String): Int {
    val match = Regex("build[-_ ]?(\\d+)", RegexOption.IGNORE_CASE).find(tag)
    if (match != null) {
      return match.groupValues[1].toIntOrNull() ?: 0
    }
    val parts = parseVersionParts(tag)
    return if (parts.size == 1 && parts[0] > 0) parts[0] else 0
  }

  fun isRemoteVersionNewer(
    localVersionCode: Int,
    localVersionName: String,
    remoteVersionCode: Int,
    remoteVersionName: String,
  ): Boolean {
    if (remoteVersionCode > localVersionCode && remoteVersionCode > 0) return true
    val remoteParts = parseVersionParts(remoteVersionName)
    val localParts = parseVersionParts(localVersionName)
    val maxLen = maxOf(remoteParts.size, localParts.size)
    for (i in 0 until maxLen) {
      val r = remoteParts.getOrElse(i) { 0 }
      val l = localParts.getOrElse(i) { 0 }
      if (r > l) return true
      if (r < l) return false
    }
    return false
  }

  fun computeInstalledApkSha256(context: Context?): String {
    if (context == null) return ""
    cachedLocalApkSha256?.let { if (it.isNotBlank()) return it }
    return try {
      val sourcePath = context.applicationInfo?.sourceDir ?: return ""
      val file = File(sourcePath)
      if (!file.exists() || !file.isFile) return ""
      val digest = MessageDigest.getInstance("SHA-256")
      file.inputStream().use { input ->
        val buffer = ByteArray(16 * 1024)
        var read = input.read(buffer)
        while (read > 0) {
          digest.update(buffer, 0, read)
          read = input.read(buffer)
        }
      }
      val hex = digest.digest().joinToString("") { "%02x".format(it) }
      cachedLocalApkSha256 = hex
      hex
    } catch (_: Exception) {
      ""
    }
  }

  fun fetchRemoteApkHead(apkUrl: String = DEFAULT_APK_RAW_URL): RemoteApkHead {
    val cleanUrl = apkUrl.trim().ifBlank { DEFAULT_APK_RAW_URL }
    var conn: HttpURLConnection? = null
    return try {
      conn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "HEAD"
        connectTimeout = 5000
        readTimeout = 5000
        instanceFollowRedirects = true
        setRequestProperty("Cache-Control", "no-cache")
      }
      if (conn.responseCode !in 200..399) return RemoteApkHead()
      val rawEtag = conn.getHeaderField("ETag")?.trim()?.trim('"')?.removePrefix("W/\"")?.trim('"').orEmpty()
      val len = conn.getHeaderFieldLong("Content-Length", -1L)
      RemoteApkHead(
        etagSha256 = if (rawEtag.length == 64 && rawEtag.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }) rawEtag.lowercase() else "",
        contentLength = len,
      )
    } catch (_: Exception) {
      RemoteApkHead()
    } finally {
      conn?.disconnect()
    }
  }

  suspend fun checkLatestUpdate(
    firebaseRelease: FirestoreAppRelease?,
    localVersionCode: Int = BuildConfig.VERSION_CODE,
    localVersionName: String = BuildConfig.VERSION_NAME,
    context: Context? = null,
  ): AvailableAppUpdate? = withContext(Dispatchers.IO) {
    val apkUrl = firebaseRelease?.apkUrl?.trim().takeIf { !it.isNullOrBlank() } ?: DEFAULT_APK_RAW_URL
    val localSha = computeInstalledApkSha256(context)
    val downloadedSha = context?.let { DriverPreferences.getLastInstalledUpdateSha(it) }.orEmpty()
    val remoteHead = fetchRemoteApkHead(apkUrl)

    // If the APK hosted at apkUrl is byte-for-byte identical to the installed APK (or already downloaded),
    // the device is already up to date — never show false update prompts.
    if (remoteHead.etagSha256.isNotBlank() &&
      (remoteHead.etagSha256.equals(localSha, ignoreCase = true) ||
        remoteHead.etagSha256.equals(downloadedSha, ignoreCase = true))
    ) {
      return@withContext null
    }

    val releaseHasNewerVersion =
      firebaseRelease != null &&
        firebaseRelease.versionCode > 0 &&
        isRemoteVersionNewer(
          localVersionCode = localVersionCode,
          localVersionName = localVersionName,
          remoteVersionCode = firebaseRelease.versionCode,
          remoteVersionName = firebaseRelease.versionName,
        )

    if (!releaseHasNewerVersion) {
      return@withContext null
    }

    val effectiveCode = maxOf(localVersionCode + 1, firebaseRelease!!.versionCode)
    val effectiveName = firebaseRelease.versionName.takeIf { it.isNotBlank() } ?: "$effectiveCode.0"
    val cleanNotes = firebaseRelease.releaseNotes
      .takeIf { it.isNotBlank() && !it.contains("github", ignoreCase = true) }
      ?: "Nova versão do Ubertinho pronta para instalar."

    AvailableAppUpdate(
      versionCode = effectiveCode,
      versionName = effectiveName,
      apkUrl = apkUrl,
      releaseNotes = cleanNotes,
      sourceLabel = "Atualização Oficial",
      autoDownload = false,
      remoteSha256 = remoteHead.etagSha256,
    )
  }

  fun startUpdateDownload(context: Context, update: AvailableAppUpdate): Boolean {
    val cleanUrl = update.apkUrl.trim().ifBlank { DEFAULT_APK_RAW_URL }
    if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
      !cleanUrl.startsWith("https://", ignoreCase = true)
    ) {
      return false
    }

    if (update.remoteSha256.isNotBlank()) {
      DriverPreferences.setLastInstalledUpdateSha(context, update.remoteSha256)
    }

    if (cleanUrl.contains(".apk", ignoreCase = true)) {
      try {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        if (dm != null) {
          val safeVer = update.versionName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
          val request = DownloadManager.Request(Uri.parse(cleanUrl)).apply {
            setTitle("Ubertinho v${update.versionName}")
            setDescription("Baixando atualização do aplicativo")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setMimeType("application/vnd.android.package-archive")
            setDestinationInExternalPublicDir(
              Environment.DIRECTORY_DOWNLOADS,
              "ubertinho-v$safeVer.apk",
            )
          }
          dm.enqueue(request)
          return true
        }
      } catch (_: Exception) {
      }
    }

    return try {
      val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
      true
    } catch (_: Exception) {
      false
    }
  }
}
