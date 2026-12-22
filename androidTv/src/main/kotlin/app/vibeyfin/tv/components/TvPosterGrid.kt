package app.vibeyfin.tv.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.vibeyfin.domain.model.MediaItem

private val RowGap: Dp = 28.dp

/** The grid keeps the safe margin as content padding, so it scrolls to the screen edge; the gaps leave room for a focused card to grow. */
@Composable
internal fun TvPosterGrid(
    items: List<MediaItem>,
    onOpen: (MediaItem) -> Unit,
    onFocused: (MediaItem) -> Unit,
    header: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    style: TvCardStyle = TvCardStyle.Poster,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(style.width),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = TvSideMargin, vertical = TvVerticalMargin),
        horizontalArrangement = Arrangement.spacedBy(TvCardGap),
        verticalArrangement = Arrangement.spacedBy(RowGap),
    ) {
        header?.let { content -> item(span = { GridItemSpan(maxLineSpan) }) { content() } }
        items(items, key = { item -> item.id }) { item ->
            TvPosterCard(item = item, style = style, onClick = { onOpen(item) }, onFocused = { onFocused(item) }, modifier = Modifier.fillMaxWidth())
        }
    }
}
