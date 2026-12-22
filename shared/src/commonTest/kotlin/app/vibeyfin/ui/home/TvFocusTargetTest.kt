package app.vibeyfin.ui.home

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TvFocusTargetTest {
    private val rows: List<TvFocusRow> = listOf(
        TvFocusRow("continue", listOf("c1", "c2", "c3")),
        TvFocusRow("my-list", emptyList()),
        TvFocusRow("latest", listOf("l1", "l2")),
    )

    @Test
    fun withNothingRememberedFocusStartsOnTheFirstCardOfTheFirstRow() {
        assertEquals(TvFocusTarget("continue", "c1"), tvFocusTarget(rows, null, null, 0))
    }

    @Test
    fun aRememberedCardThatIsStillThereKeepsFocus() {
        assertEquals(TvFocusTarget("latest", "l2"), tvFocusTarget(rows, "latest", "l2", 0))
    }

    @Test
    fun aCardThatLeftHandsFocusToTheOneThatTookItsPlace() {
        assertEquals(TvFocusTarget("continue", "c3"), tvFocusTarget(rows, "continue", "gone", 2))
    }

    @Test
    fun theLastCardThatLeftHandsFocusToThePreviousOne() {
        assertEquals(TvFocusTarget("latest", "l2"), tvFocusTarget(rows, "latest", "gone", 5))
    }

    @Test
    fun aRowThatLeftHandsFocusToTheFirstCardOfTheFirstRow() {
        assertEquals(TvFocusTarget("continue", "c1"), tvFocusTarget(rows, "removed-row", "x", 1))
    }

    @Test
    fun aRowEmptiedUnderTheCursorHandsFocusOver() {
        assertEquals(TvFocusTarget("continue", "c1"), tvFocusTarget(rows, "my-list", "m1", 0))
    }

    @Test
    fun noCardsAtAllMeansNoTarget() {
        assertNull(tvFocusTarget(listOf(TvFocusRow("a", emptyList())), "a", "x", 0))
        assertNull(tvFocusTarget(emptyList(), null, null, 0))
    }

    @Test
    fun backFromALaterCardGoesToTheRowStart() {
        assertEquals(TvFocusTarget("latest", "l1"), tvBackTarget(rows, "latest", 1))
    }

    @Test
    fun backFromARowStartGoesToTheTopRow() {
        assertEquals(TvFocusTarget("continue", "c1"), tvBackTarget(rows, "latest", 0))
    }

    @Test
    fun backFromALaterCardOfTheTopRowGoesToItsStart() {
        assertEquals(TvFocusTarget("continue", "c1"), tvBackTarget(rows, "continue", 2))
    }

    @Test
    fun backFromTheTopRowStartLeavesTheApp() {
        assertNull(tvBackTarget(rows, "continue", 0))
        assertNull(tvBackTarget(rows, null, 0))
        assertNull(tvBackTarget(emptyList(), "continue", 0))
    }
}
