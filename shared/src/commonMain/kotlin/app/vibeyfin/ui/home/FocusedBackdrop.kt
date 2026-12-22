package app.vibeyfin.ui.home

import app.vibeyfin.domain.model.MediaItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Publishes the focused title only after focus has rested on it for [restMillis], so a held D-pad loads no picture for the cards it passes. */
class FocusedBackdrop(private val scope: CoroutineScope, private val restMillis: Long = REST_MILLIS) {
    private val published: MutableStateFlow<MediaItem?> = MutableStateFlow(null)
    private var pending: Job? = null

    val item: StateFlow<MediaItem?> get() = published

    fun onFocused(item: MediaItem) {
        pending?.cancel()
        pending = scope.launch {
            delay(restMillis)
            published.value = item
        }
    }

    fun onFocusLeft() {
        pending?.cancel()
        pending = null
    }

    private companion object {
        const val REST_MILLIS: Long = 300
    }
}
