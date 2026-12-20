package app.vibeyfin.ui.quickconnect

import app.vibeyfin.testing.Reply
import app.vibeyfin.testing.TestApp
import app.vibeyfin.testing.ViewModelTracker
import app.vibeyfin.ui.common.Strings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class QuickConnectLinkViewModelTest {
    private val app: TestApp = TestApp()
    private val viewModels: ViewModelTracker = ViewModelTracker()
    private val sameServerLink: String = "vibeyfin://quick-connect?server=srv-1&code=240772"
    private val otherServerLink: String = "vibeyfin://quick-connect?server=srv-9&code=240772"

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

    private fun viewModel(): QuickConnectLinkViewModel = viewModels.track(QuickConnectLinkViewModel(app.connection, app.pins))

    private suspend fun QuickConnectLinkViewModel.nextRoute(): QuickConnectLinkRoute = withContext(Dispatchers.Default) { withTimeout(5_000) { route.first { it != null } } }!!

    private suspend fun signedInAsAlex() {
        app.signedIn().on("GET", "/Users/Me", Reply.json("""{"Id":"u1","Name":"Alex"}"""))
    }

    @Test
    fun `a link for the signed in server fills in the code`() = runTest {
        signedInAsAlex()
        val viewModel: QuickConnectLinkViewModel = viewModel()
        viewModel.onInApp(true)

        viewModel.onLinkOpened(sameServerLink)

        assertEquals(QuickConnectLinkRoute.Approve("240772"), viewModel.nextRoute())
        viewModel.onRouted()
        assertNull(viewModel.route.value)
    }

    @Test
    fun `a link for another server is refused with a message`() = runTest {
        signedInAsAlex()
        val viewModel: QuickConnectLinkViewModel = viewModel()
        viewModel.onInApp(true)

        viewModel.onLinkOpened(otherServerLink)

        assertEquals(QuickConnectLinkRoute.Refused(Strings.quickConnectLinkOtherServer), viewModel.nextRoute())
    }

    @Test
    fun `nothing happens until the app is inside a profile`() = runTest {
        signedInAsAlex()
        val viewModel: QuickConnectLinkViewModel = viewModel()

        viewModel.onLinkOpened(sameServerLink)
        assertNull(viewModel.route.value)

        viewModel.onInApp(true)
        assertEquals(QuickConnectLinkRoute.Approve("240772"), viewModel.nextRoute())
    }

    @Test
    fun `a text that is not a link is ignored`() = runTest {
        signedInAsAlex()
        val viewModel: QuickConnectLinkViewModel = viewModel()
        viewModel.onInApp(true)

        viewModel.onLinkOpened("vibeyfin://quick-connect?server=srv-1&code=12ab56")
        withContext(Dispatchers.Default) { delay(300) }

        assertNull(viewModel.route.value)
    }

    @Test
    fun `a second link replaces the first`() = runTest {
        signedInAsAlex()
        val viewModel: QuickConnectLinkViewModel = viewModel()

        viewModel.onLinkOpened(sameServerLink)
        viewModel.onLinkOpened("vibeyfin://quick-connect?server=srv-1&code=111222")
        viewModel.onInApp(true)

        assertEquals(QuickConnectLinkRoute.Approve("111222"), viewModel.nextRoute())
    }

    @Test
    fun `a profile whose PIN guards Settings is not approved around it`() = runTest {
        signedInAsAlex()
        app.setPin("u1", "1234")
        val viewModel: QuickConnectLinkViewModel = viewModel()
        viewModel.onInApp(true)

        viewModel.onLinkOpened(sameServerLink)

        assertEquals(QuickConnectLinkRoute.Refused(Strings.quickConnectLinkNeedsPin), viewModel.nextRoute())
    }
}
