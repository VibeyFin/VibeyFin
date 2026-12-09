package app.vibeyfin.app.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.ui.common.Strings

private const val LOAD_AHEAD = 6

/** An item that takes the grid's whole width: a header, a heading, a row or a footer. */
fun LazyGridScope.fullWidth(key: String, content: @Composable LazyGridItemScope.() -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }, content = content)
}

/** The end of a paged grid: a spinner while the next page comes, or Try again when it didn't. */
fun LazyGridScope.pagingFooter(loadingMore: Boolean, loadMoreFailed: Boolean, onRetry: () -> Unit) {
    if (loadingMore) {
        fullWidth("loading-more") {
            Box(Modifier.fillMaxWidth().padding(VibeyFinTokens.Space.s4), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (loadMoreFailed) fullWidth("load-more-failed") { LoadError(Strings.loadMoreFailed, onRetry) }
}

/** Asks for the next page while the grid's end is in view. */
@Composable
fun LoadMoreNearEnd(gridState: LazyGridState, itemCount: Int, hasMore: Boolean, onLoadMore: () -> Unit) {
    val nearEnd: Boolean by remember(gridState) {
        derivedStateOf {
            val info = gridState.layoutInfo

            (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - LOAD_AHEAD
        }
    }

    // Keyed on the count too: a short page can leave the end in view, which needs another page
    LaunchedEffect(nearEnd, itemCount, hasMore) {
        if (nearEnd && hasMore) onLoadMore()
    }
}

/** How far a page's header has scrolled, for its pinned picture: only while it is the first item in view. */
fun LazyGridState.headerScroll(): () -> Int = { if (firstVisibleItemIndex == 0) firstVisibleItemScrollOffset else 0 }
