package app.vibeyfin.ui.theme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.vibeyfin.domain.DevicePreferences
import app.vibeyfin.domain.ProfileSettings
import app.vibeyfin.domain.ThemeIds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** A profile's theme is remembered on the device, so the next launch and "Who's watching?" open in it. */
class ThemeViewModel(
    profileSettings: ProfileSettings,
    private val preferences: DevicePreferences,
    startupReadTimeout: Duration = 2.seconds,
) : ViewModel() {
    // Read before the first frame, so the launch never shows the default theme first.
    private val launchThemeId: String = known(runBlocking { withTimeoutOrNull(startupReadTimeout) { preferences.launchThemeId.first() } })

    val themeId: StateFlow<String> = combine(
        profileSettings.themeId.onEach { id: String? -> if (id != null) remember(id) },
        preferences.launchThemeId,
    ) { profileThemeId: String?, rememberedThemeId: String? -> known(profileThemeId ?: rememberedThemeId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), launchThemeId)

    // Only a head start for the next launch: failing to keep it must not stop the theme from applying.
    private suspend fun remember(id: String) {
        try {
            preferences.setLaunchThemeId(id)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return
        }
    }

    private fun known(id: String?): String = id?.takeIf { it in ThemeIds.all } ?: ThemeIds.DEFAULT

    private companion object {
        const val STOP_TIMEOUT_MS: Long = 5_000
    }
}
