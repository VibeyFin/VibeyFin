package app.vibeyfin.tv

import android.graphics.drawable.ColorDrawable
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.vibeyfin.app.LocalNetworkPermissionGate
import app.vibeyfin.app.theme.ThemePalettes
import app.vibeyfin.app.theme.rememberHighContrast
import app.vibeyfin.tv.components.tvBackKey
import app.vibeyfin.tv.navigation.TvNavHost
import app.vibeyfin.tv.theme.TvTheme
import app.vibeyfin.ui.theme.ThemeViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
internal fun TvApp() {
    val themeViewModel: ThemeViewModel = koinViewModel()
    val themeId: String by themeViewModel.themeId.collectAsStateWithLifecycle()
    val highContrast: Boolean = rememberHighContrast()
    val backDispatcher: OnBackPressedDispatcher? = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    // The window shows behind every screen, so it follows the theme too
    LocalActivity.current?.let { activity ->
        SideEffect { activity.window.setBackgroundDrawable(ColorDrawable(ThemePalettes.byId(themeId, highContrast).bg.toArgb())) }
    }

    TvTheme(themeId = themeId, highContrast = highContrast) {
        LocalNetworkPermissionGate {
            Box(Modifier.fillMaxSize().then(backDispatcher?.let { Modifier.tvBackKey(it) } ?: Modifier)) { TvNavHost() }
        }
    }
}
