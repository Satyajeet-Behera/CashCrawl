package com.example.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.AppContainer
import com.example.ui.screens.GameScreen
import com.example.ui.screens.GameViewModel
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HomeViewModel
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SettingsViewModel
import com.example.ui.screens.WardrobeScreen
import com.example.ui.screens.WardrobeViewModel

@Composable
fun AppNavigation(
    appContainer: AppContainer,
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = NavigationRoutes.ROUTE_HOME,
        enterTransition = { fadeIn(animationSpec = tween(220)) },
        exitTransition = { fadeOut(animationSpec = tween(220)) },
    ) {
        composable(NavigationRoutes.ROUTE_HOME) {
            val homeViewModel: HomeViewModel = viewModel(
                factory = HomeViewModel.Factory(
                    settingsRepository = appContainer.settingsRepository,
                    skinManager = appContainer.skinManager,
                ),
            )
            HomeScreen(
                viewModel = homeViewModel,
                onPlayClick = {
                    navController.navigate(NavigationRoutes.ROUTE_GAME) {
                        launchSingleTop = true
                    }
                },
                onWardrobeClick = {
                    navController.navigate(NavigationRoutes.ROUTE_WARDROBE) {
                        launchSingleTop = true
                    }
                },
                onSettingsClick = {
                    navController.navigate(NavigationRoutes.ROUTE_SETTINGS) {
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(
            route = NavigationRoutes.ROUTE_GAME,
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
        ) {
            val gameViewModel: GameViewModel = viewModel(
                factory = GameViewModel.Factory(
                    settingsRepository = appContainer.settingsRepository,
                    skinManager = appContainer.skinManager,
                    arenaThemeManager = appContainer.arenaThemeManager,
                ),
            )
            GameScreen(
                viewModel = gameViewModel,
                onExitToHome = {
                    navController.popBackStack(
                        route = NavigationRoutes.ROUTE_HOME,
                        inclusive = false,
                    )
                },
            )
        }

        composable(NavigationRoutes.ROUTE_WARDROBE) {
            val wardrobeViewModel: WardrobeViewModel = viewModel(
                factory = WardrobeViewModel.Factory(
                    settingsRepository = appContainer.settingsRepository,
                    skinManager = appContainer.skinManager,
                    arenaThemeManager = appContainer.arenaThemeManager,
                ),
            )
            WardrobeScreen(
                viewModel = wardrobeViewModel,
                onBackClick = { navController.popBackStack() },
            )
        }

        composable(NavigationRoutes.ROUTE_SETTINGS) {
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.Factory(
                    settingsRepository = appContainer.settingsRepository,
                ),
            )
            SettingsScreen(
                viewModel = settingsViewModel,
                onBackClick = { navController.popBackStack() },
            )
        }
    }
}
