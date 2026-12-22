package app.vibeyfin.tv.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.ui.home.HomeExit
import app.vibeyfin.ui.item.ItemUiState
import app.vibeyfin.ui.item.ItemViewModel
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

internal class TvItemActions(
    val onPlay: (itemId: String, startOver: Boolean) -> Unit,
    val onOpen: (MediaItem) -> Unit,
    val onRetry: () -> Unit,
    val onTogglePlayed: () -> Unit,
    val onToggleFavorite: () -> Unit,
    val onSelectSeason: (String) -> Unit,
    val onRetrySeasons: () -> Unit,
    val onRetryEpisodes: () -> Unit,
    val onRetrySimilar: () -> Unit,
    val onRetryCollections: () -> Unit,
    val onRetryExtras: () -> Unit,
)

@Composable
internal fun TvItemRoute(
    itemId: String,
    onPlay: (itemId: String, startOver: Boolean) -> Unit,
    onOpen: (MediaItem) -> Unit,
    onExit: (HomeExit) -> Unit,
    viewModel: ItemViewModel = koinViewModel(parameters = { parametersOf(itemId) }),
) {
    val state: ItemUiState by viewModel.uiState.collectAsStateWithLifecycle()
    val actions: TvItemActions = TvItemActions(
        onPlay = onPlay,
        onOpen = onOpen,
        onRetry = viewModel::onRetry,
        onTogglePlayed = viewModel::onTogglePlayed,
        onToggleFavorite = viewModel::onToggleFavorite,
        onSelectSeason = viewModel::onSelectSeason,
        onRetrySeasons = viewModel::onRetrySeasons,
        onRetryEpisodes = viewModel::onRetryEpisodes,
        onRetrySimilar = viewModel::onRetrySimilar,
        onRetryCollections = viewModel::onRetryCollections,
        onRetryExtras = viewModel::onRetryExtras,
    )

    LaunchedEffect(state.exit) { state.exit?.let(onExit) }

    TvItemScreen(state = state, itemId = itemId, actions = actions)
}
