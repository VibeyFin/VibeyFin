package app.vibeyfin.tv.start

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import app.vibeyfin.app.components.VibeyFinLogo
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.tv.theme.TvType
import app.vibeyfin.ui.common.Strings

@Composable
internal fun TvLockup(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s6, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VibeyFinLogo(size = 144.dp)
        Text(Strings.appName, color = VibeyFinTokens.Colors.ink, style = TvType.hero.copy(fontSize = 72.sp, lineHeight = 76.sp))
    }
}

/** What shows while the first screen is worked out. */
@Composable
internal fun TvStartScreen() {
    TvLockup(Modifier.fillMaxSize().background(VibeyFinTokens.Colors.bg))
}
