package app.vibeyfin.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.vibeyfin.app.home.HomeSession
import app.vibeyfin.ui.tabs.TabsUiState

/**
 * A tab the bar no longer shows (hidden in Settings, or Library going offline) moves to Home; a profile just opened moves to its
 * start tab once its tabs are read.
 */
@Composable
internal fun TabsEffects(state: TabsUiState, tabs: List<Tab>, currentTab: Tab?, homeSession: HomeSession, select: (Tab) -> Unit) {
    LaunchedEffect(tabs, currentTab) {
        if (currentTab != null && currentTab !in tabs) select(Tab.Home)
    }
    LaunchedEffect(homeSession.startTabPending, state.ready, currentTab) {
        if (homeSession.startTabPending && state.ready && currentTab == Tab.Home) {
            homeSession.startTabPending = false
            Tab.valueOf(state.start.name).takeIf { it != Tab.Home }?.let(select)
        }
    }
}
