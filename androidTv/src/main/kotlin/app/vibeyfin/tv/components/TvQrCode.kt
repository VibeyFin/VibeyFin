package app.vibeyfin.tv.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.ui.quickconnect.QrCode
import app.vibeyfin.ui.quickconnect.QrMatrix

private const val QUIET_ZONE_MODULES: Int = 4
private val PanelSize = 148.dp

/** The white action fill and its black label: the same in every theme, which scanners need, and the panel carries its own quiet zone. */
@Composable
internal fun TvQrCode(text: String, modifier: Modifier = Modifier) {
    val matrix: QrMatrix = remember(text) { QrCode.encode(text) }
    val moduleColor: Color = VibeyFinTokens.Colors.onAction

    Canvas(
        modifier = modifier
            .size(PanelSize)
            .background(VibeyFinTokens.Colors.action, RoundedCornerShape(VibeyFinTokens.Radius.artwork))
            .clearAndSetSemantics { },
    ) {
        val modulesAcross: Int = matrix.size + QUIET_ZONE_MODULES * 2
        val modulePixels: Float = (size.minDimension / modulesAcross).toInt().coerceAtLeast(1).toFloat()
        val origin: Float = (size.minDimension - modulePixels * modulesAcross) / 2f + modulePixels * QUIET_ZONE_MODULES

        for (y in 0 until matrix.size) {
            for (x in 0 until matrix.size) {
                if (matrix.isDark(x, y)) {
                    drawRect(moduleColor, Offset(origin + x * modulePixels, origin + y * modulePixels), Size(modulePixels, modulePixels))
                }
            }
        }
    }
}
