package app.vibeyfin.tv.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.tv.components.tvSafeArea
import app.vibeyfin.tv.theme.TvType
import app.vibeyfin.ui.common.Strings

internal class TvPlayerControlActions(
    val onSkipBack: () -> Unit,
    val onSkipForward: () -> Unit,
    val onTogglePlay: () -> Unit,
    val onOpenTracks: () -> Unit,
)

internal class TvPlayerFocus(
    val scrubber: FocusRequester = FocusRequester(),
    val tracks: FocusRequester = FocusRequester(),
)

/** Title on top, the scrubber and the buttons at the bottom, over a scrim. Focus starts on the scrubber. */
@Composable
internal fun TvPlayerControls(
    title: String,
    subtitle: String?,
    positionMs: Long,
    durationMs: Long,
    playing: Boolean,
    skipBackSeconds: Int,
    skipForwardSeconds: Int,
    hasTrackChoices: Boolean,
    focus: TvPlayerFocus,
    actions: TvPlayerControlActions,
    modifier: Modifier = Modifier,
) {
    val colors = VibeyFinTokens.Colors

    Box(modifier.fillMaxSize().background(Brush.verticalGradient(listOf(colors.scrim, colors.scrim.copy(alpha = 0f), colors.scrim)))) {
        Column(Modifier.fillMaxSize().tvSafeArea()) {
            Text(title, style = TvType.heading, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            subtitle?.let { Text(it, style = TvType.meta, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis) }

            Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Bottom) {
                TvPlayerScrubber(
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onSkipBack = actions.onSkipBack,
                    onSkipForward = actions.onSkipForward,
                    onTogglePlay = actions.onTogglePlay,
                    focusRequester = focus.scrubber,
                )
                Row(Modifier.fillMaxWidth().padding(top = VibeyFinTokens.Space.s2), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(Strings.clock(positionMs), style = TvType.meta, color = colors.ink)
                    Text(Strings.timeLeft(positionMs, durationMs), style = TvType.meta, color = colors.ink)
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = VibeyFinTokens.Space.s2),
                    horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s4, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TvPlayerButton(TvPlayerIcons.Rewind, Strings.skipBackLabel(skipBackSeconds), actions.onSkipBack, label = skipBackSeconds.toString())
                    TvPlayerButton(
                        icon = if (playing) TvPlayerIcons.Pause else TvPlayerIcons.Play,
                        description = if (playing) Strings.pause else Strings.play,
                        onClick = actions.onTogglePlay,
                    )
                    TvPlayerButton(TvPlayerIcons.Forward, Strings.skipForwardLabel(skipForwardSeconds), actions.onSkipForward, label = skipForwardSeconds.toString())
                    if (hasTrackChoices) {
                        TvPlayerButton(
                            icon = TvPlayerIcons.Subtitles,
                            description = Strings.audioAndSubtitles,
                            onClick = actions.onOpenTracks,
                            modifier = Modifier.focusRequester(focus.tracks),
                            label = Strings.audioAndSubtitles,
                        )
                    }
                }
            }
        }
    }
}
