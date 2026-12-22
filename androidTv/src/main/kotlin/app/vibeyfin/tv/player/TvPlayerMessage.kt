package app.vibeyfin.tv.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.tv.components.TvButton
import app.vibeyfin.tv.components.tvSafeArea
import app.vibeyfin.tv.home.requestFocusWhenReady
import app.vibeyfin.tv.theme.TvType
import app.vibeyfin.ui.common.Strings

private val MessageWidth = 520.dp

/** Why nothing plays, with Try again focused. The player keeps the position it had. */
@Composable
internal fun TvPlayerMessage(title: String, message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val retry: FocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { retry.requestFocusWhenReady() }

    Column(
        modifier = modifier.fillMaxSize().tvSafeArea(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = TvType.title, color = VibeyFinTokens.Colors.ink, textAlign = TextAlign.Center)
        Text(
            message,
            style = TvType.body,
            color = VibeyFinTokens.Colors.inkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = MessageWidth).padding(top = VibeyFinTokens.Space.s2, bottom = VibeyFinTokens.Space.s6),
        )
        TvButton(Strings.tryAgain, onRetry, Modifier.focusRequester(retry), primary = true)
    }
}
