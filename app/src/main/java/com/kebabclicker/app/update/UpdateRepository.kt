package com.kebabclicker.app.update

import com.kebabclicker.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Fetches release information from the GitHub Releases API and compares it
 * against the installed build to decide whether an update is available.
 *
 * Uses only standard Java/Android networking — no third-party HTTP client.
 */
object UpdateRepository {

    suspend fun checkForUpdate(
        channel: UpdateChannel = UpdateConfig.DEFAULT_CHANNEL,
        installedVersionName: String = BuildConfig.VERSION_NAME,
        installedVersionCode: Int = BuildConfig.VERSION_CODE,
        fetcher: (String) -> String? = ::httpGet,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val releases = fetchReleases(channel, fetcher)
                ?: return@withContext UpdateCheckResult.Error("Could not reach GitHub Releases")

            val release = UpdateVersion.selectReleaseForChannel(releases, channel)
                ?: return@withContext UpdateCheckResult.UpToDate

            val apkAsset = release.assets.firstOrNull { UpdateVersion.isKebabApkAsset(it.name) }
                ?: return@withContext UpdateCheckResult.Error("No APK asset found in release ${release.tagName}")

            if (!apkAsset.downloadUrl.startsWith("https://", ignoreCase = true)) {
                return@withContext UpdateCheckResult.Error("Insecure download URL rejected")
            }

            val explicitCode = UpdateVersion.extractExplicitVersionCode(release.body)
            val isNewer = UpdateVersion.isNewer(
                installedVersionName = installedVersionName,
                installedVersionCode = installedVersionCode,
                remoteVersionName = release.versionName,
                explicitRemoteVersionCode = explicitCode,
            )

            if (!isNewer) {
                return@withContext UpdateCheckResult.UpToDate
            }

            val semver = UpdateVersion.parseSemVer(release.versionName)
            val derivedCode = explicitCode
                ?: semver?.let { it.major * 10_000 + it.minor * 100 + it.patch }
                ?: 0

            UpdateCheckResult.Available(
                UpdateInfo(
                    versionName = release.versionName,
                    versionCode = derivedCode,
                    tagName = release.tagName,
                    downloadUrl = apkAsset.downloadUrl,
                    changelog = release.body.trim(),
                    isPreRelease = release.isPreRelease,
                    publishedAt = release.publishedAt,
                )
            )
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Unknown network error")
        }
    }

    private fun fetchReleases(
        channel: UpdateChannel,
        fetcher: (String) -> String?,
    ): List<ReleaseDto>? {
        return when (channel) {
            UpdateChannel.STABLE -> {
                val body = fetcher(UpdateConfig.RELEASES_LATEST) ?: return null
                listOf(parseRelease(JSONObject(body)))
            }
            UpdateChannel.BETA -> {
                val body = fetcher(UpdateConfig.RELEASES_ALL) ?: return null
                val array = JSONArray(body)
                (0 until array.length()).map { parseRelease(array.getJSONObject(it)) }
            }
        }
    }

    fun parseRelease(obj: JSONObject): ReleaseDto {
        val tag = obj.optString("tag_name", "")
        val assets = parseAssets(obj.optJSONArray("assets"))
        return ReleaseDto(
            tagName = tag,
            versionName = UpdateVersion.tagToVersionName(tag),
            body = obj.optString("body", ""),
            isPreRelease = obj.optBoolean("prerelease", false),
            isDraft = obj.optBoolean("draft", false),
            publishedAt = obj.optString("published_at", ""),
            assets = assets,
        )
    }

    private fun parseAssets(arr: JSONArray?): List<ReleaseAsset> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            ReleaseAsset(
                name = o.optString("name", ""),
                downloadUrl = o.optString("browser_download_url", ""),
            )
        }
    }

    private fun httpGet(urlString: String): String? {
        if (!urlString.startsWith("https://", ignoreCase = true)) return null
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = UpdateConfig.CONNECT_TIMEOUT_MS.toInt()
            readTimeout = UpdateConfig.READ_TIMEOUT_MS.toInt()
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", UpdateConfig.USER_AGENT)
        }
        return try {
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
