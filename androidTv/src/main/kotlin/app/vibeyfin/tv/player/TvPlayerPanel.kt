package app.vibeyfin.tv.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.tv.components.TvRow
import app.vibeyfin.tv.home.requestFocusWhenReady
import app.vibeyfin.tv.theme.TvType
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.playback.TrackOption

private val PanelWidth = 320.dp

private sealed interface PanelEntry {
    data class Heading(val text: String) : PanelEntry

    data class Audio(val option: TrackOption) : PanelEntry

    data class Subtitle(val option: TrackOption) : PanelEntry
}

private fun entries(audio: List<TrackOption>, subtitles: List<TrackOption>): List<PanelEntry> = buildList {
    if (audio.isNotEmpty()) {
        add(PanelEntry.Heading(Strings.audio))
        audio.forEach { add(PanelEntry.Audio(it)) }
    }
    if (subtitles.isNotEmpty()) {
        add(PanelEntry.Heading(Strings.subtitles))
        subtitles.forEach { add(PanelEntry.Subtitle(it)) }
    }
}

private fun PanelEntry.isSelectedAudio(): Boolean = this is PanelEntry.Audio && option.selected

/** Audio then subtitles on the right edge. It opens on the chosen audio track; Back closes it. */
@Composable
internal fun TvPlayerPanel(
    audio: List<TrackOption>,
    subtitles: List<TrackOption>,
    onSelectAudio: (Int) -> Unit,
    onSelectSubtitle: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val rows: List<PanelEntry> = entries(audio, subtitles)
    val opening: FocusRequester = remember { FocusRequester() }
    val startRow: PanelEntry? = rows.firstOrNull { it.isSelectedAudio() } ?: rows.firstOrNull { it !is PanelEntry.Heading }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(Unit) { opening.requestFocusWhenReady() }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
        LazyColumn(
            modifier = Modifier
                .fillMaxHeight()
                .width(PanelWidth)
                .background(VibeyFinTokens.Colors.surface1)
                .padding(horizontal = VibeyFinTokens.Space.s4),
            contentPadding = PaddingValues(vertical = VibeyFinTokens.Space.s7),
            verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2),
        ) {
            items(rows) { entry ->
                when (entry) {
                    is PanelEntry.Heading -> Text(entry.text, style = TvType.heading, color = VibeyFinTokens.Colors.ink, modifier = Modifier.padding(top = VibeyFinTokens.Space.s2))
                    is PanelEntry.Audio -> TvRow(entry.option.label, { onSelectAudio(entry.option.index) }, rowModifier(entry, startRow, opening), selected = entry.option.selected)
                    is PanelEntry.Subtitle -> TvRow(entry.option.label, { onSelectSubtitle(entry.option.index) }, rowModifier(entry, startRow, opening), selected = entry.option.selected)
                }
            }
        }
    }
}

private fun rowModifier(entry: PanelEntry, startRow: PanelEntry?, opening: FocusRequester): Modifier = if (entry == startRow) Modifier.focusRequester(opening) else Modifier
