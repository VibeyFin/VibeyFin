package app.vibeyfin.app.player

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.vibeyfin.R
import app.vibeyfin.app.components.BackButton
import app.vibeyfin.app.components.ChipButton
import app.vibeyfin.app.components.ChipInset
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.app.theme.pageMargin
import app.vibeyfin.domain.TrickplayPreviewSize
import app.vibeyfin.ui.common.Strings
import kotlinx.coroutines.launch

/**
 * The overlay above the video: back and title at the top, play or pause in the middle, the scrubber
 * and the times at the bottom. Everything sits on the scrim, because the video behind can be any
 * color. It draws what it is given and reports what the user does; the player is not known here.
 */
@Composable
fun PlayerControls(
    title: String,
    subtitle: String?,
    positionMs: Long,
    /** How far the player has loaded ahead; drawn as a lighter segment on the scrubber. */
    bufferedMs: Long,
    durationMs: Long,
    playing: Boolean,
    /** Whether there are audio or subtitle tracks to choose from, which adds the button for them. */
    hasTrackChoices: Boolean,
    /** The picture's one badge ("4K", "HDR10"); null shows none. */
    badge: String?,
    /** Whether the centre buttons show: only when there is a stream to control and nothing else is in the middle. */
    showTransport: Boolean,
    /** A run of double-tap skips is showing: only the scrubber stays, so the new position is seen over the video. */
    seeking: Boolean,
    /** The chosen playback speed as a label ("1.5x"), which is also the speed button. */
    speedLabel: String,
    onClose: () -> Unit,
    onTracks: () -> Unit,
    onSpeed: () -> Unit,
    /** Turns the video into a picture-in-picture window; null when the device can't. */
    onPip: (() -> Unit)?,
    onTogglePlay: () -> Unit,
    /** The profile's skip lengths, which pick the numbers on the two skip buttons. */
    skipBackSeconds: Int,
    skipForwardSeconds: Int,
    onSkipBack: () -> Unit,
    onSkipForward: () -> Unit,
    /** The skip buttons show beside Play; off, Play is alone. */
    seekButtons: Boolean = true,
    /** The time at the scrubber's right end is the total length, not the time left. */
    showTotalTime: Boolean = false,
    /** The user is dragging the scrubber, or has let go (false); the controls must not hide meanwhile. */
    onScrubbing: (Boolean) -> Unit,
    onSeek: (Long) -> Unit,
    /** The thumbnails to preview while scrubbing; null shows the timestamp alone. */
    trickplay: TrickplayTiles? = null,
    /** What plays is an episode, so the top bar has Previous and Next. */
    episodeControls: Boolean = false,
    /** The episode before this one ("S1 E1  ·  Northbound"), read with the Previous button; null when it isn't known. */
    previousEpisode: String? = null,
    /** The episode after this one, read with the Next button; null when it isn't known. */
    nextEpisode: String? = null,
    canPlayPrevious: Boolean = false,
    canPlayNext: Boolean = false,
    onPreviousEpisode: () -> Unit = {},
    onNextEpisode: () -> Unit = {},
    /** Five quick taps on the title: the playback stats are switched on or off. */
    onToggleStats: () -> Unit = {},
    /** The Cast button; null while no Cast device is found. */
    cast: CastButton? = null,
    /** The Cast device the video plays on, for the status over the transport; null while it plays here. */
    castingTo: String? = null,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        AnimatedVisibility(!seeking, Modifier.align(Alignment.TopStart), enter = fadeIn(), exit = fadeOut()) {
            TopBar(
                title, subtitle, hasTrackChoices, badge, speedLabel, episodeControls, previousEpisode, nextEpisode,
                canPlayPrevious, canPlayNext, onClose, onPreviousEpisode, onNextEpisode, onTracks, onSpeed, onPip, onToggleStats, cast,
            )
        }

        AnimatedVisibility(showTransport && !seeking, Modifier.align(Alignment.Center), enter = fadeIn(), exit = fadeOut()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s6)) {
                if (seekButtons) SkipButton(R.drawable.ic_fast_rewind, Strings.skipBackLabel(skipBackSeconds), forward = false, onSkipBack)
                PlayPauseButton(playing, onTogglePlay)
                if (seekButtons) SkipButton(R.drawable.ic_fast_forward, Strings.skipForwardLabel(skipForwardSeconds), forward = true, onSkipForward)
            }
        }

        // Above the transport, or the spinner in its place
        if (castingTo != null && !seeking) {
            CastingPill(castingTo, Modifier.align(Alignment.Center).offset(y = -PILL_RISE))
        }

        Scrubber(
            positionMs,
            bufferedMs,
            durationMs,
            trickplay,
            showTotalTime,
            onScrubbing,
            onSeek,
            Modifier.align(Alignment.BottomCenter),
        )
    }
}

private fun scrimBand(atTop: Boolean, scrim: Color): Brush = if (atTop) {
    Brush.verticalGradient(0f to scrim, 0.7f to scrim, 1f to Color.Transparent)
} else {
    Brush.verticalGradient(0f to Color.Transparent, 0.3f to scrim, 1f to scrim)
}

@Composable
private fun TopBar(
    title: String,
    subtitle: String?,
    hasTrackChoices: Boolean,
    badge: String?,
    speedLabel: String,
    episodeControls: Boolean,
    previousEpisode: String?,
    nextEpisode: String?,
    canPlayPrevious: Boolean,
    canPlayNext: Boolean,
    onClose: () -> Unit,
    onPreviousEpisode: () -> Unit,
    onNextEpisode: () -> Unit,
    onTracks: () -> Unit,
    onSpeed: () -> Unit,
    onPip: (() -> Unit)?,
    onToggleStats: () -> Unit,
    cast: CastButton?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(scrimBand(atTop = true, VibeyFinTokens.Colors.scrim))
            .safeDrawingPadding()
            .padding(
                start = pageMargin() - ChipInset,
                end = pageMargin(),
                top = VibeyFinTokens.Space.s2,
                bottom = VibeyFinTokens.Space.s5,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BackButton(onClick = onClose)
        Spacer(Modifier.width(VibeyFinTokens.Space.s3))
        Column(Modifier.weight(1f).onRepeatedTaps(STATS_TAPS, onToggleStats)) {
            if (title.isNotEmpty()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = VibeyFinTokens.Colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Strings.metaLine(subtitle, badge)?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = VibeyFinTokens.Colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (episodeControls) {
            Spacer(Modifier.width(VibeyFinTokens.Space.s3))
            ChipButton(R.drawable.ic_skip_previous, episodeLabel(Strings.previousEpisode, previousEpisode), onPreviousEpisode, enabled = canPlayPrevious)
            Spacer(Modifier.width(VibeyFinTokens.Space.s3))
            ChipButton(R.drawable.ic_skip_next, episodeLabel(Strings.nextEpisode, nextEpisode), onNextEpisode, enabled = canPlayNext)
        }

        Spacer(Modifier.width(VibeyFinTokens.Space.s3))
        TextChipButton(speedLabel, Strings.speed, onSpeed)

        if (onPip != null) {
            Spacer(Modifier.width(VibeyFinTokens.Space.s3))
            ChipButton(R.drawable.ic_pip, Strings.pictureInPicture, onPip)
        }

        if (cast != null) {
            Spacer(Modifier.width(VibeyFinTokens.Space.s3))
            ChipButton(R.drawable.ic_cast, Strings.castButton, cast.onClick, pressed = cast.connected)
        }

        if (hasTrackChoices) {
            Spacer(Modifier.width(VibeyFinTokens.Space.s3))
            ChipButton(
                painterResource(R.drawable.ic_subtitles),
                Strings.audioAndSubtitles,
                onTracks,
            )
        }
    }
}

@Composable
private fun TextChipButton(text: String, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .height(40.dp)
                .widthIn(min = 40.dp)
                .clip(CircleShape)
                .background(VibeyFinTokens.Colors.scrim)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = VibeyFinTokens.Colors.ink,
                modifier = Modifier.semantics { contentDescription = Strings.labelled(description, text) },
            )
        }
    }
}

private fun episodeLabel(description: String, episode: String?): String = episode?.let { Strings.labelled(description, it) } ?: description

@Composable
private fun ChipButton(icon: Int, description: String, onClick: () -> Unit, enabled: Boolean = true, pressed: Boolean = false) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { selected = pressed },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (pressed) VibeyFinTokens.Colors.overlayStrong else VibeyFinTokens.Colors.scrim),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = description,
                tint = VibeyFinTokens.Colors.ink.copy(alpha = if (enabled) 1f else DISABLED_ALPHA),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

// Two arrows on a disc that matches play's; TalkBack reads the seconds
@Composable
private fun SkipButton(icon: Int, description: String, forward: Boolean, onClick: () -> Unit) {
    // Each press nudges the arrows the way they point and springs them back
    val nudge: Animatable<Float, *> = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(VibeyFinTokens.Colors.scrim)
            .clickable(role = Role.Button) {
                onClick()
                scope.launch {
                    nudge.snapTo(if (forward) 1f else -1f)
                    nudge.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = description,
            tint = VibeyFinTokens.Colors.ink,
            modifier = Modifier.size(32.dp).graphicsLayer { translationX = nudge.value * SKIP_NUDGE.toPx() },
        )
    }
}

private val SKIP_NUDGE = 4.dp

// Half the play disc, a gap and half the pill
private val PILL_RISE = 72.dp
private const val DISABLED_ALPHA = 0.38f
private const val STATS_TAPS = 5
private const val TAP_GAP_MS = 500L

private fun Modifier.onRepeatedTaps(count: Int, onTaps: () -> Unit): Modifier = pointerInput(onTaps) {
    var taps = 0
    var last = 0L
    detectTapGestures {
        val now = SystemClock.uptimeMillis()
        taps = if (now - last > TAP_GAP_MS) 1 else taps + 1
        last = now
        if (taps == count) {
            taps = 0
            onTaps()
        }
    }
}

@Composable
private fun PlayPauseButton(playing: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(VibeyFinTokens.Colors.scrim)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play),
            contentDescription = if (playing) Strings.pause else Strings.play,
            tint = VibeyFinTokens.Colors.ink,
            modifier = Modifier.size(36.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Scrubber(
    positionMs: Long,
    bufferedMs: Long,
    durationMs: Long,
    trickplay: TrickplayTiles?,
    showTotalTime: Boolean,
    onScrubbing: (Boolean) -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragged by remember { mutableStateOf<Float?>(null) }
    val known = durationMs > 0
    val shown =
        (dragged ?: positionMs.toFloat()).coerceIn(0f, if (known) durationMs.toFloat() else 1f)
    val shownMs = shown.toLong()
    val sliderState = remember(known, durationMs) {
        SliderState(
            value = if (known) shown else 0f,
            trackRange = 0f..(if (known) durationMs.toFloat() else 1f),
        )
    }

    LaunchedEffect(sliderState, shown, dragged == null) {
        if (dragged == null) sliderState.value = shown
    }

    var thumbnail by remember(trickplay) { mutableStateOf<ImageBitmap?>(null) }
    var thumbnailTile by remember(trickplay) { mutableStateOf<Int?>(null) }

    LaunchedEffect(trickplay, dragged != null, shownMs / 1000) {
        // A frame from another tile must never sit under a new timestamp while that tile loads
        val tile = trickplay?.tileAt(shownMs)

        if (tile != thumbnailTile) thumbnail = null

        thumbnailTile = tile
        thumbnail = if (trickplay != null && dragged != null) trickplay.thumbnail(shownMs) else null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(scrimBand(atTop = false, VibeyFinTokens.Colors.scrim))
            .safeDrawingPadding()
            .padding(horizontal = pageMargin(), vertical = VibeyFinTokens.Space.s2)
            .padding(top = VibeyFinTokens.Space.s4),
    ) {
        BoxWithConstraints {
            Slider(
                state = sliderState,
                onValueChange = {
                    if (dragged == null) onScrubbing(true)
                    dragged = it
                },
                onValueChangeFinished = {
                    dragged?.let { onSeek(it.toLong()) }
                    dragged = null
                    onScrubbing(false)
                },
                enabled = known,
                track = { state ->
                    BufferedTrack(
                        played = fraction(state.value, state.trackRange),
                        buffered = if (known) maxOf(bufferedMs, shownMs).toFloat() / durationMs else 0f,
                        enabled = known,
                    )
                },
                colors = SliderDefaults.colors(
                    thumbColor = VibeyFinTokens.Colors.spark,
                    activeTrackColor = VibeyFinTokens.Colors.spark,
                    inactiveTrackColor = VibeyFinTokens.Colors.progressTrack,
                    disabledThumbColor = VibeyFinTokens.Colors.progressTrack,
                    disabledActiveTrackColor = VibeyFinTokens.Colors.progressTrack,
                    disabledInactiveTrackColor = VibeyFinTokens.Colors.progressTrack,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = Strings.playbackPosition
                        stateDescription = Strings.positionDescription(shownMs, durationMs)
                    },
            )

            val preview: ImageBitmap? = thumbnail

            if (dragged != null && known) {
                val previewSize: TrickplayPreviewSize? = trickplay?.previewSize(maxWidth.value, LocalDensity.current.density)

                if (preview != null && previewSize != null) {
                    ScrubPreview(
                        preview,
                        Strings.clock(shownMs),
                        shown / durationMs,
                        previewSize,
                        Modifier.align(Alignment.TopStart),
                    )
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(Strings.clock(shownMs), style = TimeStyle, color = VibeyFinTokens.Colors.ink)

            if (known) {
                Text(
                    Strings.scrubberEndTime(shownMs, durationMs, showTotalTime),
                    style = TimeStyle,
                    color = VibeyFinTokens.Colors.ink,
                )
            }
        }
    }
}

private val TimeStyle
    @Composable get() = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")

// The buffered segment never ends before the thumb, so it is never seen behind the played part
@Composable
private fun BufferedTrack(played: Float, buffered: Float, enabled: Boolean) {
    val track = VibeyFinTokens.Colors.progressTrack
    val bufferedColor = if (enabled) VibeyFinTokens.Colors.overlayStrong else track
    val playedColor = if (enabled) VibeyFinTokens.Colors.spark else track

    Canvas(Modifier.fillMaxWidth().height(4.dp)) {
        val corner = CornerRadius(size.height / 2)

        fun bar(fraction: Float, color: Color) {
            val width = size.width * fraction.coerceIn(0f, 1f)

            if (width > 0f) drawRoundRect(color, size = Size(width, size.height), cornerRadius = corner)
        }

        bar(1f, track)
        bar(buffered.coerceAtLeast(played), bufferedColor)
        bar(played, playedColor)
    }
}

private fun fraction(value: Float, range: ClosedFloatingPointRange<Float>): Float = if (range.endInclusive > range.start) (value - range.start) / (range.endInclusive - range.start) else 0f
