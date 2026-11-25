package app.vibeyfin.ui.settings

import app.vibeyfin.domain.FilterOption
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
)

/** The Home group of the root page: the hero, the genre rows and watched titles. The hero's rows show only while it is on. */
internal fun homeSection(v: SettingsValues): SettingsSection {
    val hero: Boolean = v.hasProfile && v.homeHeroItems > 0

    return SettingsSection(
        Strings.settingsGroupHome,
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
            ChoiceItem(SettingKey.HomeGenreRows, Strings.homeGenreRowsTitle, value = v.homeGenreRows, options = genreRowOptions(), visible = v.hasProfile),
            LinkItem(
                SettingKey.ChooseGenres,
                Strings.chooseGenresTitle,
                target = SettingsPageId.HomeGenres,
                value = Strings.chooseGenresSummary(v.home.genreIds.size),
                visible = v.hasProfile && v.homeGenreRows == ProfileSettings.HOME_GENRES_CHOSEN,
            ),
            ToggleItem(SettingKey.ShowWatchedInRows, Strings.showWatchedInRowsTitle, Strings.showWatchedInRowsHelp, checked = v.showWatchedInRows, visible = v.hasProfile),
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
