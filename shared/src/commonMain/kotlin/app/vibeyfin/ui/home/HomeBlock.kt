package app.vibeyfin.ui.home

import app.vibeyfin.domain.HomeLayout
import app.vibeyfin.domain.HomeRowSetting
import app.vibeyfin.domain.RowLook
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.seerr.SeerrListKind
import app.vibeyfin.ui.seerr.homeRowId

/** One part of Home under the hero, in the order the profile arranged them: the screens draw [HomeUiState.layout] top to bottom. */
sealed interface HomeBlock {
    /** Tells the blocks apart for the screens' lists. */
    val key: String

    /** Continue watching, under its [title] (the profile's own name for it, or the default), its cards as [look] says. */
    data class ContinueWatching(val title: String, val look: RowLook = RowLook()) : HomeBlock {
        override val key: String get() = HomeLayout.CONTINUE
    }

    /** Seerr's row of the profile's own requests, when Seerr is set up; the screen draws it from Seerr's own state. */
    data class Requests(val look: RowLook = RowLook()) : HomeBlock {
        override val key: String get() = HomeLayout.REQUESTS
    }

    /** One of Seerr's discover rows, when Seerr is set up; the screen draws it from Seerr's own state. */
    data class Discover(val kind: SeerrListKind, val look: RowLook = RowLook()) : HomeBlock {
        override val key: String get() = kind.homeRowId
    }

    data class Row(val row: MediaRow) : HomeBlock {
        override val key: String get() = row.id
    }

    /** Two grey rows holding the place of the library rows while the libraries are being listed. */
    data object Placeholder : HomeBlock {
        override val key: String get() = "placeholder"
    }
}

/**
 * Home's blocks as [arranged] says: hidden ones left out, renamed ones under their name. [rows] are the loaded rows: My List,
 * each library's Recently added (by its row id) and the genre rows, which all go where [HomeLayout.GENRES] is.
 */
internal fun homeBlocks(arranged: List<HomeRowSetting>, rows: List<MediaRow>, loadingLibraries: Boolean): List<HomeBlock> {
    val placeholder: Boolean = loadingLibraries && rows.isEmpty()

    return arranged.filterNot { it.hidden }.flatMap { setting ->
        when (setting.id) {
            HomeLayout.CONTINUE -> listOf(HomeBlock.ContinueWatching(setting.name ?: Strings.continueWatching, setting.look))
            HomeLayout.REQUESTS -> listOf(HomeBlock.Requests(setting.look))
            in HomeLayout.DISCOVER_ROWS -> SeerrListKind.entries.filter { it.homeRowId == setting.id }.map { HomeBlock.Discover(it, setting.look) }
            HomeLayout.GENRES -> rows.filter { it.seeAll is SeeAll.Genre }.map { HomeBlock.Row(it.copy(look = setting.look)) }
            HomeLayout.MY_LIST -> if (placeholder) listOf(HomeBlock.Placeholder) else named(rows, setting)
            else -> named(rows, setting)
        }
    }
}

private fun named(rows: List<MediaRow>, setting: HomeRowSetting): List<HomeBlock> = rows.filter { it.id == setting.id }.map { row ->
    HomeBlock.Row(row.copy(title = setting.name ?: row.title, look = setting.look))
}

/** The libraries that get a Recently added row on Home: those that hold video, the first [MAX_LATEST_ROWS]. */
fun homeLibraryRows(libraries: List<MediaItem>): List<MediaItem> = libraries.filter { it.holdsVideo }.take(MAX_LATEST_ROWS)

// A server with many libraries would bury the genre rows under them
private const val MAX_LATEST_ROWS: Int = 6
