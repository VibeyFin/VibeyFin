package app.vibeyfin.tv.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.app.theme.animationsEnabled
import coil3.compose.AsyncImage

private const val FADE_MS: Int = 400

/** Fills the screen and is not clipped to the safe area; `scrim` darkens the left, where the text sits, and the bottom, where the rows start. */
@Composable
internal fun TvBackdrop(imageUrl: String?, modifier: Modifier = Modifier) {
    val colors = VibeyFinTokens.Colors
    val fadeMs: Int = if (animationsEnabled()) FADE_MS else 0

    Box(modifier.fillMaxSize().background(colors.bg)) {
        Crossfade(targetState = imageUrl, animationSpec = tween(fadeMs), label = "backdrop") { url ->
            if (url != null) {
                AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, alignment = Alignment.TopEnd, modifier = Modifier.fillMaxSize())
            }
        }
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(colors.scrim, colors.scrim.copy(alpha = 0f)))))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(colors.scrim.copy(alpha = 0f), colors.bg))))
    }
}
