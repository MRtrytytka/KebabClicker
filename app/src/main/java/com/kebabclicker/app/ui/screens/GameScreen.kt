package com.kebabclicker.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kebabclicker.app.R
import com.kebabclicker.app.game.GameLogic
import com.kebabclicker.app.game.GameViewModel
import com.kebabclicker.app.game.Spawn
import com.kebabclicker.app.model.*
import com.kebabclicker.app.ui.components.*
import com.kebabclicker.app.ui.i18n.str
import com.kebabclicker.app.ui.theme.KColors
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private data class FloatText(val id: Int, val text: String, val x: Float, val y: Float, val color: Color)
private data class SparkleParticle(val id: Int, val x: Float, val y: Float, val angle: Float, val emoji: String)

@Composable
fun GameScreen(
    vm: GameViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val s by vm.state.collectAsState()
    val ui by vm.ui.collectAsState()
    val settings by vm.settings.collectAsState()

    var activeOverlay by remember { mutableStateOf<GameOverlay?>(null) }
    var shopTab by remember { mutableStateOf(ShopTab.RESTAURANT) }

    DisposableEffect(Unit) {
        vm.setGameVisible(true)
        onDispose { vm.setGameVisible(false) }
    }

    BackHandler(enabled = activeOverlay != null) {
        activeOverlay = null
    }

    val floats = remember { mutableStateListOf<FloatText>() }
    val sparkles = remember { mutableStateListOf<SparkleParticle>() }
    var nextId by remember { mutableIntStateOf(0) }
    fun addFloat(text: String, x: Float, y: Float, color: Color = KColors.Yellow) {
        floats.add(FloatText(nextId++, text, x, y, color))
    }

    fun spawnXmasBurst(x: Float, y: Float) {
        val glyphs = listOf("❄️", "✨", "⭐")
        repeat(4) { idx ->
            sparkles.add(
                SparkleParticle(
                    id = nextId++,
                    x = x,
                    y = y,
                    angle = (idx * 1.57f) + Random.nextFloat() * 0.9f,
                    emoji = glyphs[(idx + Random.nextInt(glyphs.size)) % glyphs.size],
                ),
            )
        }
    }

    val now = ui.events.nowMs.takeIf { it > 0 } ?: System.currentTimeMillis()
    val bonuses = ui.events.bonuses
    val xmasActive = bonuses.christmasActive
    val perClick = GameLogic.clickPower(s, bonuses, now)
    val perSec = GameLogic.perSecond(s, bonuses, now)

    val affordableUpgrades = UpgradeDefs.indices.count { s.points >= s.upgradeCosts[it] } +
        if (xmasActive) ChristmasUpgradeDefs.indices.count { i ->
            val lvl = s.christmasUpgradeLevels.getOrElse(i) { 0 }
            lvl < ChristmasUpgradeDefs[i].maxLevel && s.snowflakes >= GameLogic.christmasUpgradeCost(i, lvl)
        } else 0

    val claimableEventsCount = ui.events.activeEvents.sumOf { w ->
        w.def.challenges.count { GameLogic.canClaimChallenge(s, w, it) }
    } + if (GameLogic.canClaimChristmasDaily(s, now, xmasActive)) 1 else 0

    ScreenBackground(christmasMode = xmasActive) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val screenW = with(density) { maxWidth.toPx() }
            val screenH = with(density) { maxHeight.toPx() }

            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                // Top bar
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(KColors.SurfaceHi).bouncyClickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, str(R.string.back), tint = KColors.Cream) }
                    Spacer(Modifier.width(8.dp))
                    Chip(str(if (ui.isDay) R.string.day_label else R.string.night_label), color = KColors.Yellow)
                    Spacer(Modifier.width(6.dp))
                    Chip(str(ui.weather.labelRes), color = if (xmasActive) KColors.XmasIce else KColors.Orange)
                    Spacer(Modifier.weight(1f))
                    if (xmasActive) {
                        Chip(
                            text = if (settings.christmasMusicMuted) "🔇🎄" else "🔔🎄",
                            color = if (settings.christmasMusicMuted) KColors.Muted else KColors.XmasGold,
                            onClick = vm::toggleChristmasMusicMute,
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(KColors.SurfaceHi).bouncyClickable(onClick = onOpenSettings),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Default.Settings, str(R.string.settings_title), tint = KColors.Cream, modifier = Modifier.size(20.dp)) }
                }

                if (xmasActive) {
                    FestiveLightsStrip(Modifier.fillMaxWidth().padding(horizontal = 14.dp))
                }

                // Scrollable gameplay canvas
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // HUD card
                    KCard(
                        Modifier.fillMaxWidth(),
                        border = if (xmasActive) KColors.XmasGreen else KColors.Brown,
                        highlight = xmasActive,
                        highlightColor = KColors.XmasGold,
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "💰 ${formatNumber(s.points)}",
                                fontSize = 31.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (xmasActive) KColors.XmasGold else KColors.Yellow,
                                modifier = Modifier.weight(1f),
                            )
                            if (xmasActive) {
                                Chip("❄️ ${formatNumber(s.snowflakes.toLong())}", color = KColors.XmasIce)
                            } else if (bonuses.halloweenActive) {
                                Chip("🍬 ${formatNumber(s.candies.toLong())}", color = KColors.Purple)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Chip(str(R.string.per_click_chip, formatNumber(perClick)))
                            Chip(str(R.string.per_sec_chip, formatNumber(perSec)), color = KColors.Green)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Chip("🔄 ${s.rebirthPoints}", color = KColors.Muted)
                            Chip(str(R.string.prestige_chip, s.prestigePoints, s.prestigePoints * 10), color = KColors.Muted)
                            if (s.eventPoints > 0) Chip("🏅 ${formatNumber(s.eventPoints.toLong())}", color = KColors.Yellow)
                        }
                    }

                    // Main Kebab Button
                    Spacer(Modifier.height(10.dp))
                    val kebabSize = min(this@BoxWithConstraints.maxWidth.value * 0.62f, 250f).dp
                    KebabButton(
                        emoji = skinEmoji(s.selectedSkin),
                        size = kebabSize,
                        christmasMode = xmasActive,
                        onTap = { localOffset, origin ->
                            val outcome = vm.onKebabClick()
                            if (outcome != null) {
                                val tx = origin.x + localOffset.x - 40f
                                val ty = origin.y + localOffset.y - 30f
                                addFloat(
                                    "+${formatNumber(outcome.earned)}💰",
                                    tx,
                                    ty,
                                    if (xmasActive) KColors.XmasGold else KColors.Yellow,
                                )
                                if (outcome.snowflakesDropped > 0) {
                                    addFloat("+${outcome.snowflakesDropped}❄️", tx + 36f, ty - 28f, KColors.XmasIce)
                                }
                                if (xmasActive) spawnXmasBurst(origin.x + localOffset.x, origin.y + localOffset.y)
                            }
                        },
                    )
                    Spacer(Modifier.height(10.dp))

                    // Active Event Banner(s)
                    ui.events.christmasEvent?.let { xmas ->
                        val dailyReady = GameLogic.canClaimChristmasDaily(s, now, true)
                        KCard(
                            Modifier.fillMaxWidth().padding(bottom = 10.dp).bouncyClickable { activeOverlay = GameOverlay.EVENTS },
                            border = KColors.XmasRed,
                            highlight = true,
                            highlightColor = KColors.XmasGold,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("🎄 ${str(R.string.ev_christmas_name)}", fontWeight = FontWeight.ExtraBold, color = KColors.XmasGold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                                Chip("⏰ ${formatTimeLeft(xmas.remainingMs(now))}", color = KColors.XmasIce)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(str(R.string.ev_christmas_bonus), fontSize = 12.sp, color = KColors.XmasSnow)
                            if (dailyReady) {
                                Spacer(Modifier.height(6.dp))
                                Chip(str(R.string.christmas_banner_cta), color = KColors.XmasGreen)
                            }
                        }
                    }

                    ui.events.activeEvents.firstOrNull { !it.def.isChristmas }?.let { evWindow ->
                        val primary = Color(evWindow.def.theme.primaryHex)
                        KCard(
                            Modifier.fillMaxWidth().padding(bottom = 10.dp).bouncyClickable { activeOverlay = GameOverlay.EVENTS },
                            border = primary,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${evWindow.def.emoji} ${str(evWindow.def.nameRes)}", fontWeight = FontWeight.ExtraBold, color = primary, fontSize = 16.sp, modifier = Modifier.weight(1f))
                                Chip("⏰ ${formatTimeLeft(evWindow.remainingMs(now))}", color = primary)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(str(evWindow.def.bonusTextRes), fontSize = 12.sp, color = KColors.Muted)
                        }
                    }

                    // Halloween Boss
                    if (s.bossHealth > 0) {
                        KCard(Modifier.fillMaxWidth().padding(bottom = 10.dp), border = KColors.Red, highlight = true) {
                            Text(str(R.string.boss_title), fontWeight = FontWeight.ExtraBold, color = KColors.Red, fontSize = 16.sp)
                            Spacer(Modifier.height(8.dp))
                            AnimatedBar(
                                (s.bossHealth / BOSS_MAX_HEALTH).toFloat(),
                                brush = Brush.horizontalGradient(listOf(KColors.Red, KColors.Orange)),
                                height = 14.dp,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text("${formatNumber(s.bossHealth)} / ${formatNumber(BOSS_MAX_HEALTH)}", fontSize = 12.sp, color = KColors.Muted)
                            Spacer(Modifier.height(8.dp))
                            KButton(
                                str(R.string.boss_attack),
                                {
                                    val reward = vm.attackBoss()
                                    if (reward > 0) addFloat("+${formatNumber(reward)}💰", screenW / 2 - 60f, screenH / 2)
                                },
                                Modifier.fillMaxWidth(),
                                brush = Brush.horizontalGradient(listOf(KColors.Red, KColors.Orange)),
                            )
                        }
                    }

                    // Progress card
                    KCard(
                        Modifier.fillMaxWidth().padding(bottom = 12.dp)
                            .bouncyClickable { shopTab = ShopTab.REBIRTH; activeOverlay = GameOverlay.SHOP },
                    ) {
                        Text(str(R.string.progress_title), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        Spacer(Modifier.height(8.dp))
                        ProgressRow(str(R.string.progress_rebirth), s.points, GameLogic.rebirthCost(s).toDouble())
                        if (!s.restaurantUnlocked) {
                            ProgressRow(str(R.string.progress_restaurant), s.points, RESTAURANT_UNLOCK_COST.toDouble())
                        }
                        ProgressRow(str(R.string.progress_prestige), s.rebirthPoints.toDouble(), PRESTIGE_REBIRTH_COST.toDouble())
                        ProgressRow(str(R.string.progress_achievements), s.achievementUnlocks.size.toDouble(), AchievementDefs.size.toDouble())
                    }
                }

                // Sticky Bottom Action Dock: UPGRADES | SHOP | EVENTS
                BottomActionDock(
                    christmasMode = xmasActive,
                    upgradeBadge = affordableUpgrades,
                    eventBadge = claimableEventsCount,
                    hasActiveEvent = ui.events.activeEvents.isNotEmpty(),
                    onUpgrades = { activeOverlay = GameOverlay.UPGRADES },
                    onShop = { activeOverlay = GameOverlay.SHOP },
                    onEvents = { activeOverlay = GameOverlay.EVENTS },
                )
            }

            // ----- Floating Bonus Spawns -----
            fun px(frac: Float, total: Float) = (frac * total).roundToInt()

            @Composable
            fun Bonus(sp: Spawn?, emoji: String, glow: Color, onClick: () -> Unit) {
                if (sp != null) key(sp.expiresAt) {
                    BonusKebab(
                        emoji = emoji,
                        glow = glow,
                        modifier = Modifier.offset { IntOffset(px(sp.x, screenW), px(sp.y, screenH)) },
                        onClick = onClick,
                    )
                }
            }

            Bonus(ui.golden, "🌟🍢", KColors.Yellow) {
                val x = px(ui.golden?.x ?: 0.5f, screenW).toFloat()
                val y = px(ui.golden?.y ?: 0.5f, screenH).toFloat()
                val gained = vm.onGoldenClick()
                if (gained > 0) addFloat("+${formatNumber(gained)}💰", x, y)
            }
            Bonus(ui.legendary, "💎🌯", Color(0xFF5CE1FF)) {
                val x = px(ui.legendary?.x ?: 0.5f, screenW).toFloat()
                val y = px(ui.legendary?.y ?: 0.5f, screenH).toFloat()
                val gained = vm.onLegendaryClick()
                if (gained > 0) addFloat("+${formatNumber(gained)}💰", x, y, Color(0xFF5CE1FF))
            }
            Bonus(ui.christmasGift, "🎁", KColors.XmasRed) {
                val x = px(ui.christmasGift?.x ?: 0.5f, screenW).toFloat()
                val y = px(ui.christmasGift?.y ?: 0.5f, screenH).toFloat()
                val outcome = vm.onChristmasGiftClick()
                if (outcome != null) {
                    addFloat("+${outcome.snowflakes}❄️ +${formatNumber(outcome.kebabs)}💰", x - 30f, y, KColors.XmasIce)
                    spawnXmasBurst(x, y)
                }
            }
            Bonus(ui.santaKebab, "🎅🌯", KColors.XmasGold) {
                val x = px(ui.santaKebab?.x ?: 0.5f, screenW).toFloat()
                val y = px(ui.santaKebab?.y ?: 0.5f, screenH).toFloat()
                val outcome = vm.onSantaKebabClick()
                if (outcome != null) {
                    addFloat("+${formatNumber(outcome.kebabs)}💰 +${outcome.snowflakes}❄️", x - 40f, y, KColors.XmasGold)
                    spawnXmasBurst(x, y)
                }
            }
            Bonus(
                ui.halloweenKebab,
                when (ui.halloweenKebab?.kind) { "ghost" -> "👻🍢"; "vampire" -> "🧛🍢"; else -> "🎃🍢" },
                KColors.Purple,
            ) {
                val x = px(ui.halloweenKebab?.x ?: 0.5f, screenW).toFloat()
                val y = px(ui.halloweenKebab?.y ?: 0.5f, screenH).toFloat()
                val gained = vm.onHalloweenKebabClick()
                if (gained > 0) addFloat("+${formatNumber(gained)}💰", x, y, KColors.Purple)
            }
            val prankText = str(R.string.ghost_prank)
            Bonus(ui.ghost, "👻", Color.White) {
                val x = px(ui.ghost?.x ?: 0.5f, screenW).toFloat()
                val y = px(ui.ghost?.y ?: 0.5f, screenH).toFloat()
                val r = vm.onGhostClick()
                if (r > 0) addFloat("+$r🍬", x, y, KColors.Purple)
                else if (r < 0) addFloat(prankText, x, y, KColors.Red)
            }

            // Floating numbers & particles
            sparkles.forEach { sp ->
                key(sp.id) { SparkleBurstItem(sp) { sparkles.remove(sp) } }
            }
            floats.forEach { f ->
                key(f.id) { FloatingNumber(f) { floats.remove(f) } }
            }

            // ----- In-Game Overlay Panel (Upgrades / Shop / Events) -----
            AnimatedVisibility(
                visible = activeOverlay != null,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(160)),
            ) {
                Box(
                    Modifier.fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.62f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { activeOverlay = null },
                )
            }

            AnimatedVisibility(
                visible = activeOverlay != null,
                enter = slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(200)) { it / 2 } + fadeOut(tween(160)),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                var lastOverlay by remember { mutableStateOf(GameOverlay.SHOP) }
                if (activeOverlay != null) lastOverlay = activeOverlay!!

                Column(
                    Modifier.fillMaxWidth()
                        .fillMaxHeight(0.86f)
                        .navigationBarsPadding()
                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        .background(if (xmasActive) KColors.XmasBgMid else KColors.Bg)
                        .border(
                            1.5.dp,
                            if (xmasActive) KColors.XmasGold else KColors.Brown,
                            RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    // Overlay header with live balance strip + Close button
                    Row(
                        Modifier.fillMaxWidth()
                            .background(if (xmasActive) KColors.XmasBgTop else KColors.Surface)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = when (lastOverlay) {
                                    GameOverlay.UPGRADES -> str(R.string.upgrades_title)
                                    GameOverlay.SHOP -> str(R.string.shop_title)
                                    GameOverlay.EVENTS -> str(R.string.events_title)
                                },
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = KColors.Cream,
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Chip("💰 ${formatNumber(s.points)}", color = KColors.Yellow)
                                if (xmasActive) Chip("❄️ ${s.snowflakes}", color = KColors.XmasIce)
                                if (s.eventPoints > 0 && lastOverlay != GameOverlay.UPGRADES) {
                                    Chip("🏅 ${formatNumber(s.eventPoints.toLong())}", color = KColors.Orange)
                                }
                            }
                        }
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(KColors.SurfaceHi)
                                .bouncyClickable { activeOverlay = null },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.Close, str(R.string.close), tint = KColors.Cream)
                        }
                    }

                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when (lastOverlay) {
                            GameOverlay.UPGRADES -> UpgradesOverlayContent(vm, s, ui)
                            GameOverlay.SHOP -> ShopOverlayContent(vm, s, ui, shopTab) { shopTab = it }
                            GameOverlay.EVENTS -> EventsOverlayContent(
                                vm = vm,
                                s = s,
                                ui = ui,
                                onOpenShopTab = { tab ->
                                    shopTab = tab
                                    activeOverlay = GameOverlay.SHOP
                                },
                                onOpenUpgrades = { activeOverlay = GameOverlay.UPGRADES },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomActionDock(
    christmasMode: Boolean,
    upgradeBadge: Int,
    eventBadge: Int,
    hasActiveEvent: Boolean,
    onUpgrades: () -> Unit,
    onShop: () -> Unit,
    onEvents: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth()
            .background(if (christmasMode) KColors.XmasBgTop.copy(alpha = 0.96f) else KColors.Surface.copy(alpha = 0.96f))
            .border(1.dp, if (christmasMode) KColors.XmasGreen else KColors.Brown)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DockButton(
            emoji = "⚡",
            label = str(R.string.nav_upgrades),
            badgeCount = upgradeBadge,
            brush = Brush.horizontalGradient(listOf(Color(0xFFFFB347), KColors.Orange)),
            modifier = Modifier.weight(1f),
            onClick = onUpgrades,
        )
        DockButton(
            emoji = "🛒",
            label = str(R.string.nav_shop),
            badgeCount = 0,
            brush = if (christmasMode) ChristmasGradient else OrangeGradient,
            modifier = Modifier.weight(1f),
            onClick = onShop,
        )
        DockButton(
            emoji = if (christmasMode) "🎄" else "🎪",
            label = str(R.string.nav_events),
            badgeCount = eventBadge,
            highlightDot = eventBadge == 0 && hasActiveEvent,
            brush = if (christmasMode) Brush.horizontalGradient(listOf(KColors.XmasRed, KColors.XmasGold)) else PurpleGradient,
            modifier = Modifier.weight(1f),
            onClick = onEvents,
        )
    }
}

@Composable
private fun DockButton(
    emoji: String,
    label: String,
    badgeCount: Int,
    brush: Brush,
    modifier: Modifier = Modifier,
    highlightDot: Boolean = false,
    onClick: () -> Unit,
) {
    Box(modifier) {
        Row(
            Modifier.fillMaxWidth().height(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(brush)
                .bouncyClickable(onClick = onClick)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(emoji, fontSize = 18.sp)
            Spacer(Modifier.width(5.dp))
            Text(
                label,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                color = Color(0xFF200C00),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (badgeCount > 0 || highlightDot) {
            Box(
                Modifier.align(Alignment.TopEnd).offset(x = (-4).dp, y = (-4).dp)
                    .clip(CircleShape)
                    .background(KColors.XmasRed)
                    .border(1.5.dp, Color.White, CircleShape)
                    .padding(horizontal = if (badgeCount > 0) 6.dp else 4.dp, vertical = 2.dp),
            ) {
                if (badgeCount > 0) {
                    Text("$badgeCount", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun ProgressRow(label: String, value: Double, goal: Double) {
    Column(Modifier.padding(bottom = 8.dp)) {
        Row {
            Text(label, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text("${formatNumber(min(value, goal))} / ${formatNumber(goal)}", fontSize = 12.sp, color = KColors.Muted)
        }
        Spacer(Modifier.height(4.dp))
        AnimatedBar((value / goal).toFloat(), height = 8.dp)
    }
}

@Composable
private fun KebabButton(
    emoji: String,
    size: androidx.compose.ui.unit.Dp,
    christmasMode: Boolean,
    onTap: (Offset, Offset) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }
    val rot = remember { Animatable(0f) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val inf = rememberInfiniteTransition(label = "glow")
    val glow by inf.animateFloat(0.25f, 0.55f, infiniteRepeatable(tween(1500), RepeatMode.Reverse), label = "g")

    val glowColor = if (christmasMode) KColors.XmasGold else KColors.Orange
    val ringColors = if (christmasMode) listOf(KColors.XmasRed, KColors.XmasGold, KColors.XmasGreen) else listOf(KColors.Yellow, KColors.Red)
    val innerBg = if (christmasMode) listOf(Color(0xFF204D36), Color(0xFF10281C)) else listOf(Color(0xFF5A3322), Color(0xFF2E1A12))

    Box(
        Modifier.size(size)
            .onGloballyPositioned { origin = it.positionInRoot() }
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value; rotationZ = rot.value }
            .drawBehind {
                drawCircle(
                    Brush.radialGradient(listOf(glowColor.copy(alpha = glow), Color.Transparent)),
                    radius = this.size.minDimension * 0.62f,
                )
            }
            .pointerInput(Unit) {
                detectTapGestures(onPress = { off ->
                    onTap(off, origin)
                    scope.launch { scale.snapTo(0.86f); scale.animateTo(1f, spring(0.35f, 450f)) }
                    scope.launch { rot.snapTo(Random.nextFloat() * 14f - 7f); rot.animateTo(0f, spring(0.4f, 300f)) }
                })
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.fillMaxSize(0.82f).clip(CircleShape)
                .background(Brush.radialGradient(innerBg))
                .border(3.5.dp, Brush.linearGradient(ringColors), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(emoji, fontSize = if (emoji.length > 3) 72.sp else 104.sp, textAlign = TextAlign.Center)
        }
        if (christmasMode) {
            Text("🎄", fontSize = 30.sp, modifier = Modifier.align(Alignment.TopStart).offset(x = 12.dp, y = 8.dp))
            Text("❄️", fontSize = 26.sp, modifier = Modifier.align(Alignment.TopEnd).offset(x = (-12).dp, y = 10.dp))
        }
    }
}

@Composable
private fun BonusKebab(emoji: String, glow: Color, modifier: Modifier, onClick: () -> Unit) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(Spring.DampingRatioMediumBouncy)) }
    val inf = rememberInfiniteTransition(label = "bonus")
    val pulse by inf.animateFloat(0.92f, 1.08f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "p")
    Box(
        modifier.size(72.dp)
            .graphicsLayer { scaleX = appear.value * pulse; scaleY = appear.value * pulse }
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(glow.copy(alpha = 0.55f), glow.copy(alpha = 0.1f))))
            .border(2.dp, glow, CircleShape)
            .bouncyClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(emoji, fontSize = if (emoji.length > 3) 24.sp else 34.sp) }
}

@Composable
private fun FloatingNumber(f: FloatText, onDone: () -> Unit) {
    val prog = remember { Animatable(0f) }
    LaunchedEffect(f.id) {
        prog.animateTo(1f, tween(1100, easing = LinearOutSlowInEasing))
        onDone()
    }
    Text(
        f.text,
        color = f.color,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 20.sp,
        modifier = Modifier
            .offset { IntOffset(f.x.roundToInt(), (f.y - prog.value * 160.dp.toPx()).roundToInt()) }
            .graphicsLayer { alpha = 1f - prog.value * prog.value },
    )
}

@Composable
private fun SparkleBurstItem(sp: SparkleParticle, onDone: () -> Unit) {
    val prog = remember { Animatable(0f) }
    LaunchedEffect(sp.id) {
        prog.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        onDone()
    }
    val dist = prog.value * 55f
    Text(
        sp.emoji,
        fontSize = 15.sp,
        modifier = Modifier
            .offset {
                IntOffset(
                    (sp.x + cos(sp.angle) * dist * density).roundToInt(),
                    (sp.y + sin(sp.angle) * dist * density).roundToInt(),
                )
            }
            .graphicsLayer {
                alpha = 1f - prog.value
                scaleX = 1f - prog.value * 0.4f
                scaleY = 1f - prog.value * 0.4f
            },
    )
}
