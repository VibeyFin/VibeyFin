package app.vibeyfin.tv.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.ThemeColors
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.tv.components.TvButton
import app.vibeyfin.tv.components.TvSideMargin
import app.vibeyfin.tv.theme.TvType
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.item.ItemUiState
import app.vibeyfin.ui.item.serverHostedOrNull
import coil3.compose.AsyncImage

private const val TEXT_WIDTH_FRACTION: Float = 0.55f
private const val TITLE_LINES: Int = 2
private const val FACT_LINES: Int = 2
private const val OVERVIEW_LINES: Int = 3

private val HeroMinHeight: Dp = 300.dp
private val ButtonGrowRoom: Dp = 12.dp
private val LogoWidth: Dp = 280.dp
private val LogoHeight: Dp = 96.dp
private val SkeletonTitleWidth: Dp = 280.dp
private val SkeletonFactsWidth: Dp = 200.dp
private val SkeletonFactsHeight: Dp = 14.dp
private val SkeletonOverviewHeight: Dp = 52.dp
private val SkeletonPlayWidth: Dp = 120.dp
private val SkeletonOptionsWidth: Dp = 96.dp
private val SkeletonButtonHeight: Dp = 36.dp

@Composable
internal fun TvItemHero(
    modifier: Modifier,
    state: ItemUiState,
    item: MediaItem,
    playFocus: FocusRequester,
    optionsFocus: FocusRequester,
    onPlay: (startOver: Boolean) -> Unit,
    onPlayTrailer: (String) -> Unit,
    onOptions: () -> Unit,
) {
    val colors: ThemeColors = VibeyFinTokens.Colors
    val facts: String = Strings.factsLine(listOfNotNull(state.badge) + state.facts)
    val trailerId: String? = state.trailer.serverHostedOrNull()?.itemId

    Box(modifier.fillMaxWidth().heightIn(min = HeroMinHeight).padding(horizontal = TvSideMargin), contentAlignment = Alignment.BottomStart) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2)) {
            Column(Modifier.fillMaxWidth(TEXT_WIDTH_FRACTION), verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2)) {
                TvItemTitle(item)
                if (facts.isNotEmpty()) Text(facts, style = TvType.meta, color = colors.inkMuted, maxLines = FACT_LINES, overflow = TextOverflow.Ellipsis)
                item.overview?.takeIf { it.isNotBlank() }?.let { Text(it, style = TvType.body, color = colors.ink, maxLines = OVERVIEW_LINES, overflow = TextOverflow.Ellipsis) }
            }
            Row(
                modifier = Modifier.offset(x = -ButtonGrowRoom).horizontalScroll(rememberScrollState()).padding(horizontal = ButtonGrowRoom, vertical = VibeyFinTokens.Space.s3),
                horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2),
            ) {
                if (state.canPlay) TvButton(state.playLabel, { onPlay(false) }, primary = true, modifier = Modifier.focusRequester(playFocus))
                if (state.canPlay && state.canStartOver) TvButton(Strings.startOver, { onPlay(true) })
                trailerId?.let { TvButton(Strings.trailer, { onPlayTrailer(it) }) }
                TvButton(Strings.options, onOptions, modifier = Modifier.focusRequester(optionsFocus))
            }
        }
    }
}

@Composable
private fun TvItemTitle(item: MediaItem) {
    val logo: String? = item.logoUrl

    if (logo != null) {
        AsyncImage(
            model = logo,
            contentDescription = item.title,
            contentScale = ContentScale.Fit,
            alignment = Alignment.CenterStart,
            modifier = Modifier.width(LogoWidth).heightIn(max = LogoHeight),
        )
    } else {
        Text(item.title, style = TvType.hero, color = VibeyFinTokens.Colors.ink, maxLines = TITLE_LINES, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun TvItemSkeleton() {
    val colors: ThemeColors = VibeyFinTokens.Colors
    val block: Modifier = Modifier.background(colors.surface2, RoundedCornerShape(VibeyFinTokens.Radius.artwork))

    Box(Modifier.fillMaxWidth().heightIn(min = HeroMinHeight).padding(horizontal = TvSideMargin, vertical = VibeyFinTokens.Space.s5), contentAlignment = Alignment.BottomStart) {
        Column(Modifier.fillMaxWidth(TEXT_WIDTH_FRACTION), verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3)) {
            Box(block.width(SkeletonTitleWidth).heightIn(min = SkeletonButtonHeight))
            Box(block.width(SkeletonFactsWidth).heightIn(min = SkeletonFactsHeight))
            Box(block.fillMaxWidth().heightIn(min = SkeletonOverviewHeight))
            Row(horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2)) {
                Box(block.width(SkeletonPlayWidth).heightIn(min = SkeletonButtonHeight))
                Box(block.width(SkeletonOptionsWidth).heightIn(min = SkeletonButtonHeight))
            }
        }
    }
}
