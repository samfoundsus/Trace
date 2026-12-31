package com.example.data.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data class UpdateAvailable(
        val version: String,
        val downloadUrl: String
    ) : UpdateCheckResult
    data object Unavailable : UpdateCheckResult
}

object UpdateChecker {
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 10_000
    const val AUTO_CHECK_INTERVAL_MS: Long = 24L * 60L * 60L * 1_000L

    suspend fun checkForUpdate(
        githubRepo: String,
        currentVersionName: String
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val repo = githubRepo.trim()
        if (repo.isEmpty()) return@withContext UpdateCheckResult.Unavailable

        var connection: HttpURLConnection? = null
        try {
            val url = URL("https://api.github.com/repos/$repo/releases/latest")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
            }

            if (connection.responseCode !in 200..299) {
                return@withContext UpdateCheckResult.Unavailable
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            parseLatestRelease(body, currentVersionName)
        } catch (_: Exception) {
            UpdateCheckResult.Unavailable
        } finally {
            connection?.disconnect()
        }
    }

    internal fun parseLatestRelease(
        jsonBody: String,
        currentVersionName: String
    ): UpdateCheckResult {
        return try {
            val root = JSONObject(jsonBody)
            val tagName = root.optString("tag_name", "").trim()
            val remoteVersion = tagName.removePrefix("v").removePrefix("V").trim()
            if (remoteVersion.isEmpty()) return UpdateCheckResult.Unavailable

            val apkUrl = findFirstApkDownloadUrl(root) ?: return UpdateCheckResult.Unavailable
            if (isNewerVersion(remote = remoteVersion, current = currentVersionName)) {
                UpdateCheckResult.UpdateAvailable(
                    version = remoteVersion,
                    downloadUrl = apkUrl
                )
            } else {
                UpdateCheckResult.UpToDate
            }
        } catch (_: Exception) {
            UpdateCheckResult.Unavailable
        }
    }

    private fun findFirstApkDownloadUrl(root: JSONObject): String? {
        val assets = root.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "")
            val url = asset.optString("browser_download_url", "").trim()
            if (name.endsWith(".apk", ignoreCase = true) && url.isNotEmpty()) {
                return url
            }
        }
        return null
    }

    fun isNewerVersion(remote: String, current: String): Boolean {
        val remoteParts = parseSemver(remote) ?: return false
        val currentParts = parseSemver(current) ?: return false
        for (i in 0..2) {
            if (remoteParts[i] != currentParts[i]) {
                return remoteParts[i] > currentParts[i]
            }
        }
        return false
    }

    fun parseSemver(raw: String): IntArray? {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        val match = SEMVER_REGEX.matchEntire(cleaned) ?: return null
        val major = match.groupValues[1].toIntOrNull() ?: return null
        val minor = match.groupValues[2].toIntOrNull() ?: return null
        val patch = match.groupValues[3].toIntOrNull() ?: return null
        return intArrayOf(major, minor, patch)
    }

    private val SEMVER_REGEX = Regex("^(\\d+)\\.(\\d+)\\.(\\d+)$")
}
