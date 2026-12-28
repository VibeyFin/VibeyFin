package app.vibeyfin.tv.player

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.datasource.DefaultHttpDataSource
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.player.CONNECT_TIMEOUT_MS
import app.vibeyfin.player.OpenStreamEffect
import app.vibeyfin.player.PauseWhenBackgroundedEffect
import app.vibeyfin.player.PendingSeekEffect
import app.vibeyfin.player.PlaybackClock
import app.vibeyfin.player.PlayerEventsEffect
import app.vibeyfin.player.PositionTickerEffect
import app.vibeyfin.player.ReleasePlayerEffect
import app.vibeyfin.player.StatsFeed
import app.vibeyfin.player.TrackSelectionEffects
import app.vibeyfin.player.rememberPlayer
import app.vibeyfin.tv.home.requestFocusWhenReady
import app.vibeyfin.ui.home.HomeExit
import app.vibeyfin.ui.playback.AdvanceMode
import app.vibeyfin.ui.playback.PlaybackUiState
import app.vibeyfin.ui.playback.PlaybackViewModel
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun TvPlayerRoute(
    itemId: String,
    startOver: Boolean,
    onBack: () -> Unit,
    onExit: (HomeExit) -> Unit,
    viewModel: PlaybackViewModel = koinViewModel(parameters = { parametersOf(itemId, startOver, AdvanceMode.Manual) }),
) {
    val state: PlaybackUiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clock: PlaybackClock = remember { PlaybackClock() }
    val chrome: TvPlayerChrome = remember { TvPlayerChrome() }
    val focus: TvPlayerFocus = remember { TvPlayerFocus() }
    val rootFocus: FocusRequester = remember { FocusRequester() }
    val openedAt: Long = remember { SystemClock.elapsedRealtime() }
    val http: DefaultHttpDataSource.Factory = remember { DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true).setConnectTimeoutMs(CONNECT_TIMEOUT_MS) }
    val player = rememberPlayer(context, http, state.bufferAheadSeconds, hasStream = state.stream != null)
    val stats: StatsFeed = remember(player) { StatsFeed(player, viewModel::onDiagnostics) { false } }

    val close: () -> Unit = {
        if (!chrome.leaving) {
            chrome.leaving = true

            viewModel.onClosed(player.currentPosition)
            player.stop()
        }
    }
    val togglePlay: () -> Unit = { if (player.playWhenReady) player.pause() else player.play() }
    val skipBack: () -> Unit = {
        viewModel.onUserInteraction()
        viewModel.onSkipBack(clock.positionMs, fromControls = true)
    }
    val skipForward: () -> Unit = {
        viewModel.onUserInteraction()
        viewModel.onSkipForward(clock.positionMs, clock.durationMs, fromControls = true)
    }

    BackHandler(onBack = close)
    BackHandler(enabled = chrome.controlsVisible && state.message == null && !chrome.panelOpen) { chrome.controlsVisible = false }

    ReleasePlayerEffect(player, player, viewModel)
    PlayerEventsEffect(player, viewModel, clock, state.stillWatching, openedAt)
    OpenStreamEffect(player, null, http, state, viewModel, openedAt)
    TrackSelectionEffects(player, null, player, state)
    PendingSeekEffect(state.pendingSeekMs, player, clock, viewModel)
    PositionTickerEffect(player, viewModel, clock, stats)
    PauseWhenBackgroundedEffect(player, false, viewModel)
    KeepScreenOnEffect(clock.playing || clock.buffering || state.loading)
    TvPlayerLeaveEffects(state, chrome, onExit, onBack)
    TvControlsAutoHideEffect(chrome, clock.playing, state.controlsHideSeconds)
    TvPlayerFocusEffect(chrome, state.message != null, focus, rootFocus)

    val keys = TvPlayerKeyActions(
        onTogglePlay = togglePlay,
        onPlay = { player.play() },
        onPause = { player.pause() },
        onSkipBack = skipBack,
        onSkipForward = skipForward,
        onShowControls = chrome::showControls,
    )
    val controlActions = TvPlayerControlActions(
        onSkipBack = skipBack,
        onSkipForward = skipForward,
        onTogglePlay = togglePlay,
        onOpenTracks = { chrome.panelOpen = true },
    )

    Box(
        Modifier
            .fillMaxSize()
            .onPreviewKeyEvent {
                chrome.touched()

                false
            }
            .onKeyEvent { handlePlayerKey(it, chrome.controlsVisible, keys) }
            .focusRequester(rootFocus)
            .focusable(),
    ) {
        TvPlayerPicture(player)

        when {
            state.message != null -> TvPlayerMessage(state.title, state.message.orEmpty(), viewModel::onRetry)

            chrome.controlsVisible && !chrome.leaving -> TvPlayerControls(
                title = state.title,
                subtitle = state.subtitle,
                positionMs = clock.positionMs,
                durationMs = clock.durationMs,
                playing = clock.playing,
                skipBackSeconds = state.skipBackSeconds,
                skipForwardSeconds = state.skipForwardSeconds,
                hasTrackChoices = state.audioTracks.isNotEmpty() || state.subtitleTracks.isNotEmpty(),
                focus = focus,
                actions = controlActions,
            )
        }

        if (state.message == null && (state.loading || clock.buffering)) {
            CircularProgressIndicator(Modifier.align(Alignment.Center), color = VibeyFinTokens.Colors.ink)
        }

        if (chrome.panelOpen && state.message == null) {
            TvPlayerPanel(
                audio = state.audioTracks,
                subtitles = state.subtitleTracks,
                onSelectAudio = viewModel::onSelectAudio,
                onSelectSubtitle = viewModel::onSelectSubtitle,
                onDismiss = {
                    chrome.panelOpen = false
                    chrome.showControls()
                },
            )
        }
    }
}
