package app.vibeyfin.tv.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.tv.theme.TvType

private const val FOCUSED_SCALE: Float = 1.06f

private val ButtonShape: RoundedCornerShape = RoundedCornerShape(50)

/** A control on the player's button row: an icon, with a short label beside it when there is one. */
@Composable
internal fun TvPlayerButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    val colors = VibeyFinTokens.Colors

    Surface(
        onClick = onClick,
        modifier = modifier.semantics { contentDescription = description },
        shape = ClickableSurfaceDefaults.shape(ButtonShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = colors.surface3,
            contentColor = colors.ink,
            focusedContainerColor = colors.surface3,
            focusedContentColor = colors.ink,
            pressedContainerColor = colors.surface3,
            pressedContentColor = colors.ink,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = FOCUSED_SCALE),
        border = ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(2.dp, colors.focus), inset = 2.dp, shape = ButtonShape)),
    ) {
        Row(
            modifier = Modifier.defaultMinSize(minHeight = 36.dp, minWidth = 36.dp).padding(horizontal = VibeyFinTokens.Space.s3, vertical = VibeyFinTokens.Space.s2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2, Alignment.CenterHorizontally),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            label?.let { Text(it, style = TvType.button, maxLines = 1) }
        }
    }
}
