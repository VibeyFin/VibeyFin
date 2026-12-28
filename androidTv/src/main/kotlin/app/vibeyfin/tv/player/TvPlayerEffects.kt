package app.vibeyfin.tv.player

import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import app.vibeyfin.player.findActivity
import app.vibeyfin.tv.home.requestFocusWhenReady
import app.vibeyfin.ui.home.HomeExit
import app.vibeyfin.ui.playback.PlaybackUiState
import kotlinx.coroutines.delay

private const val MS_PER_SECOND: Long = 1_000L

/** The screen stays on while the video plays or loads, and goes back to the system's timeout when it stops. */
@Composable
internal fun KeepScreenOnEffect(keepOn: Boolean) {
    val context = LocalContext.current

    DisposableEffect(keepOn) {
        val window = context.findActivity()?.window

        if (keepOn) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
}

/** The session ended, or the video finished: the screen leaves. */
@Composable
internal fun TvPlayerLeaveEffects(state: PlaybackUiState, chrome: TvPlayerChrome, onExit: (HomeExit) -> Unit, onBack: () -> Unit) {
    LaunchedEffect(state.exit, state.finished) {
        if (state.exit != null || state.finished) chrome.leaving = true
    }

    LaunchedEffect(chrome.leaving) {
        if (chrome.leaving) state.exit?.let(onExit) ?: onBack()
    }
}

/** Controls hide a few seconds after the last key press, while playing and with no panel open. */
@Composable
internal fun TvControlsAutoHideEffect(chrome: TvPlayerChrome, playing: Boolean, hideAfterSeconds: Int) {
    LaunchedEffect(chrome.controlsVisible, chrome.interactions, chrome.panelOpen, playing, hideAfterSeconds) {
        if (chrome.controlsVisible && playing && !chrome.panelOpen) {
            delay(hideAfterSeconds * MS_PER_SECOND)

            chrome.controlsVisible = false
        }
    }
}

/** Focus follows what is showing: the scrubber with the controls up, a root target with them hidden. */
@Composable
internal fun TvPlayerFocusEffect(chrome: TvPlayerChrome, hasMessage: Boolean, focus: TvPlayerFocus, root: FocusRequester) {
    LaunchedEffect(chrome.controlsVisible, chrome.panelOpen, hasMessage) {
        when {
            hasMessage || chrome.panelOpen -> Unit
            chrome.controlsVisible -> focus.scrubber.requestFocusWhenReady()
            else -> root.requestFocusWhenReady()
        }
    }
}
