package app.vibeyfin.ui.settings

import app.vibeyfin.domain.AppTab
import app.vibeyfin.domain.CardSize
import app.vibeyfin.domain.FilterOption
import app.vibeyfin.domain.GridDensity
import app.vibeyfin.domain.HomeLayout
import app.vibeyfin.domain.HomeRowSetting
import app.vibeyfin.domain.ProfileSettings
import app.vibeyfin.domain.RowArtwork
import app.vibeyfin.domain.RowLook
import app.vibeyfin.domain.RowLookOffer
import app.vibeyfin.domain.TabSetting
import app.vibeyfin.i18n.Formats
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.home.CardMarks
import app.vibeyfin.ui.home.WIDE_CARD_SCALE
import app.vibeyfin.ui.home.scale
import app.vibeyfin.ui.seerr.SeerrListKind
import app.vibeyfin.ui.seerr.homeRowId
import app.vibeyfin.ui.seerr.title

/** Home's settings beyond the row counts, as stored; each has today's Home as its default. */
data class HomeSettingsValues(
    val heroSource: Int = ProfileSettings.HERO_FROM_NEW_AND_MY_LIST,
    val heroHeight: Int = ProfileSettings.HERO_STANDARD,
    val heroAdvanceSeconds: Int = ProfileSettings.DEFAULT_HERO_ADVANCE_SECONDS,
    /** The genres chosen for Home's rows, in the order chosen. */
    val genreIds: List<String> = emptyList(),
    /** The server's genres, biggest first; null while they are read. */
    val genres: List<FilterOption>? = null,
    /** Home's rows as the profile arranged them, for the Home rows page. */
    val rows: List<HomeRowEntry> = emptyList(),
    /** The row whose own page is open; null before one is. */
    val row: HomeRowLookEntry? = null,
    /** The tabs as the profile arranged them, for the Tabs page. */
    val tabs: List<HomeRowEntry> = emptyList(),
    /** The tab the app opens on. */
    val startTab: AppTab = AppTab.Home,
    /** The server's libraries of films and shows, for the Libraries page; null while they are read. */
    val libraries: List<FilterOption>? = null,
    /** The libraries the profile hid, by id. */
    val hiddenLibraryIds: Set<String> = emptySet(),
)

/** The row a row's own page is about: its [title], its [look], and what the page [offer]s for it. */
data class HomeRowLookEntry(val id: String, val title: String, val look: RowLook, val offer: RowLookOffer) {
    /** The preview's sample cards are wide: Continue watching's always are, other rows' when their artwork is. */
    val previewWide: Boolean get() = offer == RowLookOffer.SizeAndCount || (offer == RowLookOffer.Everything && look.artwork != RowArtwork.Poster)

    /** The sample cards' width as a share of a medium poster's. */
    val previewWidthScale: Float get() = look.size.scale * if (previewWide) WIDE_CARD_SCALE else 1f

    /** What the preview's sample card at [index] shows, so each mark the row shows appears on one of them. */
    fun previewMarks(index: Int): CardMarks = when (offer) {
        RowLookOffer.Everything -> CardMarks(
            showsTitle = look.titles,
            progress = PREVIEW_PROGRESS.takeIf { look.progress && index == 0 },
            watched = look.watched && index == 1,
            downloaded = look.downloaded && index == 0,
            rating = Strings.ratingTag(PREVIEW_RATING).takeIf { look.rating },
        )

        RowLookOffer.SizeAndCount -> CardMarks(showsTitle = true, progress = PREVIEW_PROGRESS, watched = false, downloaded = false, rating = null)

        RowLookOffer.SizeOnly -> CardMarks(showsTitle = true, progress = null, watched = false, downloaded = false, rating = null)
    }
}

private const val PREVIEW_PROGRESS: Float = 0.45f
private const val PREVIEW_RATING: Double = 7.8

/**
 * One row of the Home rows page: its [title] (the profile's [name], or the default), whether it is [shown], and what its menu offers.
 * [id] is what the row's switch and menu send back.
 */
data class HomeRowEntry(
    val id: String,
    val title: String,
    val name: String?,
    val shown: Boolean,
    val canRename: Boolean,
    val canMoveUp: Boolean,
    val canMoveDown: Boolean,
    /** Its switch can hide it; Home's tab can't be hidden. */
    val canHide: Boolean = true,
    /** Tapping it opens its own page; a tab has none. */
    val opensPage: Boolean = true,
)

/**
 * The Home rows page's entries: every row of [arranged] Home has, under its title. [libraries] names the libraries' rows by id;
 * Seerr's rows are left out while the profile has no Seerr ([seerr]).
 */
fun homeRowEntries(arranged: List<HomeRowSetting>, libraries: Map<String, String>, seerr: Boolean): List<HomeRowEntry> {
    val listed: List<HomeRowSetting> = arranged.filter { seerr || it.id !in HomeLayout.SEERR_ROWS }

    return listed.mapIndexed { index, row ->
        val default: String = when (row.id) {
            HomeLayout.CONTINUE -> Strings.continueWatching
            HomeLayout.REQUESTS -> Strings.homeRowsRequests
            HomeLayout.MY_LIST -> Strings.myList
            in HomeLayout.DISCOVER_ROWS -> SeerrListKind.entries.first { it.homeRowId == row.id }.title()
            HomeLayout.GENRES -> Strings.homeRowsGenres
            else -> libraries[row.id]?.let { Strings.recentlyAddedIn(it) } ?: Strings.recentlyAdded
        }

        HomeRowEntry(
            id = row.id,
            title = row.name ?: default,
            name = row.name,
            shown = !row.hidden,
            canRename = row.id == HomeLayout.CONTINUE || row.id == HomeLayout.MY_LIST || row.id.startsWith(LATEST_PREFIX),
            canMoveUp = index > 0,
            canMoveDown = index < listed.lastIndex,
        )
    }
}

private const val LATEST_PREFIX: String = "latest:"

/** The rows of Home, each with a switch and a menu to move or rename it, drawn by each app ([CustomKind.HomeRowsEditor]). */
fun homeRowsPage(v: SettingsValues): SettingsPage = SettingsPage(
    SettingsPageId.HomeRows,
    Strings.homeRowsTitle,
    listOf(
        SettingsSection(
            title = null,
            footer = Strings.homeRowsFooter,
            items = listOf(CustomItem(SettingKey.HomeRowsEditor, Strings.homeRowsTitle, kind = CustomKind.HomeRowsEditor, visible = v.hasProfile)),
        ),
        SettingsSection(
            Strings.homeRowsGenres,
            footer = null,
            items = listOf(
                ChoiceItem(SettingKey.HomeGenreRows, Strings.homeGenreRowsTitle, value = v.homeGenreRows, options = genreRowOptions(), visible = v.hasProfile),
                LinkItem(
                    SettingKey.ChooseGenres,
                    Strings.chooseGenresTitle,
                    target = SettingsPageId.HomeGenres,
                    value = Strings.chooseGenresSummary(v.home.genreIds.size),
                    visible = v.hasProfile && v.homeGenreRows == ProfileSettings.HOME_GENRES_CHOSEN,
                ),
            ),
        ),
        SettingsSection(
            title = null,
            footer = null,
            items = listOf(
                ToggleItem(SettingKey.ShowWatchedInRows, Strings.showWatchedInRowsTitle, Strings.showWatchedInRowsHelp, checked = v.showWatchedInRows, visible = v.hasProfile),
            ),
        ),
        SettingsSection(title = null, footer = null, items = listOf(ActionItem(SettingKey.ResetHomeRows, Strings.homeRowsReset, visible = v.hasProfile))),
    ),
)

/** The root's links to the Featured page and the Home rows page; Featured says how many titles it features. */
internal fun homeLinks(v: SettingsValues): List<LinkItem> = listOf(
    LinkItem(
        SettingKey.Featured,
        Strings.featuredTitle,
        target = SettingsPageId.Featured,
        value = heroItemOptions().firstOrNull { it.value == v.homeHeroItems }?.label,
        visible = v.hasProfile,
    ),
    LinkItem(SettingKey.HomeRows, Strings.homeRowsTitle, target = SettingsPageId.HomeRows, visible = v.hasProfile),
    LinkItem(SettingKey.Tabs, Strings.tabsTitle, target = SettingsPageId.Tabs, value = v.home.startTab.label(), visible = v.hasProfile),
    LinkItem(
        SettingKey.Libraries,
        Strings.librariesTitle,
        target = SettingsPageId.Libraries,
        value = v.home.hiddenLibraryIds.size.let { if (it == 0) Strings.librariesAllShown else Strings.librariesHidden(it) },
        visible = v.hasProfile,
    ),
)

/** The hero above Continue watching: how many titles, where from, its size and pace. Its other rows show only while it is on. */
fun featuredPage(v: SettingsValues): SettingsPage {
    val hero: Boolean = v.hasProfile && v.homeHeroItems > 0

    return SettingsPage(
        SettingsPageId.Featured,
        Strings.featuredTitle,
        listOf(
            SettingsSection(
                title = null,
                footer = null,
                items = listOf(
                    ChoiceItem(SettingKey.HomeHeroItems, Strings.homeHeroItemsTitle, value = v.homeHeroItems, options = heroItemOptions(), visible = v.hasProfile),
                    ChoiceItem(
                        SettingKey.HeroSource,
                        Strings.heroSourceTitle,
                        value = v.home.heroSource,
                        options = ProfileSettings.HERO_SOURCE_CHOICES.map { SettingOption(it, Strings.heroSourceLabel(it)) },
                        visible = hero,
                    ),
                    ChoiceItem(
                        SettingKey.HeroHeight,
                        Strings.heroHeightTitle,
                        value = v.home.heroHeight,
                        options = ProfileSettings.HERO_HEIGHT_CHOICES.map { SettingOption(it, Strings.heroHeightLabel(it)) },
                        visible = hero,
                    ),
                    ChoiceItem(
                        SettingKey.HeroPace,
                        Strings.heroPaceTitle,
                        value = v.home.heroAdvanceSeconds,
                        options = ProfileSettings.HERO_ADVANCE_CHOICES.map { SettingOption(it, Strings.heroPaceLabel(it)) },
                        visible = hero && v.homeHeroItems > 1,
                    ),
                ),
            ),
        ),
    )
}

/** One switch per genre the server lists, biggest first; a genre's code is its id. */
fun homeGenresPage(v: SettingsValues): SettingsPage {
    val genres: List<FilterOption>? = v.home.genres
    val items: List<SettingItem> = genres?.map { genre ->
        ToggleItem(SettingKey.GenreOption, genre.name, checked = genre.id in v.home.genreIds, code = genre.id, visible = v.hasProfile)
    } ?: listOf(InfoItem(SettingKey.GenreOption, Strings.chooseGenresLoading, value = "", visible = v.hasProfile))

    return SettingsPage(SettingsPageId.HomeGenres, Strings.chooseGenresTitle, listOf(SettingsSection(title = null, footer = Strings.chooseGenresFooter, items = items)))
}

private fun heroItemOptions(): List<SettingOption> = ProfileSettings.HOME_HERO_CHOICES.map { value ->
    SettingOption(value, if (value == 0) Strings.homeHeroItemsOff else Strings.homeHeroItemsCount(value))
}

private fun genreRowOptions(): List<SettingOption> = ProfileSettings.HOME_GENRE_CHOICES.map { value ->
    val label: String = when (value) {
        ProfileSettings.HOME_GENRES_ALL -> Strings.homeGenreRowsAll
        ProfileSettings.HOME_GENRES_NONE -> Strings.homeGenreRowsNone
        ProfileSettings.HOME_GENRES_CHOSEN -> Strings.homeGenreRowsChosen
        else -> Strings.homeGenreRowsTop(value)
    }

    SettingOption(value, label)
}

/** One row's look: its artwork, size, count and See all grid, and what its cards show, under a preview each app draws. */
fun homeRowPage(v: SettingsValues): SettingsPage {
    val row: HomeRowLookEntry? = v.home.row
    val look: RowLook = row?.look ?: RowLook()
    val offer: RowLookOffer? = row?.offer
    val shown: Boolean = v.hasProfile && offer != null
    val everything: Boolean = shown && offer == RowLookOffer.Everything
    val counted: Boolean = shown && offer != RowLookOffer.SizeOnly

    return SettingsPage(
        SettingsPageId.HomeRow,
        row?.title ?: Strings.homeRowsTitle,
        listOf(
            SettingsSection(title = null, footer = null, items = listOf(CustomItem(SettingKey.HomeRowPreview, Strings.homeRowPreview, kind = CustomKind.RowLookPreview, visible = shown))),
            SettingsSection(
                Strings.homeRowArtwork,
                footer = Strings.homeRowArtworkFooter,
                items = listOf(ChoiceItem(SettingKey.RowArtwork, Strings.homeRowArtwork, value = look.artwork.ordinal, options = artworkOptions(), asPage = true, visible = everything)),
            ),
            SettingsSection(
                title = null,
                footer = null,
                items = listOf(
                    ChoiceItem(SettingKey.RowCardSize, Strings.homeRowCardSize, value = look.size.ordinal, options = sizeOptions(), visible = shown),
                    ChoiceItem(SettingKey.RowCount, Strings.homeRowCount, value = look.count, options = countOptions(), visible = counted),
                    ChoiceItem(SettingKey.RowGrid, Strings.homeRowGrid, value = look.grid.ordinal, options = gridOptions(), visible = everything),
                ),
            ),
            SettingsSection(
                Strings.homeRowOnCards,
                footer = null,
                items = listOf(
                    ToggleItem(SettingKey.RowTitles, Strings.homeRowTitles, checked = look.titles, visible = everything),
                    ToggleItem(SettingKey.RowProgress, Strings.homeRowProgress, checked = look.progress, visible = everything),
                    ToggleItem(SettingKey.RowWatched, Strings.homeRowWatched, checked = look.watched, visible = everything),
                    ToggleItem(SettingKey.RowDownloaded, Strings.homeRowDownloaded, checked = look.downloaded, visible = everything),
                    ToggleItem(SettingKey.RowRating, Strings.homeRowRating, checked = look.rating, visible = everything),
                ),
            ),
            SettingsSection(title = null, footer = null, items = listOf(ActionItem(SettingKey.ResetHomeRow, Strings.homeRowReset, visible = shown))),
        ),
    )
}

private fun artworkOptions(): List<SettingOption> = RowArtwork.entries.map { artwork ->
    val label: String = when (artwork) {
        RowArtwork.Poster -> Strings.homeRowArtworkPoster
        RowArtwork.Landscape -> Strings.homeRowArtworkLandscape
        RowArtwork.Thumb -> Strings.homeRowArtworkThumb
    }

    SettingOption(artwork.ordinal, label)
}

private fun sizeOptions(): List<SettingOption> = CardSize.entries.map { size ->
    val label: String = when (size) {
        CardSize.Small -> Strings.homeRowSizeSmall
        CardSize.Medium -> Strings.homeRowSizeMedium
        CardSize.Large -> Strings.homeRowSizeLarge
    }

    SettingOption(size.ordinal, label)
}

private fun gridOptions(): List<SettingOption> = GridDensity.entries.map { grid ->
    val label: String = when (grid) {
        GridDensity.Compact -> Strings.homeRowGridCompact
        GridDensity.Standard -> Strings.homeRowGridStandard
        GridDensity.Large -> Strings.homeRowGridLarge
    }

    SettingOption(grid.ordinal, label)
}

private fun countOptions(): List<SettingOption> = RowLook.COUNT_CHOICES.map { SettingOption(it, Formats.current.integer(it.toLong())) }

/** The tab bar's tabs, each with a switch and a menu to move it, the tab the app opens on, and a reset. */
fun tabsPage(v: SettingsValues): SettingsPage {
    val shown: List<HomeRowEntry> = v.home.tabs.filter { it.shown }

    return SettingsPage(
        SettingsPageId.Tabs,
        Strings.tabsTitle,
        listOf(
            SettingsSection(
                title = null,
                footer = Strings.tabsFooter,
                items = listOf(CustomItem(SettingKey.TabsEditor, Strings.tabsTitle, kind = CustomKind.TabsEditor, visible = v.hasProfile)),
            ),
            SettingsSection(
                title = null,
                footer = null,
                items = listOf(
                    ChoiceItem(
                        SettingKey.StartTab,
                        Strings.startTab,
                        value = v.home.startTab.ordinal,
                        options = shown.mapNotNull { entry -> AppTab.entries.firstOrNull { it.name == entry.id } }.map { SettingOption(it.ordinal, it.label()) },
                        visible = v.hasProfile,
                    ),
                ),
            ),
            SettingsSection(title = null, footer = null, items = listOf(ActionItem(SettingKey.ResetTabs, Strings.tabsReset, visible = v.hasProfile))),
        ),
    )
}

/** The Tabs page's entries: every tab in the profile's order, Home's switch fixed on. */
fun tabEntries(tabs: List<TabSetting>): List<HomeRowEntry> = tabs.mapIndexed { index, setting ->
    HomeRowEntry(
        id = setting.tab.name,
        title = setting.tab.label(),
        name = null,
        shown = !setting.hidden,
        canRename = false,
        canMoveUp = index > 0,
        canMoveDown = index < tabs.lastIndex,
        canHide = setting.tab != AppTab.Home,
        opensPage = false,
    )
}

/** The tab's name, as the bar shows it. */
fun AppTab.label(): String = when (this) {
    AppTab.Home -> Strings.tabHome
    AppTab.Search -> Strings.tabSearch
    AppTab.Library -> Strings.tabLibrary
    AppTab.Downloads -> Strings.tabDownloads
}

/** One switch per library of films and shows; the last one shown can't be turned off. */
fun librariesPage(v: SettingsValues): SettingsPage {
    val libraries: List<FilterOption>? = v.home.libraries
    val shownCount: Int = libraries.orEmpty().count { it.id !in v.home.hiddenLibraryIds }
    val items: List<SettingItem> = libraries?.map { library ->
        val shown: Boolean = library.id !in v.home.hiddenLibraryIds

        ToggleItem(SettingKey.LibraryOption, library.name, checked = shown, code = library.id, visible = v.hasProfile, enabled = !shown || shownCount > 1)
    } ?: listOf(InfoItem(SettingKey.LibraryOption, Strings.chooseGenresLoading, value = "", visible = v.hasProfile))

    return SettingsPage(SettingsPageId.Libraries, Strings.librariesTitle, listOf(SettingsSection(title = null, footer = Strings.librariesFooter, items = items)))
}
