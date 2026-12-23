package app.vibeyfin.tv.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.vibeyfin.domain.model.MediaItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val LOAD_MORE_AHEAD: Int = 21
private const val SNAP_TOLERANCE_PX: Float = 2f

private val RowGap: Dp = 28.dp
private val GrowRoom: Dp = 12.dp

/**
 * Posters at their own width, a row at a time: the row that takes focus is scrolled to the top edge, so no row is left cut off above.
 * The grid is lazy, so a library of hundreds loads and draws only the rows on screen. [footer] sits under the last row.
 */
@Composable
internal fun TvPosterGrid(
    items: List<MediaItem>,
    onOpen: (MediaItem) -> Unit,
    onFocused: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    style: TvCardStyle = TvCardStyle.Poster,
    state: LazyGridState = rememberLazyGridState(),
    focusRequesterFor: (MediaItem) -> FocusRequester? = { null },
    onNearEnd: () -> Unit = {},
    skeleton: Boolean = false,
    footer: (@Composable () -> Unit)? = null,
) {
    val scope: CoroutineScope = rememberCoroutineScope()
    val topPaddingPx: Float = with(LocalDensity.current) { GrowRoom.toPx() }
    val nearEnd: () -> Unit by rememberUpdatedState(onNearEnd)

    LaunchedEffect(state, items.size) {
        snapshotFlow { state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .distinctUntilChanged()
            .collect { last -> if (last >= items.size - LOAD_MORE_AHEAD) nearEnd() }
    }

    LazyVerticalGrid(
        columns = GridCells.FixedSize(style.width),
        state = state,
        userScrollEnabled = !skeleton,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = TvSideMargin, end = TvSideMargin, top = GrowRoom, bottom = TvVerticalMargin),
        horizontalArrangement = Arrangement.spacedBy(TvCardGap),
        verticalArrangement = Arrangement.spacedBy(RowGap),
    ) {
        itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
            TvPosterCard(
                item = item,
                style = style,
                onClick = { onOpen(item) },
                onFocused = {
                    onFocused(item)
                    scope.snapRowToTop(state, index, topPaddingPx)
                },
                modifier = Modifier.fillMaxWidth().then(focusRequesterFor(item)?.let { requester -> Modifier.focusRequester(requester) } ?: Modifier),
                skeleton = skeleton,
            )
        }
        footer?.let { content -> item(key = "footer", span = { GridItemSpan(maxLineSpan) }) { content() } }
    }
}

private fun CoroutineScope.snapRowToTop(state: LazyGridState, index: Int, topPaddingPx: Float) {
    val focused: LazyGridItemInfo = state.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index } ?: return

    if (abs(focused.offset.y - topPaddingPx) > SNAP_TOLERANCE_PX) launch { state.animateScrollToItem(index) }
}
