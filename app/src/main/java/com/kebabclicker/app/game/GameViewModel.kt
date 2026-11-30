package com.kebabclicker.app.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kebabclicker.app.BuildConfig
import com.kebabclicker.app.KebabApp
import com.kebabclicker.app.R
import com.kebabclicker.app.audio.Sfx
import com.kebabclicker.app.data.Settings
import com.kebabclicker.app.model.*
import com.kebabclicker.app.notifications.BackgroundNotificationEvaluator
import com.kebabclicker.app.notifications.GameNotificationManager
import com.kebabclicker.app.notifications.NotificationDecision
import com.kebabclicker.app.notifications.NotificationScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.random.Random

/** A temporary clickable item on the game screen; x/y are fractions of the screen. */
data class Spawn(val x: Float, val y: Float, val expiresAt: Long, val kind: String = "")

enum class WeatherType(val labelRes: Int) {
    SUNNY(R.string.weather_sunny),
    RAIN(R.string.weather_rain),
    FROST(R.string.weather_frost),
    SNOW(R.string.weather_snow),
}

data class UiExtras(
    val golden: Spawn? = null,
    val legendary: Spawn? = null,
    val halloweenKebab: Spawn? = null,
    val ghost: Spawn? = null,
    val christmasGift: Spawn? = null,
    val santaKebab: Spawn? = null,
    val weather: WeatherType = WeatherType.SUNNY,
    val isDay: Boolean = true,
    val achievementQueue: List<AchievementDef> = emptyList(),
    val offlineEarned: Double = 0.0,
    val events: EventSnapshot = EventSnapshot(),
)

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val kebab = app as KebabApp
    private val repo = kebab.repository
    private val audio = kebab.audio
    private val rnd = Random.Default

    private val _state = MutableStateFlow(GameState())
    val state: StateFlow<GameState> = _state.asStateFlow()
    private val _ui = MutableStateFlow(UiExtras())
    val ui: StateFlow<UiExtras> = _ui.asStateFlow()
    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    val settings: StateFlow<Settings> =
        repo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    @Volatile
    private var appInForeground = false
    @Volatile
    private var resetLoopClock = true

    private var gameVisible = false
    private var lastClick = 0L
    private var lastSave = 0L

    init {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val snapshot = EventManager.evaluate(now)
            var st = repo.load() ?: GameState()
            // No offline kebab generation while app is closed.
            st = GameLogic.syncEventWindow(st, snapshot)
            _ui.update {
                it.copy(
                    offlineEarned = 0.0,
                    events = snapshot,
                    weather = if (snapshot.bonuses.christmasActive) WeatherType.SNOW else WeatherType.SUNNY,
                )
            }
            commit(st.copy(lastActive = now), snapshot)
            _loaded.value = true

            val currentSettings = repo.loadSettingsSnapshot()
            GameNotificationManager.ensureChannels(kebab, currentSettings.language)
            NotificationScheduler.syncPeriodicMonitor(kebab, currentSettings)
            reconcileNotificationsOnReturn(now, currentSettings)
            runLoop()
        }
    }

    /** Called when app enters foreground / resumes. Resumes production cleanly with zero background catch-up. */
    fun onForeground() {
        appInForeground = true
        resetLoopClock = true
        if (!_loaded.value) return
        val now = System.currentTimeMillis()
        refreshEvents()
        NotificationScheduler.cancelInactivityReminder(kebab)
        GameNotificationManager.clearInactivity(kebab)
        viewModelScope.launch {
            val curSettings = repo.loadSettingsSnapshot()
            reconcileNotificationsOnReturn(now, curSettings)
            repo.recordActivePlay(now)
        }
    }

    /** Called when app goes to background. Stops passive generation immediately and arms 8h inactivity reminder. */
    fun onBackground() {
        appInForeground = false
        if (_loaded.value) {
            val now = System.currentTimeMillis()
            save(now)
            val curSettings = settings.value
            viewModelScope.launch {
                repo.recordActivePlay(now)
            }
            NotificationScheduler.scheduleInactivityReminder(kebab, curSettings)
            NotificationScheduler.syncPeriodicMonitor(kebab, curSettings)
        }
    }

    private suspend fun reconcileNotificationsOnReturn(now: Long, curSettings: Settings) {
        val meta = repo.readNotificationMeta()
        // If 8h+ passed while scheduled work missed firing, mark the old session handled so we don't fire right as user opens app.
        if (NotificationDecision.shouldSendInactivity(curSettings, meta, now)) {
            repo.markInactivityNotified(meta.lastPlayedAtMs)
        }
        repo.recordActivePlay(now)

        // Optional once-per-version update notice
        val updateKey = NotificationDecision.pendingUpdateKey(curSettings, meta, BuildConfig.VERSION_NAME)
        if (updateKey != null && GameNotificationManager.hasPermission(kebab)) {
            GameNotificationManager.showUpdateNotice(kebab, curSettings)
            repo.markNotifiedKey(updateKey)
        }

        // Check any event / reward notifications
        BackgroundNotificationEvaluator.evaluateEventsAndRewards(kebab, kebab, curSettings)
    }

    /** Recalculates event activation immediately on launch or foreground resume. */
    fun refreshEvents() {
        if (!_loaded.value) return
        val now = System.currentTimeMillis()
        val snapshot = EventManager.evaluate(now)
        val synced = GameLogic.syncEventWindow(_state.value, snapshot)
        _ui.update {
            it.copy(
                events = snapshot,
                weather = if (snapshot.bonuses.christmasActive && it.weather == WeatherType.SUNNY) WeatherType.SNOW else it.weather,
                christmasGift = if (snapshot.bonuses.christmasActive) it.christmasGift else null,
                santaKebab = if (snapshot.bonuses.christmasActive) it.santaKebab else null,
                halloweenKebab = if (snapshot.bonuses.halloweenActive) it.halloweenKebab else null,
                ghost = if (snapshot.bonuses.halloweenActive) it.ghost else null,
            )
        }
        commit(synced, snapshot)
    }

    // ---------- main loop ----------

    private suspend fun runLoop() {
        var lastSec = System.currentTimeMillis()
        val t0 = lastSec
        var nextGolden = t0 + 15_000
        var nextLegendary = t0 + 30_000
        var nextWeather = t0 + 300_000
        var nextDayNight = t0 + 600_000
        var nextGhost = t0 + 30_000
        var nextHKebab = t0 + 45_000
        var nextBoss = t0 + 60_000
        var nextXmasGift = t0 + 12_000
        var nextSantaKebab = t0 + 28_000

        while (true) {
            delay(250)
            val now = System.currentTimeMillis()

            // Pause all generation and timers while app is in the background.
            if (!appInForeground) {
                lastSec = now
                resetLoopClock = true
                continue
            }
            if (resetLoopClock) {
                lastSec = now
                resetLoopClock = false
            }

            _ui.update {
                it.copy(
                    golden = it.golden?.takeIf { s -> s.expiresAt > now },
                    legendary = it.legendary?.takeIf { s -> s.expiresAt > now },
                    halloweenKebab = it.halloweenKebab?.takeIf { s -> s.expiresAt > now },
                    ghost = it.ghost?.takeIf { s -> s.expiresAt > now },
                    christmasGift = it.christmasGift?.takeIf { s -> s.expiresAt > now },
                    santaKebab = it.santaKebab?.takeIf { s -> s.expiresAt > now },
                )
            }
            val secs = ((now - lastSec) / 1000).toInt().coerceAtMost(1)
            if (secs < 1) continue
            lastSec = now

            val snapshot = EventManager.evaluate(now)
            val bonuses = snapshot.bonuses
            val xmasActive = bonuses.christmasActive
            val halActive = bonuses.halloweenActive

            _ui.update {
                it.copy(
                    events = snapshot,
                    christmasGift = if (xmasActive) it.christmasGift else null,
                    santaKebab = if (xmasActive) it.santaKebab else null,
                    halloweenKebab = if (halActive) it.halloweenKebab else null,
                    ghost = if (halActive) it.ghost else null,
                )
            }

            var s = GameLogic.syncEventWindow(_state.value, snapshot)
            s = GameLogic.passive(s, snapshot, now, secs)
            s = s.copy(playTimeSec = s.playTimeSec + secs, boosts = s.boosts.filter { it.expiresAt > now })

            if (now >= nextGolden) {
                nextGolden = now + 15_000
                if (gameVisible && rnd.nextDouble() < bonuses.goldenChance) {
                    _ui.update { it.copy(golden = newSpawn(now, 4500)) }
                }
            }
            if (now >= nextLegendary) {
                nextLegendary = now + 30_000
                if (gameVisible && rnd.nextDouble() < 0.01) {
                    _ui.update { it.copy(legendary = newSpawn(now, 3500)) }
                }
            }
            if (now >= nextWeather) {
                nextWeather = now + 300_000
                val pool = if (xmasActive) listOf(WeatherType.SNOW, WeatherType.FROST) else listOf(WeatherType.SUNNY, WeatherType.RAIN, WeatherType.FROST)
                _ui.update { it.copy(weather = pool.random()) }
            }
            if (now >= nextDayNight) {
                nextDayNight = now + 600_000
                _ui.update { it.copy(isDay = !it.isDay) }
            }
            if (xmasActive) {
                val magnet = GameLogic.christmasMagnetLevel(s, true)
                if (now >= nextXmasGift) {
                    nextXmasGift = now + max(10_000L, 22_000L - magnet * 2200L)
                    if (gameVisible) _ui.update { it.copy(christmasGift = newSpawn(now, 6000)) }
                }
                if (now >= nextSantaKebab) {
                    nextSantaKebab = now + 35_000
                    if (gameVisible && rnd.nextDouble() < 0.55) {
                        _ui.update { it.copy(santaKebab = newSpawn(now, 4500)) }
                    }
                }
            }
            if (halActive) {
                if (now >= nextGhost) {
                    nextGhost = now + 30_000
                    if (gameVisible) _ui.update { it.copy(ghost = newSpawn(now, 5000)) }
                }
                if (now >= nextHKebab) {
                    nextHKebab = now + 45_000
                    if (gameVisible) {
                        _ui.update {
                            it.copy(halloweenKebab = newSpawn(now, 4000, listOf("pumpkin", "ghost", "vampire").random()))
                        }
                    }
                }
                if (now >= nextBoss) {
                    nextBoss = now + 60_000
                    if (GameLogic.completedQuests(s) >= 3 && s.bossHealth <= 0) s = GameLogic.spawnBoss(s)
                }
            }
            commit(s, snapshot)

            if (now - lastSave >= 5000) save(now)
        }
    }

    private fun newSpawn(now: Long, ttl: Long, kind: String = "") = Spawn(
        x = 0.08f + rnd.nextFloat() * 0.74f,
        y = 0.22f + rnd.nextFloat() * 0.50f,
        expiresAt = now + ttl,
        kind = kind,
    )

    /** Applies quest + achievement checks to a freshly computed state and publishes it. */
    private fun commit(newState: GameState, snapshot: EventSnapshot = _ui.value.events) {
        var s = newState
        if (snapshot.bonuses.halloweenActive) s = GameLogic.checkQuests(s)
        val (s2, unlocked) = GameLogic.checkAchievements(s, System.currentTimeMillis())
        _state.value = s2
        if (unlocked.isNotEmpty()) {
            _ui.update { it.copy(achievementQueue = it.achievementQueue + unlocked) }
            audio.play(Sfx.ACHIEVEMENT, settings.value)
            audio.vibrate(60, settings.value)
            unlocked.forEach { ach ->
                GameNotificationManager.showAchievement(kebab, settings.value, ach)
            }
        }
    }

    // ---------- persistence ----------

    private fun save(now: Long = System.currentTimeMillis()) {
        lastSave = now
        repo.save(_state.value.copy(lastActive = now))
    }

    fun resetGame() {
        val now = System.currentTimeMillis()
        val snapshot = EventManager.evaluate(now)
        _state.value = GameLogic.syncEventWindow(GameState(lastActive = now), snapshot)
        _ui.update {
            it.copy(
                golden = null, legendary = null, halloweenKebab = null, ghost = null,
                christmasGift = null, santaKebab = null, achievementQueue = emptyList(), events = snapshot,
            )
        }
        save(now)
    }

    // ---------- UI hooks ----------

    fun setGameVisible(v: Boolean) { gameVisible = v }
    fun dismissAchievement() = _ui.update { it.copy(achievementQueue = it.achievementQueue.drop(1)) }
    fun dismissOffline() = _ui.update { it.copy(offlineEarned = 0.0) }

    fun updateSettings(t: (Settings) -> Settings) {
        repo.updateSettings { cur ->
            val updated = t(cur)
            GameNotificationManager.ensureChannels(kebab, updated.language)
            NotificationScheduler.syncPeriodicMonitor(kebab, updated)
            updated
        }
    }

    fun setLanguage(code: String) = updateSettings { it.copy(language = code) }
    fun toggleChristmasMusicMute() = updateSettings { it.copy(christmasMusicMuted = !it.christmasMusicMuted) }

    private fun feedback(sfx: Sfx, ms: Long = 12) {
        audio.play(sfx, settings.value)
        audio.vibrate(ms, settings.value)
    }

    // ---------- actions ----------

    fun onKebabClick(): GameLogic.ClickOutcome? {
        val now = System.currentTimeMillis()
        if (now - lastClick < 50) return null
        lastClick = now
        val snapshot = _ui.value.events
        val outcome = GameLogic.click(_state.value, snapshot, now)
        commit(outcome.state, snapshot)
        if (outcome.snowflakesDropped > 0) {
            feedback(Sfx.CHRISTMAS_BELL, 16)
        } else {
            feedback(Sfx.TAP, 10)
        }
        return outcome
    }

    fun onGoldenClick(): Double {
        if (_ui.value.golden == null) return 0.0
        val snapshot = _ui.value.events
        val (s, v) = GameLogic.collectGolden(_state.value, snapshot)
        _ui.update { it.copy(golden = null) }
        commit(s, snapshot)
        feedback(Sfx.BONUS, 30)
        return v
    }

    fun onLegendaryClick(): Double {
        if (_ui.value.legendary == null) return 0.0
        val snapshot = _ui.value.events
        val (s, v) = GameLogic.collectLegendary(_state.value, snapshot)
        _ui.update { it.copy(legendary = null) }
        commit(s, snapshot)
        feedback(Sfx.BONUS, 50)
        return v
    }

    fun onChristmasGiftClick(): GameLogic.GiftOutcome? {
        if (_ui.value.christmasGift == null) return null
        val snapshot = _ui.value.events
        val outcome = GameLogic.collectChristmasGift(_state.value, snapshot) ?: return null
        _ui.update { it.copy(christmasGift = null) }
        commit(outcome.state, snapshot)
        feedback(Sfx.GIFT, 35)
        return outcome
    }

    fun onSantaKebabClick(): GameLogic.GiftOutcome? {
        if (_ui.value.santaKebab == null) return null
        val snapshot = _ui.value.events
        val outcome = GameLogic.collectSantaKebab(_state.value, snapshot) ?: return null
        _ui.update { it.copy(santaKebab = null) }
        commit(outcome.state, snapshot)
        feedback(Sfx.GIFT, 45)
        return outcome
    }

    fun onHalloweenKebabClick(): Double {
        val sp = _ui.value.halloweenKebab ?: return 0.0
        val (s, v) = GameLogic.collectHalloweenKebab(_state.value, sp.kind)
        _ui.update { it.copy(halloweenKebab = null) }
        commit(s)
        feedback(Sfx.BONUS, 30)
        return v
    }

    fun onGhostClick(): Int {
        if (_ui.value.ghost == null) return 0
        val (s, r) = GameLogic.catchGhost(_state.value, rnd)
        _ui.update { it.copy(ghost = null) }
        commit(s)
        feedback(Sfx.BONUS, 30)
        return r
    }

    fun attackBoss(): Double {
        val (s, reward) = GameLogic.attackBoss(_state.value)
        commit(s)
        feedback(if (reward > 0) Sfx.ACHIEVEMENT else Sfx.TAP, 15)
        return reward
    }

    private fun purchase(next: GameState?): Boolean {
        if (next == null) return false
        commit(next)
        save()
        feedback(Sfx.BUY, 25)
        return true
    }

    fun buyUpgrade(i: Int) = purchase(GameLogic.buyUpgrade(_state.value, i))
    fun buyChristmasUpgrade(i: Int) = purchase(GameLogic.buyChristmasUpgrade(_state.value, i, _ui.value.events.bonuses.christmasActive))
    fun unlockRestaurant() = purchase(GameLogic.unlockRestaurant(_state.value))
    fun buyRestaurant(i: Int) = purchase(GameLogic.buyRestaurant(_state.value, i))
    fun rebirth() = purchase(GameLogic.rebirth(_state.value))
    fun prestige() = purchase(GameLogic.prestige(_state.value))
    fun buyEventItem(item: ShopItemDef) = purchase(GameLogic.buyEventItem(_state.value, item, System.currentTimeMillis()))
    fun buyChristmasItem(item: ShopItemDef) =
        purchase(GameLogic.buyChristmasItem(_state.value, item, _ui.value.events.bonuses.christmasActive, System.currentTimeMillis()))
    fun buyHalloweenItem(item: ShopItemDef) =
        purchase(GameLogic.buyHalloweenItem(_state.value, item, _ui.value.events.bonuses.halloweenActive, System.currentTimeMillis()))
    fun selectSkin(id: String) { commit(GameLogic.selectSkin(_state.value, id)); save() }

    fun claimChristmasDaily(): GameLogic.GiftOutcome? {
        val snapshot = _ui.value.events
        val outcome = GameLogic.claimChristmasDaily(_state.value, snapshot) ?: return null
        commit(outcome.state, snapshot)
        save()
        feedback(Sfx.GIFT, 40)
        return outcome
    }

    fun claimEventChallenge(window: EventWindow, challenge: EventChallengeDef): Boolean {
        val now = System.currentTimeMillis()
        val next = GameLogic.claimChallenge(_state.value, window, challenge, now) ?: return false
        commit(next)
        save()
        feedback(Sfx.ACHIEVEMENT, 40)
        return true
    }

    fun redeemCode(code: String): GameLogic.CodeResult {
        val now = System.currentTimeMillis()
        val bonuses = _ui.value.events.bonuses
        val r = GameLogic.redeemCode(_state.value, code, bonuses.halloweenActive, bonuses.christmasActive, now)
        if (r is GameLogic.CodeResult.Ok) {
            commit(r.state)
            save()
            feedback(Sfx.BONUS, 30)
        }
        return r
    }
}
