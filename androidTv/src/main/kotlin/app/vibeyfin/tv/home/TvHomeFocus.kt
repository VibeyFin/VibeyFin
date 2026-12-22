package app.vibeyfin.tv.home

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester
import app.vibeyfin.ui.home.CategoryKind
import app.vibeyfin.ui.home.TvFocusRow
import app.vibeyfin.ui.home.TvFocusTarget
import app.vibeyfin.ui.home.TvHomePhase
import app.vibeyfin.ui.home.tvFocusTarget

private const val SEPARATOR: String = "|"
private const val CARD_PARTS: Int = 4

/** Where focus rests on Home: kept across a visit to another page, so Back lands on the same button or card. */
internal sealed interface TvHomeFocus {
    data class Button(val kind: CategoryKind) : TvHomeFocus

    data object Profile : TvHomeFocus

    data class Card(val rowKey: String, val itemId: String, val index: Int) : TvHomeFocus
}

internal fun TvHomeFocus.encode(): String = when (this) {
    is TvHomeFocus.Button -> listOf("button", kind.name).joinToString(SEPARATOR)
    TvHomeFocus.Profile -> "profile"
    is TvHomeFocus.Card -> listOf("card", rowKey, itemId, index.toString()).joinToString(SEPARATOR)
}

internal fun String.toTvHomeFocus(): TvHomeFocus? {
    val parts: List<String> = split(SEPARATOR, limit = CARD_PARTS)

    return when (parts.first()) {
        "button" -> CategoryKind.entries.firstOrNull { it.name == parts.getOrNull(1) }?.let { TvHomeFocus.Button(it) }
        "profile" -> TvHomeFocus.Profile
        "card" -> if (parts.size == CARD_PARTS) TvHomeFocus.Card(parts[1], parts[2], parts[3].toIntOrNull() ?: 0) else null
        else -> null
    }
}

/** The focus handles of Home's screen, so focus can be put back on a button or a card that may not be on screen yet. */
internal class TvHomeFocusRegistry {
    val buttons: Map<CategoryKind, FocusRequester> = CategoryKind.entries.associateWith { FocusRequester() }
    val profile: FocusRequester = FocusRequester()
    val tryAgain: FocusRequester = FocusRequester()

    private val cards: MutableMap<String, FocusRequester> = HashMap()
    private val rowStates: MutableMap<String, LazyListState> = HashMap()

    fun card(rowKey: String, itemId: String): FocusRequester = cards.getOrPut(listOf(rowKey, itemId).joinToString(SEPARATOR)) { FocusRequester() }

    fun rowState(rowKey: String): LazyListState = rowStates.getOrPut(rowKey) { LazyListState() }
}

/** Puts focus back where it belongs when nothing holds it, and moves it to a card that may be scrolled out of its lazy row. */
internal class TvHomeFocusDriver(
    private val registry: TvHomeFocusRegistry,
    private val rows: List<TvHomeRow>,
    private val columnState: LazyListState,
) {
    private val focusRows: List<TvFocusRow> = rows.focusRows()

    suspend fun restore(phase: TvHomePhase, memory: TvHomeFocus?, firstButton: CategoryKind) {
        when (phase) {
            TvHomePhase.Content -> restoreContent(memory)
            TvHomePhase.Empty -> registry.buttons.getValue(firstButton).requestFocus()
            TvHomePhase.Unreachable -> registry.tryAgain.requestFocus()
            TvHomePhase.Loading -> Unit
        }
    }

    suspend fun focusCard(target: TvFocusTarget) {
        val rowIndex: Int = rows.indexOfFirst { it.key == target.rowKey }
        val itemIndex: Int = focusRows.first { it.key == target.rowKey }.itemIds.indexOf(target.itemId)

        columnState.scrollToItem(rowIndex)
        registry.rowState(target.rowKey).scrollToItem(itemIndex)
        withFrameNanos {}
        registry.card(target.rowKey, target.itemId).requestFocus()
    }

    /** Back from a card goes to its row's first card, from there to the top row's first card; null when Back should leave the app. */
    fun backTarget(from: TvHomeFocus.Card?): TvFocusTarget? {
        val current: TvFocusRow? = focusRows.firstOrNull { it.key == from?.rowKey }
        val top: TvFocusRow? = focusRows.firstOrNull()
        val destination: TvFocusRow? = if (from != null && from.index > 0) current else top

        return destination?.takeIf { from != null && (from.index > 0 || it.key != from.rowKey) }?.let { TvFocusTarget(it.key, it.itemIds.first()) }
    }

    private suspend fun restoreContent(memory: TvHomeFocus?) {
        when (memory) {
            is TvHomeFocus.Button -> registry.buttons.getValue(memory.kind).requestFocus()
            TvHomeFocus.Profile -> registry.profile.requestFocus()
            is TvHomeFocus.Card -> tvFocusTarget(focusRows, memory.rowKey, memory.itemId, memory.index)?.let { focusCard(it) }
            null -> tvFocusTarget(focusRows, null, null, 0)?.let { focusCard(it) }
        }
    }
}
