package com.kebabclicker.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kebabclicker.app.R
import com.kebabclicker.app.game.GameLogic
import com.kebabclicker.app.game.GameViewModel
import com.kebabclicker.app.model.AchievementDefs
import com.kebabclicker.app.ui.components.*
import com.kebabclicker.app.ui.i18n.LocalAppLocale
import com.kebabclicker.app.ui.i18n.str
import com.kebabclicker.app.ui.theme.KColors
import java.text.DateFormat
import java.util.Date

@Composable
fun AchievementsScreen(vm: GameViewModel, onBack: () -> Unit) {
    val s by vm.state.collectAsState()
    val ui by vm.ui.collectAsState()
    val locale = LocalAppLocale.current
    val unlocked = s.achievementUnlocks.size
    val total = AchievementDefs.size

    KScaffold(str(R.string.achievements_title), onBack, christmasMode = ui.events.bonuses.christmasActive) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                KCard(Modifier.fillMaxWidth()) {
                    Text(str(R.string.achievements_unlocked_count, unlocked, total), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    Spacer(Modifier.height(8.dp))
                    AnimatedBar(unlocked / total.toFloat(), height = 14.dp)
                    Text("${(unlocked * 100f / total).toInt()}%", fontSize = 12.sp, color = KColors.Muted)
                }
            }
            AchievementDefs.groupBy { it.categoryRes }.forEach { (categoryRes, list) ->
                item {
                    Text(
                        str(categoryRes),
                        color = KColors.Orange,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                items(list.size) { idx ->
                    val a = list[idx]
                    val at = s.achievementUnlocks[a.id]
                    val done = at != null
                    val progress = GameLogic.achievementProgress(s, a).coerceAtMost(a.goal)
                    KCard(
                        Modifier.fillMaxWidth().alpha(if (done) 1f else 0.78f),
                        border = if (done) KColors.Yellow else KColors.Brown,
                        highlight = done,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (done) a.emoji else "🔒", fontSize = 30.sp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(str(a.nameRes), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                Text(str(a.descRes), fontSize = 12.sp, color = KColors.Muted)
                            }
                            Chip("+${formatNumber(a.reward)}💰", color = if (done) KColors.Green else KColors.Muted)
                        }
                        Spacer(Modifier.height(8.dp))
                        if (done) {
                            val dateStr = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale).format(Date(at!!))
                            Text(str(R.string.achievements_unlocked_at, dateStr), fontSize = 11.sp, color = KColors.Green)
                        } else {
                            AnimatedBar((progress / a.goal).toFloat(), height = 8.dp)
                            Text("${formatNumber(progress)} / ${formatNumber(a.goal)}", fontSize = 11.sp, color = KColors.Muted)
                        }
                    }
                }
            }
        }
    }
}
