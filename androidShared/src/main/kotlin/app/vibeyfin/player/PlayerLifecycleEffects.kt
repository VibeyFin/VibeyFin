package app.vibeyfin.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import app.vibeyfin.ui.playback.PlaybackViewModel

// Covers a screen that goes away without the close button, such as the activity being destroyed
@Composable
fun ReleasePlayerEffect(player: ExoPlayer, activePlayer: Player, viewModel: PlaybackViewModel) {
    val currentPlayer by rememberUpdatedState(activePlayer)

    DisposableEffect(player) {
        onDispose {
            viewModel.onClosed(currentPlayer.currentPosition)
            player.release()
        }
    }
}

// Leaving the app pauses the video and tells the server it stopped; the user plays on when back.
// ON_PAUSE, not ON_STOP: the stop can arrive seconds late, and by then the video surface is gone
// and a player still decoding into it fails.
@Composable
fun PauseWhenBackgroundedEffect(player: ExoPlayer, casting: Boolean, viewModel: PlaybackViewModel) {
    val context = LocalContext.current
    val castingNow by rememberUpdatedState(casting)

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        // Not while it turns into a picture-in-picture window, which plays on, nor while the TV plays
        if (castingNow || context.findActivity()?.isInPictureInPictureMode == true) return@LifecycleEventEffect

        player.pause()
        viewModel.onBackgrounded(player.currentPosition)
    }
}

internal fun Context.inBackground(): Boolean {
    val activity: ComponentActivity = findActivity() as? ComponentActivity ?: return false

    return !activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) && !activity.isInPictureInPictureMode
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
