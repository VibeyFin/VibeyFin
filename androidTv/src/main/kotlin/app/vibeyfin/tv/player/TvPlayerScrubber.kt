package app.vibeyfin.tv.player

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.ui.common.Strings
import androidx.compose.ui.input.key.KeyEvent as ComposeKeyEvent

private val TrackHeight: Dp = 4.dp
private val FocusedTrackHeight: Dp = 8.dp
private val KnobSize: Dp = 14.dp
private val FocusedKnobSize: Dp = 22.dp
private const val REPEAT_STRIDE: Int = 4

private fun scrubberKey(event: ComposeKeyEvent, onSkipBack: () -> Unit, onSkipForward: () -> Unit, onTogglePlay: () -> Unit): Boolean {
    val code: Int = event.key.nativeKeyCode
    val repeatCount: Int = event.nativeKeyEvent.repeatCount
    val handled: Boolean = code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT || code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER

    if (!handled) return false
    if (event.type != KeyEventType.KeyDown) return true
    if (repeatCount > 0 && repeatCount % REPEAT_STRIDE != 0) return true

    when (code) {
        KeyEvent.KEYCODE_DPAD_LEFT -> onSkipBack()
        KeyEvent.KEYCODE_DPAD_RIGHT -> onSkipForward()
        else -> if (repeatCount == 0) onTogglePlay()
    }

    return true
}

/** The progress bar. Left and right skip by the profile's length; Select pauses or plays; up and down leave it. */
@Composable
internal fun TvPlayerScrubber(
    positionMs: Long,
    durationMs: Long,
    onSkipBack: () -> Unit,
    onSkipForward: () -> Unit,
    onTogglePlay: () -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val colors = VibeyFinTokens.Colors
    var focused: Boolean by remember { mutableStateOf(false) }
    val trackHeight = if (focused) FocusedTrackHeight else TrackHeight
    val knobSize = if (focused) FocusedKnobSize else KnobSize
    val fraction: Float = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(FocusedKnobSize)
            .semantics { contentDescription = Strings.positionDescription(positionMs, durationMs) }
            .focusRequester(focusRequester)
            .onFocusChanged { focused = it.isFocused }
            .onKeyEvent { event -> scrubberKey(event, onSkipBack, onSkipForward, onTogglePlay) }
            .focusable(),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.fillMaxWidth().height(trackHeight).clip(RoundedCornerShape(trackHeight)).background(colors.progressTrack)) {
            Box(Modifier.fillMaxWidth(fraction).height(trackHeight).background(colors.spark))
        }
        Box(
            Modifier
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    val x: Int = ((constraints.maxWidth - placeable.width) * fraction).toInt()

                    layout(constraints.maxWidth, placeable.height) { placeable.placeRelative(x, 0) }
                }
                .size(knobSize)
                .clip(CircleShape)
                .background(colors.action),
        )
    }
}
