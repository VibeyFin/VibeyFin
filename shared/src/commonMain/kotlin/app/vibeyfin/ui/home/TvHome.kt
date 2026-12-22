package app.vibeyfin.ui.home

import app.vibeyfin.domain.model.ItemKind
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.item.episodeLabel
import app.vibeyfin.ui.item.runtimeText

/** The rest of the genres stay reachable through the Genre filter on a category page. */
const val TV_GENRE_ROW_LIMIT: Int = 6

/** Where the TV's Home stands, decided from the state alone so both TV apps show the same thing. */
enum class TvHomePhase { Loading, Content, Empty, Unreachable }

/** What the focused title says above the rows. */
data class FocusedHeadline(val title: String, val meta: String?, val overview: String?)

/** What the TV draws of [layout], in order: no Seerr rows, and at most [genreRowLimit] genre rows. */
fun tvHomeBlocks(layout: List<HomeBlock>, genreRowLimit: Int = TV_GENRE_ROW_LIMIT): List<HomeBlock> {
    var genreRows: Int = 0

    return layout.filter { block ->
        when {
            block is HomeBlock.Requests || block is HomeBlock.Discover -> false
            block is HomeBlock.Row && block.row.seeAll is SeeAll.Genre -> genreRows++ < genreRowLimit
            else -> true
        }
    }
}

fun tvHomePhase(state: HomeUiState): TvHomePhase {
    val rows: List<MediaRow> = tvHomeBlocks(state.layout).filterIsInstance<HomeBlock.Row>().map { it.row }
    val hasItems: Boolean = state.continueRow.cards.isNotEmpty() || rows.any { it.items.isNotEmpty() }
    val waiting: Boolean = state.userName == null || state.loadingLibraries || state.continueRow.loading || state.layout.any { it is HomeBlock.Placeholder } || rows.any { it.loading }
    val failed: Boolean = state.continueRow.message != null || rows.any { it.message != null }

    return when {
        hasItems -> TvHomePhase.Content
        waiting -> TvHomePhase.Loading
        failed -> TvHomePhase.Unreachable
        else -> TvHomePhase.Empty
    }
}

fun MediaItem.focusedHeadline(): FocusedHeadline {
    val isEpisode: Boolean = kind == ItemKind.Episode
    val facts: List<String> = listOfNotNull(
        year?.toString(),
        episodeLabel(),
        title.takeIf { isEpisode && it.isNotBlank() },
        runtimeMinutes?.takeIf { it > 0 }?.let(::runtimeText),
    )

    return FocusedHeadline(
        title = if (isEpisode) seriesName ?: title else title,
        meta = facts.takeIf { it.isNotEmpty() }?.let(Strings::factsLine),
        overview = overview?.takeIf { it.isNotBlank() },
    )
}
