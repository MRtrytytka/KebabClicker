package com.kebabclicker.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.kebabclicker.app.R
import com.kebabclicker.app.game.GameViewModel
import com.kebabclicker.app.notifications.GameNotificationManager
import com.kebabclicker.app.ui.components.*
import com.kebabclicker.app.ui.i18n.AppLanguage
import com.kebabclicker.app.ui.i18n.str
import com.kebabclicker.app.ui.theme.KColors

@Composable
fun SettingsScreen(vm: GameViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsState()
    val ui by vm.ui.collectAsState()
    val xmasActive = ui.events.bonuses.christmasActive
    var confirmReset by remember { mutableStateOf(false) }

    var hasNotifPermission by remember { mutableStateOf(GameNotificationManager.hasPermission(context)) }
    var permissionDeniedOnce by remember { mutableStateOf(false) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasNotifPermission = granted
        if (!granted) permissionDeniedOnce = true
    }

    LifecycleResumeEffect(Unit) {
        hasNotifPermission = GameNotificationManager.hasPermission(context)
        onPauseOrDispose {}
    }

    fun requestNotifPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = KColors.Yellow, checkedTrackColor = KColors.Orange,
        uncheckedThumbColor = KColors.Muted, uncheckedTrackColor = KColors.SurfaceHi,
    )
    val sliderColors = SliderDefaults.colors(thumbColor = KColors.Yellow, activeTrackColor = KColors.Orange, inactiveTrackColor = KColors.BgDeep)

    KScaffold(str(R.string.settings_title), onBack, christmasMode = xmasActive) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Language selector
            KCard(Modifier.fillMaxWidth()) {
                Text(str(R.string.settings_language_section), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                Text(str(R.string.settings_language_desc), fontSize = 12.sp, color = KColors.Muted)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        val selected = settings.language == lang.code
                        Box(
                            Modifier.weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) KColors.Orange.copy(alpha = 0.2f) else KColors.BgDeep)
                                .border(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) KColors.Orange else KColors.Brown,
                                    RoundedCornerShape(16.dp),
                                )
                                .bouncyClickable { vm.setLanguage(lang.code) }
                                .padding(vertical = 12.dp, horizontal = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "${lang.flag} ${lang.nativeName}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = if (selected) KColors.Yellow else KColors.Cream,
                            )
                        }
                    }
                }
            }

            // Notifications section
            KCard(Modifier.fillMaxWidth(), border = KColors.Orange.copy(alpha = 0.65f)) {
                Text(str(R.string.settings_notif_section), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                Spacer(Modifier.height(6.dp))

                if (!hasNotifPermission) {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(KColors.BgDeep).padding(10.dp),
                    ) {
                        Text(
                            str(if (permissionDeniedOnce) R.string.settings_notif_perm_denied else R.string.settings_notif_perm_missing),
                            fontSize = 12.sp,
                            color = if (permissionDeniedOnce) KColors.Muted else KColors.Yellow,
                        )
                        Spacer(Modifier.height(8.dp))
                        KButton(
                            str(R.string.settings_notif_perm_btn),
                            { requestNotifPermissionIfNeeded() },
                            Modifier.fillMaxWidth(),
                            height = 40.dp,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }

                SwitchRow(str(R.string.settings_notif_master), settings.notificationsEnabled, switchColors) { v ->
                    vm.updateSettings { it.copy(notificationsEnabled = v) }
                    if (v) requestNotifPermissionIfNeeded()
                }
                HorizontalDivider(color = KColors.Brown)
                SwitchRow(
                    str(R.string.settings_notif_inactivity),
                    settings.notifyInactivity,
                    switchColors,
                    enabled = settings.notificationsEnabled,
                ) { v -> vm.updateSettings { it.copy(notifyInactivity = v) } }
                SwitchRow(
                    str(R.string.settings_notif_events),
                    settings.notifyEvents,
                    switchColors,
                    enabled = settings.notificationsEnabled,
                ) { v -> vm.updateSettings { it.copy(notifyEvents = v) } }
                SwitchRow(
                    str(R.string.settings_notif_achievements),
                    settings.notifyAchievements,
                    switchColors,
                    enabled = settings.notificationsEnabled,
                ) { v -> vm.updateSettings { it.copy(notifyAchievements = v) } }
                SwitchRow(
                    str(R.string.settings_notif_rewards),
                    settings.notifyRewards,
                    switchColors,
                    enabled = settings.notificationsEnabled,
                ) { v -> vm.updateSettings { it.copy(notifyRewards = v) } }
                SwitchRow(
                    str(R.string.settings_notif_updates),
                    settings.notifyUpdates,
                    switchColors,
                    enabled = settings.notificationsEnabled,
                ) { v -> vm.updateSettings { it.copy(notifyUpdates = v) } }
            }

            // Audio & Haptics
            KCard(Modifier.fillMaxWidth()) {
                Text(str(R.string.settings_audio_section), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                Spacer(Modifier.height(6.dp))
                SwitchRow(str(R.string.settings_sound), settings.soundEnabled, switchColors) { v ->
                    vm.updateSettings { it.copy(soundEnabled = v) }
                }
                Slider(settings.soundVolume, { v -> vm.updateSettings { it.copy(soundVolume = v) } }, enabled = settings.soundEnabled, colors = sliderColors)
                HorizontalDivider(color = KColors.Brown)
                SwitchRow(str(R.string.settings_music), settings.musicEnabled, switchColors) { v ->
                    vm.updateSettings { it.copy(musicEnabled = v) }
                }
                Slider(settings.musicVolume, { v -> vm.updateSettings { it.copy(musicVolume = v) } }, enabled = settings.musicEnabled, colors = sliderColors)
                HorizontalDivider(color = KColors.Brown)
                SwitchRow(str(R.string.settings_xmas_music_mute), settings.christmasMusicMuted, switchColors) { v ->
                    vm.updateSettings { it.copy(christmasMusicMuted = v) }
                }
                Text(str(R.string.settings_xmas_music_desc), fontSize = 11.sp, color = KColors.Muted)
                Spacer(Modifier.height(6.dp))
                HorizontalDivider(color = KColors.Brown)
                SwitchRow(str(R.string.settings_vibration), settings.vibrationEnabled, switchColors) { v ->
                    vm.updateSettings { it.copy(vibrationEnabled = v) }
                }
            }

            // About & Credits
            KCard(Modifier.fillMaxWidth(), border = KColors.Yellow.copy(alpha = 0.6f)) {
                Text(str(R.string.settings_about_section), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = KColors.Yellow)
                Spacer(Modifier.height(6.dp))
                Text(str(R.string.settings_about_app), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = KColors.Cream)
                Text(str(R.string.settings_about_version), fontSize = 13.sp, color = KColors.Orange, fontWeight = FontWeight.Bold)
                Text(str(R.string.creator_credit), fontSize = 14.sp, color = KColors.Green, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(4.dp))
                Text(str(R.string.settings_about_tech), fontSize = 12.sp, color = KColors.Muted)
            }

            // Reset Game
            KCard(Modifier.fillMaxWidth(), border = KColors.Red) {
                Text(str(R.string.settings_reset_title), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                Text(str(R.string.settings_reset_desc), fontSize = 12.sp, color = KColors.Muted)
                Spacer(Modifier.height(10.dp))
                KButton(
                    str(R.string.settings_reset_btn),
                    { confirmReset = true },
                    Modifier.fillMaxWidth(),
                    brush = Brush.horizontalGradient(listOf(KColors.Red, KColors.Brown)),
                    height = 44.dp,
                )
            }

            Text(str(R.string.settings_footer), fontSize = 11.sp, color = KColors.Muted)
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = KColors.Surface,
            title = { Text(str(R.string.settings_reset_confirm_title), color = KColors.Cream) },
            text = { Text(str(R.string.settings_reset_confirm_msg), color = KColors.Cream) },
            confirmButton = {
                TextButton(onClick = { vm.resetGame(); confirmReset = false }) {
                    Text(str(R.string.settings_reset_confirm_btn), color = KColors.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text(str(R.string.cancel), color = KColors.Muted) }
            },
        )
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    colors: SwitchColors,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = if (enabled) KColors.Cream else KColors.Muted,
            modifier = Modifier.weight(1f),
        )
        Switch(checked, onChange, enabled = enabled, colors = colors)
    }
}
