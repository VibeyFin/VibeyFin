package app.vibeyfin.ui.settings

import app.vibeyfin.domain.Arranged
import app.vibeyfin.domain.MoveDirection
import app.vibeyfin.domain.moved
import app.vibeyfin.domain.reordered
import app.vibeyfin.domain.withShown
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** A profile list a Settings page edits, read and written whole; the pages name its entries by [keyOf]'s text. */
internal class ArrangedSetting<K, T : Arranged<K, T>>(
    private val scope: CoroutineScope,
    private val read: suspend () -> List<T>,
    private val write: suspend (List<T>) -> Unit,
    private val keyOf: (String) -> K?,
) {
    private val saving: Mutex = Mutex()

    fun edit(change: (List<T>) -> List<T>) {
        scope.launch { saving.withLock { write(change(read())) } }
    }

    fun move(id: String, direction: MoveDirection, skip: Set<K> = emptySet()) {
        val key: K = keyOf(id) ?: return

        edit { it.moved(key, direction, skip) }
    }

    fun reorder(ids: List<String>) {
        edit { it.reordered(ids.mapNotNull(keyOf)) }
    }

    fun show(id: String, shown: Boolean) {
        val key: K = keyOf(id) ?: return

        edit { it.withShown(key, shown) }
    }
}
