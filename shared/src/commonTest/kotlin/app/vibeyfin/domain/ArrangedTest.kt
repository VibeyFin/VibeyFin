package app.vibeyfin.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class ArrangedTest {
    private data class Entry(override val key: String, override val hidden: Boolean = false) : Arranged<String, Entry> {
        override fun withHidden(hidden: Boolean): Entry = copy(hidden = hidden)
    }

    private val entries: List<Entry> = listOf("a", "b", "c", "d").map { Entry(it) }

    private fun List<Entry>.keys(): List<String> = map { it.key }

    @Test
    fun aMoveSwapsWithTheNearestListedNeighbourAndStopsAtTheEnds() {
        assertEquals(listOf("b", "a", "c", "d"), entries.moved("b", MoveDirection.Up).keys())
        assertEquals(listOf("a", "d", "c", "b"), entries.moved("b", MoveDirection.Down, skip = setOf("c")).keys())
        assertEquals(entries, entries.moved("a", MoveDirection.Up))
        assertEquals(entries, entries.moved("d", MoveDirection.Down))
        assertEquals(entries, entries.moved("x", MoveDirection.Up))
    }

    @Test
    fun aReorderPutsTheListedEntriesInOrderInThePlacesTheyHeld() {
        assertEquals(listOf("d", "c", "b", "a"), entries.reordered(listOf("d", "c", "b", "a")).keys())
        assertEquals(listOf("c", "b", "a", "d"), entries.reordered(listOf("c", "a")).keys())
        assertEquals(listOf("c", "b", "a", "d"), entries.reordered(listOf("c", "b", "a")).keys())
        assertEquals(entries, entries.reordered(listOf("a", "x")))
        assertEquals(entries, entries.reordered(listOf("a", "a")))
    }

    @Test
    fun showingAndHidingChangesOnlyThatEntry() {
        val hidden: List<Entry> = entries.withShown("c", shown = false)

        assertEquals(listOf("a", "b", "d"), hidden.shownKeys())
        assertEquals(entries, hidden.withShown("c", shown = true))
    }
}
