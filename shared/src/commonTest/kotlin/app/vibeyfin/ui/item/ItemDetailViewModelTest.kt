package app.vibeyfin.ui.item

import app.vibeyfin.domain.ItemLayout
import app.vibeyfin.domain.ItemSection
import app.vibeyfin.domain.MoveDirection
import app.vibeyfin.domain.ProfileSettingDefinitions
import app.vibeyfin.domain.moved
import app.vibeyfin.domain.withShown
import app.vibeyfin.testing.FakeServer
import app.vibeyfin.testing.Reply
import app.vibeyfin.testing.TICKS_PER_MINUTE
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
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The parts of an item's page beyond the item: more like this, and for a show its seasons, episodes and what Play starts. */
@OptIn(ExperimentalCoroutinesApi::class)
class ItemDetailViewModelTest {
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

    private fun viewModel(id: String) = viewModels.track(ItemViewModel(id, app.library, app.connection, app.watch, app.watchChanges, app.downloadRepository, app.playback, app.seerrRepository, app.seerr, app.subtitles, app.profileSettings))

    // What the fake server has been told is watched: a write sticks, so the page read again afterwards shows it as a real server would.
    private val watchedOnServer = mutableSetOf<String>()

    private fun markWatchedOnServer(id: String, reply: Reply) = { _: app.vibeyfin.testing.RecordedRequest ->
        watchedOnServer += id
        reply
    }

    private fun episode(id: String, season: Int, number: Int, title: String = "Episode $number", positionMin: Int? = null, played: Boolean? = null) = itemJson(
        id, title, type = "Episode", seriesId = "show", seriesName = "Show", seasonNumber = season, episodeNumber = number,
        runtimeTicks = 40 * TICKS_PER_MINUTE, positionTicks = positionMin?.let { it * TICKS_PER_MINUTE }, played = played ?: (id in watchedOnServer).takeIf { it },
    )

    private val seasons = itemsJson(
        itemJson("sp", "Specials", type = "Season", isFolder = true, episodeNumber = 0, seriesId = "show"),
        itemJson("s1", "Season 1", type = "Season", isFolder = true, episodeNumber = 1, seriesId = "show"),
        itemJson("s2", "Season 2", type = "Season", isFolder = true, episodeNumber = 2, seriesId = "show"),
    )

    // A signed-in server with a show of three seasons (Specials, 1 and 2) and a movie; episodes come by season.
    private suspend fun server(nextUp: String = itemsJson(), similar: String = itemsJson(itemJson("like-1", "Alike"))): FakeServer {
        val server = app.signedIn()
        server.on("GET", "/Items") { request ->
            when (request.query["ids"]) {
                "show" -> Reply.json(itemsJson(itemJson("show", "Show", type = "Series", isFolder = true, year = 2022, childCount = 2, communityRating = 8.0, played = ("show" in watchedOnServer).takeIf { it })))
                else -> Reply.json(itemsJson(itemJson("m1", "Heat", year = 1995, runtimeTicks = 170 * TICKS_PER_MINUTE)))
            }
        }
        server.on("GET", "/Items/show/Similar", Reply.json(similar))
        server.on("GET", "/Items/m1/Similar", Reply.json(similar))
        server.on("GET", "/Shows/show/Seasons", Reply.json(seasons))
        server.on("GET", "/Shows/NextUp", Reply.json(nextUp))
        server.on("GET", "/Shows/show/Episodes") { request ->
            when (request.query["seasonId"]) {
                "s1" -> Reply.json(itemsJson(episode("e11", 1, 1), episode("e12", 1, 2)))
                "s2" -> Reply.json(itemsJson(episode("e21", 2, 1), episode("e22", 2, 2), episode("e23", 2, 3), episode("e24", 2, 4, positionMin = 10)))
                else -> Reply.json(itemsJson(episode("sp1", 0, 1, "Behind the scenes")))
            }
        }
        return server
    }

    private suspend fun ItemViewModel.shown() = uiState.first { !it.loading && it.similar?.loading == false && !it.seasons.loading && !it.seasons.episodes.loading }

    @Test
    fun thePageDrawsTheProfilesSectionsInItsOrderAndOnlyTheRatingsItChose() = runTest {
        val server = app.signedIn()
        server.on("GET", "/Items", Reply.json(itemsJson(itemJson("m1", "Heat", year = 1995, communityRating = 7.4, criticRating = 87.0, officialRating = "R"))))
        val sections = ItemLayout.parse("").moved(ItemSection.MoreLikeThis, MoveDirection.Up).withShown(ItemSection.Cast, shown = false)
        app.profileSettings.setItemSections(sections)
        app.profileSettings.set(ProfileSettingDefinitions.ShowCommunityRating, false)
        app.profileSettings.set(ProfileSettingDefinitions.ShowCriticRating, true)

        val state = viewModel("m1").uiState.first { it.item != null && ItemSection.Cast !in it.sections }

        assertEquals(
            listOf(ItemSection.Episodes, ItemSection.Extras, ItemSection.MoreLikeThis, ItemSection.Collections, ItemSection.TechnicalInfo),
            state.sections,
        )
        assertEquals(listOf("1995", "R", Strings.criticScore(87)), state.facts)
    }

    @Test
    fun aMovieHasMoreLikeThisAndNoSeasons() = runTest {
        server()

        val state = viewModel("m1").shown()

        assertEquals("More like this", state.similar?.title)
        assertEquals(listOf("Alike"), state.similar?.items?.map { it.title })
        assertTrue(state.seasons.seasons.isEmpty())
        assertEquals("Play", state.playLabel)
        assertEquals("m1", state.playTarget?.id)
    }

    @Test
    fun aMovieWithNothingLikeItHidesTheRow() = runTest {
        server(similar = itemsJson())

        val state = viewModel("m1").shown()

        assertFalse(state.similar!!.isVisible)
    }

    // Twenty titles like the movie, every odd one watched, answered up to the limit asked for as a real server does.
    private suspend fun halfWatchedSimilar() {
        val alike = List(20) { i -> itemJson("like-$i", "Alike $i", played = (i % 2 == 1).takeIf { it }) }
        server().on("GET", "/Items/m1/Similar") { request -> Reply.json(itemsJson(*alike.take(request.query["limit"]!!.toInt()).toTypedArray())) }
    }

    @Test
    fun moreLikeThisKeepsWatchedTitlesByDefault() = runTest {
        halfWatchedSimilar()

        val state = viewModel("m1").shown()

        assertEquals((0 until 12).map { "like-$it" }, state.similar?.items?.map { it.id })
    }

    @Test
    fun aProfileThatHidesWatchedTitlesStillFillsMoreLikeThisWithUnwatchedOnes() = runTest {
        halfWatchedSimilar()
        app.profileSettings.setShowWatchedInRows(false)

        val state = viewModel("m1").shown()

        assertEquals((0 until 20 step 2).map { "like-$it" }, state.similar?.items?.map { it.id })
    }

    @Test
    fun moreLikeThisWithOnlyWatchedTitlesIsHiddenWhenTheProfileHidesThem() = runTest {
        server(similar = itemsJson(itemJson("seen", "Seen", played = true)))
        app.profileSettings.setShowWatchedInRows(false)

        val state = viewModel("m1").shown()

        assertFalse(state.similar!!.isVisible)
    }

    @Test
    fun moreLikeThisFailingSaysWhyAndRetriesAlone() = runTest {
        val server = server()
        server.on("GET", "/Items/m1/Similar", Reply.status(HttpStatusCode.ServiceUnavailable))
        val viewModel = viewModel("m1")
        val failed = viewModel.shown()
        assertNotNull(failed.similar?.message)
        // The page itself is fine.
        assertEquals("Heat", failed.item?.title)

        server.on("GET", "/Items/m1/Similar", Reply.json(itemsJson(itemJson("x", "Back"))))
        viewModel.onRetrySimilar()
        val retried = viewModel.uiState.first { it.similar?.items?.isNotEmpty() == true }

        assertNull(retried.similar?.message)
    }

    @Test
    fun aShowNeverStartedOpensOnItsFirstRealSeasonAndPlaysItsFirstEpisode() = runTest {
        server()

        val state = viewModel("show").shown()

        // Specials are listed first but the page opens on Season 1.
        assertEquals(listOf("Specials", "Season 1", "Season 2"), state.seasons.seasons.map { it.title })
        assertEquals("s1", state.seasons.selectedId)
        assertEquals(listOf("e11", "e12"), state.seasons.episodes.items.map { it.id })
        assertEquals("e11", state.playTarget?.id)
        assertEquals("Play S1 E1", state.playLabel)
        assertFalse(state.canStartOver)
    }

    @Test
    fun aShowHalfWatchedOpensOnTheSeasonOfTheEpisodeItWillResume() = runTest {
        server(nextUp = itemsJson(episode("e24", 2, 4, positionMin = 10)))

        val state = viewModel("show").shown()

        assertEquals("s2", state.seasons.selectedId)
        assertEquals("e24", state.playTarget?.id)
        assertEquals("Resume S2 E4 from 10:00", state.playLabel)
        assertTrue(state.canStartOver)
        assertEquals(listOf("e21", "e22", "e23", "e24"), state.seasons.episodes.items.map { it.id })
    }

    @Test
    fun aShowWithTheNextEpisodeUnstartedSaysPlayItsNumber() = runTest {
        server(nextUp = itemsJson(episode("e23", 2, 3)))

        val state = viewModel("show").shown()

        assertEquals("Play S2 E3", state.playLabel)
        assertEquals("e23", state.playTarget?.id)
    }

    @Test
    fun aShowsFactsHaveItsSeasonsInsteadOfARuntime() = runTest {
        server()

        val state = viewModel("show").shown()

        assertEquals(listOf("2022", "2 seasons", "★ 8.0"), state.facts)
    }

    @Test
    fun aShowCanBeMarkedWatchedAsAWhole() = runTest {
        val server = server()
        server.on("POST", "/UserPlayedItems/show", markWatchedOnServer("show", Reply.json("""{"Played":true}""")))
        val inFlight = server.hold("POST", "/UserPlayedItems/show")
        val viewModel = viewModel("show")

        val state = viewModel.shown()
        viewModel.onTogglePlayed()

        assertTrue(state.canMark)
        assertEquals("Mark series as watched", state.markLabel)
        // Shown at once, before the server has answered.
        assertTrue(viewModel.uiState.value.watched)
        inFlight.open()
        assertEquals(1, app.jellyfin.requestsTo("POST", "/UserPlayedItems/show").size)
        // And it stays that way once the page is read again.
        assertTrue(viewModel.uiState.value.watched)
    }

    // A season written on the server marks its episodes, as Jellyfin does.
    private fun markSeasonOnServer(episodes: List<String>, reply: Reply) = { _: app.vibeyfin.testing.RecordedRequest ->
        watchedOnServer += episodes
        reply
    }

    @Test
    fun theSelectedSeasonCanBeMarkedWatchedInOneGo() = runTest {
        val server = server()
        server.on("POST", "/UserPlayedItems/s1", markSeasonOnServer(listOf("e11", "e12"), Reply.json("""{"Played":true}""")))
        val inFlight = server.hold("POST", "/UserPlayedItems/s1")
        val viewModel = viewModel("show")

        val state = viewModel.shown()
        viewModel.onToggleSeasonPlayed()

        assertEquals("Mark season as watched", state.seasonMarkLabel)
        // Shown at once, before the server has answered.
        assertTrue(viewModel.uiState.value.seasons.episodes.items.all { it.played })
        assertEquals("Mark season as unwatched", viewModel.uiState.value.seasonMarkLabel)
        inFlight.open()
        assertEquals(1, app.jellyfin.requestsTo("POST", "/UserPlayedItems/s1").size)
        assertTrue(viewModel.uiState.value.seasons.episodes.items.all { it.played })
        assertNull(viewModel.uiState.value.actionMessage)
    }

    @Test
    fun aSeasonMarkThatCantBeSavedIsTakenBackAndTryAgainRepeatsIt() = runTest {
        val server = server()
        server.on("POST", "/UserPlayedItems/s1", Reply.status(HttpStatusCode.ServiceUnavailable))
        val viewModel = viewModel("show")
        viewModel.shown()

        viewModel.onToggleSeasonPlayed()
        val failed = viewModel.uiState.first { it.actionMessage != null }

        assertTrue(failed.seasons.episodes.items.none { it.played })
        assertEquals("Couldn't mark this as watched. Check your connection and try again.", failed.actionMessage)

        val tried = app.jellyfin.requestsTo("POST", "/UserPlayedItems/s1").size
        server.on("POST", "/UserPlayedItems/s1", markSeasonOnServer(listOf("e11", "e12"), Reply.json("""{"Played":true}""")))
        viewModel.onRetryAction()
        val saved = viewModel.uiState.first { it.actionMessage == null && it.seasonWatched }

        assertEquals(tried + 1, app.jellyfin.requestsTo("POST", "/UserPlayedItems/s1").size)
        assertEquals(0, app.jellyfin.requestsTo("POST", "/UserPlayedItems/show").size)
        assertEquals("Mark season as unwatched", saved.seasonMarkLabel)
    }

    @Test
    fun aDismissedSeasonFailureIsNotWhatTryAgainRepeatsLater() = runTest {
        val server = server()
        server.on("POST", "/UserPlayedItems/s1", Reply.status(HttpStatusCode.ServiceUnavailable))
        server.on("POST", "/UserPlayedItems/e11", Reply.status(HttpStatusCode.ServiceUnavailable))
        val viewModel = viewModel("show")
        viewModel.shown()
        viewModel.onToggleSeasonPlayed()
        viewModel.uiState.first { it.actionMessage != null }
        viewModel.onDismissMessage()
        val seasonTries = app.jellyfin.requestsTo("POST", "/UserPlayedItems/s1").size

        viewModel.onToggleEpisodePlayed("e11")
        viewModel.uiState.first { it.actionMessage != null }
        viewModel.onRetryAction()

        assertEquals(seasonTries, app.jellyfin.requestsTo("POST", "/UserPlayedItems/s1").size)
    }

    @Test
    fun aWatchedSeasonCanBeMarkedUnwatched() = runTest {
        watchedOnServer += listOf("e11", "e12")
        val server = server()
        server.on("DELETE", "/UserPlayedItems/s1") { _ ->
            watchedOnServer -= setOf("e11", "e12")
            Reply.json("""{"Played":false}""")
        }
        val viewModel = viewModel("show")

        val state = viewModel.shown()
        viewModel.onToggleSeasonPlayed()

        assertEquals("Mark season as unwatched", state.seasonMarkLabel)
        assertEquals(1, app.jellyfin.requestsTo("DELETE", "/UserPlayedItems/s1").size)
        assertTrue(viewModel.uiState.value.seasons.episodes.items.none { it.played })
        assertEquals("Mark season as watched", viewModel.uiState.value.seasonMarkLabel)
    }

    @Test
    fun aPartlyWatchedSeasonOffersToMarkTheRestWatched() = runTest {
        watchedOnServer += "e11"
        server()

        val state = viewModel("show").shown()

        assertFalse(state.seasonWatched)
        assertEquals("Mark season as watched", state.seasonMarkLabel)
    }

    @Test
    fun aMarkedSeasonMovesPlayOn() = runTest {
        val server = server(nextUp = itemsJson(episode("e11", 1, 1)))
        server.on("POST", "/UserPlayedItems/s1") { _ ->
            watchedOnServer += listOf("e11", "e12")
            server.on("GET", "/Shows/NextUp", Reply.json(itemsJson(episode("e21", 2, 1))))
            Reply.json("""{"Played":true}""")
        }
        val viewModel = viewModel("show")
        assertEquals("e11", viewModel.shown().playTarget?.id)

        viewModel.onToggleSeasonPlayed()
        val moved = viewModel.uiState.first { it.playTarget?.id == "e21" }

        // The page stays on the season that was marked.
        assertEquals("s1", moved.seasons.selectedId)
        assertTrue(moved.seasons.episodes.items.all { it.played })
    }

    @Test
    fun theLastSeasonMarkedWatchedMarksTheShowAndPlayGoesBackToTheStart() = runTest {
        watchedOnServer += listOf("e11", "e12", "e21", "e22", "e23")
        val server = server(nextUp = itemsJson(episode("e24", 2, 4, positionMin = 10)))
        server.on("POST", "/UserPlayedItems/s2") { _ ->
            watchedOnServer += listOf("e24", "show")
            server.on("GET", "/Shows/NextUp", Reply.json(itemsJson()))
            Reply.json("""{"Played":true}""")
        }
        val viewModel = viewModel("show")
        assertEquals("e24", viewModel.shown().playTarget?.id)

        viewModel.onToggleSeasonPlayed()
        val finished = viewModel.uiState.first { it.watched && it.playTarget?.id != "e24" }

        assertEquals("e11", finished.playTarget?.id)
        assertEquals("s2", finished.seasons.selectedId)
    }

    @Test
    fun anotherSeasonSwapsTheListWhenItArrives() = runTest {
        val server = server()
        val viewModel = viewModel("show")
        viewModel.shown()

        viewModel.onSelectSeason("s2")
        val swapped = viewModel.uiState.first { it.seasons.selectedId == "s2" && !it.seasons.episodes.loading }

        assertEquals(listOf("e21", "e22", "e23", "e24"), swapped.seasons.episodes.items.map { it.id })
        // What Play starts is the show's own next episode, not whichever season was tapped.
        assertEquals("e11", swapped.playTarget?.id)
        assertTrue(server.address.isNotEmpty())
    }

    @Test
    fun tappingTheSelectedSeasonAgainAsksNothing() = runTest {
        server()
        val viewModel = viewModel("show")
        viewModel.shown()
        val asked = app.jellyfin.requestsTo("GET", "/Shows/show/Episodes").size

        viewModel.onSelectSeason("s1")

        assertEquals(asked, app.jellyfin.requestsTo("GET", "/Shows/show/Episodes").size)
    }

    @Test
    fun theLastSeasonTappedWins() = runTest {
        server()
        val viewModel = viewModel("show")
        viewModel.shown()

        viewModel.onSelectSeason("s2")
        viewModel.onSelectSeason("sp")
        val state = viewModel.uiState.first { it.seasons.selectedId == "sp" && !it.seasons.episodes.loading }

        assertEquals(listOf("sp1"), state.seasons.episodes.items.map { it.id })
    }

    @Test
    fun seasonsThatFailToLoadSayWhyAndRetry() = runTest {
        val server = server()
        server.on("GET", "/Shows/show/Seasons", Reply.status(HttpStatusCode.ServiceUnavailable))
        val viewModel = viewModel("show")
        val failed = viewModel.uiState.first { !it.loading && it.seasons.message != null }
        assertTrue(failed.seasons.seasons.isEmpty())
        // The hero and the cast are untouched.
        assertEquals("Show", failed.item?.title)

        server.on("GET", "/Shows/show/Seasons", Reply.json(seasons))
        viewModel.onRetrySeasons()
        val retried = viewModel.uiState.first { it.seasons.seasons.isNotEmpty() && !it.seasons.episodes.loading }

        assertNull(retried.seasons.message)
        assertEquals("s1", retried.seasons.selectedId)
    }

    @Test
    fun episodesThatFailToLoadSayWhyAndRetryWithoutLosingTheSeasons() = runTest {
        val server = server()
        server.on("GET", "/Shows/show/Episodes", Reply.status(HttpStatusCode.ServiceUnavailable))
        val viewModel = viewModel("show")
        val failed = viewModel.uiState.first { it.seasons.episodes.message != null }
        assertEquals(3, failed.seasons.seasons.size)

        server.on("GET", "/Shows/show/Episodes", Reply.json(itemsJson(episode("e11", 1, 1))))
        viewModel.onRetryEpisodes()
        val retried = viewModel.uiState.first { it.seasons.episodes.items.isNotEmpty() }

        assertNull(retried.seasons.episodes.message)
    }

    @Test
    fun anEpisodesWatchedMarkIsShownAtOnceAndTakenBackIfItCantBeSaved() = runTest {
        val server = server()
        val viewModel = viewModel("show")
        viewModel.shown()
        server.on("POST", "/UserPlayedItems/e11", Reply.status(HttpStatusCode.ServiceUnavailable))

        viewModel.onToggleEpisodePlayed("e11")
        val after = viewModel.uiState.first { it.actionMessage != null }

        assertFalse(after.seasons.episodes.items.first { it.id == "e11" }.played)
    }

    @Test
    fun anEpisodeMarkedWatchedStaysMarked() = runTest {
        val server = server()
        server.on("POST", "/UserPlayedItems/e11", markWatchedOnServer("e11", Reply.noContent()))
        val inFlight = server.hold("POST", "/UserPlayedItems/e11")
        val viewModel = viewModel("show")
        viewModel.shown()

        viewModel.onToggleEpisodePlayed("e11")
        // Shown at once, before the server has answered.
        assertTrue(viewModel.uiState.value.seasons.episodes.items.first { it.id == "e11" }.played)
        inFlight.open()

        assertTrue(viewModel.uiState.value.seasons.episodes.items.first { it.id == "e11" }.played)
        assertNull(viewModel.uiState.value.actionMessage)
    }

    @Test
    fun aShowWithNoSeasonsSaysNothingIsThereAndStillHasAPage() = runTest {
        val server = server()
        server.on("GET", "/Shows/show/Seasons", Reply.json(itemsJson()))

        val state = viewModel("show").shown()

        assertTrue(state.seasons.seasons.isEmpty())
        assertNull(state.seasons.message)
        assertNull(state.playTarget)
        assertFalse(state.canPlay)
        // Nothing is coming, so no grey button waits for one.
        assertFalse(state.playLoading)
    }

    // My List, the trailer, and the season buttons' names.

    private suspend fun movieServer(item: String): FakeServer {
        val server = app.signedIn()
        server.on("GET", "/Items", Reply.json(itemsJson(item)))
        server.on("GET", "/Items/m1/Similar", Reply.json(itemsJson()))
        server.on("GET", "/Items/m1/Collections", Reply.json(itemsJson()))
        server.on("GET", "/Items/m1/SpecialFeatures", Reply.json("[]"))
        return server
    }

    // The request leaves on the engine's own thread, so give it a moment to arrive.
    private suspend fun awaitRequests(method: String, path: String) {
        kotlinx.coroutines.withContext(Dispatchers.Default) {
            kotlinx.coroutines.withTimeout(5_000) {
                while (app.jellyfin.requestsTo(method, path).isEmpty()) kotlinx.coroutines.delay(10)
            }
        }
    }

    @Test
    fun myListIsShownAtOnceAndKeptWhenTheServerSavesIt() = runTest {
        val server = movieServer(itemJson("m1", "Heat", favorite = false))
        // Saving it changes what the server answers next, as the real one does (a save also makes the page read the item again).
        server.on("POST", "/UserFavoriteItems/m1") {
            server.on("GET", "/Items", Reply.json(itemsJson(itemJson("m1", "Heat", favorite = true))))
            Reply.json("""{"IsFavorite":true}""")
        }
        val viewModel = viewModel("m1")
        assertFalse(viewModel.uiState.first { !it.loading }.isFavorite)

        viewModel.onToggleFavorite()

        assertTrue(viewModel.uiState.first { it.isFavorite }.isFavorite)
        awaitRequests("POST", "/UserFavoriteItems/m1")
        assertEquals("u1", app.jellyfin.requestsTo("POST", "/UserFavoriteItems/m1").single().query["userId"])
    }

    @Test
    fun takingItOffMyListUsesDelete() = runTest {
        val server = movieServer(itemJson("m1", "Heat", favorite = true))
        server.on("DELETE", "/UserFavoriteItems/m1") {
            server.on("GET", "/Items", Reply.json(itemsJson(itemJson("m1", "Heat", favorite = false))))
            Reply.json("""{"IsFavorite":false}""")
        }
        val viewModel = viewModel("m1")
        assertTrue(viewModel.uiState.first { !it.loading }.isFavorite)

        viewModel.onToggleFavorite()

        assertFalse(viewModel.uiState.first { !it.isFavorite }.isFavorite)
        awaitRequests("DELETE", "/UserFavoriteItems/m1")
        assertEquals(1, app.jellyfin.requestsTo("DELETE", "/UserFavoriteItems/m1").size)
    }

    @Test
    fun myListThatCantBeSavedIsTakenBackWithAMessageAndRetriesTheSameChange() = runTest {
        val server = movieServer(itemJson("m1", "Heat", favorite = false))
        server.on("POST", "/UserFavoriteItems/m1", Reply.status(HttpStatusCode.ServiceUnavailable))
        val viewModel = viewModel("m1")
        viewModel.uiState.first { !it.loading }

        viewModel.onToggleFavorite()
        val failed = viewModel.uiState.first { it.actionMessage != null }

        assertFalse(failed.isFavorite)
        assertEquals("Couldn't add this to My List. Check your connection and try again.", failed.actionMessage)

        server.on("POST", "/UserFavoriteItems/m1") {
            server.on("GET", "/Items", Reply.json(itemsJson(itemJson("m1", "Heat", favorite = true))))
            Reply.json("""{"IsFavorite":true}""")
        }
        viewModel.onRetryAction()
        assertTrue(viewModel.uiState.first { it.isFavorite }.isFavorite)
        assertNull(viewModel.uiState.first { it.actionMessage == null }.actionMessage)
    }

    @Test
    fun aTrailerOnTheWebIsOfferedAndOneWithoutAnAddressIsNot() = runTest {
        movieServer(itemJson("m1", "Heat", remoteTrailers = listOf("https://www.youtube.com/watch?v=abc")))

        val state = viewModel("m1").uiState.first { !it.loading }

        assertEquals(Trailer.Remote("https://www.youtube.com/watch?v=abc"), state.trailer)
    }

    @Test
    fun aPageWithNoTrailerHasNoTrailerButton() = runTest {
        movieServer(itemJson("m1", "Heat"))

        assertNull(viewModel("m1").uiState.first { !it.loading }.trailer)
    }

    @Test
    fun aTrailerTheServerHoldsPlaysInTheAppAndWinsOverOneOnTheWeb() = runTest {
        val server = movieServer(itemJson("m1", "Heat", localTrailerCount = 1, remoteTrailers = listOf("https://www.youtube.com/watch?v=abc")))
        server.on("GET", "/Items/m1/LocalTrailers", Reply.json("[${itemJson("trailer-1", "Heat trailer", type = "Trailer")}]"))

        val state = viewModel("m1").uiState.first { it.trailer is Trailer.Local }

        assertEquals(Trailer.Local("trailer-1"), state.trailer)
        assertEquals("u1", app.jellyfin.requestsTo("GET", "/Items/m1/LocalTrailers").single().query["userId"])
    }

    @Test
    fun aTrailerThatCantBeFetchedLeavesTheWebOneInPlace() = runTest {
        val server = movieServer(itemJson("m1", "Heat", localTrailerCount = 1, remoteTrailers = listOf("https://www.youtube.com/watch?v=abc")))
        server.on("GET", "/Items/m1/LocalTrailers", Reply.status(HttpStatusCode.ServiceUnavailable))

        val state = viewModel("m1").uiState.first { !it.loading }
        app.jellyfin.awaitRequests("GET", "/Items/m1/LocalTrailers")

        assertEquals(Trailer.Remote("https://www.youtube.com/watch?v=abc"), viewModel("m1").uiState.first { !it.loading }.trailer ?: state.trailer)
    }

    @Test
    fun everySeasonButtonSaysSeasonWhateverTheServerCallsIt() = runTest {
        val server = server()
        server.on(
            "GET",
            "/Shows/show/Seasons",
            Reply.json(
                itemsJson(
                    itemJson("sp", "Special Features", type = "Season", isFolder = true, episodeNumber = 0, seriesId = "show"),
                    itemJson("s1", "Series 1", type = "Season", isFolder = true, episodeNumber = 1, seriesId = "show"),
                    itemJson("s2", "Season 2", type = "Season", isFolder = true, episodeNumber = 2, seriesId = "show"),
                ),
            ),
        )

        val state = viewModel("show").shown()

        assertEquals(listOf("Specials", "Season 1", "Season 2"), state.seasons.seasons.map { it.seasonLabel })
    }

    @Test
    fun extrasAreAskedForAndShownAsARowOrHiddenWhenThereAreNone() = runTest {
        val server = movieServer(itemJson("m1", "Heat"))
        server.on("GET", "/Items/m1/SpecialFeatures", Reply.json("[" + itemJson("x1", "Making of", type = "Video") + "]"))

        val state = viewModel("m1").uiState.first { it.extras?.loading == false }

        assertEquals(listOf("x1"), state.extras?.items?.map { it.id })
        assertTrue(state.extras?.isVisible == true)
    }

    @Test
    fun noExtrasLeavesNoRow() = runTest {
        movieServer(itemJson("m1", "Heat"))

        val state = viewModel("m1").uiState.first { it.extras?.loading == false }

        assertFalse(state.extras?.isVisible == true)
    }

    @Test
    fun aShowsPlayButtonIsKeptASpaceUntilItsEpisodeIsKnownAndThenGivesWayToPlay() = runTest {
        server()
        val viewModel = viewModel("show")

        val states = mutableListOf<ItemUiState>()
        val shown = viewModel.uiState.first { it.item != null && !it.loading }.also { states += it }
        val settled = viewModel.uiState.first { it.canPlay }

        // Whatever the moment it was read, it never shows neither a button nor the place for one.
        assertTrue(shown.canPlay || shown.playLoading)
        assertFalse(settled.playLoading)
        assertEquals("e11", settled.playTarget?.id)
    }
}
