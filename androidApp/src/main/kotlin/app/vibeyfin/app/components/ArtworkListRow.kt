package app.vibeyfin.app.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.vibeyfin.app.navigation.LocalListRatings
import app.vibeyfin.app.navigation.LocalTileLongPress
import app.vibeyfin.app.navigation.SharedPick
import app.vibeyfin.app.navigation.sharedPoster
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.item.factsLine

private val ListPosterWidth: Dp = 64.dp

/** A title as one row of a list: a small poster, its name and its facts, and the watched check. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ArtworkListRow(item: MediaItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val longPress = LocalTileLongPress.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(VibeyFinTokens.Radius.artwork))
            .combinedClickable(
                role = Role.Button,
                onLongClickLabel = if (longPress != null) Strings.showOptions else null,
                onLongClick = longPress?.let { press -> { press(item) } },
                onClick = {
                    SharedPick.itemId = item.id
                    onClick()
                },
            )
            .semantics(mergeDescendants = true) { contentDescription = Strings.cardLabel(item.title, item.year) },
        horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(ListPosterWidth).sharedPoster(item.id, source = true).clip(RoundedCornerShape(VibeyFinTokens.Radius.artwork))) {
            Artwork(url = item.posterUrl, title = item.title, aspectRatio = item.posterAspectRatio, blurHash = item.posterBlurHash, modifier = Modifier.fillMaxWidth())
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s1)) {
            Text(item.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground, maxLines = 2, overflow = TextOverflow.Ellipsis)
            item.factsLine(LocalListRatings.current).takeIf { it.isNotEmpty() }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (item.played) WatchedBadge(Modifier.padding(end = VibeyFinTokens.Space.s2))
    }
}
