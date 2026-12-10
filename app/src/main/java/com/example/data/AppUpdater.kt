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
import java.net.HttpURLConnection
import java.net.URL

data class AvailableAppUpdate(
  val versionCode: Int,
  val versionName: String,
  val apkUrl: String,
  val releaseNotes: String,
  val sourceLabel: String,
  val autoDownload: Boolean,
)

object AppUpdater {

  const val DEFAULT_GITHUB_REPO_URL = "https://github.com/rtobiaszd/Driver"
  const val DEFAULT_GIT_REPO = "rtobiaszd/Driver"
  const val DEFAULT_BRANCH = "main"
  const val DEFAULT_APK_FILENAME = "ubertinho-motorista-cliente.apk"
  const val DEFAULT_APK_RAW_URL = "https://raw.githubusercontent.com/rtobiaszd/Driver/main/ubertinho-motorista-cliente.apk"
  const val DEFAULT_APK_GITHUB_URL = "https://github.com/rtobiaszd/Driver/raw/main/ubertinho-motorista-cliente.apk"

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

  suspend fun checkLatestUpdate(
    firebaseRelease: FirestoreAppRelease?,
    localVersionCode: Int = BuildConfig.VERSION_CODE,
    localVersionName: String = BuildConfig.VERSION_NAME,
  ): AvailableAppUpdate? = withContext(Dispatchers.IO) {
    val candidates = mutableListOf<AvailableAppUpdate>()

    val repoSlug = parseGitRepoSlug(firebaseRelease?.gitRepo.orEmpty().ifBlank { DEFAULT_GIT_REPO }).ifBlank { DEFAULT_GIT_REPO }
    val apkUrl = firebaseRelease?.apkUrl?.trim().takeIf { !it.isNullOrBlank() } ?: DEFAULT_APK_RAW_URL

    if (firebaseRelease != null && firebaseRelease.versionCode > 0) {
      if (isRemoteVersionNewer(
          localVersionCode = localVersionCode,
          localVersionName = localVersionName,
          remoteVersionCode = firebaseRelease.versionCode,
          remoteVersionName = firebaseRelease.versionName,
        )
      ) {
        candidates.add(
          AvailableAppUpdate(
            versionCode = firebaseRelease.versionCode.coerceAtLeast(localVersionCode + 1),
            versionName = firebaseRelease.versionName.ifBlank { "Nova Build" },
            apkUrl = apkUrl,
            releaseNotes = firebaseRelease.releaseNotes.ifBlank { "Nova versão publicada no GitHub ($repoSlug)." },
            sourceLabel = "GitHub ($repoSlug)",
            autoDownload = firebaseRelease.autoUpdateEnabled,
          ),
        )
      }
    }

    if (repoSlug.isNotBlank()) {
      val gitCandidate = fetchGitHubLatestRelease(repoSlug, firebaseRelease?.autoUpdateEnabled ?: true)
      if (gitCandidate != null &&
        isRemoteVersionNewer(
          localVersionCode = localVersionCode,
          localVersionName = localVersionName,
          remoteVersionCode = gitCandidate.versionCode,
          remoteVersionName = gitCandidate.versionName,
        )
      ) {
        candidates.add(gitCandidate)
      }
    }

    candidates.maxWithOrNull(
      compareBy<AvailableAppUpdate> { it.versionCode }
        .thenComparator { a, b ->
          if (isRemoteVersionNewer(0, a.versionName, 0, b.versionName)) -1 else 1
        },
    )
  }

  private fun fetchGitHubLatestRelease(repoSlug: String, autoDownload: Boolean): AvailableAppUpdate? {
    var conn: HttpURLConnection? = null
    return try {
      val url = URL("https://api.github.com/repos/$repoSlug/releases/latest")
      conn = (url.openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 6000
        readTimeout = 6000
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("User-Agent", "Ubertinho-Android-Updater")
      }
      if (conn.responseCode !in 200..299) return null
      val body = conn.inputStream.bufferedReader().use { it.readText() }
      val json = JSONObject(body)
      val tag = json.optString("tag_name", "").trim()
      val releaseName = json.optString("name", tag).ifBlank { tag }
      val notes = json.optString("body", "").take(300)
      val htmlUrl = json.optString("html_url", "")
      var apkUrl = ""
      val assets = json.optJSONArray("assets")
      if (assets != null) {
        for (i in 0 until assets.length()) {
          val asset = assets.optJSONObject(i) ?: continue
          val assetName = asset.optString("name", "")
          val downloadUrl = asset.optString("browser_download_url", "")
          if (assetName.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotBlank()) {
            apkUrl = downloadUrl
            break
          }
        }
      }
      val resolvedUrl = apkUrl.ifBlank { htmlUrl }
      if (resolvedUrl.isBlank()) return null

      val parsedCode = extractBuildCodeFromTag(tag)
      AvailableAppUpdate(
        versionCode = parsedCode,
        versionName = releaseName.removePrefix("v").removePrefix("V").ifBlank { tag },
        apkUrl = resolvedUrl,
        releaseNotes = notes.ifBlank { "Nova release no GitHub ($tag)." },
        sourceLabel = "Git ($repoSlug)",
        autoDownload = autoDownload,
      )
    } catch (_: Exception) {
      null
    } finally {
      conn?.disconnect()
    }
  }

  fun startUpdateDownload(context: Context, update: AvailableAppUpdate): Boolean {
    val cleanUrl = update.apkUrl.trim()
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
            setTitle("Ubertinho v${update.versionName}")
            setDescription("Baixando atualização automática (${update.sourceLabel})")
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
