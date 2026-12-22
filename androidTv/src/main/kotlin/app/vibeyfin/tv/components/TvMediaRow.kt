package app.vibeyfin.tv.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.tv.theme.TvType

internal val TvCardGap: Dp = 12.dp

private val GrowRoom: Dp = 6.dp
private val TitleGap: Dp = 2.dp

/**
 * The row runs edge to edge: the first card sits on the safe margin and the next one peeks in at the trailing edge.
 * The vertical padding is the room a focused card grows into, and the row returns focus to the card it last held.
 */
@Composable
internal fun TvMediaRow(
    title: String,
    items: List<MediaItem>,
    style: TvCardStyle,
    onOpen: (MediaItem) -> Unit,
    onFocused: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    focusRequesterFor: (MediaItem) -> FocusRequester? = { null },
    captionOf: (MediaItem) -> String = { item -> item.title },
    subtitleOf: (MediaItem) -> String? = { null },
    skeleton: Boolean = false,
) {
    Column(modifier = modifier.fillMaxWidth().padding(bottom = GrowRoom)) {
        Text(
            text = title,
            style = TvType.heading,
            color = VibeyFinTokens.Colors.ink,
            maxLines = 1,
            modifier = Modifier.padding(start = TvSideMargin, bottom = TitleGap).then(if (skeleton) Modifier.tvSkeleton() else Modifier),
        )
        LazyRow(
            state = listState,
            userScrollEnabled = !skeleton,
            modifier = Modifier.focusRestorer(),
            contentPadding = PaddingValues(horizontal = TvSideMargin, vertical = GrowRoom),
            horizontalArrangement = Arrangement.spacedBy(TvCardGap),
        ) {
            items(items, key = { item -> item.id }) { item ->
                TvPosterCard(
                    item = item,
                    style = style,
                    onClick = { onOpen(item) },
                    onFocused = { onFocused(item) },
                    modifier = Modifier.width(style.width).then(focusRequesterFor(item)?.let { requester -> Modifier.focusRequester(requester) } ?: Modifier),
                    caption = captionOf(item),
                    subtitle = subtitleOf(item),
                    skeleton = skeleton,
                )
            }
        }
    }
}
