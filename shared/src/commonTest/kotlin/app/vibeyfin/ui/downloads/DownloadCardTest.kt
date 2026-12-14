package app.vibeyfin.ui.downloads

import app.vibeyfin.domain.DownloadRunner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

class DownloadCardTest {
    private val progress = MutableStateFlow<DownloadRunner.Progress?>(null)
    private var card: DownloadStatus? = null

    private fun TestScope.watch() {
        backgroundScope.launch { downloadCard(progress).collect { card = it } }
        runCurrent()
    }

    private fun TestScope.report(done: Long, id: String = "m1", waiting: DownloadRunner.Waiting? = null) {
        progress.value = DownloadRunner.Progress(id, id, done, 1_000, 1, waiting)
        runCurrent()
    }

    private fun TestScope.pass(seconds: Int) {
        advanceTimeBy(seconds.seconds)
        runCurrent()
    }

    @Test
    fun theCardShowsWhileBytesArrive() = runTest {
        watch()

        report(0)
        pass(15)
        report(100)
        pass(15)

        assertNotNull(card)
    }

    @Test
    fun theCardClosesWhileTheQueueWaits() = runTest {
        watch()
        report(100)

        report(0, id = "", waiting = DownloadRunner.Waiting.Network)

        assertNull(card)
    }

    @Test
    fun theCardClosesWhenNoNewBytesArrive() = runTest {
        watch()
        report(100)

        pass(21)

        assertNull(card)
    }

    @Test
    fun aClosedCardStaysClosedUntilTheBytesMoveAgain() = runTest {
        watch()
        report(100)
        report(0, id = "", waiting = DownloadRunner.Waiting.Server)

        report(0)

        assertNull(card)
    }

    @Test
    fun aClosedCardComesBackWithNewBytes() = runTest {
        watch()
        report(100)
        pass(21)

        report(200)

        assertNotNull(card)
    }

    @Test
    fun theNextQueueStartsItsBarAgain() = runTest {
        watch()
        report(900)
        progress.value = null
        runCurrent()
        assertNull(card)

        report(100, id = "m2")

        val shown = assertNotNull(card)
        assertEquals(0.1, shown.queueDone.toDouble() / shown.queueTotal, absoluteTolerance = 0.001)
    }
}
