package app.vibeyfin.tv.player

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

private const val ICON_SIZE: Float = 24f

// Opaque mask only: Icon's tint supplies the visible colour
private val MaskFill: SolidColor = SolidColor(Color.Gray)

private fun icon(name: String, pathData: String): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = ICON_SIZE,
    viewportHeight = ICON_SIZE,
).addPath(pathData = addPathNodes(pathData), fill = MaskFill).build()

internal object TvPlayerIcons {
    val Play: ImageVector = icon("Play", "M8 5v14l11-7z")
    val Pause: ImageVector = icon("Pause", "M6 19h4V5H6v14zm8-14v14h4V5h-4z")
    val Rewind: ImageVector = icon("Rewind", "M11 18V6l-8.5 6 8.5 6zm.5-6l8.5 6V6l-8.5 6z")
    val Forward: ImageVector = icon("Forward", "M4 18l8.5-6L4 6v12zm9-12v12l8.5-6L13 6z")
    val Subtitles: ImageVector = icon(
        "Subtitles",
        "M20 4H4c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2zM4 12h4v2H4v-2zm10 6H4v-2h10v2zm6 0h-4v-2h4v2zm0-4H10v-2h10v2z",
    )
}
