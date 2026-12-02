package app.vibeyfin.app.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.vibeyfin.app.components.DownloadedBadge
import app.vibeyfin.app.components.PlaybackProgressBar
import app.vibeyfin.app.components.WatchedBadge
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.home.CardMarks
import app.vibeyfin.ui.settings.HomeRowLookEntry

private const val PREVIEW_CARDS: Int = 4
private const val WIDE_ASPECT: Float = 16f / 9f
private const val POSTER_ASPECT: Float = 2f / 3f
private val TitleLineHeight: Dp = 10.dp

/** The row as it will look, drawn with grey sample cards: their shape, size, titles and marks follow the row's look as it changes. */
@Composable
internal fun RowLookPreview(entry: HomeRowLookEntry) {
    val width: Dp = VibeyFinTokens.Size.posterWidth * entry.previewWidthScale
    val aspect: Float = if (entry.previewWide) WIDE_ASPECT else POSTER_ASPECT

    SectionCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(VibeyFinTokens.Space.s4)
                .clearAndSetSemantics { contentDescription = Strings.homeRowPreview },
            verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3),
        ) {
            Text(entry.title, style = MaterialTheme.typography.titleMedium, color = VibeyFinTokens.Colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(Modifier.horizontalScroll(rememberScrollState(), enabled = false), horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3)) {
                repeat(PREVIEW_CARDS) { index -> SampleCard(entry.previewMarks(index), width, aspect) }
            }
        }
    }
}

@Composable
private fun SampleCard(marks: CardMarks, width: Dp, aspect: Float) {
    Column(Modifier.width(width), verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(aspect)
                .clip(RoundedCornerShape(VibeyFinTokens.Radius.artwork))
                .background(VibeyFinTokens.Colors.surface3),
        ) {
            if (marks.watched) WatchedBadge(Modifier.align(Alignment.TopEnd).padding(VibeyFinTokens.Space.s2))
            if (marks.downloaded) DownloadedBadge(Modifier.align(Alignment.TopStart).padding(VibeyFinTokens.Space.s2))
            marks.rating?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.labelSmall,
                    color = VibeyFinTokens.Colors.ink,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(VibeyFinTokens.Space.s2)
                        .clip(RoundedCornerShape(VibeyFinTokens.Radius.artwork))
                        .background(VibeyFinTokens.Colors.scrim)
                        .padding(horizontal = VibeyFinTokens.Space.s2, vertical = 2.dp),
                )
            }
            marks.progress?.let { PlaybackProgressBar(it, Modifier.align(Alignment.BottomStart)) }
        }
        if (marks.showsTitle) {
            Box(
                Modifier
                    .fillMaxWidth(fraction = 0.8f)
                    .height(TitleLineHeight)
                    .clip(RoundedCornerShape(TitleLineHeight / 2))
                    .background(VibeyFinTokens.Colors.surface3),
            )
        }
    }
}
