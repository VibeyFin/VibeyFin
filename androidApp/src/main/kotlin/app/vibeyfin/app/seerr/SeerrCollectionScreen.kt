package app.vibeyfin.app.seerr

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.vibeyfin.R
import app.vibeyfin.app.children.CollectionHeader
import app.vibeyfin.app.children.posterMinWidth
import app.vibeyfin.app.components.ActionSnackbar
import app.vibeyfin.app.components.FloatingBackButton
import app.vibeyfin.app.components.LoadError
import app.vibeyfin.app.components.Skeleton
import app.vibeyfin.app.components.bleed
import app.vibeyfin.app.components.placeholderGridCount
import app.vibeyfin.app.components.placeholderTiles
import app.vibeyfin.app.navigation.LocalBottomBarPadding
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.app.theme.isTabletWidth
import app.vibeyfin.app.theme.screenMargin
import app.vibeyfin.domain.model.MediaAspect
import app.vibeyfin.domain.model.SeerrTitle
import app.vibeyfin.ui.common.Placeholders
import app.vibeyfin.ui.seerr.SeerrCollectionUiState
import app.vibeyfin.ui.seerr.SeerrCollectionViewModel
import app.vibeyfin.ui.seerr.SeerrNotice
import app.vibeyfin.ui.seerr.SeerrNoticeAction
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * A collection's Seerr page, as the library's collection page: its header under the status bar, then its movies in a poster grid with
 * their Seerr state, and one button that asks for the missing ones. [name] and [imageHint] put the header up before the collection is read.
 */
@Composable
fun SeerrCollectionRoute(
    collectionId: Int,
    name: String,
    imageHint: String?,
    onBack: () -> Unit,
    onOpen: (SeerrTitle) -> Unit,
    viewModel: SeerrCollectionViewModel = koinViewModel(parameters = { parametersOf(collectionId) }),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var notice by remember { mutableStateOf<SeerrNotice?>(null) }

    LaunchedEffect(state.notice) {
        val shown = state.notice ?: return@LaunchedEffect

        viewModel.onNoticeShown()
        notice = shown
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize()) {
            SeerrCollectionGrid(state, name.takeIf { state.name.isEmpty() } ?: state.name, imageHint, onOpen, viewModel::onRequestMissing, viewModel::onRetry)
            FloatingBackButton(onBack)

            ActionSnackbar(
                notice?.text,
                onRetry = {
                    notice = null
                    viewModel.onRetryRequest()
                },
                onDismiss = { notice = null },
                actionLabel = notice?.takeIf { it.action == SeerrNoticeAction.TryAgain }?.actionLabel,
                duration = SnackbarDuration.Short,
            )
        }
    }

    state.picker?.let { picker ->
        SeerrSeasonPickerSheet(
            picker = picker,
            sending = state.sending,
            onAllMissing = {},
            onSeason = {},
            onQuality = viewModel::onPickerQuality,
            onProfile = viewModel::onPickerProfile,
            onConfirm = viewModel::onPickerConfirm,
            onDismiss = viewModel::onPickerDismiss,
        )
    }
}

@Composable
private fun SeerrCollectionGrid(
    state: SeerrCollectionUiState,
    title: String,
    imageHint: String?,
    onOpen: (SeerrTitle) -> Unit,
    onRequestMissing: () -> Unit,
    onRetry: () -> Unit,
) {
    val margin = screenMargin()
    val gridState = rememberLazyGridState()
    val tileMinWidth: Dp = posterMinWidth(isRoot = false, wide = isTabletWidth())
    val skeletonTiles: Int = placeholderGridCount(tileMinWidth, MediaAspect.POSTER, margin)

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(tileMinWidth),
        userScrollEnabled = !state.loading,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = margin, end = margin, bottom = LocalBottomBarPadding.current + VibeyFinTokens.Space.s5),
        verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s4),
        horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3),
    ) {
        fullWidth("collection") {
            Box(Modifier.bleed(margin)) {
                CollectionHeader(
                    title = title,
                    loaded = !state.loading && state.message == null,
                    overview = state.overview,
                    picture = state.backdropUrl ?: state.posterUrl ?: imageHint,
                    blurHash = null,
                    facts = state.facts,
                    margin = margin,
                    scrolled = gridState.headerScroll(),
                )
            }
        }

        when {
            state.loading -> {
                fullWidth("primary-skeleton") { Skeleton { SeerrPrimaryButton(Placeholders.seerrPrimary, sending = false, quietIcon = R.drawable.ic_seerr_available, onClick = {}) } }
                placeholderTiles(skeletonTiles, "skeleton") { SeerrPosterTile(Placeholders.seerrTitle, Modifier.fillMaxWidth()) }
            }

            state.message != null -> fullWidth("error") { LoadError(state.message.orEmpty(), onRetry) }

            else -> {
                state.primary?.let { primary ->
                    fullWidth("primary") { SeerrPrimaryButton(primary, sending = state.sending && state.picker == null, quietIcon = R.drawable.ic_seerr_available, onClick = onRequestMissing) }
                }
                items(state.parts, key = { it.tmdbId }, contentType = { "seerr-poster" }) { part ->
                    SeerrTile(part, onOpen, Modifier.fillMaxWidth().animateItem())
                }
            }
        }

        fullWidth("bottom-space") { Spacer(Modifier.height(VibeyFinTokens.Space.s5)) }
    }
}

private fun LazyGridScope.fullWidth(key: String, content: @Composable LazyGridItemScope.() -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }, content = content)
}

// How far the header has scrolled, for its pinned picture: only while it is the first item in view
private fun LazyGridState.headerScroll(): () -> Int = { if (firstVisibleItemIndex == 0) firstVisibleItemScrollOffset else 0 }
