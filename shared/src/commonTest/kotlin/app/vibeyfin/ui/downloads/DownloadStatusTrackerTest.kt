package app.vibeyfin.ui.downloads

import app.vibeyfin.domain.DownloadRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DownloadStatusTrackerTest {
    private val tracker = DownloadStatusTracker()

    private fun progress(title: String, done: Long, total: Long?, remaining: Int = 1): DownloadRunner.Progress = DownloadRunner.Progress("id-$title", title, done, total, remaining)

    private fun assertBar(expected: Double, shown: DownloadStatus) = assertEquals(expected, shown.queueDone.toDouble() / shown.queueTotal, absoluteTolerance = 0.001)

    @Test
    fun theTitleNamesTheDownloadAndTheSecondLineSaysHowMuchOfItIsHere() {
        val shown = tracker.update(progress("Heat", done = 1_234_000_000, total = 4_500_000_000))

        assertEquals("Downloading Heat", shown.title)
        assertEquals("1.23 GB of 4.50 GB", shown.subtitle)
        assertBar(1_234.0 / 4_500, shown)
    }

    @Test
    fun eachSideTakesTheUnitItNeeds() {
        val shown = tracker.update(progress("Heat", done = 512_340_000, total = 2_000_000_000))

        assertEquals("512.34 MB of 2.00 GB", shown.subtitle)
    }

    @Test
    fun aSizeThatIsNotKnownYetShowsOnlyWhatIsHereAndLeavesTheBarRoom() {
        val shown = tracker.update(progress("Heat", done = 300_000_000, total = null))

        assertEquals("300.00 MB", shown.subtitle)
        assertBar(0.5, shown)
    }

    @Test
    fun theNextDownloadStartsItsOwnCountInTheSecondLine() {
        tracker.update(progress("Heat", done = 1_000_000_000, total = 1_000_000_000, remaining = 2))

        val shown = tracker.update(progress("Ronin", done = 50_000_000, total = 500_000_000))

        assertEquals("Downloading Ronin", shown.title)
        assertEquals("50.00 MB of 500.00 MB", shown.subtitle)
    }

    @Test
    fun theBarCountsTheWholeQueueSoItDoesNotEndWithTheFirstVideo() {
        tracker.update(progress("Heat", done = 1_000, total = 1_000, remaining = 2))

        val shown = tracker.update(progress("Ronin", done = 250, total = 1_000, remaining = 1))

        assertBar(1_250.0 / 2_000, shown)
    }

    @Test
    fun downloadsStillToDoAreCountedAtTheAverageSizeSoFar() {
        val shown = tracker.update(progress("Heat", done = 500, total = 1_000, remaining = 3))

        assertBar(500.0 / 3_000, shown)
    }

    @Test
    fun aBiggerNextVideoDoesNotTakeTheBarBack() {
        tracker.update(progress("Heat", done = 100, total = 100, remaining = 2))

        val start = tracker.update(progress("Ronin", done = 0, total = 500))
        val later = tracker.update(progress("Ronin", done = 250, total = 500))
        val end = tracker.update(progress("Ronin", done = 500, total = 500))

        assertBar(0.5, start)
        assertBar(0.75, later)
        assertBar(0.975, end)
    }

    @Test
    fun aVideoQueuedAfterTheLastOneFinishedStillMovesTheBar() {
        val finished = tracker.update(progress("Heat", done = 100, total = 100))

        val start = tracker.update(progress("Ronin", done = 0, total = 100))
        val later = tracker.update(progress("Ronin", done = 50, total = 100))

        assertTrue(later.queueDone > start.queueDone, "${finished.queueDone} ${start.queueDone} ${later.queueDone}")
    }

    @Test
    fun aDownloadThatStoppedShortKeepsItsPlaceInTheBar() {
        tracker.update(progress("Heat", done = 400, total = 1_000, remaining = 2))

        val shown = tracker.update(progress("Ronin", done = 0, total = 1_000))

        assertBar(0.2, shown)
    }

    @Test
    fun aResumeThatStartsFromNothingKeepsTheCountItHad() {
        tracker.update(progress("Heat", done = 600_000_000, total = 1_000_000_000))

        val shown = tracker.update(progress("Heat", done = 0, total = 1_000_000_000))

        assertEquals("600.00 MB of 1.00 GB", shown.subtitle)
        assertBar(0.6, shown)
    }
}
