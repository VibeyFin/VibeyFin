package app.vibeyfin.app

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.vibeyfin.app.components.ProvideSkeletonShimmer
import app.vibeyfin.app.navigation.VibeyFinNavHost
import app.vibeyfin.app.theme.ThemePalettes
import app.vibeyfin.app.theme.VibeyFinTheme
import app.vibeyfin.app.theme.rememberHighContrast
import app.vibeyfin.ui.notifications.NotificationOpenViewModel
import app.vibeyfin.ui.quickconnect.QuickConnectLinkViewModel
import app.vibeyfin.ui.theme.ThemeViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
fun VibeyFinApp(notificationOpen: NotificationOpenViewModel, quickConnectLink: QuickConnectLinkViewModel) {
    val themeViewModel: ThemeViewModel = koinViewModel()
    val themeId: String by themeViewModel.themeId.collectAsStateWithLifecycle()
    val highContrast: Boolean = rememberHighContrast()
    val activity: Activity? = LocalActivity.current

    // The window shows behind every screen and through transitions, so it follows the theme too
    SideEffect { activity?.window?.setBackgroundDrawable(ColorDrawable(ThemePalettes.byId(themeId, highContrast).bg.toArgb())) }

    VibeyFinTheme(themeId = themeId, highContrast = highContrast) {
        ProvideSkeletonShimmer {
            LocalNetworkPermissionGate {
                VibeyFinNavHost(notificationOpen, quickConnectLink)
            }
        }
    }
}
