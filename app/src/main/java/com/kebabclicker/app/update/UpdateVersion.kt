package com.kebabclicker.app.update

/**
 * Pure semantic version parsing, comparison, and release-selection logic.
 * Kept free of Android framework dependencies so it can be unit-tested directly on JVM.
 */
data class SemVer(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val preRelease: String? = null,
) : Comparable<SemVer> {

    override fun compareTo(other: SemVer): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        if (patch != other.patch) return patch.compareTo(other.patch)

        // Stable release (null preRelease) is newer than any pre-release of the same M.m.p
        return when {
            preRelease == null && other.preRelease == null -> 0
            preRelease == null -> 1
            other.preRelease == null -> -1
            else -> preRelease.compareTo(other.preRelease, ignoreCase = true)
        }
    }
}

data class ReleaseAsset(
    val name: String,
    val downloadUrl: String,
)

data class ReleaseDto(
    val tagName: String,
    val versionName: String,
    val body: String,
    val isPreRelease: Boolean,
    val isDraft: Boolean,
    val publishedAt: String,
    val assets: List<ReleaseAsset>,
)

object UpdateVersion {

    private val SEMVER_REGEX = Regex("""v?(\d+)\.(\d+)\.(\d+)(?:[\s\-_]+([A-Za-z0-9.\-]+))?""")
    private val VERSION_CODE_REGEX = Regex("""versionCode[:\s]+(\d+)""", RegexOption.IGNORE_CASE)

    /** Parses strings like "0.1.0 BETA", "v0.2.0-beta", "1.0.0" into [SemVer]. */
    fun parseSemVer(raw: String): SemVer? {
        val m = SEMVER_REGEX.find(raw.trim()) ?: return null
        val major = m.groupValues[1].toIntOrNull() ?: return null
        val minor = m.groupValues[2].toIntOrNull() ?: return null
        val patch = m.groupValues[3].toIntOrNull() ?: return null
        val pre = m.groupValues[4].trim().takeIf { it.isNotEmpty() }
        return SemVer(major, minor, patch, pre)
    }

    /** Converts a git tag (e.g. "v0.2.0-beta") into display version ("0.2.0 BETA"). */
    fun tagToVersionName(tag: String): String {
        val trimmed = tag.trim()
        val stripped = if (trimmed.startsWith("v", ignoreCase = true)) trimmed.drop(1) else trimmed
        val parts = stripped.split("-", limit = 2)
        return if (parts.size == 2) "${parts[0]} ${parts[1].uppercase()}" else parts[0]
    }

    /** Extracts an explicit `versionCode: N` from release body if present, else null. */
    fun extractExplicitVersionCode(body: String): Int? =
        VERSION_CODE_REGEX.find(body)?.groupValues?.get(1)?.toIntOrNull()

    /**
     * Returns true if the remote release is strictly newer than the installed app.
     * Uses explicit versionCode when present in the release notes; otherwise compares SemVer.
     */
    fun isNewer(
        installedVersionName: String,
        installedVersionCode: Int,
        remoteVersionName: String,
        explicitRemoteVersionCode: Int? = null,
    ): Boolean {
        if (explicitRemoteVersionCode != null && explicitRemoteVersionCode > 0) {
            return explicitRemoteVersionCode > installedVersionCode
        }
        val installed = parseSemVer(installedVersionName)
        val remote = parseSemVer(remoteVersionName)
        if (installed != null && remote != null) {
            return remote > installed
        }
        return remoteVersionName.trim() != installedVersionName.trim() && remoteVersionName.isNotBlank()
    }

    /** True if the asset filename matches the configured `KebabClicker-*.apk` pattern. */
    fun isKebabApkAsset(name: String): Boolean =
        name.startsWith(UpdateConfig.APK_ASSET_PREFIX, ignoreCase = true) &&
            name.endsWith(UpdateConfig.APK_ASSET_SUFFIX, ignoreCase = true)

    /** Selects the newest non-draft release matching the requested [channel] that has an APK asset. */
    fun selectReleaseForChannel(
        releases: List<ReleaseDto>,
        channel: UpdateChannel,
    ): ReleaseDto? {
        return releases
            .asSequence()
            .filter { !it.isDraft }
            .filter { channel == UpdateChannel.BETA || !it.isPreRelease }
            .firstOrNull { r -> r.assets.any { isKebabApkAsset(it.name) } }
    }
}
