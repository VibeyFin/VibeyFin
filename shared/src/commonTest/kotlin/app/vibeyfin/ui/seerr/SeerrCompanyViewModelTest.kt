package app.vibeyfin.ui.seerr

import app.vibeyfin.data.api.ApiError
import app.vibeyfin.domain.SeerrConnectResult
import app.vibeyfin.domain.SeerrState
import app.vibeyfin.domain.model.SeerrCompanyKind
import app.vibeyfin.testing.FakeSeerr
import app.vibeyfin.testing.Reply
import app.vibeyfin.testing.TestApp
import app.vibeyfin.testing.ViewModelTracker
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
class SeerrCompanyViewModelTest {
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

    private val studio = """"studio":{"id":12,"name":"Harbour Films","headquarters":"Burbank, California","description":"","logoPath":"/l.png"}"""

    private fun studioPage(page: Int, vararg ids: Int) = """{"page":$page,"totalPages":2,$studio,"results":[${ids.joinToString(",") { """{"id":$it,"mediaType":"movie","title":"Movie $it"}""" }}]}"""

    private suspend fun connected(configure: FakeSeerr.() -> Unit): FakeSeerr {
        val jellyfin = app.signedIn()
        val seerr = FakeSeerr(app.jellyfin.server("http://seerr:5055"), jellyfin)
        seerr.configure()
        withContext(Dispatchers.Default) { withTimeout(5.seconds) { app.seerr.state.first { it == SeerrState.NotSet } } }
        assertEquals(SeerrConnectResult.Connected, app.seerr.connect("http://seerr:5055"))
        return seerr
    }

    private fun viewModel(kind: SeerrCompanyKind, id: Int) = viewModels.track(SeerrCompanyViewModel(kind, id, app.seerrRepository))

    private suspend fun SeerrCompanyViewModel.await(predicate: (SeerrCompanyUiState) -> Boolean) = withContext(Dispatchers.Default) {
        withTimeout(5.seconds) { uiState.first(predicate) }
    }

    @Test
    fun aStudiosPageShowsItsNameLogoAndFactsThenItsMoviesPageByPage() = runTest {
        connected { onSignedIn("GET", "/api/v1/discover/movies/studio/12") { request -> Reply.json(if (request.query["page"] == "2") studioPage(2, 3) else studioPage(1, 1, 2)) } }
        val viewModel = viewModel(SeerrCompanyKind.Studio, 12)

        val first = viewModel.await { !it.loading }

        assertEquals("Harbour Films", first.company?.name)
        assertEquals("https://image.tmdb.org/t/p/w300_filter(duotone,ffffff,bababa)/l.png", first.company?.logoUrl)
        assertEquals(listOf(Strings.seerrStudio, "Burbank, California"), first.facts)
        assertNull(first.about)
        assertEquals(Strings.collectionMovies, first.titlesTitle)
        assertEquals(listOf("Movie 1", "Movie 2"), first.titles.map { it.title })
        assertTrue(first.hasMore)

        viewModel.onLoadMore()

        val last = viewModel.await { it.titles.size == 3 }
        assertEquals(listOf(1, 2, 3), last.titles.map { it.tmdbId })
        assertFalse(last.hasMore)
        viewModel.onLoadMore()
        assertEquals(2, app.jellyfin.requestsTo("GET", "/api/v1/discover/movies/studio/12").size)
    }

    @Test
    fun aNetworksPageListsItsShows() = runTest {
        connected {
            onSignedIn("GET", "/api/v1/discover/tv/network/49") {
                Reply.json("""{"page":1,"totalPages":1,"network":{"id":49,"name":"Harbour TV"},"results":[{"id":5,"mediaType":"tv","name":"Tides"}]}""")
            }
        }

        val state = viewModel(SeerrCompanyKind.Network, 49).await { !it.loading }

        assertEquals("Harbour TV", state.company?.name)
        assertEquals(listOf(Strings.seerrNetwork), state.facts)
        assertEquals(Strings.collectionShows, state.titlesTitle)
        assertEquals(listOf("Tides"), state.titles.map { it.title })
        assertNull(state.emptyText)
    }

    @Test
    fun aLaterPageThatFailsKeepsWhatIsShownAndTryAgainAsksForItOnceMore() = runTest {
        var up = false
        connected {
            onSignedIn("GET", "/api/v1/discover/movies/studio/12") { request ->
                when {
                    request.query["page"] != "2" -> Reply.json(studioPage(1, 1, 2))
                    up -> Reply.json(studioPage(2, 3))
                    else -> Reply.status(HttpStatusCode.NotFound)
                }
            }
        }
        val viewModel = viewModel(SeerrCompanyKind.Studio, 12)
        viewModel.await { !it.loading }

        viewModel.onLoadMore()

        val failed = viewModel.await { it.loadMoreFailed }
        assertEquals(2, failed.titles.size)
        assertNull(failed.message)

        up = true
        viewModel.onRetry()

        val recovered = viewModel.await { it.titles.size == 3 }
        assertFalse(recovered.loadMoreFailed)
    }

    @Test
    fun aStudioSeerrCannotReadOffersTryAgainAndOneWithNoTitlesSaysSo() = runTest {
        var listed = false
        connected {
            onSignedIn("GET", "/api/v1/discover/movies/studio/12") {
                if (listed) Reply.json("""{"page":1,"totalPages":1,$studio,"results":[]}""") else Reply.status(HttpStatusCode.NotFound)
            }
        }
        val viewModel = viewModel(SeerrCompanyKind.Studio, 12)

        val failed = viewModel.await { !it.loading }
        assertEquals(SeerrMessages.forError(ApiError.NotFound), failed.message)

        listed = true
        viewModel.onRetry()

        val empty = viewModel.await { !it.loading && it.company != null }
        assertTrue(empty.titles.isEmpty())
        assertEquals(Strings.seerrCompanyEmpty("Harbour Films"), empty.emptyText)
    }
}
