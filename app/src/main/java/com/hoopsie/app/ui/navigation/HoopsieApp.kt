package com.hoopsie.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.hoopsie.app.R
import com.hoopsie.app.ui.chart.ChartScreen
import com.hoopsie.app.ui.components.HoopsieIcons
import com.hoopsie.app.ui.home.HomeScreen
import com.hoopsie.app.ui.journal.JournalScreen
import com.hoopsie.app.ui.journey.JourneyScreen
import com.hoopsie.app.ui.patterns.PatternsScreen
import com.hoopsie.app.ui.stitch.StitchScreen

private enum class Tab(val route: Any, @StringRes val label: Int, val icon: ImageVector) {
    Home(HomeRoute, R.string.tab_home, HoopsieIcons.Home),
    Journey(JourneyRoute, R.string.tab_journey, HoopsieIcons.Journey),
    Patterns(PatternsRoute, R.string.tab_patterns, HoopsieIcons.Patterns),
    Journal(JournalRoute, R.string.tab_journal, HoopsieIcons.Journal),
}

/** Phones get a bottom bar, tablets a rail at the side. The stitching screen and the chart hide both. */
@Composable
fun HoopsieApp(navController: NavHostController = rememberNavController()) {
    val entry by navController.currentBackStackEntryAsState()
    val current = Tab.entries.firstOrNull { entry?.destination?.hasRoute(it.route::class) == true }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            // On its side, the camera cut-out of a phone is next to the content.
            contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
            bottomBar = { if (!wide && current != null) BottomBar(current, navController::openTab) },
        ) { padding ->
            Row(Modifier.fillMaxSize()) {
                if (wide && current != null) SideRail(current, navController::openTab)
                val direction = LocalLayoutDirection.current
                // The rail already keeps its own side clear.
                val start = if (wide) 0.dp else padding.calculateStartPadding(direction)
                val inner = Modifier.padding(start, padding.calculateTopPadding(), padding.calculateEndPadding(direction), padding.calculateBottomPadding())
                HoopsieNavHost(navController, Modifier.weight(1f).then(if (current == null) Modifier else inner))
            }
        }
    }
}

@Composable
private fun HoopsieNavHost(navController: NavHostController, modifier: Modifier) {
    val openStitch: (StitchRoute) -> Unit = { navController.navigate(it) { launchSingleTop = true } }
    val openChart: (ChartRoute) -> Unit = { navController.navigate(it) { launchSingleTop = true } }
    NavHost(navController, startDestination = HomeRoute, modifier = modifier) {
        composable<HomeRoute> {
            HomeScreen(
                onStitch = openStitch,
                onJourney = { navController.openTab(Tab.Journey) },
                onPatterns = { navController.openTab(Tab.Patterns) },
            )
        }
        composable<JourneyRoute> { JourneyScreen(onStitch = openStitch) }
        composable<PatternsRoute> { PatternsScreen(onStitch = openStitch, onChart = { openChart(ChartRoute(patternId = it)) }) }
        composable<JournalRoute> {
            JournalScreen(
                onOpen = { openStitch(StitchRoute(projectId = it)) },
                onChart = { openChart(ChartRoute(projectId = it)) },
            )
        }
        composable<ChartRoute> { ChartScreen(onBack = { navController.popBackStack() }) }
        composable<StitchRoute> {
            StitchScreen(
                onBack = { navController.popBackStack() },
                onJournal = {
                    navController.popBackStack()
                    navController.openTab(Tab.Journal)
                },
                onChart = { openChart(ChartRoute(projectId = it)) },
            )
        }
    }
}

private fun NavHostController.openTab(tab: Tab) = navigate(tab.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
private fun BottomBar(current: Tab, onTab: (Tab) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        Tab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == current,
                onClick = { onTab(tab) },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(stringResource(tab.label), maxLines = 1) },
            )
        }
    }
}

@Composable
private fun SideRail(current: Tab, onTab: (Tab) -> Unit) {
    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
        Tab.entries.forEach { tab ->
            NavigationRailItem(
                selected = tab == current,
                onClick = { onTab(tab) },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(stringResource(tab.label), maxLines = 1) },
            )
        }
    }
}
