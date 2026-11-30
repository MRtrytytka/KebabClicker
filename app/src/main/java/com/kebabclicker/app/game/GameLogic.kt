package com.kebabclicker.app.game

import com.kebabclicker.app.R
import com.kebabclicker.app.model.*
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.ZoneId
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

/** Pure game rules. Every function takes a [GameState] and returns a new one. */
object GameLogic {

    // ---------- derived values ----------

    fun prestigeMult(s: GameState) = 1.0 + s.prestigePoints * 0.1

    private fun boostClickMult(s: GameState, now: Long) =
        s.boosts.filter { it.kind == BoostKind.CLICK && it.expiresAt > now }.fold(1.0) { a, b -> a * b.amount }

    private fun boostAuto(s: GameState, now: Long) =
        s.boosts.filter { it.kind == BoostKind.AUTO && it.expiresAt > now }.sumOf { it.amount }

    private fun waiterMult(s: GameState) = 1.0 + 0.1 * s.restaurantCounts[1]

    fun christmasClickMult(s: GameState, christmasActive: Boolean): Double =
        if (christmasActive) 1.0 + 0.15 * s.christmasUpgradeLevels.getOrElse(0) { 0 } else 1.0

    fun christmasAutoPerSec(s: GameState, christmasActive: Boolean): Double =
        if (christmasActive) 15.0 * s.christmasUpgradeLevels.getOrElse(1) { 0 } else 0.0

    fun christmasSleighMult(s: GameState, christmasActive: Boolean): Double =
        if (christmasActive) 1.0 + 0.25 * s.christmasUpgradeLevels.getOrElse(2) { 0 } else 1.0

    fun christmasMagnetLevel(s: GameState, christmasActive: Boolean): Int =
        if (christmasActive) s.christmasUpgradeLevels.getOrElse(3) { 0 } else 0

    fun christmasUpgradeCost(i: Int, level: Int): Int {
        val def = ChristmasUpgradeDefs[i]
        return floor(def.baseSnowflakeCost * 1.65.pow(level)).toInt()
    }

    /** Points gained per tap. */
    fun clickPower(s: GameState, bonuses: CombinedEventBonuses, now: Long): Double =
        s.clickValue *
            boostClickMult(s, now) *
            waiterMult(s) *
            prestigeMult(s) *
            bonuses.clickMultiplier *
            bonuses.coinMultiplier *
            christmasClickMult(s, bonuses.christmasActive)

    fun autoPerSec(s: GameState, bonuses: CombinedEventBonuses, now: Long): Double =
        (s.upgradePurchases[AUTO_INDEX] + boostAuto(s, now) + christmasAutoPerSec(s, bonuses.christmasActive)) *
            prestigeMult(s) *
            bonuses.coinMultiplier

    fun chefPerSec(s: GameState, bonuses: CombinedEventBonuses): Double {
        if (!s.restaurantUnlocked) return 0.0
        val baseChef = s.chefValue + s.christmasChefBonus
        return s.restaurantCounts[0] * baseChef * bonuses.chefMultiplier * bonuses.coinMultiplier
    }

    fun perSecond(s: GameState, bonuses: CombinedEventBonuses, now: Long) =
        autoPerSec(s, bonuses, now) + chefPerSec(s, bonuses)

    fun goldenValue(s: GameState, bonuses: CombinedEventBonuses) =
        (BASE_GOLDEN_VALUE + s.restaurantCounts[2] * 20) *
            s.goldenMult *
            prestigeMult(s) *
            bonuses.goldenValueMultiplier *
            bonuses.coinMultiplier *
            christmasSleighMult(s, bonuses.christmasActive)

    fun legendaryValue(s: GameState, bonuses: CombinedEventBonuses) =
        LEGENDARY_VALUE * prestigeMult(s) * bonuses.coinMultiplier

    fun restaurantCost(s: GameState, i: Int): Long =
        floor(RestaurantDefs[i].baseCost * 1.15.pow(s.restaurantCounts[i])).toLong()

    private fun GameState.addPoints(v: Double) = copy(points = points + v, totalPoints = totalPoints + v)

    // ---------- event session & progress tracking ----------

    fun eventStatsKey(window: EventWindow) = "${window.def.id}_${window.windowKey}"
    fun challengeClaimKey(window: EventWindow, challengeId: String) = "${window.def.id}_${window.windowKey}_$challengeId"

    /**
     * Ensures year-scoped Christmas counters reset cleanly if a brand new year's December begins,
     * while preserving earned skins, snowflakes, achievements, and permanent blessings.
     * Also records participation in currently active events.
     */
    fun syncEventWindow(s: GameState, snapshot: EventSnapshot, zoneId: ZoneId = ZoneId.systemDefault()): GameState {
        var cur = s
        val xmas = snapshot.christmasEvent
        if (xmas != null) {
            val year = Instant.ofEpochMilli(snapshot.nowMs).atZone(zoneId).year
            if (cur.christmasYear != year) {
                cur = cur.copy(
                    christmasYear = year,
                    christmasClicks = 0,
                    christmasKebabsEarned = 0.0,
                    christmasGiftsCollected = 0,
                    christmasUpgradesBought = 0,
                    christmasUpgradeLevels = ChristmasUpgradeDefs.map { 0 },
                    christmasDailyDate = "",
                    christmasDailyCount = 0,
                )
            }
            if (!cur.christmasParticipated) {
                cur = cur.copy(christmasParticipated = true)
            }
        }
        if (snapshot.activeEvents.isNotEmpty()) {
            val map = cur.eventWindowProgress.toMutableMap()
            var changed = false
            for (w in snapshot.activeEvents) {
                val key = eventStatsKey(w)
                val existing = map[key]
                if (existing == null || !existing.participated) {
                    map[key] = (existing ?: EventWindowStats()).copy(participated = true)
                    changed = true
                }
            }
            if (changed) cur = cur.copy(eventWindowProgress = map)
        }
        return cur
    }

    private fun recordEventActivity(
        s: GameState,
        snapshot: EventSnapshot,
        clicksDelta: Long = 0,
        kebabsDelta: Double = 0.0,
        goldenDelta: Int = 0,
    ): GameState {
        if (snapshot.activeEvents.isEmpty()) return s
        val map = s.eventWindowProgress.toMutableMap()
        for (w in snapshot.activeEvents) {
            val key = eventStatsKey(w)
            val prev = map[key] ?: EventWindowStats(participated = true)
            map[key] = prev.copy(
                clicks = prev.clicks + clicksDelta,
                kebabsEarned = prev.kebabsEarned + kebabsDelta,
                goldenCollected = prev.goldenCollected + goldenDelta,
                participated = true,
            )
        }
        return s.copy(eventWindowProgress = map)
    }

    // ---------- actions ----------

    data class ClickOutcome(val state: GameState, val earned: Double, val snowflakesDropped: Int)

    fun click(s: GameState, snapshot: EventSnapshot, now: Long): ClickOutcome {
        val bonuses = snapshot.bonuses
        val earned = clickPower(s, bonuses, now)
        val newClickCount = s.clickCount + 1
        var snowflakeGain = 0
        if (bonuses.christmasActive && newClickCount % 5L == 0L) {
            snowflakeGain = 1 + christmasMagnetLevel(s, true)
        }
        var next = s.addPoints(earned).copy(
            clickCount = newClickCount,
            eventPoints = s.eventPoints + bonuses.eventPointsPerClick,
            snowflakes = s.snowflakes + snowflakeGain,
            christmasClicks = if (bonuses.christmasActive) s.christmasClicks + 1 else s.christmasClicks,
            christmasKebabsEarned = if (bonuses.christmasActive) s.christmasKebabsEarned + earned else s.christmasKebabsEarned,
            christmasParticipated = s.christmasParticipated || bonuses.christmasActive,
        )
        next = recordEventActivity(next, snapshot, clicksDelta = 1, kebabsDelta = earned)
        return ClickOutcome(next, earned, snowflakeGain)
    }

    fun passive(s: GameState, snapshot: EventSnapshot, now: Long, secs: Int): GameState {
        val bonuses = snapshot.bonuses
        val gain = perSecond(s, bonuses, now) * secs
        var next = s.addPoints(gain).copy(
            eventPoints = s.eventPoints + bonuses.eventPointsPerSecond * secs,
            christmasKebabsEarned = if (bonuses.christmasActive) s.christmasKebabsEarned + gain else s.christmasKebabsEarned,
        )
        next = recordEventActivity(next, snapshot, kebabsDelta = gain)
        return next
    }

    fun buyUpgrade(s: GameState, i: Int): GameState? {
        val cost = s.upgradeCosts[i]
        if (s.points < cost) return null
        val def = UpgradeDefs[i]
        val purchases = s.upgradePurchases.toMutableList().also { it[i]++ }
        val costs = s.upgradeCosts.toMutableList().also { it[i] = floor(cost * 1.5).toLong() }
        return s.copy(
            points = s.points - cost,
            upgradePurchases = purchases,
            upgradeCosts = costs,
            clickValue = if (i == AUTO_INDEX) s.clickValue else s.clickValue + def.value,
            upgradesBought = s.upgradesBought + 1,
        )
    }

    fun buyChristmasUpgrade(s: GameState, i: Int, christmasActive: Boolean): GameState? {
        if (!christmasActive) return null
        val def = ChristmasUpgradeDefs.getOrNull(i) ?: return null
        val level = s.christmasUpgradeLevels.getOrElse(i) { 0 }
        if (level >= def.maxLevel) return null
        val cost = christmasUpgradeCost(i, level)
        if (s.snowflakes < cost) return null
        val nextLevels = s.christmasUpgradeLevels.toMutableList().also { it[i] = level + 1 }
        return s.copy(
            snowflakes = s.snowflakes - cost,
            christmasUpgradeLevels = nextLevels,
            christmasUpgradesBought = s.christmasUpgradesBought + 1,
            christmasParticipated = true,
        )
    }

    fun unlockRestaurant(s: GameState): GameState? {
        if (s.restaurantUnlocked || s.points < RESTAURANT_UNLOCK_COST) return null
        return s.copy(points = s.points - RESTAURANT_UNLOCK_COST, restaurantUnlocked = true)
    }

    fun buyRestaurant(s: GameState, i: Int): GameState? {
        if (!s.restaurantUnlocked) return null
        val cost = restaurantCost(s, i)
        if (s.points < cost) return null
        val counts = s.restaurantCounts.toMutableList().also { it[i]++ }
        return s.copy(points = s.points - cost, restaurantCounts = counts)
    }

    private fun resetProgress(s: GameState) = s.copy(
        points = 0.0,
        clickValue = 1.0,
        upgradeCosts = UpgradeDefs.map { it.baseCost },
        upgradePurchases = UpgradeDefs.map { 0 },
        restaurantUnlocked = false,
        restaurantCounts = RestaurantDefs.map { 0 },
        goldenMult = 1.0,
    )

    /** Exact 1.2x scaling per completed Rebirth using decimal rounding to avoid float drift. */
    fun rebirthCostForCount(rebirthCount: Int): Long {
        if (rebirthCount <= 0) return REBIRTH_COST
        val scaled = BigDecimal.valueOf(REBIRTH_COST)
            .multiply(BigDecimal("1.2").pow(rebirthCount.coerceAtMost(200)))
            .setScale(0, RoundingMode.HALF_UP)
        return if (scaled > BigDecimal.valueOf(Long.MAX_VALUE)) Long.MAX_VALUE else scaled.toLong()
    }

    fun rebirthCost(s: GameState): Long = rebirthCostForCount(s.rebirthsDone)

    fun canRebirth(s: GameState) = s.points >= rebirthCost(s)
    fun canPrestige(s: GameState) = s.rebirthPoints >= PRESTIGE_REBIRTH_COST

    fun rebirth(s: GameState): GameState? {
        val cost = rebirthCost(s)
        if (s.points < cost) return null
        val nextCount = s.rebirthsDone + 1
        return resetProgress(s).copy(
            rebirthPoints = s.rebirthPoints + 1,
            rebirthsDone = nextCount,
            nextRebirthCost = rebirthCostForCount(nextCount),
        )
    }

    fun prestige(s: GameState): GameState? {
        if (!canPrestige(s)) return null
        return resetProgress(s).copy(prestigePoints = s.prestigePoints + 1, rebirthPoints = 0)
    }

    fun collectGolden(s: GameState, snapshot: EventSnapshot): Pair<GameState, Double> {
        val v = goldenValue(s, snapshot.bonuses)
        var next = s.addPoints(v).copy(
            goldenClicked = s.goldenClicked + 1,
            eventPoints = s.eventPoints + snapshot.bonuses.eventPointsPerGolden,
            christmasKebabsEarned = if (snapshot.bonuses.christmasActive) s.christmasKebabsEarned + v else s.christmasKebabsEarned,
        )
        next = recordEventActivity(next, snapshot, kebabsDelta = v, goldenDelta = 1)
        return next to v
    }

    fun collectLegendary(s: GameState, snapshot: EventSnapshot): Pair<GameState, Double> {
        val v = legendaryValue(s, snapshot.bonuses)
        var next = s.addPoints(v).copy(
            legendaryClicked = s.legendaryClicked + 1,
            christmasKebabsEarned = if (snapshot.bonuses.christmasActive) s.christmasKebabsEarned + v else s.christmasKebabsEarned,
        )
        next = recordEventActivity(next, snapshot, kebabsDelta = v)
        return next to v
    }

    // ---------- Christmas spawns & daily gift ----------

    data class GiftOutcome(val state: GameState, val snowflakes: Int, val kebabs: Double)

    fun collectChristmasGift(s: GameState, snapshot: EventSnapshot): GiftOutcome? {
        if (!snapshot.bonuses.christmasActive) return null
        val sleigh = christmasSleighMult(s, true)
        val magnet = christmasMagnetLevel(s, true)
        val sf = ((5 + magnet * 2) * sleigh).roundToInt().coerceAtLeast(5)
        val kebabs = (250.0 * prestigeMult(s) * sleigh * snapshot.bonuses.coinMultiplier)
        var next = s.addPoints(kebabs).copy(
            snowflakes = s.snowflakes + sf,
            christmasGiftsCollected = s.christmasGiftsCollected + 1,
            christmasKebabsEarned = s.christmasKebabsEarned + kebabs,
            christmasParticipated = true,
        )
        next = recordEventActivity(next, snapshot, kebabsDelta = kebabs, goldenDelta = 1)
        return GiftOutcome(next, sf, kebabs)
    }

    fun collectSantaKebab(s: GameState, snapshot: EventSnapshot): GiftOutcome? {
        if (!snapshot.bonuses.christmasActive) return null
        val sleigh = christmasSleighMult(s, true)
        val sf = (10 * sleigh).roundToInt()
        val kebabs = 400.0 * prestigeMult(s) * sleigh * snapshot.bonuses.coinMultiplier
        var next = s.addPoints(kebabs).copy(
            snowflakes = s.snowflakes + sf,
            christmasGiftsCollected = s.christmasGiftsCollected + 1,
            christmasKebabsEarned = s.christmasKebabsEarned + kebabs,
            christmasParticipated = true,
        )
        next = recordEventActivity(next, snapshot, kebabsDelta = kebabs, goldenDelta = 1)
        return GiftOutcome(next, sf, kebabs)
    }

    fun canClaimChristmasDaily(s: GameState, nowMs: Long, christmasActive: Boolean, zoneId: ZoneId = ZoneId.systemDefault()): Boolean {
        if (!christmasActive) return false
        val today = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate().toString()
        return s.christmasDailyDate != today
    }

    fun claimChristmasDaily(s: GameState, snapshot: EventSnapshot, zoneId: ZoneId = ZoneId.systemDefault()): GiftOutcome? {
        if (!snapshot.bonuses.christmasActive) return null
        val today = Instant.ofEpochMilli(snapshot.nowMs).atZone(zoneId).toLocalDate().toString()
        if (s.christmasDailyDate == today) return null
        val dayNum = s.christmasDailyCount + 1
        val sf = 20 + min(dayNum - 1, 10) * 5
        val kebabs = (500.0 + (dayNum - 1) * 250.0) * prestigeMult(s)
        var next = s.addPoints(kebabs).copy(
            snowflakes = s.snowflakes + sf,
            christmasDailyDate = today,
            christmasDailyCount = dayNum,
            christmasKebabsEarned = s.christmasKebabsEarned + kebabs,
            christmasParticipated = true,
        )
        next = recordEventActivity(next, snapshot, kebabsDelta = kebabs)
        return GiftOutcome(next, sf, kebabs)
    }

    // ---------- Event challenge progress & claiming ----------

    fun challengeProgress(s: GameState, window: EventWindow, ch: EventChallengeDef): Long {
        val stats = s.eventWindowProgress[eventStatsKey(window)] ?: EventWindowStats()
        return when (ch.metric) {
            EventChallengeMetric.LOGIN_IN_EVENT -> if (stats.participated) 1L else 0L
            EventChallengeMetric.CLICKS_IN_EVENT ->
                if (window.def.isChristmas) s.christmasClicks else stats.clicks
            EventChallengeMetric.KEBABS_IN_EVENT ->
                if (window.def.isChristmas) s.christmasKebabsEarned.toLong() else stats.kebabsEarned.toLong()
            EventChallengeMetric.GOLDEN_OR_GIFTS_IN_EVENT ->
                if (window.def.isChristmas) s.christmasGiftsCollected.toLong() else stats.goldenCollected.toLong()
            EventChallengeMetric.CHRISTMAS_UPGRADES -> s.christmasUpgradesBought.toLong()
        }
    }

    fun isChallengeClaimed(s: GameState, window: EventWindow, ch: EventChallengeDef): Boolean =
        challengeClaimKey(window, ch.id) in s.claimedEventRewards

    fun canClaimChallenge(s: GameState, window: EventWindow, ch: EventChallengeDef): Boolean =
        !isChallengeClaimed(s, window, ch) && challengeProgress(s, window, ch) >= ch.goal

    fun claimChallenge(s: GameState, window: EventWindow, ch: EventChallengeDef, now: Long): GameState? {
        if (!canClaimChallenge(s, window, ch)) return null
        val claimKey = challengeClaimKey(window, ch.id)
        var next = s.copy(
            claimedEventRewards = s.claimedEventRewards + claimKey,
            eventPoints = s.eventPoints + ch.rewardEventPoints,
            snowflakes = s.snowflakes + ch.rewardSnowflakes,
            rebirthPoints = s.rebirthPoints + ch.rewardRebirth,
        )
        if (ch.rewardPoints > 0) {
            next = next.addPoints(ch.rewardPoints)
        }
        ch.rewardBoost?.let { tpl ->
            next = next.copy(boosts = next.boosts + Boost(tpl.kind, tpl.amount, now + tpl.durationMs, tpl.label))
        }
        ch.rewardSkinId?.let { skinId ->
            next = if (skinId in next.ownedSkins) {
                next.copy(rebirthPoints = next.rebirthPoints + 1)
            } else {
                next.copy(ownedSkins = next.ownedSkins + skinId, selectedSkin = skinId)
            }
        }
        return next
    }

    // ---------- shops ----------

    fun selectSkin(s: GameState, id: String): GameState =
        if (id in s.ownedSkins) s.copy(selectedSkin = id) else s

    private fun applyItem(s: GameState, item: ShopItemDef, now: Long): GameState {
        item.skinId?.let { return s.copy(ownedSkins = s.ownedSkins + it, selectedSkin = it) }
        return when (item.id) {
            "multiplier24h" -> s.copy(boosts = s.boosts + Boost(BoostKind.CLICK, 2.0, now + DAY_MS, "x2"))
            "decorations" -> s.copy(chefValue = s.chefValue * 1.1)
            "autoClickBoost" -> s.copy(boosts = s.boosts + Boost(BoostKind.AUTO, 5.0, now + DAY_MS, "+5/s"))
            "goldenBoost" -> s.copy(goldenMult = s.goldenMult * 1.5)
            "rebirthBoost" -> s.copy(rebirthPoints = s.rebirthPoints + 1)
            "clickBoost" -> s.copy(clickValue = s.clickValue * 1.2)
            "halloweenBoost" -> s.copy(boosts = s.boosts + Boost(BoostKind.CLICK, 1.5, now + DAY_MS, "x1.5"))
            "spookyChef" -> s.copy(chefValue = s.chefValue + 10)
            "cocoaBoost" -> s.copy(boosts = s.boosts + Boost(BoostKind.CLICK, 2.5, now + DAY_MS, "x2.5"))
            "jingleBoost" -> s.copy(boosts = s.boosts + Boost(BoostKind.AUTO, 25.0, now + HOUR_MS, "+25/s"))
            "northStar" -> s.copy(christmasChefBonus = s.christmasChefBonus + 5.0)
            else -> s
        }
    }

    fun buyEventItem(s: GameState, item: ShopItemDef, now: Long): GameState? {
        if (item.skinId != null && item.skinId in s.ownedSkins) return null
        if (s.eventPoints < item.cost) return null
        return applyItem(s.copy(eventPoints = s.eventPoints - item.cost), item, now)
    }

    fun buyChristmasItem(s: GameState, item: ShopItemDef, christmasActive: Boolean, now: Long): GameState? {
        if (!christmasActive) return null
        if (item.skinId != null && item.skinId in s.ownedSkins) return null
        if (s.snowflakes < item.cost) return null
        return applyItem(s.copy(snowflakes = s.snowflakes - item.cost, christmasParticipated = true), item, now)
    }

    fun buyHalloweenItem(s: GameState, item: ShopItemDef, halloweenActive: Boolean, now: Long): GameState? {
        if (!halloweenActive) return null
        if (item.skinId != null && item.skinId in s.ownedSkins) return null
        if (s.candies < item.cost) return null
        return applyItem(s.copy(candies = s.candies - item.cost, halloweenParticipated = true), item, now)
    }

    // ---------- codes ----------

    sealed class CodeResult {
        data class Ok(val state: GameState, val messageRes: Int) : CodeResult()
        data class Error(val messageRes: Int) : CodeResult()
    }

    fun redeemCode(
        s: GameState,
        raw: String,
        halloweenActive: Boolean,
        christmasActive: Boolean,
        now: Long,
    ): CodeResult {
        val code = raw.trim().uppercase()
        if (code.isEmpty()) return CodeResult.Error(R.string.code_err_empty)
        val def = CodeDefs.firstOrNull {
            it.code == code && when (it.scope) {
                CodeScope.ALWAYS -> true
                CodeScope.HALLOWEEN -> halloweenActive
                CodeScope.CHRISTMAS -> christmasActive
            }
        } ?: return CodeResult.Error(R.string.code_err_invalid)
        if (code in s.usedCodes) return CodeResult.Error(R.string.code_err_used)
        val used = s.copy(usedCodes = s.usedCodes + code)
        val next = when (code) {
            "KEBABGOD", "DUCHYIUPIORY" -> used.copy(rebirthPoints = used.rebirthPoints + 1)
            "UPDATE14" -> used.addPoints(2000.0)
            "COMBO" -> used.copy(boosts = used.boosts + Boost(BoostKind.CLICK, 2.0, now + 60_000, "COMBO"))
            "HALLOWEEN2025" -> used.addPoints(666.0).copy(candies = used.candies + 50, halloweenParticipated = true)
            "STRASZNYKEBAB" -> used.copy(boosts = used.boosts + Boost(BoostKind.CLICK, 2.0, now + HOUR_MS, "SPOOKY"), halloweenParticipated = true)
            "TRICKORTREAT" -> used.copy(candies = used.candies + 100, ghostsDefeated = used.ghostsDefeated + 10, halloweenParticipated = true)
            "XMAS2026" -> used.addPoints(2500.0).copy(snowflakes = used.snowflakes + 50, christmasParticipated = true)
            "SNOWFLAKE" -> used.copy(
                snowflakes = used.snowflakes + 30,
                boosts = used.boosts + Boost(BoostKind.CLICK, 2.0, now + 30 * 60_000L, "SNOW"),
                christmasParticipated = true,
            )
            "SANTAKEBAB" -> used.copy(rebirthPoints = used.rebirthPoints + 1, snowflakes = used.snowflakes + 25, christmasParticipated = true)
            else -> used
        }
        return CodeResult.Ok(next, def.messageRes)
    }

    // ---------- achievements ----------

    fun achievementProgress(s: GameState, a: AchievementDef): Double = when (a.type) {
        AchType.CLICKS -> s.clickCount.toDouble()
        AchType.GOLDEN -> s.goldenClicked.toDouble()
        AchType.LEGENDARY -> s.legendaryClicked.toDouble()
        AchType.REBIRTHS -> s.rebirthPoints.toDouble()
        AchType.PRESTIGE -> s.prestigePoints.toDouble()
        AchType.RESTAURANT -> if (s.restaurantUnlocked) 1.0 else 0.0
        AchType.UPGRADES -> s.upgradePurchases.sum().toDouble()
        AchType.TOTAL_POINTS -> s.totalPoints
        AchType.HALLOWEEN -> if (s.halloweenParticipated) 1.0 else 0.0
        AchType.CHRISTMAS_PLAY -> if (s.christmasParticipated) 1.0 else 0.0
        AchType.CHRISTMAS_GIFTS -> s.christmasGiftsCollected.toDouble()
        AchType.CHRISTMAS_UPGRADES -> s.christmasUpgradesBought.toDouble()
        AchType.CHRISTMAS_CHALLENGES -> s.claimedEventRewards.count { it.startsWith("christmas_") }.toDouble()
    }

    fun checkAchievements(s: GameState, now: Long): Pair<GameState, List<AchievementDef>> {
        var cur = s
        val unlocked = mutableListOf<AchievementDef>()
        for (a in AchievementDefs) {
            if (a.id in cur.achievementUnlocks) continue
            if (achievementProgress(cur, a) >= a.goal) {
                cur = cur.addPoints(a.reward.toDouble()).copy(achievementUnlocks = cur.achievementUnlocks + (a.id to now))
                unlocked += a
            }
        }
        return cur to unlocked
    }

    // ---------- offline progress ----------

    /** Background / closed kebab generation is disabled per gameplay rules. */
    @Suppress("UNUSED_PARAMETER")
    fun offlineEarnings(s: GameState, now: Long): Double = 0.0

    // ---------- Halloween quests & spawns ----------

    fun completedQuests(s: GameState) = s.quests.count { it.completed }

    fun checkQuests(s: GameState): GameState {
        val progress = longArrayOf(
            s.candies.toLong(), s.ghostsDefeated.toLong(), s.clickCount,
            s.quests[3].progress, s.rebirthPoints.toLong(),
        )
        var candies = s.candies
        val quests = s.quests.mapIndexed { i, q ->
            val def = QuestDefs[i]
            if (!q.completed && progress[i] >= def.goal) {
                candies += def.reward
                QuestState(progress[i], true)
            } else QuestState(if (q.completed) q.progress else progress[i], q.completed)
        }
        return if (quests == s.quests && candies == s.candies) s else s.copy(quests = quests, candies = candies)
    }

    fun spawnBoss(s: GameState) = s.copy(bossHealth = BOSS_MAX_HEALTH)

    /** Returns new state and the reward when the boss dies (0 otherwise). */
    fun attackBoss(s: GameState): Pair<GameState, Double> {
        if (s.bossHealth <= 0) return s to 0.0
        val damage = s.clickValue * prestigeMult(s)
        val hp = max(0.0, s.bossHealth - damage)
        var next = s.copy(bossHealth = hp, halloweenParticipated = true)
        if (hp > 0) return next to 0.0
        val reward = 1000.0
        val quests = next.quests.toMutableList().also { it[3] = QuestState(1, it[3].completed) }
        next = next.addPoints(reward).copy(candies = next.candies + 200, quests = quests)
        return next to reward
    }

    fun collectHalloweenKebab(s: GameState, type: String): Pair<GameState, Double> {
        val v = (HalloweenKebabValues[type] ?: 0.0) * prestigeMult(s)
        return s.addPoints(v).copy(candies = s.candies + 20, halloweenParticipated = true) to v
    }

    /** Ghost: 30% prank (-10% click value), otherwise 10-29 candies. Returns (state, candies or -1 for a prank). */
    fun catchGhost(s: GameState, rnd: Random): Pair<GameState, Int> {
        val base = s.copy(ghostsDefeated = s.ghostsDefeated + 1, halloweenParticipated = true)
        return if (rnd.nextDouble() < 0.3) {
            base.copy(clickValue = max(1.0, s.clickValue * 0.9)) to -1
        } else {
            val candy = 10 + rnd.nextInt(20)
            base.copy(candies = s.candies + candy) to candy
        }
    }
}
