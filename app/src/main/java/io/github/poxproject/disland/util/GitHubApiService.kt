/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
// Modified for Disland by POX Project, 2026

package io.github.poxproject.disland.util

import io.github.poxproject.disland.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class GitHubRelease(
    val tagName: String,
    val name: String,
    val body: String,
    val htmlUrl: String,
    val publishedAt: String,
    val isNewer: Boolean,
    val downloadUrl: String?
)

data class GitHubRepoStats(
    val stars: Int,
    val forks: Int,
    val watchers: Int,
    val openIssues: Int,
    val defaultBranch: String,
    val licenseName: String
)

object GitHubApiService {

    private const val REPO_OWNER = "POX-project"
    private const val REPO_NAME = "disland"
    private const val BASE_URL = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME"
    private const val CONNECT_TIMEOUT_MS = 6000
    private const val READ_TIMEOUT_MS = 6000
    private const val USER_AGENT = "Disland-App"

    /**
     * Fetches the latest public release from GitHub without sending any user data.
     */
    suspend fun getLatestRelease(currentVersion: String = BuildConfig.VERSION_NAME): Result<GitHubRelease> = withContext(Dispatchers.IO) {
        runCatching {
            val jsonStr = makeHttpGet("$BASE_URL/releases/latest")
            val json = JSONObject(jsonStr)
            val tagName = json.optString("tag_name", "")
            val name = json.optString("name", tagName)
            val body = json.optString("body", "")
            val htmlUrl = json.optString("html_url", "https://github.com/$REPO_OWNER/$REPO_NAME/releases")
            val publishedAt = json.optString("published_at", "")

            var downloadUrl: String? = null
            val assets = json.optJSONArray("assets")
            if (assets != null && assets.length() > 0) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val assetName = asset.optString("name", "")
                    if (assetName.endsWith(".apk", ignoreCase = true)) {
                        downloadUrl = asset.optString("browser_download_url").takeIf { it.isNotBlank() }
                        break
                    }
                }
            }

            val isNewer = isNewerVersion(tagName, currentVersion)

            GitHubRelease(
                tagName = tagName,
                name = name,
                body = body,
                htmlUrl = htmlUrl,
                publishedAt = publishedAt,
                isNewer = isNewer,
                downloadUrl = downloadUrl ?: htmlUrl
            )
        }
    }

    /**
     * Fetches repository statistics (Stars, Forks, Issues, etc.).
     */
    suspend fun getRepoStats(): Result<GitHubRepoStats> = withContext(Dispatchers.IO) {
        runCatching {
            val jsonStr = makeHttpGet(BASE_URL)
            val json = JSONObject(jsonStr)
            val stars = json.optInt("stargazers_count", 0)
            val forks = json.optInt("forks_count", 0)
            val watchers = json.optInt("watchers_count", 0)
            val openIssues = json.optInt("open_issues_count", 0)
            val defaultBranch = json.optString("default_branch", "main")
            val licenseObj = json.optJSONObject("license")
            val licenseName = licenseObj?.optString("spdx_id", "GPL-3.0") ?: "GPL-3.0"

            GitHubRepoStats(
                stars = stars,
                forks = forks,
                watchers = watchers,
                openIssues = openIssues,
                defaultBranch = defaultBranch,
                licenseName = licenseName
            )
        }
    }

    /**
     * Determines whether the remote version tag is strictly newer than the current local version.
     */
    fun isNewerVersion(remoteTag: String, localVersion: String): Boolean {
        val cleanRemote = remoteTag.trim().removePrefix("v").removePrefix("V").split("-").firstOrNull().orEmpty()
        val cleanLocal = localVersion.trim().removePrefix("v").removePrefix("V").split("-").firstOrNull().orEmpty()

        val remoteParts = cleanRemote.split(".").mapNotNull { it.toIntOrNull() }
        val localParts = cleanLocal.split(".").mapNotNull { it.toIntOrNull() }

        if (remoteParts.isEmpty() || localParts.isEmpty()) return false

        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }

    private fun makeHttpGet(urlString: String): String {
        val url = URL(urlString)
        // Feature-preserving: normal api.github.com calls work unchanged.
        // Only blocks unexpected hosts / redirect targets to prevent exfiltration.
        require(url.protocol == "https") { "Only HTTPS allowed" }
        require(url.host == "api.github.com") { "Unexpected host: ${url.host}" }
        val connection = url.openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = "GET"
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.setRequestProperty("User-Agent", USER_AGENT)
            connection.setRequestProperty("Accept", "application/vnd.github.v3+json")
            connection.instanceFollowRedirects = false

            var responseCode = connection.responseCode
            // Follow redirects manually, only within github.com HTTPS hosts (preserves CDN redirects).
            var redirects = 0
            while (responseCode in 300..399 && redirects < 3) {
                val location = connection.getHeaderField("Location") ?: break
                val next = URL(url, location)
                require(next.protocol == "https") { "Redirect to non-HTTPS blocked" }
                require(next.host == "api.github.com" || next.host.endsWith(".github.com")) {
                    "Redirect to unexpected host blocked: ${next.host}"
                }
                connection.disconnect()
                return makeHttpGet(next.toString())
            }

            if (responseCode !in 200..299) {
                val errorStream = connection.errorStream
                val errorText = errorStream?.bufferedReader()?.use { it.readText().take(2048) }.orEmpty()
                throw IllegalStateException("GitHub API error HTTP $responseCode: $errorText")
            }

            // Cap response at 1MB (normal release JSON is a few KB) — prevents OOM,
            // preserves all legitimate GitHub payloads.
            connection.inputStream.bufferedReader().use { reader ->
                val sb = StringBuilder()
                val buf = CharArray(8192)
                var total = 0
                while (true) {
                    val n = reader.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > 1024 * 1024) throw IllegalStateException("GitHub response too large")
                    sb.append(buf, 0, n)
                }
                sb.toString()
            }
        } finally {
            connection.disconnect()
        }
    }
}
