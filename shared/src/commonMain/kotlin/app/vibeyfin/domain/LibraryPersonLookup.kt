package app.vibeyfin.domain

import app.vibeyfin.data.api.ApiError
import app.vibeyfin.data.api.ApiResult
import app.vibeyfin.data.api.BaseItemDto
import app.vibeyfin.data.api.map
import app.vibeyfin.data.api.persons

/** Finds people from TMDB among the library's, by their TMDB id: for a Seerr person's page, and for search. */
class LibraryPersonLookup(private val connection: ConnectionManager) {
    /** The library's person who is [tmdbId] on TMDB, looked up by [name]; null when the library has no one with that id. */
    suspend fun personByTmdbId(name: String, tmdbId: Int): ApiResult<String?> = matching(name).map { people -> people.firstOrNull { it.tmdbId() == tmdbId }?.id }

    /** The TMDB ids of the library's people named as [term], for search to leave out of Seerr's people. */
    suspend fun tmdbIdsMatching(term: String): ApiResult<Set<Int>> = matching(term).map { people -> people.mapNotNull { it.tmdbId() }.toSet() }

    private suspend fun matching(term: String): ApiResult<List<BaseItemDto>> = connection.asConnected(ApiResult.Failure(ApiError.Unauthorized)) { session ->
        session.api.persons(session.account.userId, term.trim(), MAX_NAME_MATCHES, fields = "ProviderIds").map { it.items }
    }

    private companion object {
        const val MAX_NAME_MATCHES = 30
    }
}
