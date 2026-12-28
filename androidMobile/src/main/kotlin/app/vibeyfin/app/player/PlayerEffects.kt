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
import app.vibeyfin.player.PlaybackClock
import app.vibeyfin.player.StatsFeed
import app.vibeyfin.ui.playback.PlaybackStream
import app.vibeyfin.ui.playback.PlaybackUiState
import app.vibeyfin.ui.playback.PlaybackViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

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
