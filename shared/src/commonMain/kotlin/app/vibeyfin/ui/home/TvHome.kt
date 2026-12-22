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
        runtimeMs?.takeIf { progress != null }?.let { Strings.timeLeftShort(it - resumePositionMs) },
    )

    return FocusedHeadline(
        title = if (isEpisode) seriesName ?: title else title,
        meta = facts.takeIf { it.isNotEmpty() }?.let(Strings::factsLine),
        overview = overview?.takeIf { it.isNotBlank() },
    )
}

/** A row of focusable cards, by the ids it holds now. */
data class TvFocusRow(val key: String, val itemIds: List<String>)

data class TvFocusTarget(val rowKey: String, val itemId: String)

/**
 * Where focus goes when nothing holds it: the remembered card; the card that took its place when it left; otherwise the first
 * card of the first row. Null when no row has a card.
 */
fun tvFocusTarget(rows: List<TvFocusRow>, rowKey: String?, itemId: String?, itemIndex: Int): TvFocusTarget? {
    val filled: List<TvFocusRow> = rows.filter { it.itemIds.isNotEmpty() }
    val remembered: TvFocusRow? = filled.firstOrNull { it.key == rowKey }

    return when {
        remembered == null -> filled.firstOrNull()?.let { TvFocusTarget(it.key, it.itemIds.first()) }
        itemId in remembered.itemIds -> TvFocusTarget(remembered.key, checkNotNull(itemId))
        else -> TvFocusTarget(remembered.key, remembered.itemIds[itemIndex.coerceIn(0, remembered.itemIds.lastIndex)])
    }
}

/**
 * Where Back goes from a card: to its row's first card, from there to the first card of the top row; null when the card is
 * already the top row's first one (or nothing is remembered) and Back should leave the app.
 */
fun tvBackTarget(rows: List<TvFocusRow>, rowKey: String?, itemIndex: Int): TvFocusTarget? {
    val filled: List<TvFocusRow> = rows.filter { it.itemIds.isNotEmpty() }
    val current: TvFocusRow? = filled.firstOrNull { it.key == rowKey }
    val top: TvFocusRow? = filled.firstOrNull()
    val destination: TvFocusRow? = if (current != null && itemIndex > 0) current else top

    return when {
        current == null || destination == null -> null
        itemIndex <= 0 && current.key == destination.key -> null
        else -> TvFocusTarget(destination.key, destination.itemIds.first())
    }
}

/** The one line under a Continue watching card: the title, and an episode's tag after it. */
fun ContinueCard.tvCaption(): String = listOfNotNull(title, media?.episodeLabel()).joinToString(" ")
