package app.vibeyfin.ui.item

import app.vibeyfin.domain.ItemSection
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.ui.common.Placeholders
import app.vibeyfin.ui.home.MediaRow

private val POSTER_ROWS: Set<ItemSection> = setOf(ItemSection.Extras, ItemSection.Collections, ItemSection.MoreLikeThis)

/**
 * The title page drawn while [loading] loads: a placeholder movie with its cast and one loading row of posters, in the profile's
 * section order with its hidden sections left out, so the page that replaces it has the same shape.
 */
fun placeholderItemPage(loading: ItemUiState?): ItemUiState {
    val sections: List<ItemSection> = loading?.sections ?: ItemSection.entries
    val item: MediaItem = Placeholders.item.copy(resumePositionMs = 0)
    val posterRow: ItemSection? = sections.firstOrNull { it in POSTER_ROWS }
    val loadingRow: MediaRow = Placeholders.mediaRow(0).copy(loading = true)
    val ratings: ShownRatings = loading?.ratings ?: ShownRatings()

    return ItemUiState(
        sections = sections,
        item = item,
        ratings = ratings,
        facts = item.facts(ratings),
        loading = false,
        extras = loadingRow.takeIf { posterRow == ItemSection.Extras },
        collections = loadingRow.takeIf { posterRow == ItemSection.Collections },
        similar = loadingRow.takeIf { posterRow == ItemSection.MoreLikeThis },
    )
}
