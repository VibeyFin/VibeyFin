package app.vibeyfin.ui.tabs

import app.vibeyfin.domain.AppTab
import app.vibeyfin.domain.TabLayout
import app.vibeyfin.domain.withShown
import app.vibeyfin.testing.TestApp
import app.vibeyfin.testing.ViewModelTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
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
        app.profileSettings.setTabLayout(TabLayout.parse("").withShown(AppTab.Search, shown = false))
        app.profileSettings.setStartTab(AppTab.Library)
        val viewModel: TabsViewModel = viewModels.track(TabsViewModel(app.profileSettings, app.offline))

        val online: TabsUiState = viewModel.uiState.first { it.ready && it.start == AppTab.Library }
        assertEquals(listOf(AppTab.Home, AppTab.Library, AppTab.Downloads), online.tabs)

        app.offline.setManual(true)

        val offline: TabsUiState = viewModel.uiState.first { AppTab.Library !in it.tabs }
        assertEquals(listOf(AppTab.Home, AppTab.Downloads), offline.tabs)
        assertEquals(AppTab.Home, offline.start)
    }

    private suspend fun ready(setUp: suspend () -> Unit = {}): TabsViewModel {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        app.signedIn()
        setUp()
        val viewModel: TabsViewModel = viewModels.track(TabsViewModel(app.profileSettings, app.offline))
        viewModel.uiState.first { it.ready }
        return viewModel
    }

    @Test
    fun aProfileJustOpenedMovesOnceToItsStartTab() = runTest {
        val viewModel: TabsViewModel = ready { app.profileSettings.setStartTab(AppTab.Downloads) }

        viewModel.onTabShown(AppTab.Home)
        assertEquals(AppTab.Downloads, viewModel.uiState.first { it.goTo != null }.goTo)

        viewModel.onGoToHandled()
        viewModel.onTabShown(AppTab.Downloads)
        viewModel.onTabShown(AppTab.Home)
        assertNull(viewModel.uiState.value.goTo)

        viewModel.onProfileOpened()
        assertEquals(AppTab.Downloads, viewModel.uiState.value.goTo)
    }

    @Test
    fun aTabTheBarNoLongerShowsMovesToHome() = runTest {
        val viewModel: TabsViewModel = ready()
        viewModel.onTabShown(AppTab.Home)
        viewModel.onTabShown(AppTab.Search)

        app.profileSettings.setTabLayout(TabLayout.parse("").withShown(AppTab.Search, shown = false))

        assertEquals(AppTab.Home, viewModel.uiState.first { it.goTo != null }.goTo)
    }

    @Test
    fun goingOfflineOrBackOnlineWaitsUntilThePlayerCloses() = runTest {
        val viewModel: TabsViewModel = ready()
        viewModel.onTabShown(AppTab.Home)
        assertNull(viewModel.uiState.value.offlineSwitch)

        app.offline.setManual(true)
        assertEquals(OfflineSwitch.GoOffline, viewModel.uiState.first { it.offlineSwitch != null }.offlineSwitch)
        viewModel.onOfflineSwitchHandled()

        viewModel.onPlayerShown(true)
        app.offline.setManual(false)
        viewModel.uiState.first { AppTab.Library in it.tabs }
        assertNull(viewModel.uiState.value.offlineSwitch)

        viewModel.onPlayerShown(false)
        assertEquals(OfflineSwitch.BackOnline, viewModel.uiState.value.offlineSwitch)
    }

    @Test
    fun goingOfflineWithNobodySignedInMovesNothing() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val viewModel: TabsViewModel = viewModels.track(TabsViewModel(app.profileSettings, app.offline))

        app.offline.setManual(true)

        viewModel.uiState.first { AppTab.Library !in it.tabs }
        assertNull(viewModel.uiState.value.offlineSwitch)
    }

    @Test
    fun aSwitchThatWaitedForThePlayerIsDroppedWhenTheProfileLeaves() = runTest {
        val viewModel: TabsViewModel = ready()
        viewModel.onPlayerShown(true)
        app.offline.setManual(true)
        viewModel.uiState.first { AppTab.Library !in it.tabs }

        app.connection.switchProfile()
        viewModel.uiState.first { !it.ready }
        viewModel.onPlayerShown(false)

        assertNull(viewModel.uiState.value.offlineSwitch)
    }

    @Test
    fun aUserWhoLeftHomeBeforeTheTabsWereReadIsNotMovedToTheStartTabLater() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val viewModel: TabsViewModel = viewModels.track(TabsViewModel(app.profileSettings, app.offline))
        viewModel.onTabShown(AppTab.Search)
        app.signedIn()
        app.profileSettings.setStartTab(AppTab.Downloads)
        viewModel.uiState.first { it.ready && it.start == AppTab.Downloads }

        viewModel.onTabShown(AppTab.Home)

        assertNull(viewModel.uiState.value.goTo)
    }
}
