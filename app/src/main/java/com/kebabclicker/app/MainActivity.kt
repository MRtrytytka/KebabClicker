package com.kebabclicker.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.kebabclicker.app.game.GameViewModel
import com.kebabclicker.app.model.AchievementDef
import com.kebabclicker.app.navigation.KebabNavHost
import com.kebabclicker.app.ui.components.bouncyClickable
import com.kebabclicker.app.ui.components.formatNumber
import com.kebabclicker.app.ui.i18n.ProvideAppLocale
import com.kebabclicker.app.ui.i18n.str
import com.kebabclicker.app.ui.theme.KColors
import com.kebabclicker.app.ui.theme.KebabTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        splash.setKeepOnScreenCondition { !vm.loaded.value }
        setContent {
            val settings by vm.settings.collectAsState()
            ProvideAppLocale(settings.language) {
                KebabTheme { Root(vm) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.onForeground()
    }

    override fun onPause() {
        vm.onBackground()
        super.onPause()
    }
}

@Composable
private fun Root(vm: GameViewModel) {
    val loaded by vm.loaded.collectAsState()
    val ui by vm.ui.collectAsState()
    val settings by vm.settings.collectAsState()
    val audio = (LocalContext.current.applicationContext as KebabApp).audio
    val xmasActive = ui.events.bonuses.christmasActive

    // Sync music on app lifecycle / settings / Christmas state.
    LifecycleResumeEffect(settings.musicEnabled, settings.christmasMusicMuted, xmasActive) {
        audio.syncMusic(settings, xmasActive)
        onPauseOrDispose { audio.pauseMusic() }
    }
    LaunchedEffect(settings.musicVolume) { audio.setMusicVolume(settings.musicVolume) }
    LaunchedEffect(settings.musicEnabled, settings.christmasMusicMuted, xmasActive) {
        audio.syncMusic(settings, xmasActive)
    }

    if (!loaded) return

    Box(Modifier.fillMaxSize()) {
        KebabNavHost(vm)
        AchievementPopupHost(ui.achievementQueue.firstOrNull(), onDismiss = vm::dismissAchievement)
    }

    if (ui.offlineEarned > 0) {
        AlertDialog(
            onDismissRequest = vm::dismissOffline,
            containerColor = KColors.Surface,
            title = { Text(str(R.string.offline_title), color = KColors.Cream, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    str(R.string.offline_body, formatNumber(ui.offlineEarned)),
                    color = KColors.Cream,
                )
            },
            confirmButton = {
                TextButton(onClick = vm::dismissOffline) { Text(str(R.string.offline_ok), color = KColors.Orange) }
            },
        )
    }
}

@Composable
private fun AchievementPopupHost(current: AchievementDef?, onDismiss: () -> Unit) {
    var last by remember { mutableStateOf<AchievementDef?>(null) }
    if (current != null) last = current
    LaunchedEffect(current?.id) {
        if (current != null) { delay(4000); onDismiss() }
    }
    Box(Modifier.fillMaxSize().statusBarsPadding().padding(12.dp), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            visible = current != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
        ) {
            last?.let { a ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(KColors.Surface)
                        .border(1.5.dp, KColors.Yellow, RoundedCornerShape(20.dp))
                        .bouncyClickable(onClick = onDismiss).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("🏆", fontSize = 34.sp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(str(R.string.achievement_unlocked_banner), color = KColors.Yellow, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("${a.emoji} ${str(a.nameRes)}", color = KColors.Cream, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                        Text("+${formatNumber(a.reward)}💰", color = KColors.Green, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
