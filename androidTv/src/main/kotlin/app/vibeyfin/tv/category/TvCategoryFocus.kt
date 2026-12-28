package app.vibeyfin.tv.category

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.tv.home.requestFocusWhenReady
import app.vibeyfin.ui.filtered.ListChip
import app.vibeyfin.ui.filtered.ListChipKind
import app.vibeyfin.ui.filtered.TvCategoryPhase

private const val SEPARATOR: String = "|"
private const val PARTS: Int = 2

/** Where focus rests on a category page, kept across a visit to a title so Back lands on the same button or poster. */
internal sealed interface TvCategoryMemory {
    data class Chip(val kind: ListChipKind) : TvCategoryMemory

    data class Poster(val itemId: String) : TvCategoryMemory
}

internal fun TvCategoryMemory.encode(): String = when (this) {
    is TvCategoryMemory.Chip -> listOf("chip", kind.name).joinToString(SEPARATOR)
    is TvCategoryMemory.Poster -> listOf("poster", itemId).joinToString(SEPARATOR)
}

internal fun String.toTvCategoryMemory(): TvCategoryMemory? {
    val parts: List<String> = split(SEPARATOR, limit = PARTS)

    return when (parts.first()) {
        "chip" -> ListChipKind.entries.firstOrNull { it.name == parts.getOrNull(1) }?.let { TvCategoryMemory.Chip(it) }
        "poster" -> parts.getOrNull(1)?.let { TvCategoryMemory.Poster(it) }
        else -> null
    }
}

internal class TvCategoryFocusRegistry {
    val chips: Map<ListChipKind, FocusRequester> = ListChipKind.entries.associateWith { FocusRequester() }
    val tryAgain: FocusRequester = FocusRequester()

    private val posters: MutableMap<String, FocusRequester> = HashMap()

    fun poster(itemId: String): FocusRequester = posters.getOrPut(itemId) { FocusRequester() }
}

/** Puts focus back where it belongs when nothing holds it: a poster that may be scrolled out of the lazy grid, a button, or Try again. */
internal class TvCategoryFocusDriver(
    private val registry: TvCategoryFocusRegistry,
    private val gridState: LazyGridState,
    private val items: List<MediaItem>,
    private val chips: List<ListChip>,
) {
    suspend fun restore(phase: TvCategoryPhase, memory: TvCategoryMemory?, buttonsPending: Boolean) {
        when (phase) {
            TvCategoryPhase.Content -> restoreContent(memory)
            TvCategoryPhase.Empty -> focusChip(memory)
            TvCategoryPhase.Failed -> registry.tryAgain.requestFocusWhenReady()
            TvCategoryPhase.Loading -> if (!buttonsPending) focusChip(memory)
        }
    }

    private suspend fun restoreContent(memory: TvCategoryMemory?) {
        when {
            memory is TvCategoryMemory.Chip && chips.any { it.kind == memory.kind } -> registry.chips.getValue(memory.kind).requestFocusWhenReady()
            memory is TvCategoryMemory.Chip -> focusChip(null)
            else -> focusPoster((memory as? TvCategoryMemory.Poster)?.itemId)
        }
    }

    private suspend fun focusPoster(itemId: String?) {
        val index: Int = items.indexOfFirst { it.id == itemId }.coerceAtLeast(0)
        val target: MediaItem = items.getOrNull(index) ?: return

        gridState.scrollToItem(index)
        withFrameNanos {}
        registry.poster(target.id).requestFocusWhenReady()
    }

    private suspend fun focusChip(memory: TvCategoryMemory?) {
        val remembered: ListChipKind? = (memory as? TvCategoryMemory.Chip)?.kind?.takeIf { kind -> chips.any { it.kind == kind } }
        val kind: ListChipKind = remembered ?: chips.firstOrNull()?.kind ?: return

        registry.chips.getValue(kind).requestFocusWhenReady()
    }
}
