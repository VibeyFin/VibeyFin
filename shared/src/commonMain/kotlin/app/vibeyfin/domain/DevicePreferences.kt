package app.vibeyfin.domain

import app.vibeyfin.domain.model.ProfileRef
import kotlinx.coroutines.flow.Flow

/** Settings that belong to the device, not to a profile. Per-profile options live in the database. */
interface DevicePreferences {
    /** A UUID generated on first use and kept for the life of the install. */
    suspend fun deviceId(): String

    val lastServerId: Flow<String?>

    /** The profile that was open last, or null when none was or its server changed since. */
    val lastProfile: Flow<ProfileRef?>

    /** When on, "Who's watching?" shows on every start instead of reopening the last profile. */
    val alwaysAskWhoIsWatching: Flow<Boolean>

    /** The "Offline mode" switch: when on, the app uses only its downloads even with a network. Off by default. */
    val offlineMode: Flow<Boolean>

    val appLanguage: Flow<String?>

    /** The theme of the profile opened last, for the launch and "Who's watching?" before a profile is open. Null until one was. */
    val launchThemeId: Flow<String?>

    /** Switching to a different server forgets the last profile, which belonged to the old one. */
    suspend fun setLastServer(serverId: String?)

    suspend fun setLastProfile(profile: ProfileRef)

    suspend fun setAlwaysAskWhoIsWatching(value: Boolean)

    suspend fun setOfflineMode(value: Boolean)

    suspend fun setAppLanguage(tag: String?)

    suspend fun setLaunchThemeId(id: String)

    suspend fun addedSubtitles(serverId: String, itemId: String): Set<String>

    suspend fun setSubtitleAdded(serverId: String, itemId: String, subtitleId: String)
}
