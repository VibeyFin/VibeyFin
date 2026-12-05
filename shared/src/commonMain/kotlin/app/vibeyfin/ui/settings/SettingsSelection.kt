package app.vibeyfin.ui.settings

/**
 * The page a two-pane Settings opens on: the first page after Root, in [SettingsPageId] order, with a
 * visible toggle or choice to set. Profile is never picked: it opens from the card at the top of the sidebar. With nobody signed in
 * that is the device's own page. Null when no page has anything to set; it then never falls back to Profile.
 */
fun firstSettablePage(pages: Map<SettingsPageId, SettingsPage>): SettingsPageId? = SettingsPageId.entries.firstOrNull { id ->
    id != SettingsPageId.Root && id != SettingsPageId.Profile && pages[id]?.visibleOnly()?.sections.orEmpty()
        .any { section -> section.items.any { it is ToggleItem || it is ChoiceItem } }
}
