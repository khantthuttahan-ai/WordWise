package com.example.wordwise.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.wordwise.ui.home.HomeScreen
import com.example.wordwise.ui.review.ReviewScreen
import com.example.wordwise.ui.settings.SettingsScreen
import com.example.wordwise.ui.stats.StatsScreen
import com.example.wordwise.ui.words.WordsScreen
import kotlin.reflect.KClass

/** A tab in the bottom navigation bar. */
private data class TopLevelDestination(
    val route: Any,
    val routeClass: KClass<*>,
    val label: String,
    val icon: ImageVector,
)

private val topLevelDestinations = listOf(
    TopLevelDestination(HomeRoute, HomeRoute::class, "Home", Icons.Filled.Home),
    TopLevelDestination(WordsRoute, WordsRoute::class, "Words", Icons.AutoMirrored.Filled.List),
    TopLevelDestination(StatsRoute, StatsRoute::class, "Stats", Icons.Filled.Star),
    TopLevelDestination(SettingsRoute, SettingsRoute::class, "Settings", Icons.Filled.Settings),
)

private fun NavDestination?.isInHierarchy(routeClass: KClass<*>): Boolean =
    this?.hierarchy?.any { it.hasRoute(routeClass) } == true

/** The app's navigation: a bottom bar with four tabs plus the full-screen review. */
@Composable
fun WordWiseNavApp(navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    // Hide the bottom bar during a review so the learner can focus.
    val showBottomBar = topLevelDestinations.any { currentDestination.isInHierarchy(it.routeClass) }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    topLevelDestinations.forEach { destination ->
                        NavigationBarItem(
                            selected = currentDestination.isInHierarchy(destination.routeClass),
                            onClick = { navController.navigateToTab(destination.route) },
                            icon = { Icon(destination.icon, contentDescription = null) },
                            label = { Text(destination.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable<HomeRoute> {
                HomeScreen(
                    onStartReview = { extraPractice ->
                        navController.navigate(ReviewRoute(extraPractice = extraPractice))
                    },
                    onAddWords = { navController.navigateToTab(WordsRoute) },
                )
            }
            composable<ReviewRoute> {
                ReviewScreen(onClose = { navController.navigateUp() })
            }
            composable<WordsRoute> { WordsScreen() }
            composable<StatsRoute> { StatsScreen() }
            composable<SettingsRoute> { SettingsScreen() }
        }
    }
}

/** Switches tabs without building a long back stack, and keeps each tab's state. */
private fun NavHostController.navigateToTab(route: Any) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
