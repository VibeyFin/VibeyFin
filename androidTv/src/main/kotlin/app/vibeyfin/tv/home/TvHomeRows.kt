package app.vibeyfin.tv.home

import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.tv.components.TvCardStyle
import app.vibeyfin.ui.home.ContinueCard
import app.vibeyfin.ui.home.ContinueRow
import app.vibeyfin.ui.home.HomeBlock
import app.vibeyfin.ui.home.HomeUiState
import app.vibeyfin.ui.home.MediaRow
import app.vibeyfin.ui.home.TvFocusRow

/** One row of Home as the TV draws it: cards, a grey row while it loads, or the message of a row that failed. */
internal sealed interface TvHomeRow {
    val key: String

    data class Cards(
        override val key: String,
        val title: String,
        val style: TvCardStyle,
        val items: List<MediaItem>,
        val continueCards: Map<String, ContinueCard> = emptyMap(),
    ) : TvHomeRow

    data class Loading(override val key: String, val style: TvCardStyle) : TvHomeRow

    data class Failed(override val key: String, val title: String, val message: String, val retry: () -> Unit) : TvHomeRow
}

internal fun tvHomeRows(blocks: List<HomeBlock>, state: HomeUiState, onRetryContinue: () -> Unit, onRetryRow: (String) -> Unit): List<TvHomeRow> = blocks.flatMap { block ->
    when (block) {
        is HomeBlock.ContinueWatching -> listOfNotNull(continueRow(block, state, onRetryContinue))
        is HomeBlock.Row -> listOfNotNull(posterRow(block, onRetryRow))
        HomeBlock.Placeholder -> listOf(TvHomeRow.Loading(block.key, TvCardStyle.Poster))
        is HomeBlock.Requests, is HomeBlock.Discover -> emptyList()
    }
}

internal fun List<TvHomeRow>.focusRows(): List<TvFocusRow> = filterIsInstance<TvHomeRow.Cards>().map { row -> TvFocusRow(row.key, row.items.map { it.id }) }

private fun continueRow(block: HomeBlock.ContinueWatching, state: HomeUiState, retry: () -> Unit): TvHomeRow? {
    val row: ContinueRow = state.continueRow
    val cards: List<ContinueCard> = row.cards.filter { it.media != null }

    return when {
        cards.isNotEmpty() -> TvHomeRow.Cards(block.key, block.title, TvCardStyle.Wide, cards.mapNotNull { it.media }, cards.associateBy { it.id })
        row.loading -> TvHomeRow.Loading(block.key, TvCardStyle.Wide)
        row.message != null -> TvHomeRow.Failed(block.key, block.title, row.message.orEmpty(), retry)
        else -> null
    }
}

private fun posterRow(block: HomeBlock.Row, retry: (String) -> Unit): TvHomeRow? {
    val row: MediaRow = block.row

    return when {
        row.items.isNotEmpty() -> TvHomeRow.Cards(block.key, row.title, TvCardStyle.Poster, row.items)
        row.loading -> TvHomeRow.Loading(block.key, TvCardStyle.Poster)
        row.message != null -> TvHomeRow.Failed(block.key, row.title, row.message.orEmpty()) { retry(row.id) }
        else -> null
    }
}
