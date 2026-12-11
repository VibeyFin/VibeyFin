package app.vibeyfin.domain

import app.vibeyfin.data.api.ApiError
import app.vibeyfin.data.api.ApiResult
import app.vibeyfin.data.api.map
import app.vibeyfin.data.api.persons

/** Finds someone from TMDB among the library's people, for a Seerr person's page to link to theirs. */
class LibraryPersonLookup(private val connection: ConnectionManager) {
    /** The library's person who is [tmdbId] on TMDB, looked up by [name]; null when the library has no one with that id. */
    suspend fun personByTmdbId(name: String, tmdbId: Int): ApiResult<String?> = connection.asConnected(ApiResult.Failure(ApiError.Unauthorized)) { session ->
        session.api.persons(session.account.userId, name.trim(), MAX_NAME_MATCHES, fields = "ProviderIds").map { result ->
            result.items.firstOrNull { it.tmdbId() == tmdbId }?.id
        }
    }

    private companion object {
        const val MAX_NAME_MATCHES = 30
    }
}
