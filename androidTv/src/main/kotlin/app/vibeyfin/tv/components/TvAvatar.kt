package app.vibeyfin.tv.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.tv.theme.TvType

private const val FOCUSED_SCALE: Float = 1.06f

/** The profile button: a 34 dp round `surface-3` with the profile's initial. */
@Composable
internal fun TvAvatar(initial: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = VibeyFinTokens.Colors

    Surface(
        onClick = onClick,
        modifier = modifier.size(34.dp),
        shape = ClickableSurfaceDefaults.shape(CircleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = colors.surface3,
            contentColor = colors.ink,
            focusedContainerColor = colors.surface3,
            focusedContentColor = colors.ink,
            pressedContainerColor = colors.surface3,
            pressedContentColor = colors.ink,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = FOCUSED_SCALE),
        border = ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(2.dp, colors.focus), inset = 2.dp, shape = CircleShape)),
    ) {
        Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
            Text(initial, style = TvType.button, maxLines = 1)
        }
    }
}
