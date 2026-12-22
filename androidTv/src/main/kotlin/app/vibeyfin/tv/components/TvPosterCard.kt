package app.vibeyfin.tv.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.domain.RowArtwork
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.tv.theme.TvType
import app.vibeyfin.ui.home.CardPicture
import app.vibeyfin.ui.home.cardPicture

private const val FOCUSED_SCALE: Float = 1.06f

private val FocusOutline: Dp = 3.dp
private val ProgressHeight: Dp = 4.dp

/** Posters are 2:3 and carry their title in the art; wide cards (Continue watching, episodes) show it underneath. */
internal enum class TvCardStyle(val artwork: RowArtwork, val width: Dp, val aspectRatio: Float) {
    Poster(RowArtwork.Poster, 144.dp, 2f / 3f),
    Wide(RowArtwork.Landscape, 232.dp, 16f / 9f),
}

/** A focused card grows and takes the outline; rows and grids leave the room it grows into. */
@Composable
internal fun TvPosterCard(
    item: MediaItem,
    style: TvCardStyle,
    onClick: () -> Unit,
    onFocused: () -> Unit,
    modifier: Modifier = Modifier.width(style.width),
    caption: String = item.title,
    subtitle: String? = null,
) {
    val colors = VibeyFinTokens.Colors
    val shape: RoundedCornerShape = RoundedCornerShape(VibeyFinTokens.Radius.artwork)
    val picture: CardPicture = item.cardPicture(style.artwork).copy(aspectRatio = style.aspectRatio)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2)) {
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().onFocusChanged { state -> if (state.hasFocus) onFocused() },
            shape = ClickableSurfaceDefaults.shape(shape),
            colors = ClickableSurfaceDefaults.colors(containerColor = colors.surface2, focusedContainerColor = colors.surface2, pressedContainerColor = colors.surface2),
            scale = ClickableSurfaceDefaults.scale(focusedScale = FOCUSED_SCALE),
            border = ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(FocusOutline, colors.focus), shape = shape)),
        ) {
            Box {
                TvArtwork(picture, item.title, Modifier.fillMaxWidth())
                item.progress?.let { progress -> TvProgressBar(progress, Modifier.align(Alignment.BottomStart)) }
            }
        }
        if (style == TvCardStyle.Wide) {
            Text(caption, style = TvType.meta, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            subtitle?.let { Text(it, style = TvType.meta, color = colors.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

@Composable
private fun TvProgressBar(progress: Float, modifier: Modifier) {
    val colors = VibeyFinTokens.Colors

    Box(modifier.fillMaxWidth().height(ProgressHeight).background(colors.scrim)) {
        Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(ProgressHeight).background(colors.spark))
    }
}
