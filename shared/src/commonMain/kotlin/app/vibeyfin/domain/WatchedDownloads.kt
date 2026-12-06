package app.vibeyfin.domain

import app.vibeyfin.domain.model.ProfileRef

/** Deletes a download the profile has just watched to the end on this device, when the profile asks for that. */
class WatchedDownloads(private val settings: ProfileSettings, private val downloads: DownloadRepository) {
    suspend fun watched(profile: ProfileRef, itemId: String) {
        if (settings.removesWatchedDownloads(profile)) downloads.remove(profile, itemId)
    }
}
