package app.vibeyfin.app.theme

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/** True while the system asks for more contrast (Android 14 and up: the contrast level above standard). Older versions never do. */
@Composable
fun rememberHighContrast(): Boolean {
    val context: Context = LocalContext.current
    var highContrast: Boolean by remember { mutableStateOf(systemHighContrast(context)) }

    DisposableEffect(context) {
        val uiModeManager: UiModeManager? = context.getSystemService(UiModeManager::class.java)
        val listener: UiModeManager.ContrastChangeListener? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            UiModeManager.ContrastChangeListener { contrast: Float -> highContrast = contrast > 0f }
        } else {
            null
        }

        if (listener != null) uiModeManager?.addContrastChangeListener(ContextCompat.getMainExecutor(context), listener)

        onDispose {
            if (listener != null) uiModeManager?.removeContrastChangeListener(listener)
        }
    }

    return highContrast
}

private fun systemHighContrast(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return false

    return (context.getSystemService(UiModeManager::class.java)?.contrast ?: 0f) > 0f
}
