package app.vibeyfin.ui.tabs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.vibeyfin.domain.AppTab
import app.vibeyfin.domain.OfflineMode
import app.vibeyfin.domain.ProfileSettings
import app.vibeyfin.domain.TabLayout
import app.vibeyfin.domain.TabSetting
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * The tab bar: which tabs it shows, in order, and the tab the app opens on. [ready] is false until the profile's tabs are read, so
 * the start tab is picked from what the profile chose, not from today's default.
 */
data class TabsUiState(
    val tabs: List<AppTab> = AppTab.entries.toList(),
    val start: AppTab = AppTab.Home,
    val ready: Boolean = false,
)

/** The profile's tabs, as the bar on each app draws them. */
class TabsViewModel(profileSettings: ProfileSettings, offline: OfflineMode) : ViewModel() {
    val uiState: StateFlow<TabsUiState> = combine(profileSettings.tabLayout, profileSettings.startTab, offline.isOffline) { stored, start, isOffline ->
        val tabs: List<TabSetting> = TabLayout.parse(stored.orEmpty())

        TabsUiState(TabLayout.shown(tabs, isOffline), TabLayout.start(tabs, start, isOffline), ready = stored != null)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, TabsUiState())
}
