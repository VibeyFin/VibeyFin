package app.vibeyfin.domain

import app.vibeyfin.domain.model.ProfileRef
import kotlinx.coroutines.flow.first

/** Deletes a download the profile has just watched to the end on this device, when the profile asks for that. */
class WatchedDownloads(private val settings: ProfileSettings, private val downloads: DownloadRepository) {
    suspend fun watched(profile: ProfileRef, itemId: String) {
        if (settings.observe(ProfileSettingDefinitions.AutoCleanWatched).first() == true) downloads.remove(profile, itemId)
    }
}
