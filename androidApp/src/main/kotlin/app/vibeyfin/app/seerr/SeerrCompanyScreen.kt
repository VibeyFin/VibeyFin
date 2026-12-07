package app.vibeyfin.app.seerr

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.vibeyfin.app.children.posterMinWidth
import app.vibeyfin.app.components.BackButtonSpace
import app.vibeyfin.app.components.FloatingBackButton
import app.vibeyfin.app.components.LoadError
import app.vibeyfin.app.components.SectionTitle
import app.vibeyfin.app.components.Skeleton
import app.vibeyfin.app.components.Text
import app.vibeyfin.app.components.placeholderGridCount
import app.vibeyfin.app.components.placeholderTiles
import app.vibeyfin.app.navigation.LocalBottomBarPadding
import app.vibeyfin.app.person.ProfileHeader
import app.vibeyfin.app.person.ProfileHeaderContent
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.app.theme.isTabletWidth
import app.vibeyfin.app.theme.pageInsetsPadding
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

/** A studio's or network's page, laid out as a person's: its logo in the round picture, its name and facts, then its titles as a grid that loads more as it scrolls. */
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
    val tileMinWidth: Dp = posterMinWidth(isRoot = false, wide = wide)
    val skeletonTiles: Int = placeholderGridCount(tileMinWidth, MediaAspect.POSTER, margin)
    val company = state.company

    LazyVerticalGrid(
        columns = GridCells.Adaptive(tileMinWidth),
        userScrollEnabled = !state.loading,
        modifier = Modifier.fillMaxSize().pageInsetsPadding(),
        contentPadding = PaddingValues(start = margin, end = margin, bottom = LocalBottomBarPadding.current + VibeyFinTokens.Space.s5),
        verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s4),
        horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3),
    ) {
        fullWidth("back-space") { Spacer(Modifier.height(BackButtonSpace)) }

        when {
            state.loading -> {
                fullWidth("header-skeleton") { Skeleton { ProfileHeader(placeholderHeader(), wide, margin = 0.dp) } }
                placeholderTiles(skeletonTiles, "skeleton") { SeerrPosterTile(Placeholders.seerrTitle, Modifier.fillMaxWidth()) }
            }

            state.message != null || company == null -> fullWidth("error") { LoadError(state.message.orEmpty(), onRetry) }

            else -> {
                fullWidth("header") { ProfileHeader(ProfileHeaderContent(company.name, company.logoUrl, state.facts, state.about, aboutMissing = null, logo = true), wide, margin = 0.dp) }
                fullWidth("titles-title") { SectionTitle(state.titlesTitle, maxLines = 1, modifier = Modifier.padding(top = VibeyFinTokens.Space.s3).semantics { heading() }) }

                state.emptyText?.let { empty ->
                    fullWidth("empty") { Text(empty, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }

                titles(state, onOpen, onLoadMore)

                if (state.loadingMore) {
                    fullWidth("loading-more") {
                        Box(Modifier.fillMaxWidth().padding(VibeyFinTokens.Space.s4), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                if (state.loadMoreFailed) fullWidth("load-more-failed") { LoadError(Strings.loadMoreFailed, onRetry) }
            }
        }
    }
}

private fun LazyGridScope.titles(state: SeerrCompanyUiState, onOpen: (SeerrTitle) -> Unit, onLoadMore: () -> Unit) {
    itemsIndexed(state.titles, key = { _, title -> "${title.type}-${title.tmdbId}" }, contentType = { _, _ -> "seerr-poster" }) { index, title ->
        if (index >= state.titles.size - LOAD_MORE_BEFORE) LaunchedEffect(state.titles.size) { onLoadMore() }
        SeerrTile(title, onOpen, Modifier.fillMaxWidth())
    }
}

private fun LazyGridScope.fullWidth(key: String, content: @Composable LazyGridItemScope.() -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }, content = content)
}

private fun placeholderHeader(): ProfileHeaderContent = Placeholders.person.let { ProfileHeaderContent(it.name, null, listOf(Strings.seerrStudio), it.overview, aboutMissing = null) }

private const val LOAD_MORE_BEFORE = 6
