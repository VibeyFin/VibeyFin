package app.vibeyfin.ios

import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.ui.home.FocusedBackdrop
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** The TV Home's focused-title backdrop for SwiftUI: the title after focus has rested on it. */
class FocusedBackdropModel {
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val backdrop: FocusedBackdrop = FocusedBackdrop(scope)
    private var observing: Job? = null

    /** Calls [onChange] on the main thread with the current title now and with every change after. */
    fun observe(onChange: (MediaItem?) -> Unit) {
        observing?.cancel()
        observing = scope.launch { backdrop.item.collect { onChange(it) } }
    }

    fun onFocused(item: MediaItem) = backdrop.onFocused(item)

    fun onFocusLeft() = backdrop.onFocusLeft()

    fun close() {
        observing?.cancel()
        scope.cancel()
    }
}
