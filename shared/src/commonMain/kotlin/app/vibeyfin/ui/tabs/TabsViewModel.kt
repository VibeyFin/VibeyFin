package app.vibeyfin.ui.tabs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.vibeyfin.domain.AppTab
import app.vibeyfin.domain.OfflineMode
import app.vibeyfin.domain.ProfileSettingDefinitions
import app.vibeyfin.domain.ProfileSettings
import app.vibeyfin.domain.TabLayout
import app.vibeyfin.domain.TabSetting
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What going offline or coming back online asks of the pages: the offline Home afresh, or the page in front read again. */
enum class OfflineSwitch { GoOffline, BackOnline }

/** [goTo] and [offlineSwitch] are moves the screen makes, then reports with `onGoToHandled` and `onOfflineSwitchHandled`. */
data class TabsUiState(
    val tabs: List<AppTab> = AppTab.entries.toList(),
    val start: AppTab = AppTab.Home,
    val ready: Boolean = false,
    val goTo: AppTab? = null,
    val offlineSwitch: OfflineSwitch? = null,
)

private data class TabMoves(val goTo: AppTab? = null, val offlineSwitch: OfflineSwitch? = null)

/** The profile's tabs, as the bar on each app draws them, and where the bar should move. */
class TabsViewModel(profileSettings: ProfileSettings, offline: OfflineMode) : ViewModel() {
    private val bar: StateFlow<TabsUiState> = combine(profileSettings.observe(ProfileSettingDefinitions.TabLayoutSetting), profileSettings.observe(ProfileSettingDefinitions.StartTab), offline.isOffline) { stored, start, isOffline ->
        val tabs: List<TabSetting> = TabLayout.parse(stored.orEmpty())

        // Null is no profile signed in, not an empty setting
        TabsUiState(TabLayout.shown(tabs, isOffline), TabLayout.start(tabs, start, isOffline), ready = stored != null && start != null)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, TabsUiState())

    private val moves: MutableStateFlow<TabMoves> = MutableStateFlow(TabMoves())

    private var currentTab: AppTab? = null
    private var startPending: Boolean = true
    private var playerShown: Boolean = false
    private var waitingSwitch: OfflineSwitch? = null

    val uiState: StateFlow<TabsUiState> = combine(bar, moves) { bar, moves -> bar.copy(goTo = moves.goTo, offlineSwitch = moves.offlineSwitch) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, TabsUiState())

    init {
        viewModelScope.launch {
            bar.collect { state ->
                if (!state.ready) dropSwitches()
                checkCurrentTab()
            }
        }
        viewModelScope.launch {
            offline.isOffline.drop(1).collect { isOffline -> switch(if (isOffline) OfflineSwitch.GoOffline else OfflineSwitch.BackOnline) }
        }
    }

    /** A profile was just opened: the bar moves to its start tab once its tabs are read. */
    fun onProfileOpened() {
        startPending = true
        checkCurrentTab()
    }

    fun onTabShown(tab: AppTab?) {
        currentTab = tab
        checkCurrentTab()
    }

    /** The player is open: an offline switch waits until it closes. */
    fun onPlayerShown(shown: Boolean) {
        val waiting: OfflineSwitch? = waitingSwitch

        playerShown = shown
        if (!shown && waiting != null) {
            waitingSwitch = null
            moves.update { it.copy(offlineSwitch = waiting) }
        }
    }

    fun onGoToHandled() {
        moves.update { it.copy(goTo = null) }
    }

    fun onOfflineSwitchHandled() {
        moves.update { it.copy(offlineSwitch = null) }
    }

    // With nobody signed in there is no page of a profile to open or read again
    private fun dropSwitches() {
        waitingSwitch = null
        moves.update { it.copy(offlineSwitch = null) }
    }

    private fun switch(change: OfflineSwitch) {
        if (!bar.value.ready) return
        if (playerShown) waitingSwitch = change else moves.update { it.copy(offlineSwitch = change) }
    }

    private fun checkCurrentTab() {
        val state: TabsUiState = bar.value
        val tab: AppTab = currentTab ?: return
        // The start tab is offered once, when the tabs are first read: a user already elsewhere stays there
        val opening: Boolean = startPending && state.ready
        val goTo: AppTab? = when {
            tab !in state.tabs -> AppTab.Home
            opening && tab == AppTab.Home -> state.start.takeIf { it != AppTab.Home }
            else -> null
        }

        if (opening) startPending = false

        if (goTo != null) moves.update { it.copy(goTo = goTo) }
    }
}
