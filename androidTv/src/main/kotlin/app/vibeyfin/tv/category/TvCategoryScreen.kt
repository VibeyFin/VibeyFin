package app.vibeyfin.tv.category

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.tv.components.TvButton
import app.vibeyfin.tv.components.TvPosterGrid
import app.vibeyfin.tv.components.TvRow
import app.vibeyfin.tv.components.TvSideMargin
import app.vibeyfin.tv.components.TvSidePanel
import app.vibeyfin.tv.components.TvVerticalMargin
import app.vibeyfin.tv.components.tvFocusBlocked
import app.vibeyfin.tv.components.tvSkeleton
import app.vibeyfin.tv.home.requestFocusWhenReady
import app.vibeyfin.tv.theme.TvType
import app.vibeyfin.ui.common.Placeholders
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.filtered.FilteredListUiState
import app.vibeyfin.ui.filtered.ListChip
import app.vibeyfin.ui.filtered.ListChipKind
import app.vibeyfin.ui.filtered.ListSheet
import app.vibeyfin.ui.filtered.ListSheetKind
import app.vibeyfin.ui.filtered.TvCategoryPhase
import app.vibeyfin.ui.filtered.tvCategoryButtonsPending
import app.vibeyfin.ui.filtered.tvCategoryPhase
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

private const val SKELETON_POSTERS: Int = 28
private const val REFRESHING_ALPHA: Float = 0.45f
private const val MESSAGE_WIDTH_DP: Int = 520

private val SHEET_GROW_ROOM: Dp = 6.dp

@Composable
internal fun TvCategoryScreen(title: String, state: FilteredListUiState, actions: TvCategoryActions) {
    val registry: TvCategoryFocusRegistry = remember { TvCategoryFocusRegistry() }
    val gridState: LazyGridState = rememberLazyGridState()
    val phase: TvCategoryPhase = tvCategoryPhase(state)
    val buttonsPending: Boolean = tvCategoryButtonsPending(state)
    val driver: TvCategoryFocusDriver = remember(registry, gridState, state.list.items, state.tvChips) { TvCategoryFocusDriver(registry, gridState, state.list.items, state.tvChips) }
    var memory: String? by rememberSaveable { mutableStateOf(null) }
    var hasFocus: Boolean by remember { mutableStateOf(false) }
    var placed: Boolean by remember { mutableStateOf(false) }
    val firstItemId: String? = state.list.items.firstOrNull()?.id
    var shownFirstItemId: String? by remember { mutableStateOf(firstItemId) }
    var returnTo: String? by remember { mutableStateOf(null) }
    val modalOpen: Boolean = state.sheet != null

    LaunchedEffect(phase, buttonsPending, modalOpen, hasFocus, driver) {
        if (modalOpen || (placed && hasFocus)) return@LaunchedEffect

        // The first button to appear takes focus on its own and would cancel a restore that is still moving it.
        withContext(NonCancellable) { driver.restore(phase, memory?.toTvCategoryMemory(), buttonsPending) }
        if (!buttonsPending) placed = true
    }

    LaunchedEffect(firstItemId) {
        if (firstItemId != shownFirstItemId) {
            shownFirstItemId = firstItemId
            gridState.scrollToItem(0)
        }
    }

    LaunchedEffect(modalOpen) {
        if (!modalOpen && placed) {
            withContext(NonCancellable) { driver.restore(phase, returnTo?.toTvCategoryMemory(), buttonsPending) }
        }
    }

    Box(Modifier.fillMaxSize().background(VibeyFinTokens.Colors.bg).onFocusChanged { hasFocus = it.hasFocus }) {
        Column(Modifier.fillMaxSize().tvFocusBlocked(modalOpen || buttonsPending)) {
            TvCategoryHeader(
                title = title,
                chips = state.tvChips,
                pending = buttonsPending,
                registry = registry,
                onChip = { kind ->
                    returnTo = TvCategoryMemory.Chip(kind).encode()
                    actions.onChip(kind)
                },
                onChipFocused = { kind -> memory = TvCategoryMemory.Chip(kind).encode() },
            )
            TvCategoryBody(
                state = state,
                phase = phase,
                registry = registry,
                gridState = gridState,
                actions = actions,
                onPosterFocused = { item -> memory = TvCategoryMemory.Poster(item.id).encode() },
            )
        }
        state.sheet?.let { sheet -> TvCategorySheet(sheet, actions) }
    }
}

@Composable
private fun TvCategoryHeader(
    title: String,
    chips: List<ListChip>,
    pending: Boolean,
    registry: TvCategoryFocusRegistry,
    onChip: (ListChipKind) -> Unit,
    onChipFocused: (ListChipKind) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = TvSideMargin, end = TvSideMargin, top = TvVerticalMargin),
        verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3),
    ) {
        Text(title, style = TvType.title, color = VibeyFinTokens.Colors.ink, maxLines = 1)
        Row(horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2), modifier = Modifier.padding(vertical = VibeyFinTokens.Space.s1)) {
            chips.forEach { chip ->
                TvButton(
                    label = chip.label,
                    onClick = { onChip(chip.kind) },
                    selected = chip.active,
                    modifier = Modifier
                        .focusRequester(registry.chips.getValue(chip.kind))
                        .onFocusChanged { if (it.hasFocus) onChipFocused(chip.kind) }
                        .then(if (pending) Modifier.tvSkeleton(RoundedCornerShape(50)) else Modifier),
                )
            }
        }
    }
}

@Composable
private fun TvCategoryBody(
    state: FilteredListUiState,
    phase: TvCategoryPhase,
    registry: TvCategoryFocusRegistry,
    gridState: LazyGridState,
    actions: TvCategoryActions,
    onPosterFocused: (MediaItem) -> Unit,
) {
    when (phase) {
        TvCategoryPhase.Loading -> TvPosterGrid(
            items = Placeholders.posterTiles(SKELETON_POSTERS),
            onOpen = {},
            onFocused = {},
            skeleton = true,
        )

        TvCategoryPhase.Content -> TvPosterGrid(
            items = state.list.items,
            onOpen = actions.onOpen,
            onFocused = onPosterFocused,
            modifier = Modifier.alpha(if (state.list.refreshing) REFRESHING_ALPHA else 1f),
            state = gridState,
            focusRequesterFor = { item -> registry.poster(item.id) },
            onNearEnd = actions.onLoadMore,
            footer = if (state.list.loadMoreFailed) {
                { TvLoadMoreFailed(actions.onRetry, registry.tryAgain) }
            } else {
                null
            },
        )

        TvCategoryPhase.Empty -> Text(
            text = state.list.emptyText,
            style = TvType.body,
            color = VibeyFinTokens.Colors.inkMuted,
            modifier = Modifier.padding(horizontal = TvSideMargin, vertical = VibeyFinTokens.Space.s4).width(MESSAGE_WIDTH_DP.dp),
        )

        TvCategoryPhase.Failed -> TvCategoryFailed(state.list.message.orEmpty(), actions.onRetry, registry.tryAgain)
    }
}

@Composable
private fun TvCategoryFailed(message: String, onRetry: () -> Unit, tryAgain: FocusRequester) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = TvSideMargin),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3, Alignment.CenterVertically),
    ) {
        Text(message, style = TvType.body, color = VibeyFinTokens.Colors.ink, textAlign = TextAlign.Center, modifier = Modifier.width(MESSAGE_WIDTH_DP.dp))
        TvButton(Strings.tryAgain, onRetry, primary = true, modifier = Modifier.focusRequester(tryAgain))
    }
}

@Composable
private fun TvLoadMoreFailed(onRetry: () -> Unit, tryAgain: FocusRequester) {
    Row(Modifier.fillMaxWidth().padding(vertical = VibeyFinTokens.Space.s3), horizontalArrangement = Arrangement.Center) {
        TvButton(Strings.tryAgain, onRetry, modifier = Modifier.focusRequester(tryAgain))
    }
}

@Composable
private fun TvCategorySheet(sheet: ListSheet, actions: TvCategoryActions) {
    TvSidePanel(title = sheet.title, onDismiss = actions.onDismissSheet) {
        when {
            sheet.loading -> Text(Strings.loadingPage, style = TvType.body, color = VibeyFinTokens.Colors.inkMuted)
            sheet.message != null -> TvSheetFailed(sheet.message.orEmpty(), actions.onRetrySheet)
            else -> TvSheetRows(sheet, actions.onPick)
        }
    }
}

@Composable
private fun TvSheetFailed(message: String, onRetry: () -> Unit) {
    val first: FocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { first.requestFocusWhenReady() }
    Text(message, style = TvType.body, color = VibeyFinTokens.Colors.inkMuted)
    TvRow(Strings.tryAgain, onRetry, Modifier.focusRequester(first))
}

@Composable
private fun TvSheetRows(sheet: ListSheet, onPick: (String) -> Unit) {
    val selectedIndex: Int = remember(sheet.kind) { sheet.rows.indexOfFirst { it.selected }.coerceAtLeast(0) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
    val start: FocusRequester = remember { FocusRequester() }

    LaunchedEffect(sheet.kind) { start.requestFocusWhenReady() }

    LazyColumn(state = listState, contentPadding = PaddingValues(SHEET_GROW_ROOM), verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2)) {
        itemsIndexed(sheet.rows, key = { _, row -> row.id }) { index, row ->
            TvRow(
                title = row.label,
                onClick = { onPick(row.id) },
                modifier = if (index == selectedIndex) Modifier.focusRequester(start) else Modifier,
                subtitle = row.detail.takeIf { sheet.kind == ListSheetKind.Sort },
                selected = row.selected,
            )
        }
    }
}
