package app.vibeyfin.tv

import android.graphics.drawable.ColorDrawable
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.vibeyfin.app.LocalNetworkPermissionGate
import app.vibeyfin.app.theme.ThemePalettes
import app.vibeyfin.app.theme.rememberHighContrast
import app.vibeyfin.tv.navigation.TvNavHost
import app.vibeyfin.tv.theme.TvTheme
import app.vibeyfin.ui.theme.ThemeViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
internal fun TvApp() {
    val themeViewModel: ThemeViewModel = koinViewModel()
    val themeId: String by themeViewModel.themeId.collectAsStateWithLifecycle()
    val highContrast: Boolean = rememberHighContrast()

    // The window shows behind every screen, so it follows the theme too
    LocalActivity.current?.let { activity ->
        SideEffect { activity.window.setBackgroundDrawable(ColorDrawable(ThemePalettes.byId(themeId, highContrast).bg.toArgb())) }
    }

    TvTheme(themeId = themeId, highContrast = highContrast) {
        LocalNetworkPermissionGate { TvNavHost() }
    }
}
