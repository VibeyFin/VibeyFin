package app.vibeyfin.ui.filtered

import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.ui.children.ChildrenUiState
import app.vibeyfin.ui.common.Placeholders
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TvCategoryTest {
    private val items: List<MediaItem> = Placeholders.posterTiles(3)
    private val idle: ListChip = ListChip(ListChipKind.Year, "All years", active = false)
    private val narrowed: ListChip = ListChip(ListChipKind.Year, "2010s", active = true)

    private fun state(list: ChildrenUiState, chips: List<ListChip> = listOf(idle)): FilteredListUiState = FilteredListUiState(list = list, tvChips = chips)

    @Test
    fun theFirstPageIsLoadingUntilItemsOrAFailureArrive() {
        assertEquals(TvCategoryPhase.Loading, tvCategoryPhase(state(ChildrenUiState(loading = true))))
        assertEquals(TvCategoryPhase.Content, tvCategoryPhase(state(ChildrenUiState(items = items, loading = false))))
        assertEquals(TvCategoryPhase.Failed, tvCategoryPhase(state(ChildrenUiState(loading = false, message = "Offline"))))
    }

    @Test
    fun aFilterThatLeavesNothingIsEmptyNotFailed() {
        assertEquals(TvCategoryPhase.Empty, tvCategoryPhase(state(ChildrenUiState(loading = false))))
    }

    @Test
    fun theListStaysContentWhileANewOneLoads() {
        assertEquals(TvCategoryPhase.Content, tvCategoryPhase(state(ChildrenUiState(items = items, loading = false, refreshing = true))))
    }

    @Test
    fun theButtonsStayFocusableOnceTheyHaveChangedThePage() {
        assertTrue(tvCategoryButtonsPending(state(ChildrenUiState(loading = true))))
        assertFalse(tvCategoryButtonsPending(state(ChildrenUiState(loading = true), listOf(narrowed))))
        assertFalse(tvCategoryButtonsPending(state(ChildrenUiState(items = items, loading = false))))
    }
}
