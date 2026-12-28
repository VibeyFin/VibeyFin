package app.vibeyfin.tv.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.tv.theme.TvType

private const val FOCUSED_SCALE = 1.06f

/** A full-width choice: a server, or an entry of the profile menu. Selected shows a tick on `spark-soft`. */
@Composable
internal fun TvRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    selected: Boolean = false,
) {
    val colors = VibeyFinTokens.Colors
    val shape: RoundedCornerShape = RoundedCornerShape(VibeyFinTokens.Radius.m3Md)
    val container = if (selected) colors.sparkSoft else colors.surface2
    val content = if (selected) colors.onSparkSoft else colors.ink

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = container,
            contentColor = content,
            focusedContainerColor = if (selected) container else colors.surface3,
            focusedContentColor = content,
            pressedContainerColor = container,
            pressedContentColor = content,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = FOCUSED_SCALE),
        border = ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(2.dp, colors.focus), inset = 2.dp, shape = shape)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = VibeyFinTokens.Space.s4, vertical = VibeyFinTokens.Space.s3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3),
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = TvType.heading, maxLines = 1, overflow = TextOverflow.Ellipsis)
                subtitle?.let { Text(it, style = TvType.meta, color = colors.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            if (selected) Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}
