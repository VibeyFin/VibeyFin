package app.vibeyfin.ui.settings

import app.vibeyfin.domain.FilterOption
import app.vibeyfin.domain.HomeLayout
import app.vibeyfin.domain.HomeRowSetting
import app.vibeyfin.domain.ProfileSettings
import app.vibeyfin.ui.common.Strings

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
)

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
)

/**
 * The Home rows page's entries: every row of [arranged] Home has, under its title. [libraries] names the libraries' rows by id;
 * Seerr's rows are left out while the profile has no Seerr ([seerr]).
 */
fun homeRowEntries(arranged: List<HomeRowSetting>, libraries: Map<String, String>, seerr: Boolean): List<HomeRowEntry> {
    val listed: List<HomeRowSetting> = arranged.filter { seerr || (it.id != HomeLayout.REQUESTS && it.id != HomeLayout.DISCOVER) }

    return listed.mapIndexed { index, row ->
        val default: String = when (row.id) {
            HomeLayout.CONTINUE -> Strings.continueWatching
            HomeLayout.REQUESTS -> Strings.homeRowsRequests
            HomeLayout.MY_LIST -> Strings.myList
            HomeLayout.DISCOVER -> Strings.homeRowsDiscover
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

/** The Home group of the root page: links to the Featured page and the Home rows page, each with a short summary. */
internal fun homeSection(v: SettingsValues): SettingsSection = SettingsSection(
    Strings.settingsGroupHome,
    footer = null,
    items = listOf(
        LinkItem(
            SettingKey.Featured,
            Strings.featuredTitle,
            target = SettingsPageId.Featured,
            value = heroItemOptions().firstOrNull { it.value == v.homeHeroItems }?.label,
            visible = v.hasProfile,
        ),
        LinkItem(SettingKey.HomeRows, Strings.homeRowsTitle, target = SettingsPageId.HomeRows, visible = v.hasProfile),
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
