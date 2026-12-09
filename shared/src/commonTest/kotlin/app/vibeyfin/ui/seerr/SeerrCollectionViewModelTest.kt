package app.vibeyfin.ui.seerr

import app.vibeyfin.domain.SeerrConnectResult
import app.vibeyfin.domain.SeerrState
import app.vibeyfin.domain.model.RequestState
import app.vibeyfin.testing.FakeSeerr
import app.vibeyfin.testing.Reply
import app.vibeyfin.testing.TestApp
import app.vibeyfin.testing.ViewModelTracker
import app.vibeyfin.testing.seerrUserJson
import app.vibeyfin.ui.common.Strings
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class SeerrCollectionViewModelTest {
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

    // Four movies out of order: Return (nobody asked), Fellowship (in the library), Towers (asked for), Hobbit (declined).
    private val collectionJson = """{"id":119,"name":"Ring Collection","overview":"Three films.","posterPath":"/p.jpg","backdropPath":"/b.jpg","parts":[
        {"id":122,"mediaType":"movie","title":"Return","releaseDate":"2003-12-17"},
        {"id":120,"mediaType":"movie","title":"Fellowship","releaseDate":"2001-12-18","mediaInfo":{"status":5,"jellyfinMediaId":"jf120"}},
        {"id":121,"mediaType":"movie","title":"Towers","releaseDate":"2002-12-18","mediaInfo":{"status":2}},
        {"id":123,"mediaType":"movie","title":"Hobbit","releaseDate":"2012-12-12","mediaInfo":{"status":1,"requests":[{"id":4,"status":3,"type":"movie"}]}}]}"""

    private suspend fun connected(configure: FakeSeerr.() -> Unit = {}): FakeSeerr {
        val jellyfin = app.signedIn()
        val seerr = FakeSeerr(app.jellyfin.server("http://seerr:5055"), jellyfin)
        seerr.onSignedIn("GET", "/api/v1/collection/119") { Reply.json(collectionJson) }
        seerr.configure()
        withContext(Dispatchers.Default) { withTimeout(5.seconds) { app.seerr.state.first { it == SeerrState.NotSet } } }
        assertEquals(SeerrConnectResult.Connected, app.seerr.connect("http://seerr:5055"))
        return seerr
    }

    private fun viewModel() = viewModels.track(SeerrCollectionViewModel(119, app.seerrRepository, app.seerr))

    private suspend fun SeerrCollectionViewModel.await(predicate: (SeerrCollectionUiState) -> Boolean) = withContext(Dispatchers.Default) {
        withTimeout(5.seconds) { uiState.first(predicate) }
    }

    private fun requestedIds(): List<String> = app.jellyfin.requestsTo("POST", "/api/v1/request").map { it.body.substringAfter("\"mediaId\":").substringBefore(",").substringBefore("}") }

    @Test
    fun theCollectionShowsItsMoviesOldestFirstAndOffersTheMissingOnes() = runTest {
        connected()

        val state = viewModel().await { !it.loading }

        assertEquals("Ring Collection", state.name)
        assertEquals("Three films.", state.overview)
        assertEquals("https://image.tmdb.org/t/p/w1280/b.jpg", state.backdropUrl)
        assertEquals(listOf("Fellowship", "Towers", "Return", "Hobbit"), state.parts.map { it.title })
        assertEquals(listOf(RequestState.Available, RequestState.Requested, RequestState.NotRequested, RequestState.Declined), state.parts.map { it.state })
        assertEquals(listOf(Strings.collectionMovieCount(4), Strings.seerrCollectionInLibrary(1)), state.facts)
        assertEquals(Strings.collectionMovies, state.partsTitle)
        assertEquals(SeerrPrimary(Strings.seerrRequestMissingMovies(2), enabled = true), state.primary)
    }

    @Test
    fun requestMissingAsksForOnlyTheMoviesNobodyHasAndThePageThenShowsThemAskedFor() = runTest {
        val seerr = connected()
        seerr.onSignedIn("POST", "/api/v1/request") {
            // From now on Seerr knows both as requested.
            seerr.onSignedIn("GET", "/api/v1/collection/119") { Reply.json(collectionJson.replace("\"title\":\"Return\",", "\"title\":\"Return\",\"mediaInfo\":{\"status\":2},").replace("{\"status\":1,\"requests\":[{\"id\":4,\"status\":3", "{\"status\":2,\"requests\":[{\"id\":4,\"status\":1")) }
            Reply.json("""{"id":9,"status":1,"type":"movie"}""", HttpStatusCode.Created)
        }
        val viewModel = viewModel()
        viewModel.await { !it.loading }

        viewModel.onRequestMissing()

        val sent = viewModel.await { it.notice != null }
        assertEquals(listOf("122", "123"), requestedIds())
        assertEquals(SeerrNotice(Strings.seerrRequestedMovies(2)), sent.notice)
        assertNull(sent.picker)
        assertFalse(sent.sending)

        val reloaded = viewModel.await { it.primary?.enabled == false }
        assertEquals(SeerrPrimary(Strings.seerrCollectionNothingMissing, enabled = false), reloaded.primary)
        assertEquals(listOf(RequestState.Available, RequestState.Requested, RequestState.Requested, RequestState.Requested), reloaded.parts.map { it.state })
    }

    @Test
    fun aProfileThatMayNotRequestSeesTheButtonQuiet() = runTest {
        connected { user = seerrUserJson(permissions = 0) }

        val state = viewModel().await { !it.loading }

        assertEquals(SeerrPrimary(Strings.seerrRequestMissingMovies(2), enabled = false), state.primary)
    }

    @Test
    fun aProfileThatMayAskFor4kChoosesInTheSheetAnd4kCountsWhatIsMissingIn4k() = runTest {
        connected {
            user = seerrUserJson(permissions = 32 or 2048)
            server.on("GET", "/api/v1/settings/public", Reply.json("""{"initialized":true,"mediaServerType":2,"movie4kEnabled":true,"series4kEnabled":false}"""))
            onSignedIn("POST", "/api/v1/request") { Reply.json("""{"id":9,"status":1,"type":"movie","is4k":true}""", HttpStatusCode.Created) }
        }
        val viewModel = viewModel()
        viewModel.await { !it.loading }

        viewModel.onRequestMissing()

        val picker = viewModel.uiState.value.picker!!
        assertFalse(picker.showsSeasons)
        assertTrue(picker.offer4k)
        assertEquals(Strings.seerrRequestMovieCount(2), picker.confirmLabel)

        // Nothing is asked for in 4K yet, so all four are.
        viewModel.onPickerQuality(is4k = true)
        assertEquals(Strings.seerrRequestMovieCount(4), viewModel.uiState.value.picker!!.confirmLabel)

        viewModel.onPickerConfirm()

        viewModel.await { it.notice != null }
        assertEquals(listOf("120", "121", "122", "123"), requestedIds())
        assertTrue(app.jellyfin.requestsTo("POST", "/api/v1/request").all { it.body.contains("\"is4k\":true") })
    }

    @Test
    fun aRequestThatCannotReachSeerrOffersTryAgainForWhatIsStillMissing() = runTest {
        var up = false
        connected().onSignedIn("POST", "/api/v1/request") {
            if (up) Reply.json("""{"id":9,"status":1,"type":"movie"}""", HttpStatusCode.Created) else Reply.status(HttpStatusCode.InternalServerError)
        }
        val viewModel = viewModel()
        viewModel.await { !it.loading }

        viewModel.onRequestMissing()

        val failed = viewModel.await { it.notice != null }.notice!!
        assertEquals(SeerrNoticeAction.TryAgain, failed.action)
        assertTrue(failed.failure)

        viewModel.onNoticeShown()
        up = true
        viewModel.onRetryRequest()

        assertEquals(SeerrNotice(Strings.seerrRequestedMovies(2)), viewModel.await { it.notice != null }.notice)
    }
}
