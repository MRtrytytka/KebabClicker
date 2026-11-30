package com.kebabclicker.app

import com.kebabclicker.app.data.NotificationMeta
import com.kebabclicker.app.data.Settings
import com.kebabclicker.app.game.EventManager
import com.kebabclicker.app.game.GameLogic
import com.kebabclicker.app.model.GameState
import com.kebabclicker.app.notifications.INACTIVITY_THRESHOLD_MS
import com.kebabclicker.app.notifications.NotificationDecision
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class RebirthAndNotificationTest {

    private val zone = ZoneId.of("Europe/Warsaw")

    private fun ms(year: Int, month: Int, day: Int, hour: Int = 0, min: Int = 0): Long =
        LocalDateTime.of(year, month, day, hour, min).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun rebirthCostScalesByExact1Point2x() {
        var s = GameState(points = 100_000.0)
        // 1st rebirth: base price 5,000
        assertEquals(5_000L, GameLogic.rebirthCost(s))
        s = GameLogic.rebirth(s)!!
        assertEquals(1, s.rebirthsDone)
        assertEquals(1, s.rebirthPoints)
        assertEquals(6_000L, GameLogic.rebirthCost(s))
        assertEquals(6_000L, s.nextRebirthCost)

        // 2nd rebirth: 5,000 * 1.2 = 6,000 -> next 7,200
        s = s.copy(points = 5_999.0)
        assertFalse(GameLogic.canRebirth(s))
        assertNull(GameLogic.rebirth(s))

        s = s.copy(points = 6_000.0)
        assertTrue(GameLogic.canRebirth(s))
        s = GameLogic.rebirth(s)!!
        assertEquals(2, s.rebirthsDone)
        assertEquals(7_200L, GameLogic.rebirthCost(s))
        assertEquals(7_200L, s.nextRebirthCost)

        // 3rd rebirth: 7,200 -> next 8,640
        s = s.copy(points = 7_200.0)
        s = GameLogic.rebirth(s)!!
        assertEquals(3, s.rebirthsDone)
        assertEquals(8_640L, GameLogic.rebirthCost(s))
        assertEquals(10_368L, GameLogic.rebirthCostForCount(4))
        assertEquals(12_442L, GameLogic.rebirthCostForCount(5))
    }

    @Test
    fun rebirthCostPersistsAcrossSaveAndLoad() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; coerceInputValues = true }
        val original = GameLogic.rebirth(GameLogic.rebirth(GameState(points = 20_000.0))!!.copy(points = 10_000.0))!!
        assertEquals(2, original.rebirthsDone)
        assertEquals(7_200L, original.nextRebirthCost)

        val encoded = json.encodeToString(original)
        val restored = json.decodeFromString<GameState>(encoded).normalized()
        assertEquals(2, restored.rebirthsDone)
        assertEquals(7_200L, restored.nextRebirthCost)
        assertEquals(7_200L, GameLogic.rebirthCost(restored))
    }

    @Test
    fun closedAppDoesNotGenerateOfflineKebabs() {
        val st = GameState(
            points = 100.0,
            upgradePurchases = listOf(0, 0, 0, 0, 0, 0, 50),
            restaurantUnlocked = true,
            restaurantCounts = listOf(10, 0, 0),
            lastActive = 1_000_000L,
        )
        assertEquals(0.0, GameLogic.offlineEarnings(st, 1_000_000L + 3_600_000L), 0.0)
    }

    @Test
    fun inactivityNotificationFiresOnceAfter8HoursAndResetsOnReturn() {
        val settings = Settings(notificationsEnabled = true, notifyInactivity = true)
        val t0 = ms(2026, 11, 29, 10, 0)
        var meta = NotificationMeta(lastPlayedAtMs = t0)

        // Before 8 hours -> false
        assertFalse(NotificationDecision.shouldSendInactivity(settings, meta, t0 + INACTIVITY_THRESHOLD_MS - 1_000L))

        // At 8 hours -> true
        val t8h = t0 + INACTIVITY_THRESHOLD_MS
        assertTrue(NotificationDecision.shouldSendInactivity(settings, meta, t8h))

        // After marking notified -> no duplicates
        meta = meta.copy(inactivityNotifiedForSessionMs = t0)
        assertFalse(NotificationDecision.shouldSendInactivity(settings, meta, t8h + 3_600_000L))

        // Player returns and plays at tReturn, then goes inactive another 8h -> fires again
        val tReturn = t8h + 7_200_000L
        meta = meta.copy(lastPlayedAtMs = tReturn)
        assertFalse(NotificationDecision.shouldSendInactivity(settings, meta, tReturn + 1_000L))
        assertTrue(NotificationDecision.shouldSendInactivity(settings, meta, tReturn + INACTIVITY_THRESHOLD_MS))
    }

    @Test
    fun notificationSettingsRespectMasterAndCategoryTogglesWithoutDuplicates() {
        val now = ms(2026, 12, 1, 12, 0)
        val snapshot = EventManager.evaluate(now, zone)

        // Disabled master toggle blocks all notifications
        val disabledMaster = Settings(notificationsEnabled = false, notifyEvents = true, notifyRewards = true, notifyUpdates = true)
        assertNull(NotificationDecision.pendingEventNotification(disabledMaster, NotificationMeta(), snapshot))
        assertNull(NotificationDecision.pendingRewardNotification(disabledMaster, NotificationMeta(), GameState(), snapshot, zone))
        assertNull(NotificationDecision.pendingUpdateKey(disabledMaster, NotificationMeta(), "0.1.0 BETA"))

        // Enabled emits once, then deduplicates via notifiedKeys
        val enabled = Settings(notificationsEnabled = true, notifyEvents = true, notifyRewards = true, notifyUpdates = true)
        val ev = NotificationDecision.pendingEventNotification(enabled, NotificationMeta(), snapshot)
        assertNotNull(ev)
        val afterEvMeta = NotificationMeta(notifiedKeys = setOf(ev!!.key))
        // Still checks next active event if any, until all active event keys are recorded
        val reward = NotificationDecision.pendingRewardNotification(enabled, afterEvMeta, GameState(), snapshot, zone)
        assertNotNull(reward)
        assertNull(NotificationDecision.pendingRewardNotification(enabled, NotificationMeta(notifiedKeys = setOf(reward!!.key)), GameState(), snapshot, zone))

        val updKey = NotificationDecision.pendingUpdateKey(enabled, NotificationMeta(), "0.1.0 BETA")
        assertEquals("update_0.1.0 BETA", updKey)
        assertNull(NotificationDecision.pendingUpdateKey(enabled, NotificationMeta(notifiedKeys = setOf("update_0.1.0 BETA")), "0.1.0 BETA"))
    }
}
