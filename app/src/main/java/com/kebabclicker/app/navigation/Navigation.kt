package com.kebabclicker.app.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.kebabclicker.app.game.GameViewModel
import com.kebabclicker.app.ui.screens.*

object Routes {
    const val MENU = "menu"
    const val GAME = "game"
    const val ACHIEVEMENTS = "achievements"
    const val STATS = "stats"
    const val SETTINGS = "settings"
}

@Composable
fun KebabNavHost(vm: GameViewModel, nav: NavHostController = rememberNavController()) {
    val go: (String) -> Unit = { route -> nav.navigate(route) { launchSingleTop = true } }
    val back: () -> Unit = { nav.popBackStack() }

    NavHost(
        navController = nav,
        startDestination = Routes.MENU,
        enterTransition = { slideInHorizontally(tween(280)) { it / 5 } + fadeIn(tween(280)) },
        exitTransition = { fadeOut(tween(160)) },
        popEnterTransition = { fadeIn(tween(240)) },
        popExitTransition = { slideOutHorizontally(tween(240)) { it / 5 } + fadeOut(tween(240)) },
    ) {
        composable(Routes.MENU) { MainMenuScreen(vm, go) }
        composable(Routes.GAME) { GameScreen(vm, onBack = back, onOpenSettings = { go(Routes.SETTINGS) }) }
        composable(Routes.ACHIEVEMENTS) { AchievementsScreen(vm, onBack = back) }
        composable(Routes.STATS) { StatsScreen(vm, onBack = back) }
        composable(Routes.SETTINGS) { SettingsScreen(vm, onBack = back) }
    }
}
