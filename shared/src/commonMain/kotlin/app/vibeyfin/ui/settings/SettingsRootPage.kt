package app.vibeyfin.ui.settings

import app.vibeyfin.ui.common.AppLinks
import app.vibeyfin.ui.common.Strings

/** While a search is typed, the root shows the matching rows of every page, grouped under their path. */
fun rootPage(v: SettingsValues, others: List<SettingsPage> = emptyList()): SettingsPage {
    val query: String = v.searches[SettingsPageId.Root].orEmpty()
    val sections: List<SettingsSection> = rootSections(v)
    val shown: List<SettingsSection> = if (query.isBlank()) sections else searchSections(query.trim(), sections, others)

    return SettingsPage(SettingsPageId.Root, Strings.settingsRootTitle, shown, search = query, searchPrompt = Strings.settingsSearchPrompt)
}

// Pages that are lists of a single choice (languages) are not searched: their rows are values, not settings.
private fun searchSections(query: String, root: List<SettingsSection>, others: List<SettingsPage>): List<SettingsSection> {
    val paths: Map<SettingsPageId, String> = pagePaths(root, others)
    val found: List<SettingsSection> = others
        // A row's own page is about whichever row was opened last, so it is no place to send a search
        .filter { !it.sheet && it.id != SettingsPageId.HomeRow }
        .sortedBy { page -> paths[page.id] ?: page.title }
        .mapNotNull { page -> matching(paths[page.id] ?: page.title, page.sections.flatMap { it.items }, query) }

    return found.ifEmpty { listOf(SettingsSection(title = null, footer = null, items = listOf(InfoItem(SettingKey.NoSettingMatch, Strings.settingsSearchNone(query), value = "")))) }
}

/** Each page's path from the root, its titles joined by " › ": "Player › Seeking". A page no link reaches is left out. */
internal fun pagePaths(root: List<SettingsSection>, others: List<SettingsPage>): Map<SettingsPageId, String> {
    val byId: Map<SettingsPageId, SettingsPage> = others.associateBy { it.id }
    val paths: MutableMap<SettingsPageId, String> = mutableMapOf()
    val queue: ArrayDeque<Pair<SettingsPageId, String>> = ArrayDeque(
        root.flatMap { it.items }.filterIsInstance<LinkItem>().mapNotNull { link -> byId[link.target]?.let { it.id to it.title } },
    )

    while (queue.isNotEmpty()) {
        val (id: SettingsPageId, path: String) = queue.removeFirst()

        if (id in paths) continue
        paths[id] = path
        byId[id]?.sections?.flatMap { it.items }?.filterIsInstance<LinkItem>()?.forEach { link ->
            byId[link.target]?.let { queue.addLast(it.id to "$path › ${it.title}") }
        }
    }

    return paths
}

private fun matching(title: String, items: List<SettingItem>, query: String): SettingsSection? {
    val found: List<SettingItem> = items.filter { it.visible && it.isSetting() && it.matches(query) }

    return found.takeIf { it.isNotEmpty() }?.let { SettingsSection(title, footer = null, items = it) }
}

private fun SettingItem.isSetting(): Boolean = this is ToggleItem || this is ChoiceItem || this is LinkItem || this is ActionItem

private fun SettingItem.matches(query: String): Boolean = title.contains(query, ignoreCase = true) || help?.contains(query, ignoreCase = true) == true

private fun rootSections(v: SettingsValues): List<SettingsSection> {
    val profile: Boolean = v.hasProfile
    val grownUp: Boolean = profile && !v.kidsProfile

    return listOf(
        SettingsSection(
            Strings.settingsGroupProfile,
            footer = null,
            items = listOf(LinkItem(SettingKey.ProfileCard, Strings.profilePageTitle, target = SettingsPageId.Profile, value = v.profileName, visible = profile)),
        ),
        SettingsSection(
            Strings.settingsGroupWatching,
            footer = null,
            items = listOf(
                LinkItem(SettingKey.Skipping, Strings.skippingTitle, target = SettingsPageId.Skipping, visible = profile),
                LinkItem(
                    SettingKey.AudioSubtitles,
                    Strings.audioAndSubtitles,
                    target = SettingsPageId.AudioSubtitles,
                    value = v.languagePrefs?.let { languageName(it.audioLanguage, v.languages) },
                    visible = profile,
                ),
                LinkItem(SettingKey.Quality, Strings.qualityTitle, target = SettingsPageId.Quality, value = Strings.qualityLabel(v.maxStreamingBitrate), visible = profile),
            ),
        ),
        SettingsSection(
            Strings.settingsGroupHomeAndLook,
            footer = null,
            items = homeLinks(v) + LinkItem(SettingKey.Theme, Strings.themeTitle, target = SettingsPageId.Theme, value = Strings.themeName(v.themeId), visible = profile),
        ),
        SettingsSection(
            Strings.settingsGroupNotificationsDownloads,
            footer = null,
            items = listOf(
                LinkItem(
                    SettingKey.Notifications,
                    Strings.notificationsTitle,
                    target = SettingsPageId.Notifications,
                    value = Strings.onOff(v.notificationsEnabled),
                    visible = grownUp,
                ),
                LinkItem(SettingKey.DownloadsPage, Strings.tabDownloads, target = SettingsPageId.Downloads, visible = profile),
            ),
        ),
        SettingsSection(
            Strings.settingsGroupPlugins,
            footer = null,
            items = listOf(LinkItem(SettingKey.Seerr, Strings.seerr, target = SettingsPageId.Seerr, value = v.seerrStatus, visible = grownUp && v.seerrStatus != null)),
        ),
        SettingsSection(
            Strings.settingsGroupSystem,
            footer = null,
            items = listOf(
                LinkItem(SettingKey.ThisDevicePage, Strings.settingsGroupDevice, target = SettingsPageId.ThisDevice),
                LinkItem(SettingKey.AdvancedPage, Strings.settingsGroupAdvanced, target = SettingsPageId.Advanced, visible = grownUp || v.appVersion.isNotEmpty()),
            ),
        ),
        developerSection(v),
    )
}

private fun developerSection(v: SettingsValues) = SettingsSection(
    Strings.settingsGroupDeveloper,
    footer = null,
    items = v.devToggles.map { ToggleItem(SettingKey.DevFlag, it.flag.label, checked = it.checked, code = it.flag.id) },
)

/** Always ask who's watching, Offline mode and the app's language: the settings that belong to the device, not to a profile. */
fun thisDevicePage(v: SettingsValues): SettingsPage = SettingsPage(
    SettingsPageId.ThisDevice,
    Strings.settingsGroupDevice,
    listOf(
        SettingsSection(
            title = null,
            footer = null,
            items = listOf(
                ToggleItem(SettingKey.AlwaysAsk, Strings.alwaysAskWhoIsWatchingTitle, Strings.settingsDeviceHelp, checked = v.alwaysAskWhoIsWatching),
                ToggleItem(SettingKey.OfflineMode, Strings.offlineModeTitle, Strings.offlineModeHelp, checked = v.offlineMode),
                languageItem(v),
            ),
        ),
    ),
)

/** The profile's downloads: mobile data, the storage limit, and deleting what is downloaded. */
fun downloadsPage(v: SettingsValues): SettingsPage = SettingsPage(
    SettingsPageId.Downloads,
    Strings.tabDownloads,
    listOf(
        SettingsSection(
            title = null,
            footer = null,
            items = listOf(
                ToggleItem(
                    SettingKey.DownloadOverMobile,
                    Strings.downloadOverMobileTitle,
                    Strings.downloadOverMobileHelp,
                    checked = v.downloadOverMobile,
                    visible = v.hasProfile,
                ),
                ToggleItem(SettingKey.AutoCleanWatched, Strings.autoCleanWatchedTitle, Strings.autoCleanWatchedHelp, checked = v.autoCleanWatched, visible = v.hasProfile),
                ChoiceItem(
                    SettingKey.StorageLimit,
                    Strings.storageLimitTitle,
                    Strings.storageLimitHelp,
                    value = v.storageLimitGb,
                    options = storageLimitOptions(v.storageLimitGb),
                    visible = v.hasProfile,
                ),
            ),
        ),
        resetSection(SettingKey.ResetDownloads, Strings.tabDownloads, v.hasProfile),
        SettingsSection(
            title = null,
            footer = null,
            items = listOf(ActionItem(SettingKey.PurgeDownloads, Strings.purgeDownloadsTitle, Strings.purgeDownloadsHelp, destructive = true, visible = v.hasProfile)),
        ),
    ),
)

/** The playback stats, resetting every setting and the app's version. A kids profile sees only the version. */
fun advancedPage(v: SettingsValues): SettingsPage {
    val grownUp: Boolean = v.hasProfile && !v.kidsProfile

    return SettingsPage(
        SettingsPageId.Advanced,
        Strings.settingsGroupAdvanced,
        listOf(
            SettingsSection(
                title = null,
                footer = null,
                items = listOf(ToggleItem(SettingKey.ShowStats, Strings.playbackStatsTitle, checked = v.showPlaybackStats, visible = grownUp)),
            ),
            SettingsSection(
                title = null,
                footer = null,
                items = listOf(ActionItem(SettingKey.ResetAll, Strings.resetAll, Strings.resetAllHelp, destructive = true, visible = grownUp)),
            ),
            SettingsSection(
                title = null,
                footer = null,
                items = listOf(
                    InfoItem(SettingKey.About, Strings.settingsAbout, value = v.appVersion, visible = v.appVersion.isNotEmpty()),
                    ExternalLinkItem(SettingKey.PrivacyPolicy, Strings.settingsPrivacyPolicy, url = AppLinks.PRIVACY_POLICY),
                ),
            ),
        ),
    )
}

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

// The sizes the downloads' limit is offered in, gigabytes; 0 is no limit. A size set some other way stays on the list.
private fun storageLimitOptions(current: Int) = (listOf(0, 5, 10, 20, 50, 100) + current).distinct().sorted().map { gigabytes ->
    SettingOption(gigabytes, if (gigabytes == 0) Strings.storageLimitNone else Strings.storageLimitGb(gigabytes))
}
