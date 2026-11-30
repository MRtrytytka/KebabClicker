package com.kebabclicker.app.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.kebabclicker.app.model.GameState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.store by preferencesDataStore("kebab_clicker")

data class NotificationMeta(
    val lastPlayedAtMs: Long = 0L,
    val inactivityNotifiedForSessionMs: Long = 0L,
    val notifiedKeys: Set<String> = emptySet(),
)

/** Persists game progress (as JSON), settings, and notification state in Preferences DataStore. */
class GameRepository(private val context: Context, private val scope: CoroutineScope) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; coerceInputValues = true }

    private val kState = stringPreferencesKey("game_state")
    private val kSound = booleanPreferencesKey("sound")
    private val kMusic = booleanPreferencesKey("music")
    private val kVibration = booleanPreferencesKey("vibration")
    private val kSoundVol = floatPreferencesKey("sound_volume")
    private val kMusicVol = floatPreferencesKey("music_volume")
    private val kLanguage = stringPreferencesKey("language")
    private val kChristmasMuted = booleanPreferencesKey("christmas_music_muted")

    // Notification preferences
    private val kNotifMaster = booleanPreferencesKey("notif_master")
    private val kNotifInactivity = booleanPreferencesKey("notif_inactivity")
    private val kNotifEvents = booleanPreferencesKey("notif_events")
    private val kNotifAchievements = booleanPreferencesKey("notif_achievements")
    private val kNotifRewards = booleanPreferencesKey("notif_rewards")
    private val kNotifUpdates = booleanPreferencesKey("notif_updates")

    // Notification tracking metadata (survives restarts)
    private val kLastPlayedAt = longPreferencesKey("notif_last_played_at")
    private val kInactivityNotifiedSession = longPreferencesKey("notif_inactivity_session")
    private val kNotifiedKeys = stringSetPreferencesKey("notif_sent_keys")

    suspend fun load(): GameState? {
        val raw = context.store.data.first()[kState] ?: return null
        return runCatching { json.decodeFromString<GameState>(raw).normalized() }.getOrNull()
    }

    /** Fire-and-forget on the app scope so it survives the ViewModel / activity going away. */
    fun save(state: GameState) {
        val encoded = json.encodeToString(state)
        scope.launch { context.store.edit { it[kState] = encoded } }
    }

    private fun Preferences.toSettings(): Settings {
        val d = Settings()
        return Settings(
            soundEnabled = this[kSound] ?: d.soundEnabled,
            musicEnabled = this[kMusic] ?: d.musicEnabled,
            vibrationEnabled = this[kVibration] ?: d.vibrationEnabled,
            soundVolume = this[kSoundVol] ?: d.soundVolume,
            musicVolume = this[kMusicVol] ?: d.musicVolume,
            language = this[kLanguage] ?: d.language,
            christmasMusicMuted = this[kChristmasMuted] ?: d.christmasMusicMuted,
            notificationsEnabled = this[kNotifMaster] ?: d.notificationsEnabled,
            notifyInactivity = this[kNotifInactivity] ?: d.notifyInactivity,
            notifyEvents = this[kNotifEvents] ?: d.notifyEvents,
            notifyAchievements = this[kNotifAchievements] ?: d.notifyAchievements,
            notifyRewards = this[kNotifRewards] ?: d.notifyRewards,
            notifyUpdates = this[kNotifUpdates] ?: d.notifyUpdates,
        )
    }

    val settings: Flow<Settings> = context.store.data.map { it.toSettings() }

    suspend fun loadSettingsSnapshot(): Settings = context.store.data.first().toSettings()

    fun updateSettings(transform: (Settings) -> Settings) {
        scope.launch {
            context.store.edit { p ->
                val n = transform(p.toSettings())
                p[kSound] = n.soundEnabled
                p[kMusic] = n.musicEnabled
                p[kVibration] = n.vibrationEnabled
                p[kSoundVol] = n.soundVolume
                p[kMusicVol] = n.musicVolume
                p[kLanguage] = n.language
                p[kChristmasMuted] = n.christmasMusicMuted
                p[kNotifMaster] = n.notificationsEnabled
                p[kNotifInactivity] = n.notifyInactivity
                p[kNotifEvents] = n.notifyEvents
                p[kNotifAchievements] = n.notifyAchievements
                p[kNotifRewards] = n.notifyRewards
                p[kNotifUpdates] = n.notifyUpdates
            }
        }
    }

    suspend fun readNotificationMeta(): NotificationMeta {
        val p = context.store.data.first()
        return NotificationMeta(
            lastPlayedAtMs = p[kLastPlayedAt] ?: 0L,
            inactivityNotifiedForSessionMs = p[kInactivityNotifiedSession] ?: 0L,
            notifiedKeys = p[kNotifiedKeys] ?: emptySet(),
        )
    }

    suspend fun recordActivePlay(nowMs: Long) {
        context.store.edit { it[kLastPlayedAt] = nowMs }
    }

    suspend fun markInactivityNotified(sessionMs: Long) {
        context.store.edit { it[kInactivityNotifiedSession] = sessionMs }
    }

    suspend fun markNotifiedKey(key: String) {
        context.store.edit { p ->
            val cur = p[kNotifiedKeys] ?: emptySet()
            if (key !in cur) p[kNotifiedKeys] = cur + key
        }
    }
}
