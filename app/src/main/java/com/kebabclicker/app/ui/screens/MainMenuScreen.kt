package com.kebabclicker.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kebabclicker.app.R
import com.kebabclicker.app.game.GameViewModel
import com.kebabclicker.app.model.skinEmoji
import com.kebabclicker.app.navigation.Routes
import com.kebabclicker.app.ui.components.*
import com.kebabclicker.app.ui.i18n.str
import com.kebabclicker.app.ui.theme.KColors

@Composable
fun MainMenuScreen(vm: GameViewModel, onNavigate: (String) -> Unit) {
    val s by vm.state.collectAsState()
    val ui by vm.ui.collectAsState()
    val xmasActive = ui.events.bonuses.christmasActive
    val t = rememberInfiniteTransition(label = "logo")
    val bob by t.animateFloat(-8f, 8f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob")
    val tilt by t.animateFloat(-6f, 6f, infiniteRepeatable(tween(2100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "tilt")

    ScreenBackground(christmasMode = xmasActive) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (xmasActive) {
                FestiveLightsStrip(Modifier.fillMaxWidth().padding(bottom = 8.dp))
            }
            Text(
                if (xmasActive && s.selectedSkin == "default") "🎅🌯" else skinEmoji(s.selectedSkin),
                fontSize = 104.sp,
                modifier = Modifier.graphicsLayer { translationY = bob; rotationZ = tilt },
            )
            Text(
                str(R.string.kebab_title_top),
                style = MaterialTheme.typography.headlineLarge,
                color = if (xmasActive) KColors.XmasGold else KColors.Yellow,
            )
            Text(
                str(R.string.kebab_title_bottom),
                style = MaterialTheme.typography.headlineLarge,
                color = if (xmasActive) KColors.XmasRed else KColors.Orange,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("💰 ${formatNumber(s.points)}", color = KColors.Yellow)
                if (xmasActive) {
                    Chip("❄️ ${formatNumber(s.snowflakes.toLong())}", color = KColors.XmasIce)
                }
            }
            ui.events.primaryEvent?.let { active ->
                Spacer(Modifier.height(8.dp))
                Chip(
                    text = str(R.string.menu_live_event, "${active.def.emoji} ${str(active.def.nameRes)}"),
                    color = Color(active.def.theme.primaryHex),
                )
            }
            Spacer(Modifier.height(24.dp))

            KButton(
                text = str(R.string.btn_play),
                onClick = { onNavigate(Routes.GAME) },
                modifier = Modifier.fillMaxWidth(),
                brush = if (xmasActive) ChristmasGradient else OrangeGradient,
                height = 62.dp,
            )
            Spacer(Modifier.height(14.dp))
            MenuButton(str(R.string.menu_achievements)) { onNavigate(Routes.ACHIEVEMENTS) }
            MenuButton(str(R.string.menu_stats)) { onNavigate(Routes.STATS) }
            MenuButton(str(R.string.menu_settings)) { onNavigate(Routes.SETTINGS) }
            Spacer(Modifier.height(20.dp))
            Text(
                str(R.string.menu_footer),
                color = KColors.Muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun MenuButton(text: String, onClick: () -> Unit) {
    KCard(Modifier.fillMaxWidth().padding(vertical = 5.dp).bouncyClickable(onClick = onClick)) {
        Text(text, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = KColors.Cream)
    }
}
