package app.vibeyfin.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One row of Home as the profile arranged it: shown or [hidden], its own [name] instead of the default title, and its [look]. */
@Serializable
data class HomeRowSetting(val id: String, val hidden: Boolean = false, val name: String? = null, val look: RowLook = RowLook())

/** Which picture a row's cards show: the tall poster, the wide backdrop, or the wide Thumb (which often carries the title's logo). */
@Serializable
enum class RowArtwork { Poster, Landscape, Thumb }

@Serializable
enum class CardSize { Small, Medium, Large }

/** How many posters fit across the row's See all page. */
@Serializable
enum class GridDensity { Compact, Standard, Large }

@Serializable
data class RowLook(
    val artwork: RowArtwork = RowArtwork.Poster,
    val size: CardSize = CardSize.Medium,
    val count: Int = DEFAULT_COUNT,
    val grid: GridDensity = GridDensity.Standard,
    val titles: Boolean = true,
    val progress: Boolean = true,
    val watched: Boolean = true,
    val downloaded: Boolean = false,
    val rating: Boolean = false,
) {
    companion object {
        const val DEFAULT_COUNT: Int = 20

        val COUNT_CHOICES: List<Int> = listOf(10, DEFAULT_COUNT, 30, 50)
    }
}

/** What a row's own page offers: the library-like rows offer everything, Continue watching its size and count, Seerr's rows their size. */
enum class RowLookOffer { Everything, SizeAndCount, SizeOnly }

/** The order of Home's rows, stored per profile as JSON; the genre rows are one block. */
object HomeLayout {
    const val CONTINUE: String = "continue"
    const val REQUESTS: String = "requests"
    const val MY_LIST: String = "mylist"
    const val TRENDING: String = "discover:trending"
    const val POPULAR_MOVIES: String = "discover:popular-movies"
    const val POPULAR_SHOWS: String = "discover:popular-shows"
    const val COMING_SOON: String = "discover:coming-soon"
    const val GENRES: String = "genres"

    val DISCOVER_ROWS: List<String> = listOf(TRENDING, POPULAR_MOVIES, POPULAR_SHOWS, COMING_SOON)

    val SEERR_ROWS: Set<String> = setOf(REQUESTS) + DISCOVER_ROWS

    // Before Seerr's discover rows were rows of their own they were one, saved under this id
    private const val OLD_DISCOVER: String = "discover"

    fun latest(libraryId: String): String = "latest:$libraryId"

    /** Today's order around the libraries' rows: [CONTINUE], [REQUESTS], [MY_LIST], the libraries, [DISCOVER_ROWS], [GENRES]. */
    fun defaultOrder(libraryRowIds: List<String>): List<String> = listOf(CONTINUE, REQUESTS, MY_LIST) + libraryRowIds + DISCOVER_ROWS + GENRES

    private val json: Json = Json { ignoreUnknownKeys = true }

    /** The rows stored as [value]; empty when nothing is stored or it can't be read. */
    fun parse(value: String): List<HomeRowSetting> = if (value.isBlank()) emptyList() else runCatching { json.decodeFromString<List<HomeRowSetting>>(value) }.getOrDefault(emptyList())

    fun serialize(rows: List<HomeRowSetting>): String = json.encodeToString(rows)

    /** A row [saved] doesn't know (a new library) sits after the row that comes before it by default. */
    fun arrange(saved: List<HomeRowSetting>, available: List<String>): List<HomeRowSetting> {
        val arranged: MutableList<HomeRowSetting> = saved.flatMap(::splitOldDiscover).filter { it.id in available }.distinctBy { it.id }.toMutableList()

        available.forEachIndexed { index, id ->
            if (arranged.none { it.id == id }) {
                val before: Int = available.take(index).reversed().firstNotNullOfOrNull { previous -> arranged.indexOfFirst { it.id == previous }.takeIf { it >= 0 } } ?: -1

                arranged.add(before + 1, HomeRowSetting(id))
            }
        }

        return arranged
    }

    private fun splitOldDiscover(row: HomeRowSetting): List<HomeRowSetting> = if (row.id == OLD_DISCOVER) DISCOVER_ROWS.map { HomeRowSetting(it, hidden = row.hidden) } else listOf(row)

    /** Steps over rows in [skip]: the editor doesn't list them (Seerr's, without Seerr). */
    fun move(rows: List<HomeRowSetting>, id: String, up: Boolean, skip: Set<String> = emptySet()): List<HomeRowSetting> {
        val from: Int = rows.indexOfFirst { it.id == id }
        val step: Int = if (up) -1 else 1
        val to: Int = generateSequence(from + step) { it + step }.takeWhile { it in rows.indices }.firstOrNull { rows[it].id !in skip } ?: -1

        if (from < 0 || to < 0) return rows

        return rows.toMutableList().apply {
            this[from] = rows[to]
            this[to] = rows[from]
        }
    }

    /** Rows not in [listed] keep their places: the editor leaves Seerr's out without Seerr. */
    fun reorder(rows: List<HomeRowSetting>, listed: List<String>): List<HomeRowSetting> {
        val byId: Map<String, HomeRowSetting> = rows.associateBy { it.id }

        if (listed.distinct().size != listed.size || listed.any { it !in byId }) return rows

        val inOrder: Iterator<HomeRowSetting> = listed.map { byId.getValue(it) }.iterator()

        return rows.map { row -> if (row.id in listed) inOrder.next() else row }
    }

    /** [rows] with [id] renamed to [name], trimmed; a blank one goes back to the row's default title. */
    fun rename(rows: List<HomeRowSetting>, id: String, name: String): List<HomeRowSetting> = rows.map { row ->
        if (row.id == id) row.copy(name = name.trim().ifEmpty { null }) else row
    }

    fun setLook(rows: List<HomeRowSetting>, id: String, look: RowLook): List<HomeRowSetting> = rows.map { if (it.id == id) it.copy(look = look) else it }

    fun show(rows: List<HomeRowSetting>, id: String, shown: Boolean): List<HomeRowSetting> = rows.map { if (it.id == id) it.copy(hidden = !shown) else it }
}

/** The profile hid every row of [rows] the editor lists: Seerr's count only with [seerr]. */
fun allRowsHidden(rows: List<HomeRowSetting>, seerr: Boolean): Boolean = rows.filter { seerr || it.id !in HomeLayout.SEERR_ROWS }.let { listed -> listed.isNotEmpty() && listed.all { it.hidden } }

fun rowLookOffer(id: String): RowLookOffer = when (id) {
    HomeLayout.CONTINUE -> RowLookOffer.SizeAndCount
    in HomeLayout.SEERR_ROWS -> RowLookOffer.SizeOnly
    else -> RowLookOffer.Everything
}
