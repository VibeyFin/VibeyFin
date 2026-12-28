package app.vibeyfin.player

import android.os.SystemClock
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import app.vibeyfin.ui.playback.PlaybackUiState
import app.vibeyfin.ui.playback.PlaybackViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

const val POSITION_TICK_MS = 500L

const val TIMING_TAG = "VibeyFinTiming"

// Keeps the view model and the clock in step with the player in use, the phone's or the TV's
@Composable
fun PlayerEventsEffect(player: Player, viewModel: PlaybackViewModel, clock: PlaybackClock, stillWatching: Boolean, openedAt: Long) {
    val stillWatchingNow by rememberUpdatedState(stillWatching)

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                Log.d(TIMING_TAG, "first frame ${SystemClock.elapsedRealtime() - openedAt} ms after the screen opened")
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                // Play and pause from the picture-in-picture window, a headset or a media key count as the viewer being there;
                // the pause for the "still watching?" question is ours, not theirs.
                if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST && !stillWatchingNow) viewModel.onUserInteraction()

                clock.playing = playWhenReady

                if (playWhenReady) viewModel.onPlaying(player.currentPosition) else viewModel.onPaused(player.currentPosition)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                clock.buffering = playbackState == Player.STATE_BUFFERING

                if (playbackState == Player.STATE_READY && clock.seekAt != 0L) {
                    Log.d(TIMING_TAG, "seek ready after ${SystemClock.elapsedRealtime() - clock.seekAt} ms")

                    clock.seekAt = 0L
                }

                if (player.duration != C.TIME_UNSET) clock.durationMs = player.duration
                if (playbackState == Player.STATE_ENDED) viewModel.onEnded(player.duration.coerceAtLeast(0))
            }

            override fun onPositionDiscontinuity(old: Player.PositionInfo, new: Player.PositionInfo, reason: Int) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK) viewModel.onSeeked(new.positionMs)
            }

            override fun onPlayerError(error: PlaybackException) {
                viewModel.onFailed(error.toFailure())
            }
        }

        // The player taken over (the TV's on a cast) may already be playing, and says so only when that changes
        clock.playing = player.playWhenReady
        clock.buffering = player.playbackState == Player.STATE_BUFFERING
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
}

// A new stream: the first one, a retry, the transcode fallback, or a move to or from the TV
@Composable
fun OpenStreamEffect(player: ExoPlayer, remote: RemotePlayback?, http: DefaultHttpDataSource.Factory, state: PlaybackUiState, viewModel: PlaybackViewModel, openedAt: Long) {
    val stream = state.stream
    val context = LocalContext.current

    LaunchedEffect(stream?.id) {
        if (stream == null) {
            player.stop()
        } else if (stream.cast) {
            player.stop()

            remote?.let {
                it.remote.setMediaItem(it.castMediaItem(stream, state.title, state.subtitle, state.artworkUrl), stream.startPositionMs)
                it.remote.prepare()
                it.remote.playWhenReady = true
            }
            viewModel.onPlaying(stream.startPositionMs)
        } else {
            Log.d(TIMING_TAG, "stream ready ${SystemClock.elapsedRealtime() - openedAt} ms after the screen opened (negotiation done)")
            open(player, http, stream, state.title, state.subtitle, state.artworkUrl)

            // A cast that ended while the app was away comes back paused, as leaving the app would have left it
            if (context.inBackground()) {
                player.pause()
                viewModel.onBackgrounded(stream.startPositionMs)
            } else {
                viewModel.onPlaying(stream.startPositionMs)
            }
        }
    }
}

// A skip: the shared code asks for a seek; it goes through the same path as the scrubber, so the player's seek event reports it to the server
@Composable
fun PendingSeekEffect(pendingSeekMs: Long?, player: Player, clock: PlaybackClock, viewModel: PlaybackViewModel) {
    LaunchedEffect(pendingSeekMs) {
        pendingSeekMs?.let {
            clock.startSeek(it)

            player.seekTo(it)
            viewModel.onSeekHandled()
        }
    }
}

@Composable
fun PositionTickerEffect(player: Player, viewModel: PlaybackViewModel, clock: PlaybackClock, stats: StatsFeed) {
    LaunchedEffect(player) {
        while (isActive) {
            clock.positionMs = player.currentPosition
            clock.bufferedMs = player.bufferedPosition

            if (player.duration != C.TIME_UNSET) clock.durationMs = player.duration
            if (player.isPlaying || player.playbackState == Player.STATE_READY) viewModel.onPosition(clock.positionMs)

            stats.publish()
            delay(POSITION_TICK_MS)
        }
    }
}
