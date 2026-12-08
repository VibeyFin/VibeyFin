package app.vibeyfin.ui.downloads

import app.vibeyfin.domain.DownloadRunner
import app.vibeyfin.ui.common.Strings

private const val BAR_UNITS: Long = 1_000_000_000

// Never all of what is left: more may be queued, and a full bar could not move again.
private const val MAX_SHARE: Double = 0.9

/** What the system shows: a title and second line for the download in hand, and how far along the whole queue is for the bar. */
class DownloadStatus(val title: String, val subtitle: String, val queueDone: Long, val queueTotal: Long)

/**
 * Turns the runner's per-download [DownloadRunner.Progress] reports into the [DownloadStatus] to show. The bar never goes back, which
 * iOS would end its progress task for: when the queue turns out longer than estimated, the rest of the bar is shared out again.
 */
class DownloadStatusTracker {
    private var passedBytes: Long = 0
    private var completedBytes: Long = 0
    private var completedCount: Int = 0
    private var currentId: String? = null
    private var currentDone: Long = 0
    private var currentTotal: Long = 0
    private var shownBytes: Long = 0
    private var barPosition: Long = 0

    fun update(progress: DownloadRunner.Progress): DownloadStatus {
        moveTo(progress)
        advanceBar(passedBytes + currentDone, queueBytes(progress.remaining))
        return DownloadStatus(
            Strings.downloadingNotificationTitle(progress.title),
            Strings.downloadSizeProgress(currentDone, progress.bytesTotal),
            barPosition,
            BAR_UNITS,
        )
    }

    private fun moveTo(progress: DownloadRunner.Progress) {
        if (progress.itemId != currentId) {
            if (currentTotal in 1..currentDone) {
                completedBytes += currentTotal
                completedCount++
            }
            passedBytes += currentDone
            currentId = progress.itemId
            currentDone = 0
            currentTotal = 0
        }
        currentDone = maxOf(currentDone, progress.bytesDone)
        currentTotal = progress.bytesTotal ?: currentTotal
    }

    // Downloads still to come count at the average size so far; one of unknown size counts as half done.
    private fun queueBytes(remaining: Int): Long {
        val knownCount: Int = completedCount + if (currentTotal > 0) 1 else 0
        val average: Long = if (knownCount > 0) (completedBytes + currentTotal) / knownCount else 0
        val currentSize: Long = if (currentTotal > 0) maxOf(currentTotal, currentDone) else currentDone * 2
        return passedBytes + currentSize + (remaining - 1).coerceAtLeast(0) * average
    }

    private fun advanceBar(doneBytes: Long, totalBytes: Long) {
        if (doneBytes <= shownBytes) return
        val share: Double = ((doneBytes - shownBytes).toDouble() / (totalBytes - shownBytes)).coerceAtMost(MAX_SHARE)
        barPosition += ((BAR_UNITS - barPosition) * share).toLong()
        shownBytes = doneBytes
    }
}
