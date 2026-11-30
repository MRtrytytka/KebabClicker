package com.kebabclicker.app

import com.kebabclicker.app.game.EventManager
import com.kebabclicker.app.game.GameLogic
import com.kebabclicker.app.model.ChristmasChallenges
import com.kebabclicker.app.model.ChristmasShopDefs
import com.kebabclicker.app.model.GameState
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class EventAndGameLogicTest {

    private val zone = ZoneId.of("Europe/Warsaw")

    private fun ms(year: Int, month: Int, day: Int, hour: Int = 0, min: Int = 0, sec: Int = 0): Long =
        LocalDateTime.of(year, month, day, hour, min, sec).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun christmasEventActivatesExactDec1ToDec31() {
        val before = EventManager.evaluate(ms(2026, 11, 30, 23, 59, 59), zone)
        assertFalse(before.bonuses.christmasActive)
        assertNull(before.christmasEvent)
        assertTrue(before.upcomingEvents.any { it.def.isChristmas })

        val start = EventManager.evaluate(ms(2026, 12, 1, 0, 0, 0), zone)
        assertTrue(start.bonuses.christmasActive)
        assertNotNull(start.christmasEvent)
        assertTrue(start.christmasEvent!!.remainingMs(start.nowMs) > 0)

        val end = EventManager.evaluate(ms(2026, 12, 31, 23, 59, 59), zone)
        assertTrue(end.bonuses.christmasActive)
        assertNotNull(end.christmasEvent)

        val after = EventManager.evaluate(ms(2027, 1, 1, 0, 0, 0), zone)
        assertFalse(after.bonuses.christmasActive)
        assertNull(after.christmasEvent)
        assertTrue(after.activeEvents.any { it.def.id == "new_year" })
    }

    @Test
    fun seasonalAndMonthlyEventsActivateProperly() {
        val halloween = EventManager.evaluate(ms(2026, 10, 20, 12, 0), zone)
        assertTrue(halloween.bonuses.halloweenActive)

        val summer = EventManager.evaluate(ms(2026, 7, 15, 12, 0), zone)
        assertTrue(summer.activeEvents.any { it.def.id == "summer" })
        assertTrue(summer.activeEvents.any { it.def.id == "golden_kebab" })

        val easter2026 = EventManager.computeEasterSunday(2026)
        assertEquals(4, easter2026.monthValue)
        assertEquals(5, easter2026.dayOfMonth)
        val duringEaster = EventManager.evaluate(ms(2026, 4, 5, 12, 0), zone)
        assertTrue(duringEaster.activeEvents.any { it.def.id == "easter" })

        val doubleCoins = EventManager.evaluate(ms(2026, 5, 2, 10, 0), zone)
        assertTrue(doubleCoins.activeEvents.any { it.def.id == "double_coins" })
        assertEquals(2.0, doubleCoins.bonuses.coinMultiplier, 0.001)
    }

    @Test
    fun christmasContentLockedOutsidePeriodButEarnedRewardsPreserved() {
        val decSnap = EventManager.evaluate(ms(2026, 12, 10, 12, 0), zone)
        var s = GameLogic.syncEventWindow(GameState(snowflakes = 500, points = 10_000.0, restaurantUnlocked = true, restaurantCounts = listOf(1, 0, 0)), decSnap, zone)

        // Buy Christmas upgrade & permanent North Star Blessing & Santa skin during December
        s = GameLogic.buyChristmasUpgrade(s, 0, true)!!
        assertEquals(1, s.christmasUpgradeLevels[0])

        val santaSkinItem = ChristmasShopDefs.first { it.skinId == "santa" }
        val northStarItem = ChristmasShopDefs.first { it.id == "northStar" }
        s = GameLogic.buyChristmasItem(s, santaSkinItem, true, decSnap.nowMs)!!
        s = GameLogic.buyChristmasItem(s, northStarItem, true, decSnap.nowMs)!!
        assertTrue("santa" in s.ownedSkins)
        assertEquals(5.0, s.christmasChefBonus, 0.001)

        // Now move to Jan 5 (Christmas ended)
        val janSnap = EventManager.evaluate(ms(2027, 1, 5, 12, 0), zone)
        assertFalse(janSnap.bonuses.christmasActive)

        // Cannot buy Christmas upgrade or item outside December
        assertNull(GameLogic.buyChristmasUpgrade(s, 0, false))
        assertNull(GameLogic.buyChristmasItem(s, ChristmasShopDefs.first { it.id == "cocoaBoost" }, false, janSnap.nowMs))

        // Earned skin & permanent chef bonus are preserved!
        assertTrue("santa" in s.ownedSkins)
        assertEquals(5.0, s.christmasChefBonus, 0.001)
        assertEquals(1.0, GameLogic.christmasClickMult(s, false), 0.001)
        assertTrue(GameLogic.chefPerSec(s, janSnap.bonuses) > 5.0)
    }

    @Test
    fun rewardsAndDailyGiftsCannotBeClaimedRepeatedly() {
        val day1 = EventManager.evaluate(ms(2026, 12, 5, 10, 0), zone)
        var s = GameLogic.syncEventWindow(GameState(), day1, zone)

        // Daily Advent Gift once per day
        val daily1 = GameLogic.claimChristmasDaily(s, day1, zone)
        assertNotNull(daily1)
        s = daily1!!.state
        assertNull(GameLogic.claimChristmasDaily(s, day1, zone))

        val day2 = EventManager.evaluate(ms(2026, 12, 6, 9, 0), zone)
        assertNotNull(GameLogic.claimChristmasDaily(s, day2, zone))

        // Login challenge claimed once per event window
        val xmasWindow = day1.christmasEvent!!
        val loginCh = ChristmasChallenges.first()
        assertTrue(GameLogic.canClaimChallenge(s, xmasWindow, loginCh))
        s = GameLogic.claimChallenge(s, xmasWindow, loginCh, day1.nowMs)!!
        assertFalse(GameLogic.canClaimChallenge(s, xmasWindow, loginCh))
        assertNull(GameLogic.claimChallenge(s, xmasWindow, loginCh, day1.nowMs))
    }

    @Test
    fun legacySaveJsonDeserializesAndNormalizesCleanly() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; coerceInputValues = true }
        val legacyJson = """
            {
              "points": 12345.0,
              "clickValue": 15.0,
              "rebirthPoints": 3,
              "prestigePoints": 1,
              "selectedSkin": "festival",
              "ownedSkins": ["default", "festival"]
            }
        """.trimIndent()
        val loaded = json.decodeFromString<GameState>(legacyJson).normalized()
        assertEquals(12345.0, loaded.points, 0.001)
        assertEquals(3, loaded.rebirthPoints)
        assertEquals(1, loaded.prestigePoints)
        assertEquals(4, loaded.christmasUpgradeLevels.size)
        assertEquals(0, loaded.snowflakes)
        assertEquals(json.encodeToString(loaded).isNotEmpty(), true)
    }

    @Test
    fun codesRespectEventScopeAndPreventDuplicates() {
        val now = ms(2026, 12, 15, 12, 0)
        val r1 = GameLogic.redeemCode(GameState(), "XMAS2026", halloweenActive = false, christmasActive = true, now = now)
        assertTrue(r1 is GameLogic.CodeResult.Ok)
        val after = (r1 as GameLogic.CodeResult.Ok).state
        assertEquals(50, after.snowflakes)
        assertEquals(2500.0, after.points, 0.001)

        val rDup = GameLogic.redeemCode(after, "XMAS2026", halloweenActive = false, christmasActive = true, now = now)
        assertTrue(rDup is GameLogic.CodeResult.Error)

        val rOffSeason = GameLogic.redeemCode(GameState(), "XMAS2026", halloweenActive = false, christmasActive = false, now = now)
        assertTrue(rOffSeason is GameLogic.CodeResult.Error)
    }
}
