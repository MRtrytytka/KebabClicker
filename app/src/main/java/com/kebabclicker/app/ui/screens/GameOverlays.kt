package com.kebabclicker.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kebabclicker.app.R
import com.kebabclicker.app.game.EventWindow
import com.kebabclicker.app.game.GameLogic
import com.kebabclicker.app.game.GameViewModel
import com.kebabclicker.app.game.UiExtras
import com.kebabclicker.app.model.*
import com.kebabclicker.app.ui.components.*
import com.kebabclicker.app.ui.i18n.LocalAppLocale
import com.kebabclicker.app.ui.i18n.str
import com.kebabclicker.app.ui.theme.KColors
import kotlin.math.min

enum class GameOverlay { UPGRADES, SHOP, EVENTS }

enum class ShopTab(val labelRes: Int) {
    RESTAURANT(R.string.tab_restaurant),
    REBIRTH(R.string.tab_rebirth),
    CHRISTMAS(R.string.tab_christmas),
    EVENT(R.string.tab_event),
    HALLOWEEN(R.string.tab_halloween),
    SKINS(R.string.tab_skins),
    CODES(R.string.tab_codes),
}

// =====================================================================
// UPGRADES OVERLAY
// =====================================================================

@Composable
fun UpgradesOverlayContent(vm: GameViewModel, s: GameState, ui: UiExtras) {
    val now = ui.events.nowMs.takeIf { it > 0 } ?: System.currentTimeMillis()
    val xmasActive = ui.events.bonuses.christmasActive

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            KCard(
                Modifier.fillMaxWidth(),
                border = if (xmasActive) KColors.XmasGreen else KColors.Brown,
            ) {
                Text(str(R.string.upgrades_current), color = KColors.Muted, fontSize = 12.sp)
                Text(
                    str(R.string.upgrades_current_click, formatNumber(GameLogic.clickPower(s, ui.events.bonuses, now))),
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    str(R.string.upgrades_current_auto, formatNumber(GameLogic.autoPerSec(s, ui.events.bonuses, now))),
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        if (xmasActive) {
            item {
                Text(
                    str(R.string.upgrades_christmas_section),
                    fontWeight = FontWeight.ExtraBold,
                    color = KColors.XmasGold,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            itemsIndexed(ChristmasUpgradeDefs) { i, def ->
                val level = s.christmasUpgradeLevels.getOrElse(i) { 0 }
                val maxed = level >= def.maxLevel
                val cost = GameLogic.christmasUpgradeCost(i, level)
                val affordable = !maxed && s.snowflakes >= cost
                KCard(
                    Modifier.fillMaxWidth(),
                    border = KColors.XmasGreen,
                    highlight = affordable,
                    highlightColor = KColors.XmasGold,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(50.dp).clip(CircleShape).background(KColors.XmasBgDeep),
                            contentAlignment = Alignment.Center,
                        ) { Text(def.emoji, fontSize = 26.sp) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(str(def.nameRes), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = KColors.XmasSnow)
                            Text(str(def.descRes), fontSize = 12.sp, color = KColors.Muted)
                            Text(
                                "${str(R.string.level_full, level)} / ${def.maxLevel}",
                                fontSize = 12.sp,
                                color = KColors.XmasIce,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    KButton(
                        text = when {
                            maxed -> str(R.string.upgrades_max_level)
                            affordable -> str(R.string.buy_for, "❄️ $cost")
                            else -> str(R.string.missing_amount, "❄️ ${cost - s.snowflakes}")
                        },
                        onClick = { vm.buyChristmasUpgrade(i) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = affordable,
                        brush = ChristmasGradient,
                        height = 44.dp,
                    )
                }
            }
        }

        item {
            Text(
                str(R.string.upgrades_core_section),
                fontWeight = FontWeight.ExtraBold,
                color = KColors.Orange,
                fontSize = 15.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        itemsIndexed(UpgradeDefs) { i, def ->
            val cost = s.upgradeCosts[i]
            val level = s.upgradePurchases[i]
            val affordable = s.points >= cost
            val total = def.value.toLong() * level
            KCard(Modifier.fillMaxWidth(), highlight = affordable) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(50.dp).clip(CircleShape).background(KColors.BgDeep),
                        contentAlignment = Alignment.Center,
                    ) { Text(def.emoji, fontSize = 26.sp) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(str(def.nameRes), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        Text(str(def.descRes), fontSize = 12.sp, color = KColors.Muted)
                        Text(
                            if (i == AUTO_INDEX) str(R.string.total_per_sec, str(R.string.level_full, level), formatNumber(total))
                            else str(R.string.total_per_click, str(R.string.level_full, level), formatNumber(total)),
                            fontSize = 12.sp,
                            color = KColors.Green,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                KButton(
                    text = if (affordable) str(R.string.buy_for, "💰 ${formatNumber(cost)}")
                    else str(R.string.missing_amount, "💰 ${formatNumber(cost - s.points)}"),
                    onClick = { vm.buyUpgrade(i) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = affordable,
                    height = 44.dp,
                )
            }
        }
    }
}

// =====================================================================
// SHOP OVERLAY
// =====================================================================

@Composable
fun ShopOverlayContent(
    vm: GameViewModel,
    s: GameState,
    ui: UiExtras,
    selectedTab: ShopTab,
    onSelectTab: (ShopTab) -> Unit,
) {
    val xmasActive = ui.events.bonuses.christmasActive
    val halActive = ui.events.bonuses.halloweenActive

    val visibleTabs = remember(xmasActive, halActive) {
        buildList {
            add(ShopTab.RESTAURANT)
            add(ShopTab.REBIRTH)
            if (xmasActive) add(ShopTab.CHRISTMAS)
            add(ShopTab.EVENT)
            if (halActive) add(ShopTab.HALLOWEEN)
            add(ShopTab.SKINS)
            add(ShopTab.CODES)
        }
    }
    val effectiveTab = if (selectedTab in visibleTabs) selectedTab else visibleTabs.first()
    val tabIndex = visibleTabs.indexOf(effectiveTab).coerceAtLeast(0)

    Column(Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = tabIndex,
            containerColor = Color.Transparent,
            contentColor = KColors.Orange,
            edgePadding = 8.dp,
            divider = {},
        ) {
            visibleTabs.forEach { tab ->
                val sel = tab == effectiveTab
                Tab(
                    selected = sel,
                    onClick = { onSelectTab(tab) },
                    text = {
                        Text(
                            str(tab.labelRes),
                            fontWeight = FontWeight.Bold,
                            color = if (sel) KColors.Orange else KColors.Muted,
                        )
                    },
                )
            }
        }
        when (effectiveTab) {
            ShopTab.RESTAURANT -> RestaurantTab(vm, s)
            ShopTab.REBIRTH -> RebirthTab(vm, s)
            ShopTab.CHRISTMAS -> ChristmasShopTab(vm, s, ui)
            ShopTab.EVENT -> EventShopTab(vm, s, ui)
            ShopTab.HALLOWEEN -> HalloweenTab(vm, s, ui)
            ShopTab.SKINS -> SkinsTab(vm, s)
            ShopTab.CODES -> CodesTab(vm)
        }
    }
}

@Composable
private fun TabColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
private fun ShopRow(
    emoji: String,
    title: String,
    desc: String,
    extra: String?,
    priceLabel: String,
    affordable: Boolean,
    buttonText: String,
    brush: Brush = OrangeGradient,
    border: Color = KColors.Brown,
    onBuy: () -> Unit,
) {
    KCard(Modifier.fillMaxWidth(), border = border, highlight = affordable) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 30.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Text(desc, fontSize = 12.sp, color = KColors.Muted)
                if (extra != null) Text(extra, fontSize = 12.sp, color = KColors.Green, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(10.dp))
        KButton("$buttonText • $priceLabel", onBuy, Modifier.fillMaxWidth(), enabled = affordable, brush = brush, height = 44.dp)
    }
}

@Composable
private fun RestaurantTab(vm: GameViewModel, s: GameState) = TabColumn {
    if (!s.restaurantUnlocked) {
        KCard(Modifier.fillMaxWidth(), highlight = s.points >= RESTAURANT_UNLOCK_COST) {
            Text(str(R.string.restaurant_title), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
            Text(str(R.string.restaurant_unlock_desc), fontSize = 13.sp, color = KColors.Muted)
            Spacer(Modifier.height(10.dp))
            AnimatedBar((s.points / RESTAURANT_UNLOCK_COST).toFloat())
            Spacer(Modifier.height(10.dp))
            KButton(
                str(R.string.restaurant_unlock_btn, formatNumber(RESTAURANT_UNLOCK_COST)),
                { vm.unlockRestaurant() },
                Modifier.fillMaxWidth(),
                enabled = s.points >= RESTAURANT_UNLOCK_COST,
            )
        }
    } else {
        RestaurantDefs.forEachIndexed { i, def ->
            val cost = GameLogic.restaurantCost(s, i)
            val n = s.restaurantCounts[i]
            val extra = when (i) {
                0 -> str(R.string.rest_chef_total, formatNumber(n * (s.chefValue + s.christmasChefBonus)))
                1 -> str(R.string.rest_waiter_total, n * 10)
                else -> str(R.string.rest_delivery_total, formatNumber(BASE_GOLDEN_VALUE + n * 20))
            }
            ShopRow(
                emoji = def.emoji,
                title = "${str(def.nameRes)} [$n]",
                desc = str(def.descRes),
                extra = extra,
                priceLabel = "💰 ${formatNumber(cost)}",
                affordable = s.points >= cost,
                buttonText = str(R.string.buy),
            ) { vm.buyRestaurant(i) }
        }
    }
}

@Composable
private fun RebirthTab(vm: GameViewModel, s: GameState) {
    var confirm by remember { mutableStateOf<String?>(null) }
    val rebirthCost = GameLogic.rebirthCost(s)
    val remainingNeeded = (rebirthCost.toDouble() - s.points).coerceAtLeast(0.0)
    val canRebirth = GameLogic.canRebirth(s)

    TabColumn {
        KCard(Modifier.fillMaxWidth()) {
            Text(str(R.string.rebirth_progress_title), color = KColors.Muted, fontSize = 12.sp)
            Text(str(R.string.rebirth_progress_line, s.rebirthPoints, s.prestigePoints), fontWeight = FontWeight.ExtraBold)
            Text(str(R.string.rebirth_count_label, s.rebirthsDone), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = KColors.Yellow)
            Text(str(R.string.rebirth_prestige_bonus, s.prestigePoints * 10), color = KColors.Green, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        KCard(Modifier.fillMaxWidth(), highlight = canRebirth) {
            Text(str(R.string.rebirth_title), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
            Text(str(R.string.rebirth_desc_scaled, formatNumber(rebirthCost)), fontSize = 13.sp, color = KColors.Muted)
            Spacer(Modifier.height(6.dp))
            Text(str(R.string.rebirth_next_cost_label, formatNumber(rebirthCost)), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = KColors.Yellow)
            Text(
                if (canRebirth) str(R.string.rebirth_ready)
                else str(R.string.rebirth_need_more, formatNumber(remainingNeeded)),
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = if (canRebirth) KColors.Green else KColors.Orange,
            )
            Spacer(Modifier.height(10.dp))
            AnimatedBar((s.points / rebirthCost).toFloat())
            Spacer(Modifier.height(10.dp))
            KButton(str(R.string.rebirth_btn, formatNumber(rebirthCost)), { confirm = "rebirth" }, Modifier.fillMaxWidth(), enabled = canRebirth)
        }
        KCard(Modifier.fillMaxWidth(), highlight = GameLogic.canPrestige(s)) {
            Text(str(R.string.prestige_title), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
            Text(str(R.string.prestige_desc), fontSize = 13.sp, color = KColors.Muted)
            Spacer(Modifier.height(10.dp))
            AnimatedBar(s.rebirthPoints / PRESTIGE_REBIRTH_COST.toFloat())
            Spacer(Modifier.height(10.dp))
            KButton(str(R.string.prestige_btn, PRESTIGE_REBIRTH_COST), { confirm = "prestige" }, Modifier.fillMaxWidth(), enabled = GameLogic.canPrestige(s))
        }
    }
    confirm?.let { which ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            containerColor = KColors.Surface,
            title = { Text(str(if (which == "rebirth") R.string.confirm_rebirth_title else R.string.confirm_prestige_title), color = KColors.Cream) },
            text = { Text(str(R.string.confirm_reset_run_msg), color = KColors.Cream) },
            confirmButton = {
                TextButton(onClick = { if (which == "rebirth") vm.rebirth() else vm.prestige(); confirm = null }) {
                    Text(str(R.string.yes), color = KColors.Orange)
                }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text(str(R.string.cancel), color = KColors.Muted) } },
        )
    }
}

@Composable
private fun ChristmasShopTab(vm: GameViewModel, s: GameState, ui: UiExtras) = TabColumn {
    val xmas = ui.events.christmasEvent
    if (xmas == null) {
        KCard(Modifier.fillMaxWidth(), border = KColors.XmasGreen) {
            Text(str(R.string.ev_christmas_name), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = KColors.XmasGold)
            Text(str(R.string.xmas_inactive_notice), fontSize = 13.sp, color = KColors.Muted)
        }
        return@TabColumn
    }

    KCard(Modifier.fillMaxWidth(), border = KColors.XmasGold) {
        Text("🎄 ${str(R.string.ev_christmas_name)}", fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = KColors.XmasGold)
        Text(str(R.string.remaining_time, formatTimeLeft(xmas.remainingMs(ui.events.nowMs))), fontSize = 12.sp, color = KColors.XmasIce)
        Spacer(Modifier.height(4.dp))
        Text(str(R.string.snowflakes_label, formatNumber(s.snowflakes.toLong())), fontWeight = FontWeight.ExtraBold, color = KColors.XmasSnow)
    }

    ChristmasShopDefs.forEach { item ->
        val ownedSkin = item.skinId != null && item.skinId in s.ownedSkins
        val selectedSkin = item.skinId != null && s.selectedSkin == item.skinId
        if (ownedSkin) {
            KCard(Modifier.fillMaxWidth(), border = KColors.XmasGreen) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(item.emoji, fontSize = 30.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(str(item.nameRes), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        Text(str(R.string.owned_label), fontSize = 12.sp, color = KColors.XmasGreen, fontWeight = FontWeight.Bold)
                    }
                    KButton(
                        text = if (selectedSkin) str(R.string.selected) else str(R.string.select),
                        onClick = { item.skinId?.let { vm.selectSkin(it) } },
                        enabled = !selectedSkin,
                        brush = ChristmasGradient,
                        height = 40.dp,
                    )
                }
            }
        } else {
            ShopRow(
                emoji = item.emoji,
                title = str(item.nameRes),
                desc = str(item.descRes),
                extra = null,
                priceLabel = "❄️ ${item.cost}",
                affordable = s.snowflakes >= item.cost,
                buttonText = str(R.string.buy),
                brush = ChristmasGradient,
                border = KColors.XmasGreen,
            ) { vm.buyChristmasItem(item) }
        }
    }
}

@Composable
private fun EventShopTab(vm: GameViewModel, s: GameState, ui: UiExtras) {
    val activeShops = ui.events.activeEvents.filter { !it.def.isChristmas && !it.def.isHalloween && it.def.shop.isNotEmpty() }
    TabColumn {
        KCard(Modifier.fillMaxWidth(), border = KColors.Yellow) {
            Text(str(R.string.event_points_label, formatNumber(s.eventPoints.toLong())), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = KColors.Yellow)
        }
        if (activeShops.isEmpty()) {
            KCard(Modifier.fillMaxWidth()) {
                Text(str(R.string.events_none_active_title), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                Text(str(R.string.events_no_active_shop), fontSize = 13.sp, color = KColors.Muted)
            }
        } else {
            activeShops.forEach { w ->
                Text("${w.def.emoji} ${str(w.def.nameRes)}", fontWeight = FontWeight.ExtraBold, color = Color(w.def.theme.primaryHex), fontSize = 15.sp)
                w.def.shop.forEach { item ->
                    val ownedSkin = item.skinId != null && item.skinId in s.ownedSkins
                    val selectedSkin = item.skinId != null && s.selectedSkin == item.skinId
                    if (ownedSkin) {
                        KCard(Modifier.fillMaxWidth(), border = Color(w.def.theme.primaryHex)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(item.emoji, fontSize = 30.sp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(str(item.nameRes), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                    Text(str(R.string.owned_label), fontSize = 12.sp, color = KColors.Green, fontWeight = FontWeight.Bold)
                                }
                                KButton(
                                    text = if (selectedSkin) str(R.string.selected) else str(R.string.select),
                                    onClick = { item.skinId?.let { vm.selectSkin(it) } },
                                    enabled = !selectedSkin,
                                    height = 40.dp,
                                )
                            }
                        }
                    } else {
                        ShopRow(
                            emoji = item.emoji,
                            title = str(item.nameRes),
                            desc = str(item.descRes),
                            extra = null,
                            priceLabel = "${formatNumber(item.cost.toLong())} 🏅",
                            affordable = s.eventPoints >= item.cost,
                            buttonText = str(R.string.buy),
                        ) { vm.buyEventItem(item) }
                    }
                }
            }
        }
    }
}

@Composable
private fun HalloweenTab(vm: GameViewModel, s: GameState, ui: UiExtras) {
    val hal = ui.events.halloweenEvent
    TabColumn {
        if (hal == null) {
            KCard(Modifier.fillMaxWidth(), border = KColors.Purple) {
                Text("🎃 ${str(R.string.ev_halloween_name)}", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = KColors.Purple)
                Text(str(R.string.hal_inactive_notice), fontSize = 13.sp, color = KColors.Muted)
            }
        } else {
            KCard(Modifier.fillMaxWidth(), border = KColors.Purple) {
                Text("🎃 ${str(R.string.ev_halloween_name)}", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = KColors.Purple)
                Text(str(R.string.remaining_time, formatTimeLeft(hal.remainingMs(ui.events.nowMs))), fontSize = 12.sp, color = KColors.Muted)
                Text("${str(R.string.candies_label, formatNumber(s.candies.toLong()))}   👻 ${s.ghostsDefeated}", fontWeight = FontWeight.Bold)
            }
            KCard(Modifier.fillMaxWidth()) {
                Text(str(R.string.hal_quests_title, GameLogic.completedQuests(s)), fontWeight = FontWeight.ExtraBold)
                Text(str(R.string.hal_boss_hint), fontSize = 12.sp, color = KColors.Muted)
                Spacer(Modifier.height(6.dp))
                QuestDefs.forEachIndexed { i, q ->
                    val st = s.quests[i]
                    Column(Modifier.padding(vertical = 4.dp)) {
                        Row {
                            Text((if (st.completed) "✅ " else "⬜ ") + str(q.titleRes), fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Text("+${q.reward}🍬", fontSize = 12.sp, color = KColors.Purple)
                        }
                        AnimatedBar((st.progress.toFloat() / q.goal), brush = PurpleGradient, height = 6.dp)
                    }
                }
            }
            HalloweenShopDefs.forEach { item ->
                val ownedSkin = item.skinId != null && item.skinId in s.ownedSkins
                if (!ownedSkin) {
                    ShopRow(
                        emoji = item.emoji,
                        title = str(item.nameRes),
                        desc = str(item.descRes),
                        extra = null,
                        priceLabel = "${item.cost}🍬",
                        affordable = s.candies >= item.cost,
                        buttonText = str(R.string.buy),
                        brush = PurpleGradient,
                    ) { vm.buyHalloweenItem(item) }
                }
            }
        }
    }
}

@Composable
private fun SkinsTab(vm: GameViewModel, s: GameState) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(SkinDefs) { skin ->
            val owned = skin.id in s.ownedSkins
            val selected = s.selectedSkin == skin.id
            Column(
                Modifier.clip(RoundedCornerShape(20.dp)).background(KColors.Surface)
                    .border(if (selected) 2.dp else 1.dp, if (selected) KColors.Yellow else KColors.Brown, RoundedCornerShape(20.dp))
                    .bouncyClickable(enabled = owned) { vm.selectSkin(skin.id) }
                    .padding(14.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(skin.emoji, fontSize = 42.sp, modifier = Modifier.alpha(if (owned) 1f else 0.35f))
                Spacer(Modifier.height(4.dp))
                Text(str(skin.nameRes), fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    when {
                        selected -> str(R.string.selected)
                        owned -> str(R.string.select)
                        else -> str(R.string.skin_unlock_hint)
                    },
                    fontSize = 11.sp,
                    color = if (selected) KColors.Yellow else KColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CodesTab(vm: GameViewModel) {
    var code by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<Pair<Boolean, Int>?>(null) }
    fun redeem() {
        when (val r = vm.redeemCode(code)) {
            is GameLogic.CodeResult.Ok -> { message = true to r.messageRes; code = "" }
            is GameLogic.CodeResult.Error -> message = false to r.messageRes
        }
    }
    TabColumn {
        KCard(Modifier.fillMaxWidth()) {
            Text(str(R.string.codes_title), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                singleLine = true,
                placeholder = { Text(str(R.string.codes_placeholder)) },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { redeem() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = KColors.Orange, unfocusedBorderColor = KColors.Brown,
                    focusedTextColor = KColors.Cream, unfocusedTextColor = KColors.Cream, cursorColor = KColors.Orange,
                ),
                shape = RoundedCornerShape(16.dp),
            )
            Spacer(Modifier.height(10.dp))
            KButton(str(R.string.codes_redeem_btn), { redeem() }, Modifier.fillMaxWidth())
            message?.let { (ok, msgRes) ->
                Spacer(Modifier.height(10.dp))
                Text(str(msgRes), color = if (ok) KColors.Green else KColors.Red, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            Text(str(R.string.codes_hint), fontSize = 12.sp, color = KColors.Muted)
        }
    }
}

// =====================================================================
// EVENTS OVERLAY
// =====================================================================

@Composable
fun EventsOverlayContent(
    vm: GameViewModel,
    s: GameState,
    ui: UiExtras,
    onOpenShopTab: (ShopTab) -> Unit,
    onOpenUpgrades: () -> Unit,
) {
    val locale = LocalAppLocale.current
    val snapshot = ui.events
    val now = snapshot.nowMs.takeIf { it > 0 } ?: System.currentTimeMillis()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                str(R.string.events_active_section),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                color = KColors.Yellow,
            )
        }

        if (snapshot.activeEvents.isEmpty()) {
            item {
                KCard(Modifier.fillMaxWidth()) {
                    Text(str(R.string.events_none_active_title), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(str(R.string.events_none_active_desc), fontSize = 13.sp, color = KColors.Muted)
                }
            }
        } else {
            items(snapshot.activeEvents.size) { idx ->
                val w = snapshot.activeEvents[idx]
                val primary = Color(w.def.theme.primaryHex)
                val secondary = Color(w.def.theme.secondaryHex)
                val accent = Color(w.def.theme.accentHex)
                val cardBrush = Brush.horizontalGradient(listOf(primary, secondary))

                KCard(
                    Modifier.fillMaxWidth(),
                    border = primary,
                    highlight = w.def.isChristmas,
                    highlightColor = KColors.XmasGold,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(w.def.emoji, fontSize = 34.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    str(w.def.nameRes),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    color = primary,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Chip(str(R.string.active_badge), color = KColors.Green)
                            }
                            Text(
                                str(R.string.date_range, formatEventDate(w.startMs, locale), formatEventDate(w.endMs, locale)),
                                fontSize = 11.sp,
                                color = KColors.Muted,
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(str(w.def.descRes), fontSize = 13.sp, color = KColors.Cream)
                    Spacer(Modifier.height(8.dp))

                    // Countdown + Bonus
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip("⏰ ${str(R.string.remaining_time, formatTimeLeft(w.remainingMs(now)))}", color = accent)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("✨ ${str(R.string.events_bonuses_label)}: ${str(w.def.bonusTextRes)}", fontSize = 12.sp, color = KColors.Green, fontWeight = FontWeight.Bold)

                    // Christmas Daily Gift & Quick Links
                    if (w.def.isChristmas) {
                        Spacer(Modifier.height(10.dp))
                        val dailyReady = GameLogic.canClaimChristmasDaily(s, now, true)
                        val dayNum = s.christmasDailyCount + 1
                        val previewSf = 20 + min(dayNum - 1, 10) * 5
                        val previewKebabs = (500.0 + (dayNum - 1) * 250.0) * GameLogic.prestigeMult(s)

                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                .background(KColors.XmasBgDeep)
                                .border(1.dp, if (dailyReady) KColors.XmasGold else KColors.XmasGreen, RoundedCornerShape(16.dp))
                                .padding(12.dp),
                        ) {
                            Text(
                                str(R.string.xmas_daily_title, if (dailyReady) dayNum else s.christmasDailyCount),
                                fontWeight = FontWeight.ExtraBold,
                                color = KColors.XmasGold,
                                fontSize = 14.sp,
                            )
                            Text(
                                if (dailyReady) str(R.string.xmas_daily_ready, previewSf, formatNumber(previewKebabs))
                                else str(R.string.xmas_daily_claimed, s.christmasDailyCount + 1),
                                fontSize = 12.sp,
                                color = KColors.XmasSnow,
                            )
                            Spacer(Modifier.height(8.dp))
                            KButton(
                                text = if (dailyReady) "🎁 ${str(R.string.claim)}" else "✅ ${str(R.string.claimed)}",
                                onClick = { vm.claimChristmasDaily() },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = dailyReady,
                                brush = ChristmasGradient,
                                height = 40.dp,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KButton(
                                text = str(R.string.events_christmas_shop_open),
                                onClick = { onOpenShopTab(ShopTab.CHRISTMAS) },
                                modifier = Modifier.weight(1f),
                                brush = ChristmasGradient,
                                height = 40.dp,
                            )
                            KButton(
                                text = str(R.string.events_christmas_upgrades_open),
                                onClick = onOpenUpgrades,
                                modifier = Modifier.weight(1f),
                                brush = cardBrush,
                                height = 40.dp,
                            )
                        }
                    } else if (w.def.shop.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        KButton(
                            text = str(R.string.events_shop_open),
                            onClick = { onOpenShopTab(if (w.def.isHalloween) ShopTab.HALLOWEEN else ShopTab.EVENT) },
                            modifier = Modifier.fillMaxWidth(),
                            brush = cardBrush,
                            height = 40.dp,
                        )
                    }

                    // Challenges & Non-Repeatable Rewards
                    if (w.def.challenges.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text(str(R.string.events_challenges_title), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = KColors.Cream)
                        Spacer(Modifier.height(6.dp))
                        w.def.challenges.forEach { ch ->
                            val progress = GameLogic.challengeProgress(s, w, ch).coerceAtMost(ch.goal)
                            val claimed = GameLogic.isChallengeClaimed(s, w, ch)
                            val canClaim = GameLogic.canClaimChallenge(s, w, ch)
                            Column(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(KColors.BgDeep.copy(alpha = 0.65f))
                                    .padding(10.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            (if (claimed) "✅ " else "") + str(ch.titleRes),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (claimed) KColors.Green else KColors.Cream,
                                        )
                                        Text(
                                            "${formatNumber(progress)} / ${formatNumber(ch.goal)}",
                                            fontSize = 11.sp,
                                            color = KColors.Muted,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    KButton(
                                        text = when {
                                            claimed -> str(R.string.claimed)
                                            canClaim -> str(R.string.claim)
                                            else -> "${(progress * 100 / ch.goal).coerceIn(0, 100)}%"
                                        },
                                        onClick = { vm.claimEventChallenge(w, ch) },
                                        enabled = canClaim,
                                        brush = cardBrush,
                                        height = 34.dp,
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                AnimatedBar((progress.toFloat() / ch.goal), brush = cardBrush, height = 6.dp)
                            }
                        }
                    }
                }
            }
        }

        // Upcoming Events Section
        if (snapshot.upcomingEvents.isNotEmpty()) {
            item {
                Text(
                    str(R.string.events_upcoming_section),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = KColors.Orange,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            items(snapshot.upcomingEvents.size) { idx ->
                val w = snapshot.upcomingEvents[idx]
                val primary = Color(w.def.theme.primaryHex)
                KCard(Modifier.fillMaxWidth(), border = primary.copy(alpha = 0.55f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(w.def.emoji, fontSize = 30.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    str(w.def.nameRes),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    color = KColors.Cream,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Chip(str(R.string.upcoming_badge), color = primary)
                            }
                            Text(str(w.def.scheduleTextRes), fontSize = 11.sp, color = KColors.Muted)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(str(w.def.descRes), fontSize = 12.sp, color = KColors.Muted)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip("⏳ ${str(R.string.starts_in, formatTimeLeft(w.startsInMs(now)))}", color = primary)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${str(R.string.date_range, formatEventDate(w.startMs, locale), formatEventDate(w.endMs, locale))}",
                        fontSize = 11.sp,
                        color = KColors.Muted,
                    )
                    Text(
                        "✨ ${str(w.def.bonusTextRes)}",
                        fontSize = 11.sp,
                        color = KColors.Green,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
