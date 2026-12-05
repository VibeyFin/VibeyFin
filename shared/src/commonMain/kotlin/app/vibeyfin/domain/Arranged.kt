package app.vibeyfin.domain

/** An entry of a list the profile puts in order and can hide entries of: Home's rows, the tabs, a title page's sections. */
interface Arranged<K, T : Arranged<K, T>> {
    val key: K
    val hidden: Boolean

    fun withHidden(hidden: Boolean): T
}

enum class MoveDirection { Up, Down }

/** Swaps the entry [key] with its nearest neighbour [direction] that is not in [skip]: the editor doesn't list those. */
fun <K, T : Arranged<K, T>> List<T>.moved(key: K, direction: MoveDirection, skip: Set<K> = emptySet()): List<T> {
    val from: Int = indexOfFirst { it.key == key }
    val step: Int = if (direction == MoveDirection.Up) -1 else 1
    val to: Int = generateSequence(from + step) { it + step }.takeWhile { it in indices }.firstOrNull { this[it].key !in skip } ?: -1

    if (from < 0 || to < 0) return this

    return toMutableList().apply {
        this[from] = this@moved[to]
        this[to] = this@moved[from]
    }
}

/** Entries not in [listed] keep their places, since the editor may leave some out; a [listed] naming an unknown entry, or one twice, changes nothing. */
fun <K, T : Arranged<K, T>> List<T>.reordered(listed: List<K>): List<T> {
    val byKey: Map<K, T> = associateBy { it.key }

    if (listed.distinct().size != listed.size || listed.any { it !in byKey }) return this

    val inOrder: Iterator<T> = listed.map { byKey.getValue(it) }.iterator()

    return map { entry -> if (entry.key in listed) inOrder.next() else entry }
}

fun <K, T : Arranged<K, T>> List<T>.withShown(key: K, shown: Boolean): List<T> = map { if (it.key == key) it.withHidden(!shown) else it }

fun <K, T : Arranged<K, T>> List<T>.shownKeys(): List<K> = filterNot { it.hidden }.map { it.key }
