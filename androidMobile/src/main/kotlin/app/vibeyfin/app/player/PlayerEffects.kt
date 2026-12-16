package app.vibeyfin.app.player

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import app.vibeyfin.domain.DynamicRange
import app.vibeyfin.domain.TrickplayTrack
import app.vibeyfin.ui.playback.PlaybackStream
import app.vibeyfin.ui.playback.PlaybackUiState
import app.vibeyfin.ui.playback.PlaybackViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

// Keeps the view model and the clock in step with the player in use, the phone's or the TV's
@Composable
internal fun PlayerEventsEffect(player: Player, viewModel: PlaybackViewModel, clock: PlaybackClock, stillWatching: Boolean, openedAt: Long) {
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

// Covers a screen that goes away without the close button, such as the activity being destroyed
@Composable
internal fun ReleasePlayerEffect(player: ExoPlayer, activePlayer: Player, viewModel: PlaybackViewModel) {
    val currentPlayer by rememberUpdatedState(activePlayer)

    DisposableEffect(player) {
        onDispose {
            viewModel.onClosed(currentPlayer.currentPosition)
            player.release()
        }
    }
}

// The buffer length is fixed when the player is built, so the profile's value must be known by then. The state starts
// with the default and gets the saved value a moment later, before any stream arrives; until the first stream is
// there the player follows it (nothing is loaded yet, so a rebuild costs nothing), after that it stays as built.
// A changed setting therefore applies from the next video.
@Composable
internal fun rememberPlayer(context: Context, http: DefaultHttpDataSource.Factory, savedBufferAheadSeconds: Int, hasStream: Boolean): ExoPlayer {
    var bufferAheadSeconds by remember { mutableIntStateOf(savedBufferAheadSeconds) }
    var streamSeen by remember { mutableStateOf(false) }

    if (hasStream) streamSeen = true
    if (!streamSeen) bufferAheadSeconds = savedBufferAheadSeconds

    return remember(bufferAheadSeconds) { buildPlayer(context, http, bufferAheadSeconds) }
}

// Which kind of view the picture needs, known once the first stream arrives; it stays until a stream of the other kind replaces it
@Composable
internal fun rememberHdrVideo(stream: PlaybackStream?): Boolean? {
    val context = LocalContext.current
    var hdrVideo by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(stream?.id) {
        val range = stream?.dynamicRange ?: return@LaunchedEffect

        hdrVideo = range != DynamicRange.Sdr

        Log.d(HDR_TAG, "picture is $range: ${if (range != DynamicRange.Sdr) "SurfaceView layout" else "TextureView layout"}; ${displayHdrTypes(context)}")
    }

    return hdrVideo
}

// A new stream: the first one, a retry, the transcode fallback, or a move to or from the TV
@Composable
internal fun OpenStreamEffect(player: ExoPlayer, cast: PlayerCast?, http: DefaultHttpDataSource.Factory, state: PlaybackUiState, viewModel: PlaybackViewModel, openedAt: Long) {
    val stream = state.stream
    val context = LocalContext.current

    LaunchedEffect(stream?.id) {
        if (stream == null) {
            player.stop()
        } else if (stream.cast) {
            player.stop()

            cast?.remote?.let {
                it.setMediaItem(stream.toCastMediaItem(state.title, state.subtitle, state.artworkUrl), stream.startPositionMs)
                it.prepare()
                it.playWhenReady = true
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

// The scrub-preview tiles belong to the item: a new track (the next episode) starts with an empty cache, and leaving the screen stops the fetching and drops it
@Composable
internal fun rememberTrickplay(track: TrickplayTrack?, headers: Map<String, String>?): TrickplayTiles? {
    val tiles: TrickplayTiles? = remember(track, headers) {
        if (track != null && headers != null && track.tilesUrl.isNotEmpty()) TrickplayTiles(track, headers) else null
    }

    DisposableEffect(tiles) { onDispose { tiles?.close() } }
    return tiles
}

// Fetches the tiles from the first moment, and again around wherever playback is after a seek, nearest first
@Composable
internal fun TrickplayPrefetchEffect(tiles: TrickplayTiles?, clock: PlaybackClock, dataLimited: Boolean) {
    LaunchedEffect(tiles, dataLimited) {
        if (tiles != null) snapshotFlow { clock.positionMs }.collect { tiles.aim(it, dataLimited) }
    }
}

// Audio and subtitles: show what the state says is selected, now and whenever either changes. The
// player's own tracks only exist once it has read the file, so it also runs when those change.
@Composable
internal fun TrackSelectionEffects(player: ExoPlayer, cast: PlayerCast?, activePlayer: Player, state: PlaybackUiState) {
    val stream = state.stream
    var playerTracks by remember { mutableIntStateOf(0) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onTracksChanged(tracks: Tracks) {
                playerTracks++
            }
        }

        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(stream?.id, state.audioTracks, state.subtitleTracks, playerTracks) {
        when {
            stream == null -> Unit
            stream.cast -> cast?.showSubtitle(stream, state.subtitleTracks)
            else -> player.applyTrackSelection(stream, state.audioTracks, state.subtitleTracks)
        }
    }

    // The chosen speed, now and for each stream the player opens
    LaunchedEffect(stream?.id, state.speed, activePlayer) { activePlayer.setPlaybackSpeed(state.speed) }
}

// What the player measures goes to the shared code, only while the overlay is on and only when it changed.
// Dropped frames and bandwidth arrive as events; the rest is read off the player.
@Composable
internal fun rememberStatsFeed(player: ExoPlayer, viewModel: PlaybackViewModel, streamId: Any?, enabled: Boolean): StatsFeed {
    val statsOn by rememberUpdatedState(enabled)
    val stats = remember(player) { StatsFeed(player, viewModel::onDiagnostics) { statsOn } }

    DisposableEffect(player) {
        player.addAnalyticsListener(stats)
        onDispose { player.removeAnalyticsListener(stats) }
    }

    LaunchedEffect(streamId) { stats.reset() }
    LaunchedEffect(statsOn) { if (statsOn) stats.publish() }

    return stats
}

// A skip: the shared code asks for a seek; it goes through the same path as the scrubber, so the player's seek event reports it to the server
@Composable
internal fun PendingSeekEffect(pendingSeekMs: Long?, player: Player, clock: PlaybackClock, viewModel: PlaybackViewModel) {
    LaunchedEffect(pendingSeekMs) {
        pendingSeekMs?.let {
            clock.startSeek(it)

            player.seekTo(it)
            viewModel.onSeekHandled()
        }
    }
}

@Composable
internal fun PositionTickerEffect(player: Player, viewModel: PlaybackViewModel, clock: PlaybackClock, stats: StatsFeed) {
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

// "Are you still watching?" pauses the video; "Keep watching" plays on
@Composable
internal fun StillWatchingPauseEffect(stillWatching: Boolean, player: Player) {
    var pausedForPrompt by remember { mutableStateOf(false) }

    LaunchedEffect(stillWatching) {
        if (stillWatching) {
            pausedForPrompt = player.playWhenReady

            player.pause()
        } else if (pausedForPrompt) {
            pausedForPrompt = false

            player.play()
        }
    }
}

// Held while the track or speed sheet is open; closing one changes a key, so the full delay starts again
// While casting the controls stay up: the phone is the remote
@Composable
internal fun ControlsAutoHideEffect(chrome: PlayerChrome, playing: Boolean, screenReaderOn: Boolean, casting: Boolean, hideAfterMs: Long) {
    LaunchedEffect(casting) { if (casting) chrome.controlsVisible = true }

    LaunchedEffect(chrome.controlsVisible, chrome.interactions, playing, chrome.scrubbing, chrome.showTracks, chrome.showSpeeds, chrome.showSubtitleSearch, chrome.showCast, casting, hideAfterMs) {
        val keepControlsUp = chrome.scrubbing || chrome.showTracks || chrome.showSpeeds || chrome.showSubtitleSearch || chrome.showCast || screenReaderOn || casting

        if (chrome.controlsVisible && playing && !keepControlsUp) {
            delay(hideAfterMs)

            chrome.controlsVisible = false
        }
    }
}

// Leaving the app pauses the video and tells the server it stopped; the user plays on when back.
// ON_PAUSE, not ON_STOP: the stop can arrive seconds late, and by then the video surface is gone
// and a player still decoding into it fails.
@Composable
internal fun PauseWhenBackgroundedEffect(player: ExoPlayer, casting: Boolean, viewModel: PlaybackViewModel) {
    val context = LocalContext.current
    val castingNow by rememberUpdatedState(casting)

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        // Not while it turns into a picture-in-picture window, which plays on, nor while the TV plays
        if (castingNow || context.findActivity()?.isInPictureInPictureMode == true) return@LifecycleEventEffect

        player.pause()
        viewModel.onBackgrounded(player.currentPosition)
    }
}

private fun Context.inBackground(): Boolean {
    val activity: ComponentActivity = findActivity() as? ComponentActivity ?: return false

    return !activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) && !activity.isInPictureInPictureMode
}
