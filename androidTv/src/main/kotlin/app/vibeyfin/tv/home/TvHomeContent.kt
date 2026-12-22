package app.vibeyfin.tv.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.tv.components.TvBackdrop
import app.vibeyfin.tv.components.TvButton
import app.vibeyfin.tv.components.TvCardStyle
import app.vibeyfin.tv.components.TvMediaRow
import app.vibeyfin.tv.components.TvSideMargin
import app.vibeyfin.tv.theme.TvType
import app.vibeyfin.ui.common.Placeholders
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.home.FocusedHeadline
import app.vibeyfin.ui.home.tvCaption

private val HeroHeight: Dp = 282.dp
private val HeadlineTop: Dp = 83.dp
private val HeadlineHeight: Dp = 150.dp
private val HeadlineWidth: Dp = 380.dp
private const val SKELETON_CARDS: Int = 8
private const val SYNOPSIS_LINES: Int = 3

@Composable
internal fun TvHomeHeadline(headline: FocusedHeadline?, modifier: Modifier = Modifier) {
    val colors = VibeyFinTokens.Colors

    Column(modifier = modifier.height(HeadlineHeight).width(HeadlineWidth).padding(start = TvSideMargin), verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s1)) {
        headline?.let {
            Text(it.title, style = TvType.hero, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            it.meta?.let { meta -> Text(meta, style = TvType.meta, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            it.overview?.let { overview -> Text(overview, style = TvType.body, color = colors.ink, maxLines = SYNOPSIS_LINES, overflow = TextOverflow.Ellipsis) }
        }
    }
}

/** The first item of Home's scroll: the focused title's backdrop fading into the page, and its headline over it. It scrolls away with the rows. */
@Composable
internal fun TvHomeHero(imageUrl: String?, headline: FocusedHeadline?) {
    Box(Modifier.fillMaxWidth().height(HeroHeight)) {
        TvBackdrop(imageUrl = imageUrl, modifier = Modifier.fillMaxSize())
        TvHomeHeadline(headline, Modifier.padding(top = HeadlineTop))
    }
}

@Composable
internal fun TvHomeRows(
    rows: List<TvHomeRow>,
    registry: TvHomeFocusRegistry,
    listState: LazyListState,
    onOpen: (MediaItem) -> Unit,
    onFocused: (TvHomeRow.Cards, MediaItem) -> Unit,
    hero: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(state = listState, modifier = modifier, contentPadding = PaddingValues(bottom = VibeyFinTokens.Space.s4)) {
        item(key = "hero") { hero() }
        items(rows, key = { row -> row.key }) { row ->
            when (row) {
                is TvHomeRow.Cards -> TvHomeCardRow(row, registry, onOpen, onFocused)
                is TvHomeRow.Loading -> TvSkeletonRow(row.style)
                is TvHomeRow.Failed -> TvFailedRow(row)
            }
        }
    }
}

@Composable
private fun TvHomeCardRow(row: TvHomeRow.Cards, registry: TvHomeFocusRegistry, onOpen: (MediaItem) -> Unit, onFocused: (TvHomeRow.Cards, MediaItem) -> Unit) {
    TvMediaRow(
        title = row.title,
        items = row.items,
        style = row.style,
        onOpen = onOpen,
        onFocused = { item -> onFocused(row, item) },
        listState = registry.rowState(row.key),
        focusRequesterFor = { item -> registry.card(row.key, item.id) },
        captionOf = { item -> row.continueCards[item.id]?.tvCaption() ?: item.title },
    )
}

@Composable
internal fun TvSkeletonRow(style: TvCardStyle, modifier: Modifier = Modifier) {
    TvMediaRow(
        title = Strings.loadingPage,
        items = Placeholders.posterTiles(SKELETON_CARDS),
        style = style,
        onOpen = {},
        onFocused = {},
        modifier = modifier,
        skeleton = true,
    )
}

@Composable
private fun TvFailedRow(row: TvHomeRow.Failed) {
    val colors = VibeyFinTokens.Colors

    Column(Modifier.fillMaxWidth().padding(horizontal = TvSideMargin, vertical = VibeyFinTokens.Space.s3), verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2)) {
        Text(row.title, style = TvType.heading, color = colors.ink, maxLines = 1)
        Text(row.message, style = TvType.body, color = colors.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        TvButton(Strings.tryAgain, row.retry)
    }
}

@Composable
internal fun TvHomeMessage(title: String, text: String, modifier: Modifier = Modifier, buttons: @Composable () -> Unit) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3, Alignment.CenterVertically)) {
        Text(title, style = TvType.title, color = VibeyFinTokens.Colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(text, style = TvType.body, color = VibeyFinTokens.Colors.inkMuted, textAlign = TextAlign.Center, modifier = Modifier.width(520.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3)) { buttons() }
    }
}
