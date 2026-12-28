package app.vibeyfin.tv.category

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.vibeyfin.domain.HomeFilter
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.tv.navigation.TvRoute
import app.vibeyfin.ui.filtered.FilteredListUiState
import app.vibeyfin.ui.filtered.FilteredListViewModel
import app.vibeyfin.ui.filtered.ListChipKind
import app.vibeyfin.ui.home.HomeExit
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

internal class TvCategoryActions(
    val onChip: (ListChipKind) -> Unit,
    val onPick: (String) -> Unit,
    val onDismissSheet: () -> Unit,
    val onRetrySheet: () -> Unit,
    val onRetry: () -> Unit,
    val onLoadMore: () -> Unit,
    val onOpen: (MediaItem) -> Unit,
)

internal fun TvRoute.FilteredList.toFilter(): HomeFilter = when (kind) {
    "shows" -> HomeFilter.Shows
    "movies" -> HomeFilter.Movies
    "new" -> HomeFilter.New
    "mylist" -> HomeFilter.MyList
    "library" -> HomeFilter.Library
    else -> HomeFilter.Genre(id.orEmpty(), name.orEmpty())
}

@Composable
internal fun TvCategoryRoute(
    filter: HomeFilter,
    onOpen: (MediaItem) -> Unit,
    onExit: (HomeExit) -> Unit,
    viewModel: FilteredListViewModel = koinViewModel(parameters = { parametersOf(filter) }),
) {
    val state: FilteredListUiState by viewModel.uiState.collectAsStateWithLifecycle()
    val actions: TvCategoryActions = TvCategoryActions(
        onChip = viewModel::onChip,
        onPick = viewModel::onPick,
        onDismissSheet = viewModel::onDismissSheet,
        onRetrySheet = viewModel::onRetrySheet,
        onRetry = viewModel::onRetry,
        onLoadMore = viewModel::onLoadMore,
        onOpen = onOpen,
    )

    LaunchedEffect(state.list.exit) { state.list.exit?.let(onExit) }

    TvCategoryScreen(title = viewModel.title, state = state, actions = actions)
}
