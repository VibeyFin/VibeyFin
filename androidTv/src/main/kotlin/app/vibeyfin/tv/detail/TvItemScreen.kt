package app.vibeyfin.tv.detail

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.domain.ItemSection
import app.vibeyfin.domain.model.ItemKind
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.tv.components.TvBackdrop
import app.vibeyfin.tv.components.TvButton
import app.vibeyfin.tv.components.TvMarginScroll
import app.vibeyfin.tv.components.TvRow
import app.vibeyfin.tv.components.TvScrollMargin
import app.vibeyfin.tv.components.TvSideMargin
import app.vibeyfin.tv.components.TvSidePanel
import app.vibeyfin.tv.components.TvVerticalMargin
import app.vibeyfin.tv.components.tvFocusBlocked
import app.vibeyfin.tv.components.tvKeepInView
import app.vibeyfin.tv.home.requestFocusWhenReady
import app.vibeyfin.tv.theme.TvType
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.item.ItemUiState

@Composable
internal fun TvItemScreen(state: ItemUiState, itemId: String, actions: TvItemActions) {
    val item: MediaItem? = state.item
    val failed: Boolean = !state.loading && item == null

    Box(Modifier.fillMaxSize().background(VibeyFinTokens.Colors.bg)) {
        TvBackdrop(imageUrl = item?.let { it.backdropUrl ?: it.landscapeUrl ?: it.posterUrl })

        when {
            failed -> TvItemFailed(message = state.message.orEmpty(), onRetry = actions.onRetry)
            item == null -> TvItemSkeleton()
            else -> TvItemPage(state = state, item = item, itemId = itemId, actions = actions)
        }
    }
}

private const val ROWS_DIM_ALPHA: Float = 0.86f

private fun LazyListState.rowsDim(): Float {
    val hero: LazyListItemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == 0 } ?: return 1f
    val scrolled: Float = -hero.offset.toFloat() / hero.size.coerceAtLeast(1)
    return scrolled.coerceIn(0f, 1f)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TvItemPage(state: ItemUiState, item: MediaItem, itemId: String, actions: TvItemActions) {
    val playFocus: FocusRequester = remember { FocusRequester() }
    val optionsFocus: FocusRequester = remember { FocusRequester() }
    var optionsOpen: Boolean by rememberSaveable { mutableStateOf(false) }
    var openedOptions: Boolean by remember { mutableStateOf(false) }
    var startFocused: Boolean by remember { mutableStateOf(false) }
    val settled: Boolean = !state.playLoading
    val density: Density = LocalDensity.current

    LaunchedEffect(settled, state.canPlay) {
        if (settled && !startFocused) {
            startFocused = true
            withFrameNanos { }
            if (state.canPlay) playFocus.requestFocusWhenReady() else optionsFocus.requestFocusWhenReady()
        }
    }
    LaunchedEffect(optionsOpen) {
        if (optionsOpen) {
            openedOptions = true
        } else if (openedOptions) {
            optionsFocus.requestFocusWhenReady()
        }
    }

    val listState: LazyListState = rememberLazyListState()
    val scrollSpec: TvMarginScroll = remember { TvMarginScroll(with(density) { TvScrollMargin.toPx() }) }

    val dimColor: Color = VibeyFinTokens.Colors.bg

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().drawBehind { drawRect(dimColor, alpha = listState.rowsDim() * ROWS_DIM_ALPHA) })
        CompositionLocalProvider(LocalBringIntoViewSpec provides scrollSpec) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().tvFocusBlocked(optionsOpen),
                contentPadding = PaddingValues(top = TvVerticalMargin, bottom = TvVerticalMargin),
                verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s4),
            ) {
                item(key = "hero") {
                    TvItemHero(
                        modifier = Modifier.tvKeepInView(),
                        state = state,
                        item = item,
                        playFocus = playFocus,
                        optionsFocus = optionsFocus,
                        onPlay = { startOver -> actions.onPlay(state.playTarget?.id ?: itemId, startOver) },
                        onPlayTrailer = { trailerId -> actions.onPlay(trailerId, false) },
                        onOptions = { optionsOpen = true },
                    )
                }
                sections(state, item, actions)
            }
        }

        if (optionsOpen) {
            TvItemOptions(
                state = state,
                onClose = { optionsOpen = false },
                onTogglePlayed = {
                    actions.onTogglePlayed()
                    optionsOpen = false
                },
                onToggleFavorite = {
                    actions.onToggleFavorite()
                    optionsOpen = false
                },
            )
        }
    }
}

private fun LazyListScope.sections(state: ItemUiState, item: MediaItem, actions: TvItemActions) {
    state.sections.forEach { section ->
        when (section) {
            ItemSection.Episodes -> if (item.kind == ItemKind.Series) seasonsAndEpisodes(state, actions)
            ItemSection.Cast -> if (item.cast.isNotEmpty()) castRow(item)
            ItemSection.Extras -> mediaRow("extras", state.extras, TvRowKind.Extras, actions.onOpen, actions.onRetryExtras)
            ItemSection.Collections -> mediaRow("collections", state.collections, TvRowKind.Posters, actions.onOpen, actions.onRetryCollections)
            ItemSection.MoreLikeThis -> mediaRow("similar", state.similar, TvRowKind.Posters, actions.onOpen, actions.onRetrySimilar)
            ItemSection.TechnicalInfo -> Unit
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvItemOptions(state: ItemUiState, onClose: () -> Unit, onTogglePlayed: () -> Unit, onToggleFavorite: () -> Unit) {
    val first: FocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { first.requestFocusWhenReady() }

    Box(Modifier.fillMaxSize().focusProperties { exit = { FocusRequester.Cancel } }.focusGroup()) {
        TvSidePanel(title = Strings.options, onDismiss = onClose) {
            val firstModifier: Modifier = Modifier.focusRequester(first)

            if (state.canMark) {
                TvRow(state.markLabel, onTogglePlayed, firstModifier)
                TvRow(Strings.myListAction(state.isFavorite), onToggleFavorite)
            } else {
                TvRow(Strings.myListAction(state.isFavorite), onToggleFavorite, firstModifier)
            }
        }
    }
}

@Composable
private fun TvItemFailed(message: String, onRetry: () -> Unit) {
    val retry: FocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { retry.requestFocusWhenReady() }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = TvSideMargin, vertical = TvVerticalMargin),
        verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s4, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message, style = TvType.title, color = VibeyFinTokens.Colors.ink, textAlign = TextAlign.Center)
        TvButton(Strings.tryAgain, onRetry, primary = true, modifier = Modifier.focusRequester(retry))
    }
}
