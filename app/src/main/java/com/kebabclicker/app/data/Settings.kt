package com.kebabclicker.app.data

data class Settings(
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val soundVolume: Float = 0.8f,
    val musicVolume: Float = 0.4f,
    val language: String = "en",
    val christmasMusicMuted: Boolean = false,
    // Notification settings
    val notificationsEnabled: Boolean = true,
    val notifyInactivity: Boolean = true,
    val notifyEvents: Boolean = true,
    val notifyAchievements: Boolean = true,
    val notifyRewards: Boolean = true,
    val notifyUpdates: Boolean = true,
)
