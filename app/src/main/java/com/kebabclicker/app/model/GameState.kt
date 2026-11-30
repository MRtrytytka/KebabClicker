package com.kebabclicker.app.model

import kotlinx.serialization.Serializable

@Serializable
enum class BoostKind { CLICK, AUTO }

/** Temporary boost (event shop, codes, Halloween/Christmas shop). Persisted with an absolute expiry time. */
@Serializable
data class Boost(
    val kind: BoostKind,
    val amount: Double,
    val expiresAt: Long,
    val label: String,
)

@Serializable
data class QuestState(val progress: Long = 0, val completed: Boolean = false)

/** Tracks per-window event challenge progress so restarts preserve progress and prevent repeat claims. */
@Serializable
data class EventWindowStats(
    val clicks: Long = 0,
    val kebabsEarned: Double = 0.0,
    val goldenCollected: Int = 0,
    val participated: Boolean = false,
)

/** Everything that is persisted for a player. */
@Serializable
data class GameState(
    val points: Double = 0.0,
    val clickValue: Double = 1.0,
    val rebirthPoints: Int = 0,
    val prestigePoints: Int = 0,
    val clickCount: Long = 0,
    val totalPoints: Double = 0.0,
    val goldenClicked: Int = 0,
    val legendaryClicked: Int = 0,
    val upgradeCosts: List<Long> = UpgradeDefs.map { it.baseCost },
    val upgradePurchases: List<Int> = UpgradeDefs.map { 0 },
    val restaurantUnlocked: Boolean = false,
    val restaurantCounts: List<Int> = RestaurantDefs.map { 0 },
    val chefValue: Double = 5.0,
    val goldenMult: Double = 1.0,
    val eventPoints: Int = 0,
    val usedCodes: Set<String> = emptySet(),
    val achievementUnlocks: Map<String, Long> = emptyMap(),
    val boosts: List<Boost> = emptyList(),
    val ownedSkins: Set<String> = setOf("default"),
    val selectedSkin: String = "default",
    // Halloween
    val candies: Int = 0,
    val ghostsDefeated: Int = 0,
    val quests: List<QuestState> = QuestDefs.map { QuestState() },
    val bossHealth: Double = 0.0,
    val halloweenParticipated: Boolean = false,
    // Christmas (Dec 1-31)
    val snowflakes: Int = 0,
    val christmasYear: Int = 0,
    val christmasClicks: Long = 0,
    val christmasKebabsEarned: Double = 0.0,
    val christmasGiftsCollected: Int = 0,
    val christmasUpgradesBought: Int = 0,
    val christmasUpgradeLevels: List<Int> = ChristmasUpgradeDefs.map { 0 },
    val christmasDailyDate: String = "",
    val christmasDailyCount: Int = 0,
    val christmasChefBonus: Double = 0.0,
    val christmasParticipated: Boolean = false,
    // Modular event challenge progress & non-repeatable claims
    val eventWindowProgress: Map<String, EventWindowStats> = emptyMap(),
    val claimedEventRewards: Set<String> = emptySet(),
    // Lifetime stats
    val playTimeSec: Long = 0,
    val rebirthsDone: Int = 0,
    val nextRebirthCost: Long = REBIRTH_COST,
    val upgradesBought: Int = 0,
    val lastActive: Long = 0,
) {
    /** Repairs lists after loading an older/corrupted save so indexing is always safe. */
    fun normalized(): GameState = copy(
        upgradeCosts = UpgradeDefs.indices.map { upgradeCosts.getOrElse(it) { UpgradeDefs[it].baseCost } },
        upgradePurchases = UpgradeDefs.indices.map { upgradePurchases.getOrElse(it) { 0 } },
        restaurantCounts = RestaurantDefs.indices.map { restaurantCounts.getOrElse(it) { 0 } },
        quests = QuestDefs.indices.map { quests.getOrElse(it) { QuestState() } },
        christmasUpgradeLevels = ChristmasUpgradeDefs.indices.map { christmasUpgradeLevels.getOrElse(it) { 0 } },
        ownedSkins = ownedSkins + "default",
        nextRebirthCost = com.kebabclicker.app.game.GameLogic.rebirthCostForCount(rebirthsDone),
    )
}
