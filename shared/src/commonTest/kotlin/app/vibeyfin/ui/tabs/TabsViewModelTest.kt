package app.vibeyfin.ui.tabs

import app.vibeyfin.domain.AppTab
import app.vibeyfin.domain.TabLayout
import app.vibeyfin.testing.TestApp
import app.vibeyfin.testing.ViewModelTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class TabsViewModelTest {
    private val app: TestApp = TestApp()
    private val viewModels: ViewModelTracker = ViewModelTracker()

    @AfterTest
    fun tearDown() = runTest {
        viewModels.stopAll()
        Dispatchers.resetMain()
        app.close()
    }

    @Test
    fun theBarShowsTheProfilesTabsAndOpensOnItsStartTabAndOfflineLeavesLibraryOut() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        app.signedIn()
        app.profileSettings.setTabLayout(TabLayout.show(TabLayout.parse(""), AppTab.Search, shown = false))
        app.profileSettings.setStartTab(AppTab.Library)
        val viewModel: TabsViewModel = viewModels.track(TabsViewModel(app.profileSettings, app.offline))

        val online: TabsUiState = viewModel.uiState.first { it.ready && it.start == AppTab.Library }
        assertEquals(listOf(AppTab.Home, AppTab.Library, AppTab.Downloads), online.tabs)

        app.offline.setManual(true)

        val offline: TabsUiState = viewModel.uiState.first { AppTab.Library !in it.tabs }
        assertEquals(listOf(AppTab.Home, AppTab.Downloads), offline.tabs)
        assertEquals(AppTab.Home, offline.start)
    }
}
