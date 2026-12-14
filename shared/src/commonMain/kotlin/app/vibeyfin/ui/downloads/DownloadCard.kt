package app.vibeyfin.ui.downloads

import app.vibeyfin.domain.DownloadRunner
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

// iOS ends a progress task that stands still for about 30 seconds and calls it failed.
private val STALL_AFTER = 20.seconds

/**
 * What the system's progress card shows, null for no card. It closes while the queue waits or no new bytes arrive, and comes back
 * once they move again.
 */
fun downloadCard(progress: Flow<DownloadRunner.Progress?>): Flow<DownloadStatus?> = channelFlow {
    var tracker = DownloadStatusTracker()
    var stall: Job? = null
    var position: Long = -1
    var closed = false

    progress.collect { report ->
        if (report == null || report.waiting != null) {
            stall?.cancel()
            closed = report != null
            if (report == null) {
                tracker = DownloadStatusTracker()
                position = -1
            }
            send(null)
            return@collect
        }
        val status: DownloadStatus = tracker.update(report)
        if (status.queueDone > position) {
            position = status.queueDone
            closed = false
            stall?.cancel()
            stall = launch {
                delay(STALL_AFTER)
                closed = true
                send(null)
            }
        }
        if (!closed) send(status)
    }
}.distinctUntilChanged()
