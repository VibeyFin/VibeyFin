package app.vibeyfin.tv.player

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** What the TV player draws over the picture, and whether it is on its way out. */
@Stable
internal class TvPlayerChrome {
    var leaving: Boolean by mutableStateOf(false)
    var controlsVisible: Boolean by mutableStateOf(true)
    var panelOpen: Boolean by mutableStateOf(false)

    /** Counts every key press, so the controls' hide timer starts over. */
    var interactions: Int by mutableIntStateOf(0)

    fun touched() {
        interactions++
    }

    fun showControls() {
        controlsVisible = true
        touched()
    }
}
