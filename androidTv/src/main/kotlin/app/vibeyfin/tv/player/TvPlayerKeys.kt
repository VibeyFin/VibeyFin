package app.vibeyfin.tv.player

import android.view.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.KeyEvent as ComposeKeyEvent

internal class TvPlayerKeyActions(
    val onTogglePlay: () -> Unit,
    val onPlay: () -> Unit,
    val onPause: () -> Unit,
    val onSkipBack: () -> Unit,
    val onSkipForward: () -> Unit,
    val onShowControls: () -> Unit,
)

/**
 * Remote keys the screen handles itself. Media keys work whether or not the controls show; with the controls hidden, Select
 * pauses and shows them, left and right skip and show them, and up or down brings them up.
 */
internal fun handlePlayerKey(event: ComposeKeyEvent, controlsVisible: Boolean, actions: TvPlayerKeyActions): Boolean {
    val code: Int = event.key.nativeKeyCode
    val media: Boolean = code in MEDIA_KEYS
    val hiddenKeys: Boolean = !controlsVisible && code in HIDDEN_CONTROL_KEYS

    if (!media && !hiddenKeys) return false
    if (event.type != KeyEventType.KeyDown) return true
    if (event.nativeKeyEvent.repeatCount > 0 && code in TOGGLE_KEYS) return true

    when (code) {
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> actions.onTogglePlay()

        KeyEvent.KEYCODE_MEDIA_PLAY -> actions.onPlay()

        KeyEvent.KEYCODE_MEDIA_PAUSE -> actions.onPause()

        KeyEvent.KEYCODE_MEDIA_REWIND, KeyEvent.KEYCODE_DPAD_LEFT -> {
            actions.onSkipBack()
            actions.onShowControls()
        }

        KeyEvent.KEYCODE_MEDIA_FAST_FORWARD, KeyEvent.KEYCODE_DPAD_RIGHT -> {
            actions.onSkipForward()
            actions.onShowControls()
        }

        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
            actions.onTogglePlay()
            actions.onShowControls()
        }

        else -> actions.onShowControls()
    }

    return true
}

private val MEDIA_KEYS: Set<Int> = setOf(
    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
    KeyEvent.KEYCODE_MEDIA_PLAY,
    KeyEvent.KEYCODE_MEDIA_PAUSE,
    KeyEvent.KEYCODE_MEDIA_REWIND,
    KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
)

private val HIDDEN_CONTROL_KEYS: Set<Int> = setOf(
    KeyEvent.KEYCODE_DPAD_CENTER,
    KeyEvent.KEYCODE_ENTER,
    KeyEvent.KEYCODE_DPAD_LEFT,
    KeyEvent.KEYCODE_DPAD_RIGHT,
    KeyEvent.KEYCODE_DPAD_UP,
    KeyEvent.KEYCODE_DPAD_DOWN,
)

private val TOGGLE_KEYS: Set<Int> = setOf(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER)
