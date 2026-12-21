package lt.zodziai.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import lt.zodziai.app.data.SessionRequest
import lt.zodziai.app.ui.screens.HomeScreen
import lt.zodziai.app.ui.screens.LevelsScreen
import lt.zodziai.app.ui.screens.SettingsScreen
import lt.zodziai.app.ui.screens.StatsScreen
import lt.zodziai.app.ui.screens.StudyScreen
import lt.zodziai.app.ui.screens.SummaryScreen
import lt.zodziai.app.ui.theme.BrownDark
import lt.zodziai.app.ui.theme.Cream
import lt.zodziai.app.ui.theme.Mint
import lt.zodziai.app.ui.theme.Muted

object Routes {
    const val HOME = "home"
    const val LEVELS = "levels"
    const val STATS = "stats"
    const val SETTINGS = "settings"
    const val SESSION = "session"
    const val SUMMARY = "summary"
}

private data class TabItem(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    TabItem(Routes.HOME, "Learn", Icons.Rounded.School),
    TabItem(Routes.LEVELS, "Levels", Icons.Rounded.Map),
    TabItem(Routes.STATS, "Stats", Icons.Rounded.BarChart),
    TabItem(Routes.SETTINGS, "Settings", Icons.Rounded.Settings),
)

private val tabRoutes = tabs.map { it.route }.toSet()

@Composable
fun ZodziaiRoot(vm: MainViewModel) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route

    fun startSession(request: SessionRequest, popUpToRoute: String? = null) {
        vm.startSession(request)
        nav.navigate(Routes.SESSION) {
            launchSingleTop = true
            if (popUpToRoute != null) popUpTo(popUpToRoute) { inclusive = true }
        }
    }

    Scaffold(
        containerColor = Cream,
        contentWindowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp),
        bottomBar = {
            AnimatedVisibility(
                visible = route == null || route in tabRoutes,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                BottomBar(nav, route)
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn(tween(220)) },
            exitTransition = { fadeOut(tween(180)) },
            popEnterTransition = { fadeIn(tween(220)) },
            popExitTransition = { fadeOut(tween(180)) },
        ) {
            composable(Routes.HOME) {
                HomeScreen(vm, onStartSession = { startSession(it) })
            }
            composable(Routes.LEVELS) {
                LevelsScreen(vm, onStudyLesson = { level, lesson ->
                    startSession(SessionRequest.Lesson(level, lesson))
                })
            }
            composable(Routes.STATS) { StatsScreen(vm) }
            composable(Routes.SETTINGS) { SettingsScreen(vm) }
            composable(
                Routes.SESSION,
                enterTransition = { slideInVertically(tween(350)) { it / 3 } + fadeIn(tween(300)) },
                popExitTransition = { slideOutVertically(tween(300)) { it / 3 } + fadeOut(tween(250)) },
            ) {
                StudyScreen(
                    vm = vm,
                    onClose = { nav.popBackStack() },
                    onFinished = {
                        nav.navigate(Routes.SUMMARY) {
                            popUpTo(Routes.SESSION) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(Routes.SUMMARY) {
                SummaryScreen(
                    vm = vm,
                    onContinue = {
                        vm.clearSummary()
                        nav.popBackStack()
                    },
                    onPracticeTricky = {
                        startSession(SessionRequest.Tricky, popUpToRoute = Routes.SUMMARY)
                    },
                )
            }
        }
    }
}

@Composable
private fun BottomBar(nav: NavHostController, route: String?) {
    NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
        tabs.forEach { tab ->
            NavigationBarItem(
                selected = route == tab.route,
                onClick = {
                    if (route != tab.route) {
                        nav.navigate(tab.route) {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(tab.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = BrownDark,
                    selectedTextColor = BrownDark,
                    indicatorColor = Mint,
                    unselectedIconColor = Muted,
                    unselectedTextColor = Muted,
                ),
            )
        }
    }
}
