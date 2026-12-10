package app.vibeyfin.ui.seerr

import app.vibeyfin.domain.LibraryPersonLookup
import app.vibeyfin.domain.SeerrConnectResult
import app.vibeyfin.domain.SeerrState
import app.vibeyfin.domain.model.RequestState
import app.vibeyfin.testing.FakeSeerr
import app.vibeyfin.testing.FakeServer
import app.vibeyfin.testing.Reply
import app.vibeyfin.testing.TestApp
import app.vibeyfin.testing.ViewModelTracker
import app.vibeyfin.ui.common.Strings
import io.ktor.http.HttpStatusCode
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
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class SeerrPersonViewModelTest {
    private val app = TestApp()
    private val viewModels = ViewModelTracker()
    private lateinit var jellyfin: FakeServer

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

    private val tomHanks = """{"id":31,"name":"Tom Hanks","birthday":"1956-07-09","knownForDepartment":"Acting","biography":"An actor.",
        "placeOfBirth":"Concord, California, USA","profilePath":"/t.jpg"}"""

    private fun credit(id: Int, type: String, name: String, votes: Int, date: String, extra: String = "") = if (type == "movie") {
        """{"id":$id,"mediaType":"movie","title":"$name","releaseDate":"$date","voteCount":$votes$extra}"""
    } else {
        """{"id":$id,"mediaType":"tv","name":"$name","firstAirDate":"$date","voteCount":$votes$extra}"""
    }

    private val credits = """{"cast":[
        ${credit(1, "movie", "Small Movie", 10, "2020-01-01")},
        ${credit(2, "movie", "Big Movie", 9000, "1994-06-23", ""","mediaInfo":{"status":5,"jellyfinMediaId":"jf-2"}""")},
        ${credit(3, "tv", "A Show", 400, "2001-09-09")},
        ${credit(4, "movie", "Tied Older", 50, "1990-01-01")},
        ${credit(5, "movie", "Tied Newer", 50, "2010-01-01")}
        ],"crew":[
        ${credit(2, "movie", "Big Movie", 9000, "1994-06-23")},
        ${credit(6, "tv", "Produced Show", 800, "2010-03-14")}
        ]}"""

    private suspend fun connected(configure: FakeSeerr.() -> Unit): FakeSeerr {
        jellyfin = app.signedIn()
        val seerr = FakeSeerr(app.jellyfin.server("http://seerr:5055"), jellyfin)
        seerr.configure()
        withContext(Dispatchers.Default) { withTimeout(5.seconds) { app.seerr.state.first { it == SeerrState.NotSet } } }
        assertEquals(SeerrConnectResult.Connected, app.seerr.connect("http://seerr:5055"))
        return seerr
    }

    private fun FakeSeerr.person(details: String = tomHanks, combined: String = credits) {
        onSignedIn("GET", "/api/v1/person/31") { Reply.json(details) }
        onSignedIn("GET", "/api/v1/person/31/combined_credits") { Reply.json(combined) }
    }

    private fun viewModel(id: Int = 31) = viewModels.track(SeerrPersonViewModel(id, app.seerrRepository, LibraryPersonLookup(app.connection)))

    private suspend fun SeerrPersonViewModel.await(predicate: (SeerrPersonUiState) -> Boolean) = withContext(Dispatchers.Default) {
        withTimeout(5.seconds) { uiState.first(predicate) }
    }

    @Test
    fun aPersonsPageShowsTheirPictureAndFactsThenTheirMoviesAndShowsMostPopularFirst() = runTest {
        connected { person() }

        val state = viewModel().await { !it.loading && !it.movies.loading && !it.shows.loading }

        assertEquals("Tom Hanks", state.person?.name)
        assertEquals("https://image.tmdb.org/t/p/h632/t.jpg", state.person?.photoUrl)
        assertEquals("An actor.", state.person?.biography)
        assertEquals(listOf(Strings.seerrDepartment("Acting"), Strings.bornOn("1956-07-09"), "Concord, California, USA"), state.facts)
        assertEquals(listOf("Big Movie", "Tied Newer", "Tied Older", "Small Movie"), state.movies.titles.map { it.title })
        assertEquals(listOf("Produced Show", "A Show"), state.shows.titles.map { it.title })
        assertEquals(RequestState.Available, state.movies.titles.first().state)
        assertEquals("jf-2", state.movies.titles.first().jellyfinItemId)
        assertEquals(Strings.collectionMovies, state.movies.title)
        assertEquals(Strings.collectionShows, state.shows.title)
    }

    @Test
    fun aPersonWhoDidntComeOffersTryAgainWhichAsksForThemAgain() = runTest {
        var up = false
        connected {
            onSignedIn("GET", "/api/v1/person/31") { if (up) Reply.json(tomHanks) else Reply.status(HttpStatusCode.InternalServerError) }
            onSignedIn("GET", "/api/v1/person/31/combined_credits") { Reply.json(credits) }
        }
        val viewModel = viewModel()

        val failed = viewModel.await { !it.loading && it.message != null }
        assertNull(failed.person)

        up = true
        viewModel.onRetry()

        val shown = viewModel.await { it.person != null && !it.movies.loading }
        assertNull(shown.message)
        assertEquals(4, shown.movies.titles.size)
    }

    @Test
    fun creditsThatDidntComeLeaveThePersonAndTryAgainAsksOnlyForThem() = runTest {
        var up = false
        connected {
            onSignedIn("GET", "/api/v1/person/31") { Reply.json(tomHanks) }
            onSignedIn("GET", "/api/v1/person/31/combined_credits") { if (up) Reply.json(credits) else Reply.status(HttpStatusCode.InternalServerError) }
        }
        val viewModel = viewModel()

        val failed = viewModel.await { it.creditsMessage != null }
        assertEquals("Tom Hanks", failed.person?.name)
        assertNull(failed.message)
        assertNull(failed.noCreditsText)
        assertFalse(failed.movies.isVisible)

        up = true
        viewModel.onRetry()

        val shown = viewModel.await { it.movies.titles.isNotEmpty() }
        assertNull(shown.creditsMessage)
        assertEquals(1, app.jellyfin.requestsTo("GET", "/api/v1/person/31").size)
    }

    @Test
    fun aPersonSeerrListsNothingForSaysSo() = runTest {
        connected { person(combined = """{"cast":[],"crew":[]}""") }

        val state = viewModel().await { !it.loading && !it.movies.loading }

        assertEquals(Strings.seerrPersonNoCredits("Tom Hanks"), state.noCreditsText)
        assertFalse(state.movies.isVisible)
        assertFalse(state.shows.isVisible)
    }

    @Test
    fun theSamePersonInTheLibraryByTheirTmdbIdIsOfferedAndAnotherOfTheSameNameIsNot() = runTest {
        connected { person() }
        jellyfin.on("GET", "/Persons") {
            Reply.json(
                """{"Items":[{"Id":"p-other","Name":"Tom Hanks","Type":"Person","ProviderIds":{"Tmdb":"99"}},
                {"Id":"p-tom","Name":"Tom Hanks","Type":"Person","ProviderIds":{"Tmdb":"31","Imdb":"nm0000158"}}],"TotalRecordCount":2}""",
            )
        }

        val state = viewModel().await { it.libraryPersonId != null }

        assertEquals("p-tom", state.libraryPersonId)
        val asked = app.jellyfin.requestsTo("GET", "/Persons").single()
        assertEquals("Tom Hanks", asked.query["searchTerm"])
        assertEquals("ProviderIds", asked.query["fields"])
    }

    @Test
    fun aPersonTheLibraryDoesntHaveOffersNoLibraryPage() = runTest {
        connected { person() }
        jellyfin.on("GET", "/Persons") { Reply.json("""{"Items":[{"Id":"p-other","Name":"Tom Hanks","Type":"Person","ProviderIds":{"Tmdb":"99"}}],"TotalRecordCount":1}""") }
        val viewModel = viewModel()

        viewModel.await { !it.loading && !it.movies.loading }
        app.jellyfin.awaitRequests("GET", "/Persons")
        // Nothing to wait for when nothing changes: give the answer a moment to land
        withContext(Dispatchers.Default) { delay(SETTLE_MS) }

        assertEquals("Tom Hanks", viewModel.uiState.value.person?.name)
        assertNull(viewModel.uiState.value.libraryPersonId)
    }

    private companion object {
        const val SETTLE_MS = 200L
    }
}
