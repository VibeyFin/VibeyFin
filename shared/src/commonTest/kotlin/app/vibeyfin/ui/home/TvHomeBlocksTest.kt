package app.vibeyfin.ui.home

import app.vibeyfin.domain.HomeFilter
import app.vibeyfin.domain.model.ItemKind
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.seerr.SeerrListKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TvHomeBlocksTest {
    private fun genre(id: String): HomeBlock.Row = HomeBlock.Row(MediaRow(id = "genre:$id", title = id, loading = false, seeAll = SeeAll.Genre(HomeFilter.Genre(id, id))))

    private fun latest(id: String): HomeBlock.Row = HomeBlock.Row(MediaRow(id = id, title = id, loading = false, seeAll = null))

    private fun keys(blocks: List<HomeBlock>): List<String> = blocks.map { it.key }

    @Test
    fun keepsContinueWatchingMyListAndRecentlyAddedInLayoutOrder() {
        val layout: List<HomeBlock> = listOf(HomeBlock.ContinueWatching("Continue"), latest("my-list"), latest("latest:movies"), genre("Drama"))

        assertEquals(keys(layout), keys(tvHomeBlocks(layout)))
    }

    @Test
    fun keepsOnlyTheFirstSixGenreRows() {
        val layout: List<HomeBlock> = listOf(HomeBlock.ContinueWatching("Continue")) + (1..9).map { genre("g$it") }

        val blocks: List<HomeBlock> = tvHomeBlocks(layout)

        assertEquals(listOf("continue") + (1..6).map { "genre:g$it" }, keys(blocks))
        assertEquals(6, TV_GENRE_ROW_LIMIT)
    }

    @Test
    fun theGenreCapDoesNotCountRowsThatAreNotGenres() {
        val layout: List<HomeBlock> = listOf(latest("my-list"), latest("latest:a"), latest("latest:b")) + (1..7).map { genre("g$it") }

        assertEquals(3 + 6, tvHomeBlocks(layout).size)
    }

    @Test
    fun aLayoutWithThreeGenreRowsKeepsAllThree() {
        val layout: List<HomeBlock> = (1..3).map { genre("g$it") }

        assertEquals(keys(layout), keys(tvHomeBlocks(layout)))
    }

    @Test
    fun dropsWhatTheTvDoesNotDraw() {
        val layout: List<HomeBlock> = listOf(HomeBlock.Requests(), HomeBlock.Discover(SeerrListKind.Trending), latest("my-list"))

        assertEquals(listOf("my-list"), keys(tvHomeBlocks(layout)))
    }

    @Test
    fun anEmptyLayoutStaysEmpty() {
        assertTrue(tvHomeBlocks(emptyList()).isEmpty())
    }

    @Test
    fun theLoadingPlaceholderSurvivesSoTheScreenCanDrawIt() {
        assertEquals(listOf("placeholder"), keys(tvHomeBlocks(listOf(HomeBlock.Placeholder, HomeBlock.Requests()))))
    }

    @Test
    fun aSmallerLimitCutsEarlier() {
        val layout: List<HomeBlock> = (1..5).map { genre("g$it") }

        assertEquals(2, tvHomeBlocks(layout, genreRowLimit = 2).size)
    }

    private fun movie(id: String = "m"): MediaItem = MediaItem(
        id = id, title = "Film", kind = ItemKind.Movie, isFolder = false, year = 2024, runtimeMinutes = 95, genres = emptyList(), overview = "About.",
        rating = null, ageRating = null, seriesName = null, seasonNumber = null, episodeNumber = null, posterAspectRatio = 2f / 3f, posterUrl = null, backdropUrl = null,
    )

    private fun card(id: String = "c"): ContinueCard = ContinueCard(
        id = id,
        title = "Film",
        subtitle = null,
        imageUrl = null,
        imageBlurHash = null,
        progress = null,
        accessibilityLabel = "",
        media = movie(id),
    )

    private fun state(layout: List<HomeBlock> = emptyList(), continueRow: ContinueRow = ContinueRow(), user: String? = "Alex", loadingLibraries: Boolean = false): HomeUiState = HomeUiState(userName = user, layout = layout, continueRow = continueRow, loadingLibraries = loadingLibraries)

    private fun loadedRow(id: String): HomeBlock.Row = HomeBlock.Row(MediaRow(id = id, title = id, items = listOf(movie(id)), loading = false))

    @Test
    fun beforeTheFirstStateTheScreenIsLoadingNotEmpty() {
        assertEquals(TvHomePhase.Loading, tvHomePhase(HomeUiState()))
    }

    @Test
    fun whileTheLibrariesAreListedTheScreenIsLoading() {
        assertEquals(TvHomePhase.Loading, tvHomePhase(state(layout = listOf(HomeBlock.Placeholder), loadingLibraries = true)))
        assertEquals(TvHomePhase.Loading, tvHomePhase(state(continueRow = ContinueRow(loading = true))))
        assertEquals(TvHomePhase.Loading, tvHomePhase(state(layout = listOf(HomeBlock.Row(MediaRow(id = "r", title = "r"))))))
    }

    @Test
    fun anyCardMakesItContent() {
        assertEquals(TvHomePhase.Content, tvHomePhase(state(continueRow = ContinueRow(cards = listOf(card())))))
        assertEquals(TvHomePhase.Content, tvHomePhase(state(layout = listOf(loadedRow("r")), continueRow = ContinueRow(loading = true))))
    }

    @Test
    fun noCardsAndNothingPendingIsEmpty() {
        assertEquals(TvHomePhase.Empty, tvHomePhase(state()))
        assertEquals(TvHomePhase.Empty, tvHomePhase(state(layout = listOf(HomeBlock.Requests()))))
    }

    @Test
    fun everyBlockFailedIsUnreachable() {
        val failed: HomeBlock.Row = HomeBlock.Row(MediaRow(id = "r", title = "r", loading = false, message = "Can't reach"))

        assertEquals(TvHomePhase.Unreachable, tvHomePhase(state(layout = listOf(failed), continueRow = ContinueRow(message = "Can't reach"))))
    }

    @Test
    fun oneFailedRowAmongLoadedOnesStaysContent() {
        val failed: HomeBlock.Row = HomeBlock.Row(MediaRow(id = "r", title = "r", loading = false, message = "x"))

        assertEquals(TvHomePhase.Content, tvHomePhase(state(layout = listOf(loadedRow("a"), failed))))
    }

    @Test
    fun theHeadlineOfAMovieHasItsFacts() {
        val headline: FocusedHeadline = movie().focusedHeadline()

        assertEquals("Film", headline.title)
        assertEquals(listOf("2024", "1 h 35 min").joinToString(Strings.META_SEPARATOR), headline.meta)
        assertEquals("About.", headline.overview)
    }

    @Test
    fun theHeadlineOfAnEpisodeNamesTheShow() {
        val episode: MediaItem = movie().copy(kind = ItemKind.Episode, title = "The Ledger", seriesName = "Paper Harbour", seasonNumber = 2, episodeNumber = 4, year = null, runtimeMinutes = 52)

        val headline: FocusedHeadline = episode.focusedHeadline()

        assertEquals("Paper Harbour", headline.title)
        assertEquals(listOf("S2 E4", "The Ledger", "52 min").joinToString(Strings.META_SEPARATOR), headline.meta)
    }

    @Test
    fun anItemWithNoFactsHasNoMetaAndABlankSynopsisIsLeftOut() {
        val headline: FocusedHeadline = movie().copy(year = null, runtimeMinutes = null, overview = " ").focusedHeadline()

        assertNull(headline.meta)
        assertNull(headline.overview)
    }

    @Test
    fun anEpisodeCardCaptionIsOneLineWithItsTag() {
        val episode: MediaItem = movie().copy(kind = ItemKind.Episode, seasonNumber = 2, episodeNumber = 4)

        assertEquals("Paper Harbour S2 E4", card().copy(title = "Paper Harbour", media = episode).tvCaption())
        assertEquals("Film", card().tvCaption())
    }
}
