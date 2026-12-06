package app.vibeyfin.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HomeLayoutTest {
    private val available: List<String> = listOf(
        HomeLayout.CONTINUE,
        HomeLayout.REQUESTS,
        HomeLayout.MY_LIST,
        "latest:movies",
        "latest:shows",
        *HomeLayout.DISCOVER_ROWS.toTypedArray(),
        HomeLayout.GENRES,
    )

    @Test
    fun nothingSavedIsTodaysOrderAllShown() {
        val rows: List<HomeRowSetting> = HomeLayout.arrange(HomeLayout.parse(""), available)

        assertEquals(available, rows.map { it.id })
        assertEquals(List(available.size) { false }, rows.map { it.hidden })
    }

    @Test
    fun aSavedOrderComesBackWithItsHiddenRowsAndNames() {
        val saved: List<HomeRowSetting> = available.reversed().map { HomeRowSetting(it, hidden = it == HomeLayout.GENRES, name = "Mine".takeIf { _ -> it == HomeLayout.MY_LIST }) }

        val rows: List<HomeRowSetting> = HomeLayout.arrange(HomeLayout.parse(HomeLayout.serialize(saved)), available)

        assertEquals(available.reversed(), rows.map { it.id })
        assertEquals(true, rows.first().hidden)
        assertEquals("Mine", rows.single { it.id == HomeLayout.MY_LIST }.name)
    }

    @Test
    fun aNewLibrarySitsAfterTheRowThatComesBeforeItByDefault() {
        val saved: List<HomeRowSetting> = listOf(HomeLayout.GENRES, HomeLayout.CONTINUE, "latest:movies", HomeLayout.MY_LIST, HomeLayout.REQUESTS, "discover")
            .map { HomeRowSetting(it) }

        val rows: List<String> = HomeLayout.arrange(saved, available).map { it.id }

        assertEquals(listOf(HomeLayout.GENRES, HomeLayout.CONTINUE, "latest:movies", "latest:shows", HomeLayout.MY_LIST, HomeLayout.REQUESTS, *HomeLayout.DISCOVER_ROWS.toTypedArray()), rows)
    }

    @Test
    fun aRowNoLongerThereIsDropped() {
        val saved: List<HomeRowSetting> = (available + "latest:gone").map { HomeRowSetting(it) }

        assertEquals(available, HomeLayout.arrange(saved, available).map { it.id })
    }

    @Test
    fun anOldDiscoverRowBecomesSeerrsRowsInItsPlaceAndKeepsBeingHidden() {
        val saved: List<HomeRowSetting> = listOf(HomeRowSetting(HomeLayout.GENRES), HomeRowSetting("discover", hidden = true), HomeRowSetting(HomeLayout.CONTINUE))

        val rows: List<HomeRowSetting> = HomeLayout.arrange(saved, available)

        assertEquals(listOf(HomeLayout.GENRES) + HomeLayout.DISCOVER_ROWS + HomeLayout.CONTINUE, rows.map { it.id }.take(6))
        assertEquals(List(HomeLayout.DISCOVER_ROWS.size) { true }, rows.filter { it.id in HomeLayout.DISCOVER_ROWS }.map { it.hidden })
    }

    @Test
    fun aRowsLookIsSavedWithItAndTodaysLookIsNotWrittenOut() {
        val look = RowLook(artwork = RowArtwork.Thumb, size = CardSize.Large, count = 50, grid = GridDensity.Compact, titles = false, rating = true)
        val rows: List<HomeRowSetting> = HomeLayout.setLook(available.map { HomeRowSetting(it) }, HomeLayout.MY_LIST, look)

        val saved: String = HomeLayout.serialize(rows)

        assertEquals(look, HomeLayout.parse(saved).single { it.id == HomeLayout.MY_LIST }.look)
        assertEquals(RowLook(), HomeLayout.parse(saved).single { it.id == HomeLayout.CONTINUE }.look)
        assertEquals(1, Regex("look").findAll(saved).count())
    }

    @Test
    fun eachRowOffersWhatItCanShow() {
        assertEquals(RowLookOffer.SizeAndCount, rowLookOffer(HomeLayout.CONTINUE))
        assertEquals(RowLookOffer.SizeOnly, rowLookOffer(HomeLayout.TRENDING))
        assertEquals(RowLookOffer.SizeOnly, rowLookOffer(HomeLayout.REQUESTS))
        assertEquals(RowLookOffer.Everything, rowLookOffer("latest:movies"))
        assertEquals(RowLookOffer.Everything, rowLookOffer(HomeLayout.GENRES))
    }

    @Test
    fun everyRowHiddenCountsSeerrsRowsOnlyWithSeerr() {
        val hiddenButSeerr: List<HomeRowSetting> = available.map { HomeRowSetting(it, hidden = it !in HomeLayout.SEERR_ROWS) }

        assertTrue(allRowsHidden(hiddenButSeerr, seerr = false))
        assertFalse(allRowsHidden(hiddenButSeerr, seerr = true))
        assertTrue(allRowsHidden(available.map { HomeRowSetting(it, hidden = true) }, seerr = true))
        assertFalse(allRowsHidden(available.map { HomeRowSetting(it, hidden = it != HomeLayout.GENRES) }, seerr = false))
        assertFalse(allRowsHidden(emptyList(), seerr = false))
    }

    @Test
    fun brokenTextReadsAsNothingSaved() {
        assertEquals(emptyList(), HomeLayout.parse("{not json"))
    }

    @Test
    fun moveSwapsWithTheNeighbourAndStopsAtTheEnds() {
        val rows: List<HomeRowSetting> = available.map { HomeRowSetting(it) }

        assertEquals(HomeLayout.MY_LIST, rows.moved(HomeLayout.MY_LIST, MoveDirection.Up)[1].id)
        assertEquals(rows, rows.moved(HomeLayout.CONTINUE, MoveDirection.Up))
        assertEquals(rows, rows.moved(HomeLayout.GENRES, MoveDirection.Down))
    }

    @Test
    fun aMoveStepsOverRowsThatAreNotListed() {
        val rows: List<HomeRowSetting> = available.map { HomeRowSetting(it) }
        val seerrRows: Set<String> = setOf(HomeLayout.REQUESTS) + HomeLayout.DISCOVER_ROWS

        val moved: List<String> = rows.moved(HomeLayout.GENRES, MoveDirection.Up, skip = seerrRows).map { it.id }

        assertEquals(listOf(HomeLayout.CONTINUE, HomeLayout.REQUESTS, HomeLayout.MY_LIST, "latest:movies", HomeLayout.GENRES, *HomeLayout.DISCOVER_ROWS.toTypedArray(), "latest:shows"), moved)
    }

    @Test
    fun aDraggedOrderMovesTheListedRowsAndLeavesTheOthersWhereTheyAre() {
        val rows: List<HomeRowSetting> = available.map { HomeRowSetting(it, hidden = it == HomeLayout.MY_LIST) }
        val listed: List<String> = listOf(HomeLayout.GENRES, HomeLayout.CONTINUE, HomeLayout.MY_LIST, "latest:movies", "latest:shows")

        val reordered: List<HomeRowSetting> = rows.reordered(listed)

        assertEquals(
            listOf(HomeLayout.GENRES, HomeLayout.REQUESTS, HomeLayout.CONTINUE, HomeLayout.MY_LIST, "latest:movies", *HomeLayout.DISCOVER_ROWS.toTypedArray(), "latest:shows"),
            reordered.map { it.id },
        )
        assertEquals(true, reordered.single { it.id == HomeLayout.MY_LIST }.hidden)
    }

    @Test
    fun anOrderThatIsNotTheSameRowsChangesNothing() {
        val rows: List<HomeRowSetting> = available.map { HomeRowSetting(it) }

        assertEquals(rows, rows.reordered(listOf(HomeLayout.GENRES, "latest:unknown")))
    }

    @Test
    fun aBlankNameGoesBackToTheDefault() {
        val rows: List<HomeRowSetting> = listOf(HomeRowSetting(HomeLayout.MY_LIST, name = "Mine"))

        assertNull(HomeLayout.rename(rows, HomeLayout.MY_LIST, "  ").single().name)
        assertEquals("Faves", HomeLayout.rename(rows, HomeLayout.MY_LIST, " Faves ").single().name)
    }

    @Test
    fun `rows an edit leaves out stay after the row they were saved after`() {
        val saved = listOf("a", "gone", "also-gone", "b").map { HomeRowSetting(it) }
        val edited = listOf("b", "a").map { HomeRowSetting(it) }

        assertEquals(listOf("b", "a", "gone", "also-gone"), HomeLayout.keepingUnlisted(saved, edited).map { it.id })
    }

    @Test
    fun `a row left out that was saved first stays first`() {
        val saved = listOf("gone", "a").map { HomeRowSetting(it) }

        assertEquals(listOf("gone", "a"), HomeLayout.keepingUnlisted(saved, listOf(HomeRowSetting("a"))).map { it.id })
    }

    @Test
    fun `a name this build doesn't know costs only what carries it`() {
        val saved = "[{\"id\":\"continue\",\"hidden\":true},{\"id\":\"mylist\",\"name\":\"Mine\",\"look\":{\"size\":\"Huge\",\"count\":7}},{\"look\":3}]"

        val rows = HomeLayout.parse(saved)

        assertEquals(listOf(HomeRowSetting("continue", hidden = true), HomeRowSetting("mylist", name = "Mine")), rows)
    }
}
