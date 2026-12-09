package app.vibeyfin.domain

import app.vibeyfin.data.seerr.SeerrCollectionDto
import app.vibeyfin.data.seerr.SeerrCollectionRefDto
import app.vibeyfin.data.seerr.SeerrCompanyDto
import app.vibeyfin.data.seerr.SeerrCompanyPageDto
import app.vibeyfin.data.seerr.SeerrCompanySearchDto
import app.vibeyfin.domain.model.SeerrCollection
import app.vibeyfin.domain.model.SeerrCollectionRef
import app.vibeyfin.domain.model.SeerrCompany
import app.vibeyfin.domain.model.SeerrCompanyKind
import app.vibeyfin.domain.model.SeerrCompanyPage
import app.vibeyfin.domain.model.SeerrPage

// TMDB's own filter, as Seerr's web app uses it: logos come out white, so a dark logo shows on the dark theme.
private const val LOGO_SIZE = "w300_filter(duotone,ffffff,bababa)"
private const val MAX_STUDIOS = 10

internal fun SeerrCompanyDto.toCompany(kind: SeerrCompanyKind): SeerrCompany? = name?.takeIf { it.isNotBlank() }?.let { SeerrCompany(id, it, tmdbImage(logoPath, LOGO_SIZE), kind) }

/** TMDB matches loosely ("a24" finds "A25"): only studios whose name holds [term] stay, those with a logo first. */
internal fun SeerrCompanySearchDto.toStudios(term: String): List<SeerrCompany> = results
    .filter { it.name.orEmpty().contains(term.trim(), ignoreCase = true) }
    .mapNotNull { SeerrCompanyDto(it.id, it.name, it.logoPath).toCompany(SeerrCompanyKind.Studio) }
    .distinctBy { it.id }
    .sortedBy { it.logoUrl == null }
    .take(MAX_STUDIOS)

internal fun SeerrCollectionRefDto.toRef(): SeerrCollectionRef? = name?.takeIf { it.isNotBlank() }?.let {
    SeerrCollectionRef(id, it, tmdbImage(posterPath, POSTER_SIZE), tmdbImage(backdropPath, BACKDROP_SIZE))
}

/** A collection with its movies oldest first; one without a date goes last. */
internal fun SeerrCollectionDto.toCollection(): SeerrCollection = SeerrCollection(
    id = id,
    name = name.orEmpty(),
    overview = overview?.takeIf { it.isNotBlank() },
    posterUrl = tmdbImage(posterPath, POSTER_SIZE),
    backdropUrl = tmdbImage(backdropPath, BACKDROP_SIZE),
    parts = parts.mapNotNull { (if (it.mediaType == null) it.copy(mediaType = "movie") else it).toTitle() }.sortedBy { it.releaseDate ?: "9999" },
)

/** A studio's or network's page; null when Seerr didn't say which one it is. */
internal fun SeerrCompanyPageDto.toCompanyPage(kind: SeerrCompanyKind): SeerrCompanyPage? {
    val details = (if (kind == SeerrCompanyKind.Studio) studio else network) ?: return null
    val company = SeerrCompanyDto(details.id, details.name, details.logoPath).toCompany(kind) ?: return null
    return SeerrCompanyPage(
        company = company,
        headquarters = details.headquarters?.takeIf { it.isNotBlank() },
        description = details.description?.takeIf { it.isNotBlank() },
        titles = SeerrPage(results.mapNotNull { it.toTitle() }, page, totalPages),
    )
}
