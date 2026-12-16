package app.vibeyfin.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.navOptions
import app.vibeyfin.domain.AppTab
import app.vibeyfin.ui.tabs.OfflineSwitch
import app.vibeyfin.ui.tabs.TabsUiState
import app.vibeyfin.ui.tabs.TabsViewModel

@Composable
internal fun TabsEffects(
    viewModel: TabsViewModel,
    state: TabsUiState,
    currentTab: Tab?,
    onPlayer: Boolean,
    navController: NavHostController,
    select: (Tab) -> Unit,
) {
    LaunchedEffect(currentTab) { viewModel.onTabShown(currentTab?.let { AppTab.valueOf(it.name) }) }
    LaunchedEffect(onPlayer) { viewModel.onPlayerShown(onPlayer) }
    LaunchedEffect(state.goTo) {
        val goTo: AppTab = state.goTo ?: return@LaunchedEffect

        select(Tab.valueOf(goTo.name))
        viewModel.onGoToHandled()
    }
    LaunchedEffect(state.offlineSwitch) {
        val change: OfflineSwitch = state.offlineSwitch ?: return@LaunchedEffect

        when (change) {
            OfflineSwitch.GoOffline -> openOfflineHome(navController)
            OfflineSwitch.BackOnline -> reloadCurrent(navController)
        }
        viewModel.onOfflineSwitchHandled()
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

// Home's view model refreshes by itself
private fun reloadCurrent(navController: NavHostController) {
    val entry: NavBackStackEntry = navController.currentBackStackEntry ?: return

    if (!entry.destination.hasRoute<Home>()) {
        navController.navigate(entry.destination.id, entry.arguments, navOptions { popUpTo(entry.destination.id) { inclusive = true } })
    }
}
