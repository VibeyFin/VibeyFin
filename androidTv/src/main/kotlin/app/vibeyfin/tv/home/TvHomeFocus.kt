package app.vibeyfin.tv.home

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester
import app.vibeyfin.ui.home.CategoryKind
import app.vibeyfin.ui.home.TvFocusRow
import app.vibeyfin.ui.home.TvFocusTarget
import app.vibeyfin.ui.home.TvHomePhase
import app.vibeyfin.ui.home.tvBackTarget
import app.vibeyfin.ui.home.tvFocusTarget

private const val SEPARATOR: String = "|"
private const val CARD_PARTS: Int = 4
private const val FOCUS_ATTEMPTS: Int = 3
private const val HERO_ITEMS: Int = 1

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
    private val topInsetPx: Int,
) {
    private val focusRows: List<TvFocusRow> = rows.focusRows()

    suspend fun restore(phase: TvHomePhase, memory: TvHomeFocus?, firstButton: CategoryKind?) {
        when (phase) {
            TvHomePhase.Content -> restoreContent(memory)
            TvHomePhase.Empty -> firstButton?.let { registry.buttons[it]?.requestFocusWhenReady() }
            TvHomePhase.Unreachable -> registry.tryAgain.requestFocusWhenReady()
            TvHomePhase.Loading -> Unit
        }
    }

    suspend fun focusCard(target: TvFocusTarget) {
        val rowIndex: Int = rows.indexOfFirst { it.key == target.rowKey }
        val itemIndex: Int = focusRows.first { it.key == target.rowKey }.itemIds.indexOf(target.itemId)

        columnState.scrollToItem(columnIndex(rowIndex), scrollOffset = columnOffset(rowIndex))
        registry.rowState(target.rowKey).scrollToItem(itemIndex)
        withFrameNanos {}
        registry.card(target.rowKey, target.itemId).requestFocusWhenReady()
    }

    /** The first row shows the hero above it; any other row scrolls to the top, under the fixed top bar, so the row above is fully gone. */
    suspend fun scrollToRow(rowKey: String) {
        val rowIndex: Int = rows.indexOfFirst { it.key == rowKey }

        if (rowIndex >= 0) columnState.animateScrollToItem(columnIndex(rowIndex), scrollOffset = columnOffset(rowIndex))
    }

    private fun columnIndex(rowIndex: Int): Int = if (rowIndex == 0) 0 else rowIndex + HERO_ITEMS

    private fun columnOffset(rowIndex: Int): Int = if (rowIndex == 0) 0 else -topInsetPx

    fun backTarget(from: TvHomeFocus.Card?): TvFocusTarget? = from?.let { tvBackTarget(focusRows, it.rowKey, it.index) }

    private suspend fun restoreContent(memory: TvHomeFocus?) {
        when (memory) {
            is TvHomeFocus.Button -> registry.buttons[memory.kind]?.requestFocusWhenReady()
            TvHomeFocus.Profile -> registry.profile.requestFocusWhenReady()
            is TvHomeFocus.Card -> tvFocusTarget(focusRows, memory.rowKey, memory.itemId, memory.index)?.let { focusCard(it) }
            null -> tvFocusTarget(focusRows, null, null, 0)?.let { focusCard(it) }
        }
    }
}

/** A lazy item or a button that has just been composed may not have its handle yet: try for a few frames, then give up quietly. */
internal suspend fun FocusRequester.requestFocusWhenReady() {
    repeat(FOCUS_ATTEMPTS) {
        try {
            requestFocus()
            return
        } catch (ignored: IllegalStateException) {
            withFrameNanos {}
        }
    }
}
