package app.vibeyfin.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The app's tabs. Home always stays: going offline and the profile menu land there. */
enum class AppTab { Home, Search, Library, Downloads }

/** One tab as the profile arranged it: shown, or [hidden]. */
@Serializable
data class TabSetting(val tab: AppTab, override val hidden: Boolean = false) : Arranged<AppTab, TabSetting> {
    override val key: AppTab get() = tab

    override fun withHidden(hidden: Boolean): TabSetting = copy(hidden = hidden && tab != AppTab.Home)
}

/** The order of the tabs and which are hidden, stored per profile as JSON. */
object TabLayout {
    private val json: Json = Json { ignoreUnknownKeys = true }

    /** Every tab, in the stored order; tabs the stored text doesn't name follow in today's order, and Home is never hidden. */
    fun parse(value: String): List<TabSetting> {
        val saved: List<TabSetting> = if (value.isBlank()) emptyList() else runCatching { json.decodeFromString<List<TabSetting>>(value) }.getOrDefault(emptyList())
        val known: List<TabSetting> = saved.distinctBy { it.tab }
        val missing: List<TabSetting> = AppTab.entries.filter { tab -> known.none { it.tab == tab } }.map { TabSetting(it) }

        return (known + missing).map { if (it.tab == AppTab.Home) it.withHidden(false) else it }
    }

    fun serialize(tabs: List<TabSetting>): String = json.encodeToString(tabs)

    /** The tabs the bar shows, in order: hidden ones left out, and Library while offline, which needs the server. */
    fun shown(tabs: List<TabSetting>, offline: Boolean): List<AppTab> = tabs.shownKeys().filterNot { offline && it == AppTab.Library }

    /** The tab the app opens on: [start] when the bar shows it, else Home. */
    fun start(tabs: List<TabSetting>, start: String?, offline: Boolean): AppTab = shown(tabs, offline).firstOrNull { it.name == start } ?: AppTab.Home
}
