package app.vibeyfin.app.navigation

import androidx.navigation.NavHostController
import app.vibeyfin.domain.model.SeerrCompany
import app.vibeyfin.domain.model.SeerrMediaType
import app.vibeyfin.domain.model.SeerrTitle

/** A Seerr title: the library's page when the library has it, otherwise Seerr's. */
internal fun NavHostController.openSeerr(title: SeerrTitle) {
    title.jellyfinItemId?.let { navigate(Item(it)) } ?: navigate(SeerrPage(title.tmdbId, if (title.type == SeerrMediaType.Show) "tv" else "movie"))
}

internal fun NavHostController.openSeerrCompany(company: SeerrCompany) {
    navigate(SeerrCompanyPage(company.id, company.kind.name))
}

internal fun NavHostController.openSeerrPerson(personId: Int) {
    navigate(SeerrPersonPage(personId))
}
