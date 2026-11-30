package com.kebabclicker.app.notifications

import com.kebabclicker.app.data.NotificationMeta
import com.kebabclicker.app.data.Settings
import com.kebabclicker.app.game.EventSnapshot
import com.kebabclicker.app.game.EventWindow
import com.kebabclicker.app.game.GameLogic
import com.kebabclicker.app.model.GameState
import java.time.Instant
import java.time.ZoneId

const val INACTIVITY_THRESHOLD_MS = 8L * 60 * 60 * 1000
const val ENDING_SOON_WINDOW_MS = 12L * 60 * 60 * 1000

sealed class EventNotifCandidate(val key: String, val window: EventWindow) {
    class EventStarted(key: String, window: EventWindow) : EventNotifCandidate(key, window)
    class EventEndingSoon(key: String, window: EventWindow) : EventNotifCandidate(key, window)
}

sealed class RewardNotifCandidate(val key: String) {
    class ChristmasDailyGift(key: String) : RewardNotifCandidate(key)
    class EventChallengeReady(key: String) : RewardNotifCandidate(key)
}

/** Pure, unit-testable rules governing when notifications are eligible without spamming duplicates. */
object NotificationDecision {

    fun shouldSendInactivity(settings: Settings, meta: NotificationMeta, nowMs: Long): Boolean {
        if (!settings.notificationsEnabled || !settings.notifyInactivity) return false
        if (meta.lastPlayedAtMs <= 0L) return false
        if (nowMs - meta.lastPlayedAtMs < INACTIVITY_THRESHOLD_MS) return false
        return meta.inactivityNotifiedForSessionMs != meta.lastPlayedAtMs
    }

    fun pendingEventNotification(
        settings: Settings,
        meta: NotificationMeta,
        snapshot: EventSnapshot,
    ): EventNotifCandidate? {
        if (!settings.notificationsEnabled || !settings.notifyEvents) return null
        val nowMs = snapshot.nowMs

        // Prefer Christmas or major event start first
        for (w in snapshot.activeEvents) {
            val startKey = "event_start_${w.def.id}_${w.windowKey}"
            if (startKey !in meta.notifiedKeys) {
                return EventNotifCandidate.EventStarted(startKey, w)
            }
        }
        // Otherwise notify if any active event is ending within 12 hours
        for (w in snapshot.activeEvents) {
            val rem = w.remainingMs(nowMs)
            if (rem in 1L..ENDING_SOON_WINDOW_MS) {
                val endKey = "event_ending_${w.def.id}_${w.windowKey}"
                if (endKey !in meta.notifiedKeys) {
                    return EventNotifCandidate.EventEndingSoon(endKey, w)
                }
            }
        }
        return null
    }

    fun pendingRewardNotification(
        settings: Settings,
        meta: NotificationMeta,
        state: GameState,
        snapshot: EventSnapshot,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): RewardNotifCandidate? {
        if (!settings.notificationsEnabled || !settings.notifyRewards) return null
        val nowMs = snapshot.nowMs
        if (GameLogic.canClaimChristmasDaily(state, nowMs, snapshot.bonuses.christmasActive, zoneId)) {
            val today = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate().toString()
            val key = "reward_xmas_daily_$today"
            if (key !in meta.notifiedKeys) return RewardNotifCandidate.ChristmasDailyGift(key)
        }
        for (w in snapshot.activeEvents) {
            if (w.def.challenges.any { GameLogic.canClaimChallenge(state, w, it) }) {
                val key = "reward_challenge_${w.def.id}_${w.windowKey}"
                if (key !in meta.notifiedKeys) return RewardNotifCandidate.EventChallengeReady(key)
            }
        }
        return null
    }

    fun pendingUpdateKey(settings: Settings, meta: NotificationMeta, versionName: String): String? {
        if (!settings.notificationsEnabled || !settings.notifyUpdates) return null
        val key = "update_$versionName"
        return if (key !in meta.notifiedKeys) key else null
    }
}
