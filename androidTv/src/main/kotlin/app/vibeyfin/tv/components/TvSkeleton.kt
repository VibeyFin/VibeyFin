package app.vibeyfin.tv.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.semantics.clearAndSetSemantics
import app.vibeyfin.app.theme.VibeyFinTokens

/** Draws the real view as a grey block of its own size, takes no focus and says nothing to a screen reader: a skeleton is the real view with placeholder data. */
@Composable
internal fun Modifier.tvSkeleton(shape: Shape = RoundedCornerShape(VibeyFinTokens.Radius.artwork)): Modifier {
    val fill: Color = VibeyFinTokens.Colors.surface2

    return this
        .focusProperties { canFocus = false }
        .clearAndSetSemantics {}
        .drawWithContent {
            val size: Size = this.size

            drawOutline(shape.createOutline(size, layoutDirection, this), fill)
        }
}
