package app.vibeyfin.app.seerr

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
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
import app.vibeyfin.app.components.LoadMoreNearEnd
import app.vibeyfin.app.components.Skeleton
import app.vibeyfin.app.components.Text
import app.vibeyfin.app.components.fullWidth
import app.vibeyfin.app.components.pagingFooter
import app.vibeyfin.app.components.placeholderGridCount
import app.vibeyfin.app.components.placeholderTiles
import app.vibeyfin.app.person.ProfileHeader
import app.vibeyfin.app.person.ProfileHeaderContent
import app.vibeyfin.app.person.ProfilePageGrid
import app.vibeyfin.app.person.profileSectionTitle
import app.vibeyfin.app.theme.isTabletWidth
import app.vibeyfin.app.theme.screenMargin
import app.vibeyfin.domain.model.MediaAspect
import app.vibeyfin.domain.model.SeerrCompanyKind
import app.vibeyfin.domain.model.SeerrTitle
import app.vibeyfin.ui.common.Placeholders
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.seerr.SeerrCompanyUiState
import app.vibeyfin.ui.seerr.SeerrCompanyViewModel
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

/** A studio's or network's page, drawn as a person's: its logo, name and facts, then its titles, loading more as they scroll. */
@Composable
fun SeerrCompanyRoute(
    kind: SeerrCompanyKind,
    companyId: Int,
    onBack: () -> Unit,
    onOpen: (SeerrTitle) -> Unit,
    viewModel: SeerrCompanyViewModel = koinViewModel(parameters = { parametersOf(kind, companyId) }),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize()) {
            SeerrCompanyGrid(state, onOpen, viewModel::onLoadMore, viewModel::onRetry)
            FloatingBackButton(onBack)
        }
    }
}

@Composable
private fun SeerrCompanyGrid(state: SeerrCompanyUiState, onOpen: (SeerrTitle) -> Unit, onLoadMore: () -> Unit, onRetry: () -> Unit) {
    val margin = screenMargin()
    val wide = isTabletWidth()
    val gridState = rememberLazyGridState()
    val tileMinWidth: Dp = posterMinWidth(isRoot = false, wide = wide)
    val skeletonTiles: Int = placeholderGridCount(tileMinWidth, MediaAspect.POSTER, margin)
    val company = state.company

    LoadMoreNearEnd(gridState, state.titles.size, state.hasMore, onLoadMore)

    ProfilePageGrid(tileMinWidth, gridState, userScrollEnabled = !state.loading) {
        when {
            state.loading -> {
                fullWidth("header-skeleton") { Skeleton { ProfileHeader(placeholderHeader(), wide, margin = 0.dp) } }
                placeholderTiles(skeletonTiles, "skeleton") { SeerrPosterTile(Placeholders.seerrTitle, Modifier.fillMaxWidth()) }
            }

            state.message != null || company == null -> fullWidth("error") { LoadError(state.message.orEmpty(), onRetry) }

            else -> {
                fullWidth("header") { ProfileHeader(ProfileHeaderContent(company.name, company.logoUrl, state.facts, state.about, aboutMissing = null, logo = true), wide, margin = 0.dp) }
                profileSectionTitle("titles-title", state.titlesTitle)

                state.emptyText?.let { empty ->
                    fullWidth("empty") { Text(empty, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }

                items(state.titles, key = { "${it.type}-${it.tmdbId}" }, contentType = { "seerr-poster" }) { title -> SeerrTile(title, onOpen, Modifier.fillMaxWidth()) }
                pagingFooter(state.loadingMore, state.loadMoreFailed, onRetry)
            }
        }
    }
}

private fun placeholderHeader(): ProfileHeaderContent = Placeholders.person.let { ProfileHeaderContent(it.name, null, listOf(Strings.seerrStudio), it.overview, aboutMissing = null) }
