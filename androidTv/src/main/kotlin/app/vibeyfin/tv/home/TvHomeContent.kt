package app.vibeyfin.tv.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.ThemeColors
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.tv.components.TvBackdrop
import app.vibeyfin.tv.components.TvButton
import app.vibeyfin.tv.components.TvCardStyle
import app.vibeyfin.tv.components.TvMediaRow
import app.vibeyfin.tv.components.TvSideMargin
import app.vibeyfin.tv.components.tvSkeleton
import app.vibeyfin.tv.theme.TvType
import app.vibeyfin.ui.common.Placeholders
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.home.FocusedHeadline
import app.vibeyfin.ui.home.focusedHeadline
import app.vibeyfin.ui.home.heroArtUrl
import app.vibeyfin.ui.home.tvCaption

private val HeroHeight: Dp = 330.dp
private val HeadlineTop: Dp = 92.dp
private val HeadlineToButtons: Dp = 16.dp
private val HeadlineHeight: Dp = 134.dp
private val LastRowRoom: Dp = 300.dp
private val DotSize: Dp = 6.dp
private val DotGap: Dp = 6.dp
private val HeadlineWidth: Dp = 380.dp
private const val SKELETON_CARDS: Int = 8
private const val SYNOPSIS_LINES: Int = 3

/** What the hero draws: the slide's headline, then Play, More info and the page dots. A skeleton has no slide and nothing to focus. */
@Composable
internal fun TvHomeHero(
    slides: List<MediaItem>,
    slide: Int,
    registry: TvHomeFocusRegistry,
    skeleton: Boolean,
    onSlide: (Int) -> Unit,
    onPlay: (MediaItem) -> Unit,
    onInfo: (MediaItem) -> Unit,
    onFocused: () -> Unit,
    onUp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors: ThemeColors = VibeyFinTokens.Colors
    val item: MediaItem? = slides.getOrNull(slide).takeUnless { skeleton }
    val headline: FocusedHeadline? = item?.focusedHeadline()
    val label: String = item?.let { Strings.featuredPage(it.title, slide + 1, slides.size) }.orEmpty()
    val pill: Shape = RoundedCornerShape(50)
    val grey: Modifier = if (skeleton) Modifier.tvSkeleton(pill) else Modifier

    Box(modifier.fillMaxWidth().height(HeroHeight).semantics { contentDescription = label }) {
        TvBackdrop(imageUrl = item?.heroArtUrl, modifier = Modifier.fillMaxSize())
        Column(
            Modifier.padding(start = TvSideMargin, top = HeadlineTop).width(HeadlineWidth),
            verticalArrangement = Arrangement.spacedBy(HeadlineToButtons),
        ) {
            Column(Modifier.height(HeadlineHeight), verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s1)) {
                headline?.let {
                    Text(it.title, style = TvType.hero, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    it.meta?.let { meta -> Text(meta, style = TvType.meta, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    it.overview?.let { overview -> Text(overview, style = TvType.body, color = colors.ink, maxLines = SYNOPSIS_LINES, overflow = TextOverflow.Ellipsis) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3), verticalAlignment = Alignment.CenterVertically) {
                TvButton(
                    label = if ((item?.resumePositionMs ?: 0L) > 0L) Strings.resume else Strings.play,
                    onClick = { item?.let(onPlay) },
                    primary = true,
                    modifier = Modifier
                        .focusRequester(registry.heroPlay)
                        .onFocusChanged { if (it.isFocused) onFocused() }
                        .onPreviewKeyEvent { event -> event.goesUp(onUp) || event.pagesFrom(registry.heroInfo, slide, slides.lastIndex, onSlide, forward = false) }
                        .then(grey),
                )
                TvButton(
                    label = Strings.moreInfo,
                    onClick = { item?.let(onInfo) },
                    modifier = Modifier
                        .focusRequester(registry.heroInfo)
                        .onFocusChanged { if (it.isFocused) onFocused() }
                        .onPreviewKeyEvent { event -> event.goesUp(onUp) || event.pagesFrom(registry.heroPlay, slide, slides.lastIndex, onSlide, forward = true) }
                        .then(grey),
                )
                TvHeroDots(count = slides.size.takeUnless { skeleton } ?: 0, current = slide)
            }
        }
    }
}

private fun KeyEvent.goesUp(onUp: () -> Unit): Boolean {
    if (key != Key.DirectionUp) return false
    if (type == KeyEventType.KeyDown) onUp()
    return true
}

private fun KeyEvent.pagesFrom(sibling: FocusRequester, slide: Int, last: Int, onSlide: (Int) -> Unit, forward: Boolean): Boolean {
    val pagingKey: Key = if (forward) Key.DirectionRight else Key.DirectionLeft
    val siblingKey: Key = if (forward) Key.DirectionLeft else Key.DirectionRight

    return when {
        type != KeyEventType.KeyDown -> key == pagingKey || key == siblingKey

        key == pagingKey -> {
            onSlide((if (forward) slide + 1 else slide - 1).coerceIn(0, last.coerceAtLeast(0)))
            true
        }

        key == siblingKey -> {
            sibling.requestFocus()
            true
        }

        else -> false
    }
}

@Composable
private fun TvHeroDots(count: Int, current: Int) {
    val colors: ThemeColors = VibeyFinTokens.Colors

    if (count < 2) return
    Row(Modifier.padding(start = VibeyFinTokens.Space.s2), horizontalArrangement = Arrangement.spacedBy(DotGap)) {
        repeat(count) { index ->
            Box(Modifier.size(DotSize).background(if (index == current) colors.ink else colors.inkSubtle, CircleShape))
        }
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
    LazyColumn(state = listState, modifier = modifier, contentPadding = PaddingValues(bottom = LastRowRoom)) {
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
