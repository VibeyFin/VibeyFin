package app.vibeyfin.ui.home

import app.vibeyfin.domain.model.ItemKind
import app.vibeyfin.domain.model.MediaItem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class FocusedBackdropTest {
    private fun item(id: String): MediaItem = MediaItem(
        id = id, title = id, kind = ItemKind.Movie, isFolder = false, year = null, runtimeMinutes = null, genres = emptyList(), overview = null,
        rating = null, ageRating = null, seriesName = null, seasonNumber = null, episodeNumber = null, posterAspectRatio = 2f / 3f, posterUrl = null, backdropUrl = null,
    )

    @Test
    fun anItemFocusedForTheRestIsPublished() = runTest(StandardTestDispatcher()) {
        val backdrop = FocusedBackdrop(backgroundScope, restMillis = 300)

        assertNull(backdrop.item.value)
        backdrop.onFocused(item("a"))
        advanceTimeBy(299)
        runCurrent()
        assertNull(backdrop.item.value)
        advanceTimeBy(1)
        runCurrent()

        assertEquals("a", backdrop.item.value?.id)
    }

    @Test
    fun anItemPassedOverIsNeverPublished() = runTest(StandardTestDispatcher()) {
        val backdrop = FocusedBackdrop(backgroundScope, restMillis = 300)
        val published: MutableList<String?> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { backdrop.item.collect { published += it?.id } }

        backdrop.onFocused(item("a"))
        advanceTimeBy(100)
        backdrop.onFocused(item("b"))
        advanceTimeBy(100)
        backdrop.onFocused(item("c"))
        advanceTimeBy(300)
        runCurrent()

        assertEquals(listOf(null, "c"), published)
    }

    @Test
    fun leavingBeforeTheRestPublishesNothingNewAndKeepsTheLastOne() = runTest(StandardTestDispatcher()) {
        val backdrop = FocusedBackdrop(backgroundScope, restMillis = 300)

        backdrop.onFocused(item("a"))
        advanceTimeBy(300)
        runCurrent()
        backdrop.onFocused(item("b"))
        advanceTimeBy(100)
        backdrop.onFocusLeft()
        advanceTimeBy(1_000)
        runCurrent()

        assertEquals("a", backdrop.item.value?.id)
    }
}
