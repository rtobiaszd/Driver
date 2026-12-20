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
import org.json.JSONObject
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

data class ParsedGitRelease(
  val tagName: String,
  val versionCode: Int,
  val versionName: String,
  val apkUrl: String,
  val releaseNotes: String,
  val sha256: String = "",
)

object AppUpdater {

  const val DEFAULT_GIT_REPO = "rtobiaszd/Driver"
  const val DEFAULT_RELEASE_ASSET_NAME = "mytinhos.apk"
  const val DEFAULT_APK_RELEASE_URL = "https://github.com/rtobiaszd/Driver/releases/latest/download/mytinhos.apk"
  const val DEFAULT_APK_RAW_URL = DEFAULT_APK_RELEASE_URL

  @Volatile
  private var cachedLocalApkSha256: String? = null

  fun resolveReleaseApkUrl(rawUrl: String?): String {
    val trimmed = rawUrl?.trim().orEmpty()
    if (trimmed.isBlank()) return DEFAULT_APK_RELEASE_URL
    if (trimmed.contains("raw.githubusercontent.com/", ignoreCase = true) &&
      trimmed.contains("ubertinho-motorista-cliente.apk", ignoreCase = true)
    ) {
      return DEFAULT_APK_RELEASE_URL
    }
    return trimmed
  }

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

  fun cleanDisplayVersionName(tagOrVersion: String): String {
    return tagOrVersion.trim()
      .removePrefix("v")
      .removePrefix("V")
      .replace(Regex("[-_]build[-_]?\\d+$", RegexOption.IGNORE_CASE), "")
      .trim()
      .ifBlank { tagOrVersion.trim().removePrefix("v").removePrefix("V") }
  }

  fun parseGitReleaseJson(jsonBody: String): ParsedGitRelease? {
    return try {
      val obj = JSONObject(jsonBody)
      if (obj.optBoolean("draft", false) || obj.optBoolean("prerelease", false)) {
        return null
      }
      val tag = obj.optString("tag_name").trim()
      if (tag.isBlank()) return null

      val body = obj.optString("body").orEmpty()
      val assets = obj.optJSONArray("assets")
      var preferredUrl = ""
      var preferredDigest = ""
      var fallbackUrl = ""
      var fallbackDigest = ""

      if (assets != null) {
        for (i in 0 until assets.length()) {
          val asset = assets.optJSONObject(i) ?: continue
          val name = asset.optString("name").trim()
          val downloadUrl = asset.optString("browser_download_url").trim()
          if (!name.endsWith(".apk", ignoreCase = true) || downloadUrl.isBlank()) continue
          val rawDigest = asset.optString("digest").trim()
          val digestHex = rawDigest.removePrefix("sha256:").trim().lowercase()
            .takeIf { it.length == 64 && it.all { ch -> ch.isDigit() || ch in 'a'..'f' } }
            .orEmpty()
          if (name.equals(DEFAULT_RELEASE_ASSET_NAME, ignoreCase = true)) {
            preferredUrl = downloadUrl
            preferredDigest = digestHex
            break
          } else if (fallbackUrl.isBlank()) {
            fallbackUrl = downloadUrl
            fallbackDigest = digestHex
          }
        }
      }

      val finalApkUrl = preferredUrl.ifBlank { fallbackUrl }
      if (finalApkUrl.isBlank()) return null

      val bodyCode = Regex("VERSION_CODE\\s*=\\s*(\\d+)", RegexOption.IGNORE_CASE)
        .find(body)
        ?.groupValues
        ?.getOrNull(1)
        ?.toIntOrNull()
        ?: 0
      val versionCode = if (bodyCode > 0) bodyCode else extractBuildCodeFromTag(tag)
      val versionName = cleanDisplayVersionName(tag)

      val bodySha = Regex("SHA256\\s*=\\s*([a-fA-F0-9]{64})", RegexOption.IGNORE_CASE)
        .find(body)
        ?.groupValues
        ?.getOrNull(1)
        ?.lowercase()
        .orEmpty()
      val finalSha = preferredDigest.ifBlank { fallbackDigest }.ifBlank { bodySha }

      val cleanNotes = body
        .replace(Regex("<!--[\\s\\S]*?-->"), "")
        .substringBefore("---")
        .trim()
        .takeIf { it.isNotBlank() && !it.contains("github", ignoreCase = true) }
        ?: "Nova versão do Mytinhos pronta para instalar."

      ParsedGitRelease(
        tagName = tag,
        versionCode = versionCode,
        versionName = versionName,
        apkUrl = finalApkUrl,
        releaseNotes = cleanNotes,
        sha256 = finalSha,
      )
    } catch (_: Exception) {
      null
    }
  }

  fun fetchLatestGitRelease(repoSlug: String = DEFAULT_GIT_REPO): ParsedGitRelease? {
    val slug = parseGitRepoSlug(repoSlug).ifBlank { DEFAULT_GIT_REPO }
    var conn: HttpURLConnection? = null
    return try {
      val apiUrl = "https://api.github.com/repos/$slug/releases/latest"
      conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 5000
        readTimeout = 5000
        instanceFollowRedirects = true
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("User-Agent", "Mytinhos-Android")
        setRequestProperty("Cache-Control", "no-cache")
      }
      if (conn.responseCode !in 200..299) return null
      val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
      parseGitReleaseJson(body)
    } catch (_: Exception) {
      null
    } finally {
      conn?.disconnect()
    }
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

  fun fetchRemoteApkHead(apkUrl: String = DEFAULT_APK_RELEASE_URL): RemoteApkHead {
    val cleanUrl = apkUrl.trim().ifBlank { DEFAULT_APK_RELEASE_URL }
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
    val repoSlug = firebaseRelease?.gitRepo?.trim().takeIf { !it.isNullOrBlank() } ?: DEFAULT_GIT_REPO
    val gitRelease = fetchLatestGitRelease(repoSlug)

    val localSha = computeInstalledApkSha256(context)
    val downloadedSha = context?.let { DriverPreferences.getLastInstalledUpdateSha(it) }.orEmpty()

    val gitHasNewer = gitRelease != null && isRemoteVersionNewer(
      localVersionCode = localVersionCode,
      localVersionName = localVersionName,
      remoteVersionCode = gitRelease.versionCode,
      remoteVersionName = gitRelease.versionName,
    )

    val firebaseHasNewer =
      firebaseRelease != null &&
        firebaseRelease.versionCode > 0 &&
        isRemoteVersionNewer(
          localVersionCode = localVersionCode,
          localVersionName = localVersionName,
          remoteVersionCode = firebaseRelease.versionCode,
          remoteVersionName = firebaseRelease.versionName,
        )

    if (!gitHasNewer && !firebaseHasNewer) {
      return@withContext null
    }

    val useGitRelease = when {
      gitHasNewer && !firebaseHasNewer -> true
      !gitHasNewer && firebaseHasNewer -> false
      else -> {
        val g = gitRelease!!
        val f = firebaseRelease!!
        isRemoteVersionNewer(
          localVersionCode = f.versionCode,
          localVersionName = f.versionName,
          remoteVersionCode = g.versionCode,
          remoteVersionName = g.versionName,
        ) || (g.versionCode == f.versionCode && g.apkUrl.isNotBlank())
      }
    }

    val chosenCode: Int
    val chosenName: String
    val chosenUrl: String
    val chosenNotes: String
    val knownSha: String

    if (useGitRelease && gitRelease != null) {
      chosenCode = maxOf(gitRelease.versionCode, localVersionCode)
      chosenName = gitRelease.versionName.ifBlank { "$chosenCode.0" }
      chosenUrl = gitRelease.apkUrl.ifBlank { DEFAULT_APK_RELEASE_URL }
      chosenNotes = gitRelease.releaseNotes
      knownSha = gitRelease.sha256
    } else {
      val f = firebaseRelease!!
      chosenCode = f.versionCode
      chosenName = f.versionName.takeIf { it.isNotBlank() } ?: "$chosenCode.0"
      chosenUrl = resolveReleaseApkUrl(f.apkUrl)
      chosenNotes = f.releaseNotes
        .takeIf { it.isNotBlank() && !it.contains("github", ignoreCase = true) }
        ?: "Nova versão do Mytinhos pronta para instalar."
      knownSha = gitRelease?.sha256.orEmpty()
    }

    val remoteSha = knownSha.ifBlank { fetchRemoteApkHead(chosenUrl).etagSha256 }

    if (remoteSha.isNotBlank() &&
      (remoteSha.equals(localSha, ignoreCase = true) ||
        remoteSha.equals(downloadedSha, ignoreCase = true))
    ) {
      return@withContext null
    }

    AvailableAppUpdate(
      versionCode = chosenCode,
      versionName = chosenName,
      apkUrl = chosenUrl,
      releaseNotes = chosenNotes,
      sourceLabel = "Atualização Oficial",
      autoDownload = false,
      remoteSha256 = remoteSha,
    )
  }

  fun startUpdateDownload(context: Context, update: AvailableAppUpdate): Boolean {
    val cleanUrl = resolveReleaseApkUrl(update.apkUrl)
    if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
      !cleanUrl.startsWith("https://", ignoreCase = true)
    ) {
      return false
    }

    if (cleanUrl.contains(".apk", ignoreCase = true)) {
      try {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        if (dm != null) {
          val safeVer = update.versionName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
          val request = DownloadManager.Request(Uri.parse(cleanUrl)).apply {
            setTitle("Mytinhos v${update.versionName}")
            setDescription("Baixando atualização do aplicativo")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setMimeType("application/vnd.android.package-archive")
            setDestinationInExternalPublicDir(
              Environment.DIRECTORY_DOWNLOADS,
              "mytinhos-v$safeVer.apk",
            )
          }
          dm.enqueue(request)
          if (update.remoteSha256.isNotBlank()) {
            DriverPreferences.setLastInstalledUpdateSha(context, update.remoteSha256)
          }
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
      if (update.remoteSha256.isNotBlank()) {
        DriverPreferences.setLastInstalledUpdateSha(context, update.remoteSha256)
      }
      true
    } catch (_: Exception) {
      false
    }
  }
}
