package app.vibeyfin.ui.settings

import app.vibeyfin.domain.ProfileSettings
import app.vibeyfin.ui.common.Strings

/**
 * The root page. While something is typed in its search, it shows the rows of every other page ([others]) whose title or help holds it,
 * grouped under their page's title; the rows work as on their own page.
 */
fun rootPage(v: SettingsValues, others: List<SettingsPage> = emptyList()): SettingsPage {
    val query: String = v.searches[SettingsPageId.Root].orEmpty()
    val sections: List<SettingsSection> = if (query.isBlank()) rootSections(v) else searchSections(query.trim(), rootSections(v), others)

    return SettingsPage(SettingsPageId.Root, Strings.settingsRootTitle, sections, search = query, searchPrompt = Strings.settingsSearchPrompt)
}

// Pages that are lists of a single choice (languages) or the root itself are not searched: their rows are values, not settings.
private fun searchSections(query: String, root: List<SettingsSection>, others: List<SettingsPage>): List<SettingsSection> {
    val onRoot: List<SettingsSection> = root.mapNotNull { section -> matching(section.title ?: Strings.settingsRootTitle, section.items, query) }
    val onPages: List<SettingsSection> = others
        .filter { !it.sheet }
        .mapNotNull { page -> matching(page.title, page.sections.flatMap { it.items }, query) }
    val found: List<SettingsSection> = onRoot + onPages

    return found.ifEmpty { listOf(SettingsSection(title = null, footer = null, items = listOf(InfoItem(SettingKey.NoSettingMatch, Strings.settingsSearchNone(query), value = "")))) }
}

private fun matching(title: String, items: List<SettingItem>, query: String): SettingsSection? {
    val found: List<SettingItem> = items.filter { it.visible && it.isSetting() && it.matches(query) }

    return found.takeIf { it.isNotEmpty() }?.let { SettingsSection(title, footer = null, items = it) }
}

private fun SettingItem.isSetting(): Boolean = this is ToggleItem || this is ChoiceItem || this is LinkItem || this is ActionItem

private fun SettingItem.matches(query: String): Boolean = title.contains(query, ignoreCase = true) || help?.contains(query, ignoreCase = true) == true

private fun rootSections(v: SettingsValues): List<SettingsSection> = listOf(
    profileCardSection(v),
    playbackSection(v),
    homeSection(v),
    lookAndFeelSection(v),
    SettingsSection(
        Strings.notificationsTitle,
        footer = null,
        items = listOf(
            LinkItem(SettingKey.Notifications, Strings.notificationsTitle, target = SettingsPageId.Notifications, visible = v.hasProfile && !v.kidsProfile),
        ),
    ),
    SettingsSection(
        Strings.requestsSection,
        Strings.seerrRowHelp,
        items = listOf(
            LinkItem(
                SettingKey.Seerr,
                Strings.seerr,
                target = SettingsPageId.Seerr,
                value = v.seerrStatus,
                visible = v.hasProfile && !v.kidsProfile && v.seerrStatus != null,
            ),
        ),
    ),
    SettingsSection(
        Strings.settingsGroupKids,
        Strings.settingsKidsFooter,
        items = listOf(
            LinkItem(SettingKey.KidsProfile, Strings.kidsProfileTitle, target = SettingsPageId.KidsAndPin, visible = v.hasProfile),
        ),
    ),
    deviceSection(v),
    downloadsSection(v),
    advancedSection(v),
    developerSection(v),
)

private fun profileCardSection(v: SettingsValues) = SettingsSection(
    title = null,
    footer = null,
    items = listOf(
        LinkItem(
            SettingKey.ProfileCard,
            Strings.profilePageTitle,
            Strings.settingsProfileCardHelp,
            target = SettingsPageId.Profile,
            visible = v.hasProfile,
        ),
    ),
)

private fun playbackSection(v: SettingsValues) = SettingsSection(
    Strings.playbackSection,
    footer = null,
    items = listOf(
        LinkItem(
            SettingKey.Quality,
            Strings.qualityTitle,
            target = SettingsPageId.Quality,
            value = Strings.qualityLabel(v.maxStreamingBitrate),
            visible = v.hasProfile,
        ),
        LinkItem(
            SettingKey.AudioSubtitles,
            Strings.audioAndSubtitles,
            help = v.languagePrefs?.let { languagesSummary(it, v.languages) },
            target = SettingsPageId.AudioSubtitles,
            visible = v.hasProfile,
        ),
        LinkItem(
            SettingKey.Skipping,
            Strings.skippingTitle,
            help = Strings.skippingSummary(v.skipBackSeconds, v.skipForwardSeconds, v.bingeThreshold),
            target = SettingsPageId.Skipping,
            visible = v.hasProfile,
        ),
    ),
)

private fun homeSection(v: SettingsValues) = SettingsSection(
    Strings.settingsGroupHome,
    footer = null,
    items = listOf(
        ChoiceItem(
            SettingKey.HomeHeroItems,
            Strings.homeHeroItemsTitle,
            value = v.homeHeroItems,
            options = heroItemOptions(),
            visible = v.hasProfile,
        ),
        ChoiceItem(
            SettingKey.HomeGenreRows,
            Strings.homeGenreRowsTitle,
            value = v.homeGenreRows,
            options = genreRowOptions(),
            visible = v.hasProfile,
        ),
        ToggleItem(
            SettingKey.ShowWatchedInRows,
            Strings.showWatchedInRowsTitle,
            Strings.showWatchedInRowsHelp,
            checked = v.showWatchedInRows,
            visible = v.hasProfile,
        ),
    ),
)

private fun lookAndFeelSection(v: SettingsValues): SettingsSection = SettingsSection(
    Strings.settingsGroupLookAndFeel,
    footer = null,
    items = listOf(
        LinkItem(SettingKey.Theme, Strings.themeTitle, target = SettingsPageId.Theme, value = Strings.themeName(v.themeId), visible = v.hasProfile),
    ),
)

private fun deviceSection(v: SettingsValues) = SettingsSection(
    Strings.settingsGroupDevice,
    footer = null,
    items = listOf(
        ToggleItem(
            SettingKey.AlwaysAsk,
            Strings.alwaysAskWhoIsWatchingTitle,
            Strings.settingsDeviceHelp,
            checked = v.alwaysAskWhoIsWatching,
        ),
        ToggleItem(SettingKey.OfflineMode, Strings.offlineModeTitle, Strings.offlineModeHelp, checked = v.offlineMode),
        languageItem(v),
    ),
)

private fun languageItem(v: SettingsValues): ChoiceItem {
    val options: List<SettingOption> = listOf(SettingOption(DEVICE_LANGUAGE, Strings.languageDeviceDefault)) +
        v.appLanguages.mapIndexed { index, language -> SettingOption(index + 1, language.name, language.tag) }
    val selected: Int = options.firstOrNull { it.code != null && it.code == v.appLanguage }?.value ?: DEVICE_LANGUAGE
    return ChoiceItem(
        SettingKey.AppLanguage,
        Strings.languageTitle,
        Strings.languageHelp,
        value = selected,
        options = options,
        visible = v.appLanguages.size > 1,
    )
}

internal const val DEVICE_LANGUAGE: Int = 0

private fun downloadsSection(v: SettingsValues) = SettingsSection(
    Strings.tabDownloads,
    footer = null,
    items = listOf(
        ToggleItem(
            SettingKey.DownloadOverMobile,
            Strings.downloadOverMobileTitle,
            Strings.downloadOverMobileHelp,
            checked = v.downloadOverMobile,
            visible = v.hasProfile,
        ),
        ChoiceItem(
            SettingKey.StorageLimit,
            Strings.storageLimitTitle,
            Strings.storageLimitHelp,
            value = v.storageLimitGb,
            options = storageLimitOptions(v.storageLimitGb),
            visible = v.hasProfile,
        ),
        ActionItem(SettingKey.PurgeDownloads, Strings.purgeDownloadsTitle, Strings.purgeDownloadsHelp, destructive = true, visible = v.hasProfile),
    ),
)

private fun developerSection(v: SettingsValues) = SettingsSection(
    Strings.settingsGroupDeveloper,
    footer = null,
    items = v.devToggles.map { ToggleItem(SettingKey.DevFlag, it.flag.label, checked = it.checked, devFlagId = it.flag.id) },
)

private fun advancedSection(v: SettingsValues): SettingsSection {
    val grownUp = !v.kidsProfile

    return SettingsSection(
        Strings.settingsGroupAdvanced,
        footer = null,
        items = listOf(
            ToggleItem(SettingKey.ShowStats, Strings.playbackStatsTitle, checked = v.showPlaybackStats, visible = v.hasProfile && grownUp),
            ActionItem(SettingKey.ResetAll, Strings.resetAll, Strings.resetAllHelp, destructive = true, visible = v.hasProfile && grownUp),
            InfoItem(SettingKey.About, Strings.settingsAbout, value = v.appVersion, visible = grownUp && v.appVersion.isNotEmpty()),
        ),
    )
}

// The sizes the downloads' limit is offered in, gigabytes; 0 is no limit. A size set some other way stays on the list.
private fun storageLimitOptions(current: Int) = (listOf(0, 5, 10, 20, 50, 100) + current).distinct().sorted().map { gigabytes ->
    SettingOption(gigabytes, if (gigabytes == 0) Strings.storageLimitNone else Strings.storageLimitGb(gigabytes))
}

private fun heroItemOptions() = ProfileSettings.HOME_HERO_CHOICES.map { value ->
    SettingOption(value, if (value == 0) Strings.homeHeroItemsOff else Strings.homeHeroItemsCount(value))
}

private fun genreRowOptions() = ProfileSettings.HOME_GENRE_CHOICES.map { value ->
    val label = when (value) {
        ProfileSettings.HOME_GENRES_ALL -> Strings.homeGenreRowsAll
        ProfileSettings.HOME_GENRES_NONE -> Strings.homeGenreRowsNone
        else -> Strings.homeGenreRowsTop(value)
    }
    SettingOption(value, label)
}
