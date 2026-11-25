package app.vibeyfin.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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
    fun brokenTextReadsAsNothingSaved() {
        assertEquals(emptyList(), HomeLayout.parse("{not json"))
    }

    @Test
    fun moveSwapsWithTheNeighbourAndStopsAtTheEnds() {
        val rows: List<HomeRowSetting> = available.map { HomeRowSetting(it) }

        assertEquals(HomeLayout.MY_LIST, HomeLayout.move(rows, HomeLayout.MY_LIST, up = true)[1].id)
        assertEquals(rows, HomeLayout.move(rows, HomeLayout.CONTINUE, up = true))
        assertEquals(rows, HomeLayout.move(rows, HomeLayout.GENRES, up = false))
    }

    @Test
    fun aMoveStepsOverRowsThatAreNotListed() {
        val rows: List<HomeRowSetting> = available.map { HomeRowSetting(it) }
        val seerrRows: Set<String> = setOf(HomeLayout.REQUESTS) + HomeLayout.DISCOVER_ROWS

        val moved: List<String> = HomeLayout.move(rows, HomeLayout.GENRES, up = true, skip = seerrRows).map { it.id }

        assertEquals(listOf(HomeLayout.CONTINUE, HomeLayout.REQUESTS, HomeLayout.MY_LIST, "latest:movies", HomeLayout.GENRES, *HomeLayout.DISCOVER_ROWS.toTypedArray(), "latest:shows"), moved)
    }

    @Test
    fun aDraggedOrderMovesTheListedRowsAndLeavesTheOthersWhereTheyAre() {
        val rows: List<HomeRowSetting> = available.map { HomeRowSetting(it, hidden = it == HomeLayout.MY_LIST) }
        val listed: List<String> = listOf(HomeLayout.GENRES, HomeLayout.CONTINUE, HomeLayout.MY_LIST, "latest:movies", "latest:shows")

        val reordered: List<HomeRowSetting> = HomeLayout.reorder(rows, listed)

        assertEquals(
            listOf(HomeLayout.GENRES, HomeLayout.REQUESTS, HomeLayout.CONTINUE, HomeLayout.MY_LIST, "latest:movies", *HomeLayout.DISCOVER_ROWS.toTypedArray(), "latest:shows"),
            reordered.map { it.id },
        )
        assertEquals(true, reordered.single { it.id == HomeLayout.MY_LIST }.hidden)
    }

    @Test
    fun anOrderThatIsNotTheSameRowsChangesNothing() {
        val rows: List<HomeRowSetting> = available.map { HomeRowSetting(it) }

        assertEquals(rows, HomeLayout.reorder(rows, listOf(HomeLayout.GENRES, "latest:unknown")))
    }

    @Test
    fun aBlankNameGoesBackToTheDefault() {
        val rows: List<HomeRowSetting> = listOf(HomeRowSetting(HomeLayout.MY_LIST, name = "Mine"))

        assertNull(HomeLayout.rename(rows, HomeLayout.MY_LIST, "  ").single().name)
        assertEquals("Faves", HomeLayout.rename(rows, HomeLayout.MY_LIST, " Faves ").single().name)
    }
}
