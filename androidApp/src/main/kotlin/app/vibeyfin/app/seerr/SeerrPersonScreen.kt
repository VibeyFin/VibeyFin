package app.vibeyfin.app.seerr

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.vibeyfin.app.children.posterMinWidth
import app.vibeyfin.app.components.FloatingBackButton
import app.vibeyfin.app.components.LoadError
import app.vibeyfin.app.components.Skeleton
import app.vibeyfin.app.components.Text
import app.vibeyfin.app.components.fullWidth
import app.vibeyfin.app.components.placeholderGridCount
import app.vibeyfin.app.components.placeholderTiles
import app.vibeyfin.app.person.ProfileEmptyText
import app.vibeyfin.app.person.ProfileHeader
import app.vibeyfin.app.person.ProfileHeaderContent
import app.vibeyfin.app.person.ProfilePageColumn
import app.vibeyfin.app.person.ProfilePageGrid
import app.vibeyfin.app.person.profileSectionTitle
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.app.theme.screenMargin
import app.vibeyfin.domain.model.MediaAspect
import app.vibeyfin.domain.model.SeerrTitle
import app.vibeyfin.ui.common.Placeholders
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.seerr.SeerrPersonUiState
import app.vibeyfin.ui.seerr.SeerrPersonViewModel
import app.vibeyfin.ui.seerr.SeerrRow
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

private val WIDE_FROM: Dp = 600.dp

/** What a person's Seerr page does when something on it is tapped. */
class SeerrPersonActions(
    val onOpen: (SeerrTitle) -> Unit,
    val onOpenLibraryPerson: (String) -> Unit,
    val onRetry: () -> Unit,
)

/** A person's Seerr page, drawn as the library's person page: their portrait, name, facts and biography, then their movies and shows. */
@Composable
fun SeerrPersonRoute(
    personId: Int,
    onBack: () -> Unit,
    onOpen: (SeerrTitle) -> Unit,
    onOpenLibraryPerson: (String) -> Unit,
    viewModel: SeerrPersonViewModel = koinViewModel(parameters = { parametersOf(personId) }),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val actions = SeerrPersonActions(onOpen, onOpenLibraryPerson, viewModel::onRetry)

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (maxWidth >= WIDE_FROM) SeerrPersonGrid(state, actions) else SeerrPersonColumn(state, actions)

            FloatingBackButton(onBack)
        }
    }
}

@Composable
private fun SeerrPersonColumn(state: SeerrPersonUiState, actions: SeerrPersonActions) {
    val margin = screenMargin()

    ProfilePageColumn {
        when {
            state.loading -> Skeleton { SeerrPersonHeader(PlaceholderState, wide = false, margin) {} }

            state.message != null -> LoadError(state.message.orEmpty(), actions.onRetry, modifier = Modifier.padding(horizontal = margin))

            state.person != null -> {
                SeerrPersonHeader(state, wide = false, margin, actions.onOpenLibraryPerson)

                Column(Modifier.padding(horizontal = margin), verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s5)) {
                    state.movies.takeIf { it.isVisible }?.let { SeerrRowSection(it, margin, actions.onOpen, onSeeAll = null) }
                    state.shows.takeIf { it.isVisible }?.let { SeerrRowSection(it, margin, actions.onOpen, onSeeAll = null) }
                    state.creditsMessage?.let { LoadError(it, actions.onRetry) }
                    state.noCreditsText?.let { ProfileEmptyText(it) }
                }
            }
        }
    }
}

@Composable
private fun SeerrPersonGrid(state: SeerrPersonUiState, actions: SeerrPersonActions) {
    val margin = screenMargin()
    val tileMinWidth: Dp = posterMinWidth(isRoot = false, wide = true)
    val skeletonTiles: Int = placeholderGridCount(tileMinWidth, MediaAspect.POSTER, margin)

    ProfilePageGrid(tileMinWidth, userScrollEnabled = !state.loading) {
        when {
            state.loading -> fullWidth("skeleton") { Skeleton { SeerrPersonHeader(PlaceholderState, wide = true, margin = 0.dp) {} } }

            state.message != null -> fullWidth("error") { LoadError(state.message.orEmpty(), actions.onRetry) }

            state.person != null -> {
                fullWidth("header") { SeerrPersonHeader(state, wide = true, margin = 0.dp, onOpenLibraryPerson = actions.onOpenLibraryPerson) }
                credits(state.movies, skeletonTiles, actions.onOpen)
                credits(state.shows, skeletonTiles, actions.onOpen)
                state.creditsMessage?.let { message -> fullWidth("credits-error") { LoadError(message, actions.onRetry) } }
                state.noCreditsText?.let { text -> fullWidth("no-credits") { ProfileEmptyText(text) } }
            }
        }
    }
}

private fun LazyGridScope.credits(row: SeerrRow, skeletonTiles: Int, onOpen: (SeerrTitle) -> Unit) {
    if (!row.isVisible) return

    profileSectionTitle("${row.title}-title", row.title)

    if (row.loading) {
        placeholderTiles(skeletonTiles, "${row.title}-skeleton") { SeerrPosterTile(Placeholders.seerrTitle, Modifier.fillMaxWidth()) }
    } else {
        items(row.titles, key = { "${it.type}-${it.tmdbId}" }, contentType = { "seerr-poster" }) { title -> SeerrTile(title, onOpen, Modifier.fillMaxWidth()) }
    }
}

@Composable
private fun SeerrPersonHeader(state: SeerrPersonUiState, wide: Boolean, margin: Dp, onOpenLibraryPerson: (String) -> Unit) {
    val person = state.person ?: return
    val libraryPersonId = state.libraryPersonId
    val content = ProfileHeaderContent(person.name, person.photoUrl, state.facts, person.biography, Strings.noBiography)

    ProfileHeader(content, wide, margin, action = libraryPersonId?.let { id -> { FilledTonalButton(onClick = { onOpenLibraryPerson(id) }) { Text(Strings.seerrPersonInLibrary) } } })
}

private val PlaceholderState: SeerrPersonUiState = SeerrPersonUiState(
    loading = false,
    person = Placeholders.seerrPerson,
    facts = listOfNotNull(Placeholders.seerrPerson.birthplace),
)
