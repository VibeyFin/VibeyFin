package app.vibeyfin.ui.settings

import app.vibeyfin.domain.ThemeIds
import app.vibeyfin.ui.common.Strings

/** The themes as preview cards, in the order [ThemeIds.all] lists them; each option's code is its theme's id. */
fun themePage(v: SettingsValues): SettingsPage {
    val themeIds: List<String> = ThemeIds.all
    val options: List<SettingOption> = themeIds.mapIndexed { index, id -> SettingOption(index, Strings.themeName(id), id) }
    val selected: Int = themeIds.indexOf(v.themeId).coerceAtLeast(0)

    return SettingsPage(
        SettingsPageId.Theme,
        Strings.themeTitle,
        listOf(
            SettingsSection(
                title = null,
                footer = Strings.themeContrastFooter,
                items = listOf(
                    ChoiceItem(
                        SettingKey.Theme,
                        Strings.themeTitle,
                        Strings.themePageHelp,
                        value = selected,
                        options = options,
                        themePreviews = true,
                        visible = v.hasProfile,
                    ),
                ),
            ),
        ),
    )
}
