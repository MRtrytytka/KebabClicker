package com.kebabclicker.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kebabclicker.app.R
import com.kebabclicker.app.game.GameLogic
import com.kebabclicker.app.game.GameViewModel
import com.kebabclicker.app.model.AchievementDefs
import com.kebabclicker.app.ui.components.*
import com.kebabclicker.app.ui.i18n.str
import com.kebabclicker.app.ui.theme.KColors

@Composable
fun StatsScreen(vm: GameViewModel, onBack: () -> Unit) {
    val s by vm.state.collectAsState()
    val ui by vm.ui.collectAsState()
    val now = ui.events.nowMs.takeIf { it > 0 } ?: System.currentTimeMillis()
    val bonuses = ui.events.bonuses

    val stats = listOf(
        Triple("🏆", str(R.string.stat_total_points), formatNumber(s.totalPoints)),
        Triple("💰", str(R.string.stat_current_points), formatNumber(s.points)),
        Triple("👆", str(R.string.stat_clicks), formatNumber(s.clickCount)),
        Triple("⏱", str(R.string.stat_play_time), formatDuration(s.playTimeSec)),
        Triple("👆", str(R.string.stat_per_click), formatNumber(GameLogic.clickPower(s, bonuses, now))),
        Triple("⚙️", str(R.string.stat_per_sec), formatNumber(GameLogic.perSecond(s, bonuses, now))),
        Triple("🌟", str(R.string.stat_golden), formatNumber(s.goldenClicked.toLong())),
        Triple("💎", str(R.string.stat_legendary), formatNumber(s.legendaryClicked.toLong())),
        Triple("🔄", str(R.string.stat_rebirth_cur), formatNumber(s.rebirthPoints.toLong())),
        Triple("🔁", str(R.string.stat_rebirth_done), formatNumber(s.rebirthsDone.toLong())),
        Triple("⭐", str(R.string.stat_prestige), "${s.prestigePoints} (+${s.prestigePoints * 10}%)"),
        Triple("⚡", str(R.string.stat_upgrades), formatNumber(s.upgradesBought.toLong())),
        Triple("🍽️", str(R.string.stat_restaurant), str(if (s.restaurantUnlocked) R.string.unlocked_label else R.string.locked_label)),
        Triple("🏅", str(R.string.stat_event_points), formatNumber(s.eventPoints.toLong())),
        Triple("❄️", str(R.string.stat_snowflakes), formatNumber(s.snowflakes.toLong())),
        Triple("🎁", str(R.string.stat_xmas_gifts), formatNumber(s.christmasGiftsCollected.toLong())),
        Triple("🍬", str(R.string.stat_candies), formatNumber(s.candies.toLong())),
        Triple("👻", str(R.string.stat_ghosts), formatNumber(s.ghostsDefeated.toLong())),
        Triple("🎫", str(R.string.stat_codes), s.usedCodes.size.toString()),
        Triple("🎖", str(R.string.stat_achievements), "${s.achievementUnlocks.size}/${AchievementDefs.size}"),
    )

    KScaffold(str(R.string.stats_title), onBack, christmasMode = bonuses.christmasActive) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(stats) { (emoji, label, value) ->
                KCard(Modifier.fillMaxWidth()) {
                    Text(emoji, fontSize = 24.sp)
                    Text(label, fontSize = 12.sp, color = KColors.Muted)
                    Text(value, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = KColors.Yellow)
                }
            }
        }
    }
}
