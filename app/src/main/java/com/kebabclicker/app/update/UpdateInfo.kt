package com.kebabclicker.app.update

/**
 * Describes a single GitHub release that can be installed as an update.
 *
 * @param versionName    Human-readable version string, e.g. "0.2.0 BETA".
 * @param versionCode    Integer build number extracted from the release tag/body for comparison.
 *                       Falls back to 0 if not parseable.
 * @param tagName        Raw Git tag, e.g. "v0.2.0-beta".
 * @param downloadUrl    Direct HTTPS download URL of the APK asset attached to this release.
 * @param changelog      Release notes / body text from GitHub (may be empty).
 * @param isPreRelease   Whether GitHub marks this release as a pre-release.
 * @param publishedAt    ISO-8601 string from GitHub (display only, may be empty).
 */
data class UpdateInfo(
    val versionName: String,
    val versionCode: Int,
    val tagName: String,
    val downloadUrl: String,
    val changelog: String,
    val isPreRelease: Boolean,
    val publishedAt: String,
)

/** All possible outcomes of an update check. */
sealed class UpdateCheckResult {
    /** The installed version is the latest available. */
    data object UpToDate : UpdateCheckResult()

    /** A newer release is available. */
    data class Available(val info: UpdateInfo) : UpdateCheckResult()

    /** The check could not be completed; [message] describes why. */
    data class Error(val message: String) : UpdateCheckResult()
}

/** All possible states during an APK download. */
sealed class DownloadState {
    data object Idle : DownloadState()
    data class InProgress(val progressPercent: Int) : DownloadState()
    data class Done(val apkPath: String) : DownloadState()
    data class Failed(val reason: String) : DownloadState()
}
