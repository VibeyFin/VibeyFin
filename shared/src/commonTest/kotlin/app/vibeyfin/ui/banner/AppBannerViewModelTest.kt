package app.vibeyfin.ui.banner

import app.vibeyfin.domain.NetworkState
import app.vibeyfin.testing.Reply
import app.vibeyfin.testing.TestApp
import app.vibeyfin.testing.ViewModelTracker
import app.vibeyfin.ui.common.Strings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class AppBannerViewModelTest {
    private val app = TestApp()
    private val viewModels = ViewModelTracker()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() = runTest {
        viewModels.stopAll()
        Dispatchers.resetMain()
        app.close()
    }

    private fun viewModel() = viewModels.track(AppBannerViewModel(app.offline))

    @Test
    fun allWellNoToast() = runTest {
        assertNull(viewModel().toast.first { true })
    }

    @Test
    fun noNetworkIsAToast() = runTest {
        val viewModel = viewModel()

        app.network.set(NetworkState.None)

        assertEquals(Strings.offlineToast, viewModel.toast.first { it != null })
    }

    @Test
    fun theSwitchInSettingsIsToldOnceAsAToast() = runTest {
        val viewModel = viewModel()
        app.offline.setManual(true)

        assertEquals(Strings.offlineModeToast, viewModel.toast.first { it != null })

        viewModel.onToastShown()

        assertNull(viewModel.toast.value)
    }

    @Test
    fun goingOnlineAgainSaysNothing() = runTest {
        val viewModel = viewModel()
        app.offline.setManual(true)
        viewModel.toast.first { it != null }
        viewModel.onToastShown()

        app.offline.setManual(false)

        assertNull(viewModel.toast.value)
    }

    @Test
    fun aServerThatDoesNotAnswerSaysNothingAndStaysOnline() = runTest {
        val server = app.signedIn()
        server.on("GET", "/Items", Reply.json("""{"Items":[],"TotalRecordCount":0}"""))
        val viewModel = viewModel()
        server.refuseConnections()

        app.library.item("m1")
        app.library.item("m1")

        assertNull(viewModel.toast.value)
        assertEquals(false, app.offline.isOffline.value)
    }
}
