package app.vibeyfin.tv.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.vibeyfin.app.theme.VibeyFinTokens

/** Stands in for a screen a later lane builds; it draws the background and nothing else. */
@Composable
internal fun TvPlaceholderDestination() {
    Box(Modifier.fillMaxSize().background(VibeyFinTokens.Colors.bg))
}
