package com.kebabclicker.app.update

/**
 * Single source of truth for all GitHub update-system configuration.
 * To point at a different repository, change GITHUB_USER and GITHUB_REPO here only.
 */
object UpdateConfig {
    // ── Repository ───────────────────────────────────────────────────────────
    const val GITHUB_USER = "MRtrytytka"
    const val GITHUB_REPO = "KebabClicker"

    // ── API ───────────────────────────────────────────────────────────────────
    const val API_BASE          = "https://api.github.com/repos/$GITHUB_USER/$GITHUB_REPO"
    const val RELEASES_LATEST   = "$API_BASE/releases/latest"
    const val RELEASES_ALL      = "$API_BASE/releases"

    // ── APK asset naming ─────────────────────────────────────────────────────
    /** Prefix used to identify the game's APK asset among release attachments. */
    const val APK_ASSET_PREFIX  = "KebabClicker-"
    const val APK_ASSET_SUFFIX  = ".apk"

    // ── App identity ─────────────────────────────────────────────────────────
    const val APP_ID            = "com.kebabclicker.app"

    // ── Defaults ─────────────────────────────────────────────────────────────
    /** Default update channel. BETA receives all releases including pre-releases. */
    val DEFAULT_CHANNEL         = UpdateChannel.BETA

    /** How often the background worker checks for updates (hours). */
    const val CHECK_INTERVAL_HOURS = 24L

    /** Minimum minutes between two auto-checks (rate limiting). */
    const val MIN_CHECK_INTERVAL_MINUTES = 60L

    // ── HTTP ─────────────────────────────────────────────────────────────────
    const val CONNECT_TIMEOUT_MS = 10_000L
    const val READ_TIMEOUT_MS    = 15_000L
    const val USER_AGENT         = "KebabClickerAndroid/$APP_ID"
}

enum class UpdateChannel {
    /** Receive all releases, including pre-releases / betas. */
    BETA,
    /** Receive only full stable releases (no pre-release tag). */
    STABLE,
}
