package com.kebabclicker.app.model

import androidx.annotation.StringRes
import com.kebabclicker.app.R
import java.time.DayOfWeek

/**
 * Modular schedule definitions for time-limited events.
 * New events can be added by appending a [SpecialEventDef] to [EventCatalog].
 */
sealed class EventSchedule {
    /** Active every year from startMonth/startDay 00:00:00 through endMonth/endDay 23:59:59.999 local time. */
    data class AnnualRange(
        val startMonth: Int,
        val startDay: Int,
        val endMonth: Int,
        val endDay: Int,
    ) : EventSchedule()

    /** Active every year around Gregorian Easter Sunday. */
    data class EasterWindow(val daysBefore: Long = 7, val daysAfter: Long = 7) : EventSchedule()

    /** Active every month on [startDay..endDay] (clamped to month length). */
    data class MonthlyDays(val startDay: Int, val endDay: Int) : EventSchedule()

    /** Active every week from startDay@startHour:00 until endDay@endHour:00 (inclusive if endMinute59=true). */
    data class WeeklyWindow(
        val startDay: DayOfWeek,
        val startHour: Int,
        val endDay: DayOfWeek,
        val endHour: Int,
        val inclusiveEndMinute: Boolean = false,
    ) : EventSchedule()
}

data class EventThemeColors(
    val primaryHex: Long,
    val secondaryHex: Long,
    val accentHex: Long,
    val surfaceTintHex: Long,
)

enum class EventChallengeMetric {
    LOGIN_IN_EVENT,
    CLICKS_IN_EVENT,
    KEBABS_IN_EVENT,
    GOLDEN_OR_GIFTS_IN_EVENT,
    CHRISTMAS_UPGRADES,
}

data class BoostTemplate(val kind: BoostKind, val amount: Double, val durationMs: Long, val label: String)

data class EventChallengeDef(
    val id: String,
    @StringRes val titleRes: Int,
    val metric: EventChallengeMetric,
    val goal: Long,
    val rewardPoints: Double = 0.0,
    val rewardEventPoints: Int = 0,
    val rewardSnowflakes: Int = 0,
    val rewardRebirth: Int = 0,
    val rewardSkinId: String? = null,
    val rewardBoost: BoostTemplate? = null,
)

data class SpecialEventDef(
    val id: String,
    val emoji: String,
    @StringRes val nameRes: Int,
    @StringRes val descRes: Int,
    @StringRes val bonusTextRes: Int,
    @StringRes val scheduleTextRes: Int,
    val schedule: EventSchedule,
    val theme: EventThemeColors,
    val clickMultiplier: Double = 1.0,
    val coinMultiplier: Double = 1.0,
    val chefMultiplier: Double = 1.0,
    val goldenChance: Double = 0.05,
    val goldenValueMultiplier: Double = 1.0,
    val eventPointsPerClick: Int = 0,
    val eventPointsPerSecond: Int = 0,
    val eventPointsPerGolden: Int = 0,
    val isChristmas: Boolean = false,
    val isHalloween: Boolean = false,
    val priority: Int = 0,
    val challenges: List<EventChallengeDef> = emptyList(),
    val shop: List<ShopItemDef> = emptyList(),
)

private fun standardEventChallenges(prefix: String): List<EventChallengeDef> = listOf(
    EventChallengeDef("${prefix}_login", R.string.ch_ev_login, EventChallengeMetric.LOGIN_IN_EVENT, 1, rewardPoints = 500.0, rewardEventPoints = 100),
    EventChallengeDef("${prefix}_clicks", R.string.ch_ev_clicks150, EventChallengeMetric.CLICKS_IN_EVENT, 150, rewardPoints = 1500.0, rewardEventPoints = 250),
    EventChallengeDef("${prefix}_kebabs", R.string.ch_ev_kebabs5k, EventChallengeMetric.KEBABS_IN_EVENT, 5000, rewardEventPoints = 400, rewardBoost = BoostTemplate(BoostKind.CLICK, 2.0, 30 * 60_000L, "x2")),
    EventChallengeDef("${prefix}_golden", R.string.ch_ev_golden3, EventChallengeMetric.GOLDEN_OR_GIFTS_IN_EVENT, 3, rewardPoints = 5000.0, rewardEventPoints = 500),
)

val ChristmasChallenges = listOf(
    EventChallengeDef("xmas_login", R.string.ch_xmas_login, EventChallengeMetric.LOGIN_IN_EVENT, 1, rewardPoints = 500.0, rewardSnowflakes = 25),
    EventChallengeDef("xmas_clicks250", R.string.ch_xmas_clicks250, EventChallengeMetric.CLICKS_IN_EVENT, 250, rewardPoints = 2500.0, rewardSnowflakes = 40),
    EventChallengeDef("xmas_kebabs10k", R.string.ch_xmas_kebabs10k, EventChallengeMetric.KEBABS_IN_EVENT, 10_000, rewardSnowflakes = 60, rewardRebirth = 1),
    EventChallengeDef("xmas_gifts10", R.string.ch_xmas_gifts10, EventChallengeMetric.GOLDEN_OR_GIFTS_IN_EVENT, 10, rewardSnowflakes = 80, rewardBoost = BoostTemplate(BoostKind.CLICK, 2.0, HOUR_MS, "x2")),
    EventChallengeDef("xmas_upgrades3", R.string.ch_xmas_upgrades3, EventChallengeMetric.CHRISTMAS_UPGRADES, 3, rewardPoints = 10_000.0, rewardSnowflakes = 100),
    EventChallengeDef("xmas_clicks1500", R.string.ch_xmas_clicks1500, EventChallengeMetric.CLICKS_IN_EVENT, 1500, rewardSnowflakes = 150, rewardRebirth = 1, rewardSkinId = "santa"),
)

val EventCatalog: List<SpecialEventDef> = listOf(
    SpecialEventDef(
        id = "christmas",
        emoji = "🎄",
        nameRes = R.string.ev_christmas_name,
        descRes = R.string.ev_christmas_desc,
        bonusTextRes = R.string.ev_christmas_bonus,
        scheduleTextRes = R.string.ev_christmas_schedule,
        schedule = EventSchedule.AnnualRange(12, 1, 12, 31),
        theme = EventThemeColors(0xFFE74C3C, 0xFF2ECC71, 0xFFFBBF24, 0xFF143524),
        clickMultiplier = 2.0,
        goldenChance = 0.20,
        eventPointsPerClick = 2,
        isChristmas = true,
        priority = 100,
        challenges = ChristmasChallenges,
        shop = ChristmasShopDefs,
    ),
    SpecialEventDef(
        id = "halloween",
        emoji = "🎃",
        nameRes = R.string.ev_halloween_name,
        descRes = R.string.ev_halloween_desc,
        bonusTextRes = R.string.ev_halloween_bonus,
        scheduleTextRes = R.string.ev_halloween_schedule,
        schedule = EventSchedule.AnnualRange(10, 11, 11, 1),
        theme = EventThemeColors(0xFFB06BFF, 0xFFFF8A2B, 0xFFE5483A, 0xFF2A1436),
        goldenChance = 0.15,
        isHalloween = true,
        priority = 90,
        challenges = standardEventChallenges("hal"),
        shop = HalloweenShopDefs,
    ),
    SpecialEventDef(
        id = "new_year",
        emoji = "🎆",
        nameRes = R.string.ev_new_year_name,
        descRes = R.string.ev_new_year_desc,
        bonusTextRes = R.string.ev_new_year_bonus,
        scheduleTextRes = R.string.ev_new_year_schedule,
        schedule = EventSchedule.AnnualRange(1, 1, 1, 7),
        theme = EventThemeColors(0xFF38BDF8, 0xFFFBBF24, 0xFFA855F7, 0xFF162038),
        clickMultiplier = 2.0,
        coinMultiplier = 1.5,
        goldenChance = 0.15,
        eventPointsPerClick = 2,
        priority = 80,
        challenges = standardEventChallenges("ny"),
        shop = listOf(
            ShopItemDef("newyearSkin", R.string.skin_newyear, 600, R.string.shop_item_skin_desc, skinId = "newyear", emoji = "🎆🌯"),
            ShopItemDef("multiplier24h", R.string.shop_item_mult24h_name, 900, R.string.shop_item_mult24h_desc, emoji = "⚡"),
            ShopItemDef("rebirthBoost", R.string.shop_item_rebirth_name, 1400, R.string.shop_item_rebirth_desc, emoji = "🔄"),
        ),
    ),
    SpecialEventDef(
        id = "easter",
        emoji = "🐣",
        nameRes = R.string.ev_easter_name,
        descRes = R.string.ev_easter_desc,
        bonusTextRes = R.string.ev_easter_bonus,
        scheduleTextRes = R.string.ev_easter_schedule,
        schedule = EventSchedule.EasterWindow(7, 7),
        theme = EventThemeColors(0xFFF472B6, 0xFF4ADE80, 0xFFFACC15, 0xFF2B1C30),
        chefMultiplier = 1.5,
        goldenChance = 0.18,
        goldenValueMultiplier = 1.5,
        eventPointsPerGolden = 10,
        priority = 75,
        challenges = standardEventChallenges("easter"),
        shop = listOf(
            ShopItemDef("easterSkin", R.string.skin_easter, 600, R.string.shop_item_skin_desc, skinId = "easter", emoji = "🐣🌯"),
            ShopItemDef("goldenBoost", R.string.shop_item_gold_name, 1200, R.string.shop_item_gold_desc, emoji = "🌟"),
            ShopItemDef("decorations", R.string.shop_item_decor_name, 1400, R.string.shop_item_decor_desc, emoji = "🌸"),
        ),
    ),
    SpecialEventDef(
        id = "summer",
        emoji = "☀️",
        nameRes = R.string.ev_summer_name,
        descRes = R.string.ev_summer_desc,
        bonusTextRes = R.string.ev_summer_bonus,
        scheduleTextRes = R.string.ev_summer_schedule,
        schedule = EventSchedule.AnnualRange(7, 1, 8, 31),
        theme = EventThemeColors(0xFFF59E0B, 0xFF06B6D4, 0xFFFB7185, 0xFF2E2212),
        clickMultiplier = 1.5,
        chefMultiplier = 1.5,
        eventPointsPerSecond = 1,
        priority = 70,
        challenges = standardEventChallenges("summer"),
        shop = listOf(
            ShopItemDef("summerSkin", R.string.skin_summer, 650, R.string.shop_item_skin_desc, skinId = "summer", emoji = "🏖️🌯"),
            ShopItemDef("autoClickBoost", R.string.shop_item_auto24h_name, 1100, R.string.shop_item_auto24h_desc, emoji = "🤖"),
            ShopItemDef("clickBoost", R.string.shop_item_click20_name, 1800, R.string.shop_item_click20_desc, emoji = "🔥"),
        ),
    ),
    SpecialEventDef(
        id = "double_coins",
        emoji = "💰",
        nameRes = R.string.ev_double_coins_name,
        descRes = R.string.ev_double_coins_desc,
        bonusTextRes = R.string.ev_double_coins_bonus,
        scheduleTextRes = R.string.ev_double_coins_schedule,
        schedule = EventSchedule.MonthlyDays(1, 3),
        theme = EventThemeColors(0xFFFACC15, 0xFFF97316, 0xFF22C55E, 0xFF2D220D),
        coinMultiplier = 2.0,
        priority = 60,
        challenges = standardEventChallenges("dbl"),
        shop = listOf(
            ShopItemDef("multiplier24h", R.string.shop_item_mult24h_name, 800, R.string.shop_item_mult24h_desc, emoji = "⚡"),
            ShopItemDef("clickBoost", R.string.shop_item_click20_name, 1600, R.string.shop_item_click20_desc, emoji = "💰"),
        ),
    ),
    SpecialEventDef(
        id = "golden_kebab",
        emoji = "🌟",
        nameRes = R.string.ev_golden_kebab_name,
        descRes = R.string.ev_golden_kebab_desc,
        bonusTextRes = R.string.ev_golden_kebab_bonus,
        scheduleTextRes = R.string.ev_golden_kebab_schedule,
        schedule = EventSchedule.MonthlyDays(14, 16),
        theme = EventThemeColors(0xFFFFD700, 0xFFFF8A2B, 0xFFFEF08A, 0xFF2F240B),
        goldenChance = 0.35,
        goldenValueMultiplier = 2.5,
        eventPointsPerGolden = 15,
        priority = 55,
        challenges = standardEventChallenges("gold"),
        shop = listOf(
            ShopItemDef("goldenBoost", R.string.shop_item_gold_name, 1200, R.string.shop_item_gold_desc, emoji = "🌟"),
            ShopItemDef("rebirthBoost", R.string.shop_item_rebirth_name, 1500, R.string.shop_item_rebirth_desc, emoji = "🔄"),
        ),
    ),
    SpecialEventDef(
        id = "festival",
        emoji = "🎪",
        nameRes = R.string.ev_festival_name,
        descRes = R.string.ev_festival_desc,
        bonusTextRes = R.string.ev_festival_bonus,
        scheduleTextRes = R.string.ev_festival_schedule,
        schedule = EventSchedule.WeeklyWindow(DayOfWeek.MONDAY, 0, DayOfWeek.WEDNESDAY, 12),
        theme = EventThemeColors(0xFFFFC93C, 0xFFFF8A2B, 0xFFE5483A, 0xFF2E1E12),
        goldenChance = 0.20,
        eventPointsPerGolden = 10,
        priority = 20,
        challenges = standardEventChallenges("fest"),
        shop = listOf(
            ShopItemDef("festivalSkin", R.string.skin_festival, 500, R.string.shop_item_skin_desc, skinId = "festival", emoji = "🌟🍢"),
            ShopItemDef("multiplier24h", R.string.shop_item_mult24h_name, 1000, R.string.shop_item_mult24h_desc, emoji = "⚡"),
            ShopItemDef("decorations", R.string.shop_item_decor_name, 1500, R.string.shop_item_decor_desc, emoji = "✨"),
        ),
    ),
    SpecialEventDef(
        id = "marathon",
        emoji = "🏃",
        nameRes = R.string.ev_marathon_name,
        descRes = R.string.ev_marathon_desc,
        bonusTextRes = R.string.ev_marathon_bonus,
        scheduleTextRes = R.string.ev_marathon_schedule,
        schedule = EventSchedule.WeeklyWindow(DayOfWeek.WEDNESDAY, 12, DayOfWeek.FRIDAY, 23),
        theme = EventThemeColors(0xFF38BDF8, 0xFFFF8A2B, 0xFF7BC67B, 0xFF142430),
        clickMultiplier = 2.0,
        eventPointsPerClick = 1,
        priority = 20,
        challenges = standardEventChallenges("mar"),
        shop = listOf(
            ShopItemDef("marathonSkin", R.string.skin_marathon, 600, R.string.shop_item_skin_desc, skinId = "marathon", emoji = "🏃🍢"),
            ShopItemDef("autoClickBoost", R.string.shop_item_auto24h_name, 1200, R.string.shop_item_auto24h_desc, emoji = "🤖"),
            ShopItemDef("goldenBoost", R.string.shop_item_gold_name, 1800, R.string.shop_item_gold_desc, emoji = "🌟"),
        ),
    ),
    SpecialEventDef(
        id = "weekend",
        emoji = "🍔",
        nameRes = R.string.ev_weekend_name,
        descRes = R.string.ev_weekend_desc,
        bonusTextRes = R.string.ev_weekend_bonus,
        scheduleTextRes = R.string.ev_weekend_schedule,
        schedule = EventSchedule.WeeklyWindow(DayOfWeek.SATURDAY, 0, DayOfWeek.SUNDAY, 23, inclusiveEndMinute = true),
        theme = EventThemeColors(0xFF7BC67B, 0xFFFFC93C, 0xFFFF8A2B, 0xFF182A1A),
        chefMultiplier = 3.0,
        eventPointsPerSecond = 2,
        priority = 20,
        challenges = standardEventChallenges("wknd"),
        shop = listOf(
            ShopItemDef("weekendSkin", R.string.skin_weekend, 700, R.string.shop_item_skin_desc, skinId = "weekend", emoji = "🍔🍢"),
            ShopItemDef("rebirthBoost", R.string.shop_item_rebirth_name, 1500, R.string.shop_item_rebirth_desc, emoji = "🔄"),
            ShopItemDef("clickBoost", R.string.shop_item_click20_name, 2000, R.string.shop_item_click20_desc, emoji = "👆"),
        ),
    ),
)
