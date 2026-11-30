package com.kebabclicker.app.model

import androidx.annotation.StringRes
import com.kebabclicker.app.R

data class UpgradeDef(
    val id: String,
    val emoji: String,
    @StringRes val nameRes: Int,
    val baseCost: Long,
    val value: Int,
    @StringRes val descRes: Int,
)

val UpgradeDefs = listOf(
    UpgradeDef("upgrade1", "🍖", R.string.upg1_name, 10, 1, R.string.upg1_desc),
    UpgradeDef("upgrade2", "🧀", R.string.upg2_name, 50, 5, R.string.upg2_desc),
    UpgradeDef("upgrade3", "🍔", R.string.upg3_name, 100, 10, R.string.upg3_desc),
    UpgradeDef("upgrade4", "🍟", R.string.upg4_name, 200, 20, R.string.upg4_desc),
    UpgradeDef("upgrade5", "👨‍👩‍👧", R.string.upg5_name, 500, 50, R.string.upg5_desc),
    UpgradeDef("upgrade6", "🌯", R.string.upg6_name, 1000, 100, R.string.upg6_desc),
    UpgradeDef("autoClicker", "🤖", R.string.upg_auto_name, 1000, 1, R.string.upg_auto_desc),
)
const val AUTO_INDEX = 6

data class ChristmasUpgradeDef(
    val id: String,
    val emoji: String,
    @StringRes val nameRes: Int,
    @StringRes val descRes: Int,
    val baseSnowflakeCost: Int,
    val maxLevel: Int,
)

val ChristmasUpgradeDefs = listOf(
    ChristmasUpgradeDef("xmas_spices", "🎄", R.string.xmas_upg1_name, R.string.xmas_upg1_desc, 15, 10),
    ChristmasUpgradeDef("xmas_elves", "🧝", R.string.xmas_upg2_name, R.string.xmas_upg2_desc, 20, 10),
    ChristmasUpgradeDef("xmas_sleigh", "🛷", R.string.xmas_upg3_name, R.string.xmas_upg3_desc, 30, 5),
    ChristmasUpgradeDef("xmas_magnet", "❄️", R.string.xmas_upg4_name, R.string.xmas_upg4_desc, 35, 5),
)

data class RestaurantDef(
    val id: String,
    val emoji: String,
    @StringRes val nameRes: Int,
    val baseCost: Long,
    @StringRes val descRes: Int,
)

val RestaurantDefs = listOf(
    RestaurantDef("chef", "👨‍🍳", R.string.rest_chef_name, 500, R.string.rest_chef_desc),
    RestaurantDef("waiter", "🍽️", R.string.rest_waiter_name, 1000, R.string.rest_waiter_desc),
    RestaurantDef("delivery", "🚚", R.string.rest_delivery_name, 2000, R.string.rest_delivery_desc),
)

const val RESTAURANT_UNLOCK_COST = 10_000L
const val REBIRTH_COST = 5_000L
const val PRESTIGE_REBIRTH_COST = 10
const val BASE_GOLDEN_VALUE = 50.0
const val LEGENDARY_VALUE = 500.0
const val BOSS_MAX_HEALTH = 10_000.0
const val DAY_MS = 24L * 60 * 60 * 1000
const val HOUR_MS = 60L * 60 * 1000

// ---------- Achievements ----------

enum class AchType {
    CLICKS, GOLDEN, LEGENDARY, REBIRTHS, PRESTIGE, RESTAURANT, UPGRADES, TOTAL_POINTS,
    HALLOWEEN, CHRISTMAS_PLAY, CHRISTMAS_GIFTS, CHRISTMAS_UPGRADES, CHRISTMAS_CHALLENGES,
}

data class AchievementDef(
    val id: String,
    val emoji: String,
    @StringRes val nameRes: Int,
    @StringRes val descRes: Int,
    val goal: Double,
    val type: AchType,
    @StringRes val categoryRes: Int,
    val reward: Long,
)

val AchievementDefs = listOf(
    AchievementDef("firstClick", "👆", R.string.ach_firstClick_name, R.string.ach_firstClick_desc, 1.0, AchType.CLICKS, R.string.ach_cat_basic, 500),
    AchievementDef("hundredClicks", "💯", R.string.ach_hundredClicks_name, R.string.ach_hundredClicks_desc, 100.0, AchType.CLICKS, R.string.ach_cat_basic, 500),
    AchievementDef("thousandClicks", "🎯", R.string.ach_thousandClicks_name, R.string.ach_thousandClicks_desc, 1000.0, AchType.CLICKS, R.string.ach_cat_basic, 1000),
    AchievementDef("goldenKebab", "🌟", R.string.ach_goldenKebab_name, R.string.ach_goldenKebab_desc, 1.0, AchType.GOLDEN, R.string.ach_cat_kebabs, 500),
    AchievementDef("goldenMaster", "🌟", R.string.ach_goldenMaster_name, R.string.ach_goldenMaster_desc, 10.0, AchType.GOLDEN, R.string.ach_cat_kebabs, 1000),
    AchievementDef("legendary", "💎", R.string.ach_legendary_name, R.string.ach_legendary_desc, 1.0, AchType.LEGENDARY, R.string.ach_cat_kebabs, 500),
    AchievementDef("rebirth", "🔄", R.string.ach_rebirth_name, R.string.ach_rebirth_desc, 1.0, AchType.REBIRTHS, R.string.ach_cat_progress, 500),
    AchievementDef("rebirthMaster", "🔄", R.string.ach_rebirthMaster_name, R.string.ach_rebirthMaster_desc, 5.0, AchType.REBIRTHS, R.string.ach_cat_progress, 1000),
    AchievementDef("prestige", "⭐", R.string.ach_prestige_name, R.string.ach_prestige_desc, 1.0, AchType.PRESTIGE, R.string.ach_cat_progress, 500),
    AchievementDef("restaurant", "🏪", R.string.ach_restaurant_name, R.string.ach_restaurant_desc, 1.0, AchType.RESTAURANT, R.string.ach_cat_buildings, 500),
    AchievementDef("upgradeMaster", "⚡", R.string.ach_upgradeMaster_name, R.string.ach_upgradeMaster_desc, 10.0, AchType.UPGRADES, R.string.ach_cat_upgrades, 1000),
    AchievementDef("pointMillion", "💰", R.string.ach_pointMillion_name, R.string.ach_pointMillion_desc, 1_000_000.0, AchType.TOTAL_POINTS, R.string.ach_cat_points, 2000),
    AchievementDef("halloween2025", "🎃", R.string.ach_halloween_name, R.string.ach_halloween_desc, 1.0, AchType.HALLOWEEN, R.string.ach_cat_special, 5000),
    AchievementDef("xmasWonderland", "❄️", R.string.ach_xmas_wonder_name, R.string.ach_xmas_wonder_desc, 1.0, AchType.CHRISTMAS_PLAY, R.string.ach_cat_christmas, 1500),
    AchievementDef("xmasGifts", "🎁", R.string.ach_xmas_gifts_name, R.string.ach_xmas_gifts_desc, 10.0, AchType.CHRISTMAS_GIFTS, R.string.ach_cat_christmas, 2500),
    AchievementDef("xmasUpgrades", "🎅", R.string.ach_xmas_upgrades_name, R.string.ach_xmas_upgrades_desc, 5.0, AchType.CHRISTMAS_UPGRADES, R.string.ach_cat_christmas, 3000),
    AchievementDef("xmasMaster", "🎄", R.string.ach_xmas_master_name, R.string.ach_xmas_master_desc, 4.0, AchType.CHRISTMAS_CHALLENGES, R.string.ach_cat_christmas, 5000),
)

// ---------- Skins ----------

data class SkinDef(val id: String, @StringRes val nameRes: Int, val emoji: String)

val SkinDefs = listOf(
    SkinDef("default", R.string.skin_default, "🌯"),
    SkinDef("festival", R.string.skin_festival, "🌟🍢"),
    SkinDef("marathon", R.string.skin_marathon, "🏃🍢"),
    SkinDef("weekend", R.string.skin_weekend, "🍔🍢"),
    SkinDef("pumpkin", R.string.skin_pumpkin, "🎃🍢"),
    SkinDef("ghost", R.string.skin_ghost, "👻🍢"),
    SkinDef("vampire", R.string.skin_vampire, "🧛🍢"),
    SkinDef("santa", R.string.skin_santa, "🎅🌯"),
    SkinDef("snowman", R.string.skin_snowman, "⛄🌯"),
    SkinDef("xmastree", R.string.skin_xmastree, "🎄🌯"),
    SkinDef("newyear", R.string.skin_newyear, "🎆🌯"),
    SkinDef("easter", R.string.skin_easter, "🐣🌯"),
    SkinDef("summer", R.string.skin_summer, "🏖️🌯"),
)

fun skinEmoji(id: String): String = SkinDefs.firstOrNull { it.id == id }?.emoji ?: "🌯"

// ---------- Shop & Event Items ----------

data class ShopItemDef(
    val id: String,
    @StringRes val nameRes: Int,
    val cost: Int,
    @StringRes val descRes: Int,
    val skinId: String? = null,
    val emoji: String = "🎁",
)

val ChristmasShopDefs = listOf(
    ShopItemDef("santaSkin", R.string.skin_santa, 80, R.string.shop_item_skin_desc, skinId = "santa", emoji = "🎅🌯"),
    ShopItemDef("snowmanSkin", R.string.skin_snowman, 60, R.string.shop_item_skin_desc, skinId = "snowman", emoji = "⛄🌯"),
    ShopItemDef("xmasTreeSkin", R.string.skin_xmastree, 100, R.string.shop_item_skin_desc, skinId = "xmastree", emoji = "🎄🌯"),
    ShopItemDef("cocoaBoost", R.string.xmas_shop_cocoa_name, 45, R.string.xmas_shop_cocoa_desc, emoji = "☕"),
    ShopItemDef("jingleBoost", R.string.xmas_shop_jingle_name, 55, R.string.xmas_shop_jingle_desc, emoji = "🔔"),
    ShopItemDef("northStar", R.string.xmas_shop_star_name, 120, R.string.xmas_shop_star_desc, emoji = "🌟"),
)

val HalloweenShopDefs = listOf(
    ShopItemDef("pumpkinSkin", R.string.skin_pumpkin, 50, R.string.shop_item_skin_desc, skinId = "pumpkin", emoji = "🎃🍢"),
    ShopItemDef("ghostSkin", R.string.skin_ghost, 100, R.string.shop_item_skin_desc, skinId = "ghost", emoji = "👻🍢"),
    ShopItemDef("vampireSkin", R.string.skin_vampire, 150, R.string.shop_item_skin_desc, skinId = "vampire", emoji = "🧛🍢"),
    ShopItemDef("halloweenBoost", R.string.hal_shop_boost_name, 200, R.string.hal_shop_boost_desc, emoji = "⚡"),
    ShopItemDef("spookyChef", R.string.hal_shop_chef_name, 300, R.string.hal_shop_chef_desc, emoji = "👨‍🍳"),
)

data class QuestDef(val id: String, @StringRes val titleRes: Int, val goal: Long, val reward: Int)

val QuestDefs = listOf(
    QuestDef("candies100", R.string.quest_candies100, 100, 50),
    QuestDef("ghosts50", R.string.quest_ghosts50, 50, 100),
    QuestDef("clicks666", R.string.quest_clicks666, 666, 75),
    QuestDef("bossDefeat", R.string.quest_boss, 1, 200),
    QuestDef("rebirthHalloween", R.string.quest_rebirth, 1, 150),
)

val HalloweenKebabValues = mapOf("pumpkin" to 300.0, "ghost" to 500.0, "vampire" to 800.0)

// ---------- Codes ----------

enum class CodeScope { ALWAYS, HALLOWEEN, CHRISTMAS }

data class CodeDef(val code: String, val scope: CodeScope, @StringRes val messageRes: Int)

val CodeDefs = listOf(
    CodeDef("KEBABGOD", CodeScope.ALWAYS, R.string.code_ok_kebabgod),
    CodeDef("UPDATE14", CodeScope.ALWAYS, R.string.code_ok_update14),
    CodeDef("COMBO", CodeScope.ALWAYS, R.string.code_ok_combo),
    CodeDef("HALLOWEEN2025", CodeScope.HALLOWEEN, R.string.code_ok_halloween),
    CodeDef("STRASZNYKEBAB", CodeScope.HALLOWEEN, R.string.code_ok_spooky),
    CodeDef("DUCHYIUPIORY", CodeScope.HALLOWEEN, R.string.code_ok_ghosts),
    CodeDef("TRICKORTREAT", CodeScope.HALLOWEEN, R.string.code_ok_trick),
    CodeDef("XMAS2026", CodeScope.CHRISTMAS, R.string.code_ok_xmas),
    CodeDef("SNOWFLAKE", CodeScope.CHRISTMAS, R.string.code_ok_snowflake),
    CodeDef("SANTAKEBAB", CodeScope.CHRISTMAS, R.string.code_ok_santa),
)
