package app.vibeyfin.tv.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.ThemeColors
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.domain.model.CastMember
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.tv.components.TvArtwork
import app.vibeyfin.tv.components.TvButton
import app.vibeyfin.tv.components.TvCardGap
import app.vibeyfin.tv.components.TvCardStyle
import app.vibeyfin.tv.components.TvMediaRow
import app.vibeyfin.tv.components.TvSideMargin
import app.vibeyfin.tv.components.tvKeepInView
import app.vibeyfin.tv.theme.TvType
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.home.CardPicture
import app.vibeyfin.ui.home.MediaRow
import app.vibeyfin.ui.home.cardPicture
import app.vibeyfin.ui.item.EpisodeList
import app.vibeyfin.ui.item.ItemUiState
import app.vibeyfin.ui.item.SeasonsState
import app.vibeyfin.ui.item.seasonLabel
import coil3.compose.AsyncImage

internal enum class TvRowKind(val style: TvCardStyle) { Posters(TvCardStyle.Poster), Extras(TvCardStyle.Wide) }

private const val FOCUSED_SCALE: Float = 1.06f
private const val EPISODE_TITLE_LINES: Int = 2
private const val CAST_NAME_LINES: Int = 2
private const val PLACEHOLDER_EPISODES: Int = 4

private val GrowRoom: Dp = 12.dp
private val CastTileWidth: Dp = 96.dp
private val CastPicture: Dp = 72.dp
private val FocusOutline: Dp = 3.dp
private val ProgressHeight: Dp = 4.dp
private val WatchedIcon: Dp = 16.dp

internal fun LazyListScope.mediaRow(key: String, row: MediaRow?, kind: TvRowKind, onOpen: (MediaItem) -> Unit, onRetry: () -> Unit) {
    val shown: MediaRow = row ?: return

    when {
        shown.message != null && shown.items.isEmpty() -> item(key = key) { TvRowFailure(shown.title, shown.message.orEmpty(), onRetry) }
        shown.items.isNotEmpty() -> item(key = key) { TvMediaRow(shown.title, shown.items, kind.style, onOpen, onFocused = {}, modifier = Modifier.tvKeepInView()) }
    }
}

internal fun LazyListScope.castRow(item: MediaItem) {
    item(key = "cast") {
        Column(Modifier.tvKeepInView()) {
            RowTitle(Strings.cast)
            LazyRow(
                contentPadding = PaddingValues(horizontal = TvSideMargin, vertical = GrowRoom),
                horizontalArrangement = Arrangement.spacedBy(TvCardGap),
            ) {
                items(item.cast.distinctBy { member -> member.id }, key = { member -> member.id }) { member -> TvCastTile(member) }
            }
        }
    }
}

internal fun LazyListScope.seasonsAndEpisodes(state: ItemUiState, actions: TvItemActions) {
    val seasons: SeasonsState = state.seasons

    when {
        seasons.message != null -> item(key = "seasons-failed") { TvRowFailure(Strings.itemSectionEpisodes, seasons.message.orEmpty(), actions.onRetrySeasons) }
        seasons.seasons.size > 1 -> item(key = "seasons") { TvSeasonChips(state, actions.onSelectSeason) }
    }
    if (seasons.seasons.isNotEmpty() && seasons.message == null) {
        item(key = "episodes") { TvEpisodes(state, actions) }
    }
}

@Composable
private fun TvSeasonChips(state: ItemUiState, onSelect: (String) -> Unit) {
    val selectedChip: FocusRequester = remember { FocusRequester() }

    LazyRow(
        modifier = Modifier.focusRestorer(selectedChip).tvKeepInView(),
        contentPadding = PaddingValues(horizontal = TvSideMargin, vertical = GrowRoom),
        horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2),
    ) {
        items(state.seasons.seasons, key = { season -> season.id }) { season ->
            val chosen: Boolean = season.id == state.seasons.selectedId

            TvButton(
                label = season.seasonLabel,
                onClick = { if (!chosen) onSelect(season.id) },
                selected = chosen,
                modifier = Modifier
                    .then(if (chosen) Modifier.focusRequester(selectedChip) else Modifier)
                    .onFocusChanged { focus -> if (focus.hasFocus && !chosen) onSelect(season.id) },
            )
        }
    }
}

@Composable
private fun TvEpisodes(state: ItemUiState, actions: TvItemActions) {
    val episodes: EpisodeList = state.seasons.episodes

    Column(Modifier.tvKeepInView()) {
        RowTitle(Strings.itemSectionEpisodes)
        when {
            episodes.message != null && episodes.items.isEmpty() -> TvInlineFailure(episodes.message.orEmpty(), actions.onRetryEpisodes)

            episodes.items.isEmpty() && !episodes.loading -> Text(Strings.noEpisodes, style = TvType.body, color = VibeyFinTokens.Colors.inkMuted, modifier = Modifier.padding(horizontal = TvSideMargin))

            episodes.items.isEmpty() -> TvEpisodePlaceholders()

            else -> LazyRow(
                contentPadding = PaddingValues(horizontal = TvSideMargin, vertical = GrowRoom),
                horizontalArrangement = Arrangement.spacedBy(TvCardGap),
            ) {
                items(episodes.items, key = { episode -> episode.id }) { episode ->
                    TvEpisodeCard(episode, onClick = { actions.onPlay(episode.id, false) })
                }
            }
        }
    }
}

@Composable
private fun TvEpisodePlaceholders() {
    val style: TvCardStyle = TvCardStyle.Wide

    LazyRow(
        contentPadding = PaddingValues(horizontal = TvSideMargin, vertical = GrowRoom),
        horizontalArrangement = Arrangement.spacedBy(TvCardGap),
        userScrollEnabled = false,
    ) {
        items(PLACEHOLDER_EPISODES) {
            Box(Modifier.width(style.width).height(style.width / style.aspectRatio).background(VibeyFinTokens.Colors.surface2, RoundedCornerShape(VibeyFinTokens.Radius.artwork)))
        }
    }
}

@Composable
private fun TvEpisodeCard(episode: MediaItem, onClick: () -> Unit) {
    val colors: ThemeColors = VibeyFinTokens.Colors
    val style: TvCardStyle = TvCardStyle.Wide
    val shape: RoundedCornerShape = RoundedCornerShape(VibeyFinTokens.Radius.artwork)
    val picture: CardPicture = episode.cardPicture(style.artwork).copy(aspectRatio = style.aspectRatio)
    val tag: String? = Strings.episodeTag(episode.seasonNumber, episode.episodeNumber)

    Column(Modifier.width(style.width), verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2)) {
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = ClickableSurfaceDefaults.shape(shape),
            colors = ClickableSurfaceDefaults.colors(containerColor = colors.surface2, focusedContainerColor = colors.surface2, pressedContainerColor = colors.surface2),
            scale = ClickableSurfaceDefaults.scale(focusedScale = FOCUSED_SCALE),
            border = ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(FocusOutline, colors.focus), shape = shape)),
        ) {
            Box {
                TvArtwork(picture, episode.title, Modifier.fillMaxWidth())
                episode.progress?.let { progress -> TvEpisodeProgress(progress, Modifier.align(Alignment.BottomStart)) }
                if (episode.played) Icon(Icons.Filled.Check, contentDescription = null, tint = colors.ink, modifier = Modifier.align(Alignment.TopEnd).padding(VibeyFinTokens.Space.s1).size(WatchedIcon))
            }
        }
        Column {
            tag?.let { Text(it, style = TvType.meta, color = colors.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            Text(episode.title, style = TvType.meta, color = colors.ink, minLines = EPISODE_TITLE_LINES, maxLines = EPISODE_TITLE_LINES, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun TvEpisodeProgress(progress: Float, modifier: Modifier) {
    val colors: ThemeColors = VibeyFinTokens.Colors

    Box(modifier.fillMaxWidth().height(ProgressHeight).background(colors.scrim)) {
        Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(ProgressHeight).background(colors.spark))
    }
}

@Composable
private fun TvCastTile(member: CastMember) {
    val colors: ThemeColors = VibeyFinTokens.Colors

    Column(
        modifier = Modifier.width(CastTileWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s1),
    ) {
        Surface(
            onClick = {},
            modifier = Modifier.size(CastPicture),
            shape = ClickableSurfaceDefaults.shape(CircleShape),
            colors = ClickableSurfaceDefaults.colors(containerColor = colors.surface2, focusedContainerColor = colors.surface2, pressedContainerColor = colors.surface2),
            scale = ClickableSurfaceDefaults.scale(focusedScale = FOCUSED_SCALE),
            border = ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(FocusOutline, colors.focus), shape = CircleShape)),
        ) {
            Box(Modifier.size(CastPicture), contentAlignment = Alignment.Center) {
                Text(member.name.take(1).uppercase(), style = TvType.title, color = colors.inkMuted)
                member.imageUrl?.let { url -> AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(CastPicture)) }
            }
        }
        Text(member.name, style = TvType.meta, color = colors.ink, textAlign = TextAlign.Center, maxLines = CAST_NAME_LINES, overflow = TextOverflow.Ellipsis, minLines = CAST_NAME_LINES)
        member.role?.let { role -> Text(role, style = TvType.meta, color = colors.inkMuted, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

@Composable
private fun RowTitle(title: String) {
    Text(title, style = TvType.heading, color = VibeyFinTokens.Colors.ink, maxLines = 1, modifier = Modifier.padding(start = TvSideMargin, bottom = VibeyFinTokens.Space.s1))
}

@Composable
private fun TvRowFailure(title: String, message: String, onRetry: () -> Unit) {
    Column {
        RowTitle(title)
        TvInlineFailure(message, onRetry)
    }
}

@Composable
private fun TvInlineFailure(message: String, onRetry: () -> Unit) {
    Column(Modifier.padding(horizontal = TvSideMargin, vertical = GrowRoom), verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2)) {
        Text(message, style = TvType.body, color = VibeyFinTokens.Colors.inkMuted)
        TvButton(Strings.tryAgain, onRetry)
    }
}
