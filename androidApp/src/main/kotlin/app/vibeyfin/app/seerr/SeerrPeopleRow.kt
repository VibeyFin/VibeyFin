package app.vibeyfin.app.seerr

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.vibeyfin.app.item.CastSection
import app.vibeyfin.app.theme.isTabletWidth
import app.vibeyfin.domain.model.CastMember
import app.vibeyfin.domain.model.SeerrCastMember

private val PERSON_TILE: Dp = 88.dp
private val PERSON_TILE_WIDE: Dp = 112.dp

/** People from TMDB as the library's cast row draws its own: a title's cast, or the people a search found. One opens their Seerr page. */
@Composable
internal fun SeerrPeopleRow(title: String, people: List<SeerrCastMember>, margin: Dp, onOpen: (Int) -> Unit) {
    CastSection(
        cast = people.map { CastMember(it.id.toString(), it.name, it.character, it.photoUrl) },
        margin = margin,
        tile = if (isTabletWidth()) PERSON_TILE_WIDE else PERSON_TILE,
        onOpenPerson = { id -> id.toIntOrNull()?.let(onOpen) },
        title = title,
    )
}
