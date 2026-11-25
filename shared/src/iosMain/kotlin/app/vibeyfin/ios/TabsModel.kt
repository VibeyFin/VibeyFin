package app.vibeyfin.ios

import app.vibeyfin.ui.tabs.TabsUiState
import app.vibeyfin.ui.tabs.TabsViewModel

/** The profile's tabs and start tab for SwiftUI's tab bar. */
class TabsModel {
    private val host = ViewModelHost(TabsViewModel::class) { it.get<TabsViewModel>() }

    fun observe(onChange: (TabsUiState) -> Unit): Unit = host.observe(host.viewModel.uiState, onChange)

    fun close(): Unit = host.close()
}
