package app.vibeyfin.tv.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.tv.material3.ColorScheme
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme
import app.vibeyfin.app.theme.LocalThemeColors
import app.vibeyfin.app.theme.ThemeColors
import app.vibeyfin.app.theme.ThemePalettes

private fun colorSchemeFor(colors: ThemeColors): ColorScheme = with(colors) {
    darkColorScheme(
        primary = action,
        onPrimary = onAction,
        primaryContainer = tonal,
        onPrimaryContainer = onTonal,
        secondary = onTonal,
        onSecondary = tonal,
        secondaryContainer = tonal,
        onSecondaryContainer = onTonal,
        tertiary = spark,
        onTertiary = onSpark,
        tertiaryContainer = sparkSoft,
        onTertiaryContainer = onSparkSoft,
        background = bg,
        onBackground = ink,
        surface = bg,
        onSurface = ink,
        surfaceVariant = surface3,
        onSurfaceVariant = inkMuted,
        error = danger,
        onError = bg,
        errorContainer = surface3,
        onErrorContainer = danger,
        border = lineStrong,
        borderVariant = line,
        scrim = scrim,
    )
}

@Composable
internal fun TvTheme(themeId: String?, highContrast: Boolean, content: @Composable () -> Unit) {
    val colors: ThemeColors = remember(themeId, highContrast) { ThemePalettes.byId(themeId, highContrast) }

    MaterialTheme(colorScheme = remember(colors) { colorSchemeFor(colors) }) {
        CompositionLocalProvider(LocalThemeColors provides colors, content = content)
    }
}
