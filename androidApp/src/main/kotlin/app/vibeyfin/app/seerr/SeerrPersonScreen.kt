package app.vibeyfin.app.seerr

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.vibeyfin.app.children.posterMinWidth
import app.vibeyfin.app.components.FloatingBackButton
import app.vibeyfin.app.components.LoadError
import app.vibeyfin.app.components.Skeleton
import app.vibeyfin.app.components.fullWidth
import app.vibeyfin.app.components.placeholderGridCount
import app.vibeyfin.app.person.ProfileEmptyText
import app.vibeyfin.app.person.ProfileHeader
import app.vibeyfin.app.person.ProfileHeaderContent
import app.vibeyfin.app.person.ProfilePageColumn
import app.vibeyfin.app.person.ProfilePageGrid
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.app.theme.screenMargin
import app.vibeyfin.domain.model.MediaAspect
import app.vibeyfin.domain.model.SeerrTitle
import app.vibeyfin.ui.common.Placeholders
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.seerr.SeerrPersonUiState
import app.vibeyfin.ui.seerr.SeerrPersonViewModel
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

private val WIDE_FROM: Dp = 600.dp

/**
 * The Seerr page of someone the library doesn't have, drawn as the library's person page: their portrait, name, facts and
 * biography, then their movies and shows. Someone the library has opens the library's page in this one's place.
 */
@Composable
fun SeerrPersonRoute(
    personId: Int,
    onBack: () -> Unit,
    onOpen: (SeerrTitle) -> Unit,
    onOpenLibraryPerson: (String) -> Unit,
    viewModel: SeerrPersonViewModel = koinViewModel(parameters = { parametersOf(personId) }),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.openLibraryPerson) {
        state.openLibraryPerson?.let {
            viewModel.onLibraryPersonOpened()
            onOpenLibraryPerson(it)
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (maxWidth >= WIDE_FROM) SeerrPersonGrid(state, onOpen, viewModel::onRetry) else SeerrPersonColumn(state, onOpen, viewModel::onRetry)

            FloatingBackButton(onBack)
        }
    }
}

@Composable
private fun SeerrPersonColumn(state: SeerrPersonUiState, onOpen: (SeerrTitle) -> Unit, onRetry: () -> Unit) {
    val margin: Dp = screenMargin()

    ProfilePageColumn {
        when {
            state.loading -> Skeleton { SeerrPersonHeader(PlaceholderState, wide = false, margin) }

            state.message != null -> LoadError(state.message.orEmpty(), onRetry, modifier = Modifier.padding(horizontal = margin))

            state.person != null -> {
                SeerrPersonHeader(state, wide = false, margin)

                Column(Modifier.padding(horizontal = margin), verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s5)) {
                    SeerrCreditsColumn(state.credits, margin, onOpen, onRetry)
                    state.noCreditsText?.let { ProfileEmptyText(it) }
                }
            }
        }
    }
}

@Composable
private fun SeerrPersonGrid(state: SeerrPersonUiState, onOpen: (SeerrTitle) -> Unit, onRetry: () -> Unit) {
    val margin: Dp = screenMargin()
    val tileMinWidth: Dp = posterMinWidth(isRoot = false, wide = true)
    val skeletonTiles: Int = placeholderGridCount(tileMinWidth, MediaAspect.POSTER, margin)

    ProfilePageGrid(tileMinWidth, userScrollEnabled = !state.loading) {
        when {
            state.loading -> fullWidth("skeleton") { Skeleton { SeerrPersonHeader(PlaceholderState, wide = true, margin = 0.dp) } }

            state.message != null -> fullWidth("error") { LoadError(state.message.orEmpty(), onRetry) }

            state.person != null -> {
                fullWidth("header") { SeerrPersonHeader(state, wide = true, margin = 0.dp) }
                seerrCredits(state.credits, skeletonTiles, onOpen, onRetry)
                state.noCreditsText?.let { text -> fullWidth("no-credits") { ProfileEmptyText(text) } }
            }
        }
    }
}

@Composable
private fun SeerrPersonHeader(state: SeerrPersonUiState, wide: Boolean, margin: Dp) {
    val person = state.person ?: return

    ProfileHeader(ProfileHeaderContent(person.name, person.photoUrl, state.facts, person.biography, Strings.noBiography), wide, margin)
}

private val PlaceholderState: SeerrPersonUiState = SeerrPersonUiState(
    loading = false,
    person = Placeholders.seerrPerson,
    facts = listOfNotNull(Placeholders.seerrPerson.birthplace),
)
