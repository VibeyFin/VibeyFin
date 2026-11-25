package app.vibeyfin.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.navOptions

/**
 * Going offline closes every page that needs the server and opens the offline Home afresh; coming back online loads the page in front
 * again (Home refreshes in place by itself). In the player neither happens: the change waits until the player closes.
 */
@Composable
internal fun OfflineSwitchEffect(offline: Boolean, onPlayer: Boolean, navController: NavHostController) {
    var last by remember { mutableStateOf(offline) }
    var waiting by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(offline, onPlayer) {
        val change: Boolean? = if (offline != last) offline else waiting
        last = offline

        if (change == null) return@LaunchedEffect
        if (onPlayer) {
            waiting = change
            return@LaunchedEffect
        }
        waiting = null
        if (change) openOfflineHome(navController) else reloadCurrent(navController)
    }
}

// Every tab's stack goes, saved ones included, so nothing opened online is left behind
private fun openOfflineHome(navController: NavHostController) {
    Tab.entries.filter { it != Tab.Home }.forEach { tab -> navController.graph.findNode(tab.graph)?.id?.let(navController::clearBackStack) }
    navController.navigate(HomeTab) {
        popUpTo(navController.graph.id)
        launchSingleTop = true
    }
    navController.popBackStack(Home, inclusive = false)
}

// The page in front is opened again in its own place, so it reads everything afresh; Home's view model refreshes by itself
private fun reloadCurrent(navController: NavHostController) {
    val entry: NavBackStackEntry = navController.currentBackStackEntry ?: return

    if (!entry.destination.hasRoute<Home>()) {
        navController.navigate(entry.destination.id, entry.arguments, navOptions { popUpTo(entry.destination.id) { inclusive = true } })
    }
}
