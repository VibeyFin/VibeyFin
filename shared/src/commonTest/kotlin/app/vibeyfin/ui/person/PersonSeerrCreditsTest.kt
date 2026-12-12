package app.vibeyfin.ui.person

import app.vibeyfin.domain.ProfileSettingDefinitions
import app.vibeyfin.domain.SeerrConnectResult
import app.vibeyfin.domain.SeerrState
import app.vibeyfin.testing.FakeSeerr
import app.vibeyfin.testing.FakeServer
import app.vibeyfin.testing.Reply
import app.vibeyfin.testing.TestApp
import app.vibeyfin.testing.ViewModelTracker
import app.vibeyfin.testing.itemJson
import app.vibeyfin.testing.itemsJson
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
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** A library person's page with what Seerr knows they were in, under what the library has (issue #99). */
@OptIn(ExperimentalCoroutinesApi::class)
class PersonSeerrCreditsTest {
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

    private val credits = """{"cast":[
        {"id":1,"mediaType":"movie","title":"Owned Movie","voteCount":900,"mediaInfo":{"status":5,"jellyfinMediaId":"m1"}},
        {"id":2,"mediaType":"movie","title":"Missing Movie","voteCount":500},
        {"id":3,"mediaType":"movie","title":"Asked For Movie","voteCount":100,"mediaInfo":{"status":2}},
        {"id":4,"mediaType":"tv","name":"Missing Show","voteCount":300}
        ],"crew":[]}"""

    private fun person(tmdbId: Int?) = itemJson("p1", "Tom Hanks", type = "Person").let { json ->
        if (tmdbId == null) json else json.replaceFirst("{", """{"ProviderIds":{"Tmdb":"$tmdbId"},""")
    }

    private suspend fun library(tmdbId: Int? = 31): FakeServer = app.signedIn().also {
        it.on("GET", "/Items") { request ->
            if (request.query["personIds"] != null) Reply.json(itemsJson(itemJson("m1", "Owned Movie"))) else Reply.json(itemsJson(person(tmdbId)))
        }
    }

    private suspend fun seerr(jellyfin: FakeServer, answer: () -> Reply = { Reply.json(credits) }): FakeSeerr {
        val seerr = FakeSeerr(app.jellyfin.server("http://seerr:5055"), jellyfin)
        seerr.onSignedIn("GET", "/api/v1/person/31/combined_credits") { answer() }
        withContext(Dispatchers.Default) { withTimeout(5.seconds) { app.seerr.state.first { it == SeerrState.NotSet } } }
        assertEquals(SeerrConnectResult.Connected, app.seerr.connect("http://seerr:5055"))
        return seerr
    }

    private fun viewModel() = viewModels.track(PersonViewModel("p1", app.library, app.connection, app.seerr, app.seerrRepository, app.profileSettings))

    private suspend fun PersonViewModel.await(predicate: (PersonUiState) -> Boolean) = withContext(Dispatchers.Default) {
        withTimeout(5.seconds) { uiState.first(predicate) }
    }

    @Test
    fun underWhatTheLibraryHasComesWhatSeerrKnowsTheyWereInThatTheLibraryDoesnt() = runTest {
        seerr(library())

        val state = viewModel().await { it.seerrCredits?.loading == false && !it.appearancesLoading }

        // One row, movies and shows together, most popular first
        val seerr = state.seerrCredits!!.rows.single()
        assertEquals(Strings.seerrNotInLibrary, seerr.title)
        assertEquals(listOf("Missing Movie", "Missing Show", "Asked For Movie"), seerr.titles.map { it.title })
        assertEquals(listOf("m1"), state.movies.items.map { it.id })
    }

    @Test
    fun aSlowSeerrNeverHoldsUpWhatTheLibraryHas() = runTest {
        val seerr = seerr(library())
        val slow = seerr.server.hold("GET", "/api/v1/person/31/combined_credits")
        val viewModel = viewModel()

        val waiting = viewModel.await { !it.loading && !it.appearancesLoading }

        assertEquals("Tom Hanks", waiting.person?.name)
        assertEquals(listOf("m1"), waiting.movies.items.map { it.id })
        assertTrue(waiting.seerrCredits?.loading == true)

        slow.open()
        val shown = viewModel.await { it.seerrCredits?.loading == false }
        assertEquals(3, shown.seerrCredits?.rows?.single()?.titles?.size)
    }

    @Test
    fun aPersonWithoutATmdbIdHasNoSeerrSection() = runTest {
        seerr(library(tmdbId = null))

        val state = viewModel().await { !it.loading && !it.appearancesLoading }

        assertNull(state.seerrCredits)
        assertTrue(app.jellyfin.requests.none { it.path.startsWith("/api/v1/person") })
    }

    @Test
    fun withSeerrOffForPersonPagesThereIsNoSeerrSection() = runTest {
        seerr(library())
        app.profileSettings.set(ProfileSettingDefinitions.SeerrOnPersonPages, false)

        val state = viewModel().await { !it.loading && !it.appearancesLoading }

        assertNull(state.seerrCredits)
        assertTrue(app.jellyfin.requests.none { it.path.startsWith("/api/v1/person") })
    }

    @Test
    fun withoutSeerrThePageIsTheLibrarysAlone() = runTest {
        library()

        val state = viewModel().await { !it.loading && !it.appearancesLoading }

        assertEquals("Tom Hanks", state.person?.name)
        assertNull(state.seerrCredits)
    }

    @Test
    fun aSeerrThatFailsSaysSoInItsSectionAndTryAgainAsksOnlyIt() = runTest {
        var up = false
        seerr(library()) { if (up) Reply.json(credits) else Reply.status(HttpStatusCode.InternalServerError) }
        val viewModel = viewModel()

        val failed = viewModel.await { it.seerrCredits?.message != null }
        assertEquals("Tom Hanks", failed.person?.name)

        up = true
        viewModel.onSeerrRetry()

        val shown = viewModel.await { it.seerrCredits?.rows?.singleOrNull()?.titles?.isNotEmpty() == true }
        assertNull(shown.seerrCredits?.message)
        assertEquals(1, app.jellyfin.requestsTo("GET", "/Items").count { it.query["personIds"] == null })
    }
}
