package app.vibeyfin.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The app's tabs. Home always stays: going offline and the profile menu land there. */
enum class AppTab { Home, Search, Library, Downloads }

/** One tab as the profile arranged it: shown, or [hidden]. */
@Serializable
data class TabSetting(val tab: AppTab, val hidden: Boolean = false)

/** The order of the tabs and which are hidden, stored per profile as JSON. */
object TabLayout {
    private val json: Json = Json { ignoreUnknownKeys = true }

    /** Every tab, in the stored order; tabs the stored text doesn't name follow in today's order, and Home is never hidden. */
    fun parse(value: String): List<TabSetting> {
        val saved: List<TabSetting> = if (value.isBlank()) emptyList() else runCatching { json.decodeFromString<List<TabSetting>>(value) }.getOrDefault(emptyList())
        val known: List<TabSetting> = saved.distinctBy { it.tab }
        val missing: List<TabSetting> = AppTab.entries.filter { tab -> known.none { it.tab == tab } }.map { TabSetting(it) }

        return (known + missing).map { if (it.tab == AppTab.Home) it.copy(hidden = false) else it }
    }

    fun serialize(tabs: List<TabSetting>): String = json.encodeToString(tabs)

    /** The tabs the bar shows, in order: hidden ones left out, and Library while offline, which needs the server. */
    fun shown(tabs: List<TabSetting>, offline: Boolean): List<AppTab> = tabs.filterNot { it.hidden || (offline && it.tab == AppTab.Library) }.map { it.tab }

    /** The tab the app opens on: [start] when the bar shows it, else Home. */
    fun start(tabs: List<TabSetting>, start: String?, offline: Boolean): AppTab = shown(tabs, offline).firstOrNull { it.name == start } ?: AppTab.Home

    /** [tabs] with [tab] swapped with its neighbour above ([up]) or below; the same at either end. */
    fun move(tabs: List<TabSetting>, tab: AppTab, up: Boolean): List<TabSetting> {
        val from: Int = tabs.indexOfFirst { it.tab == tab }
        val to: Int = if (up) from - 1 else from + 1

        if (from < 0 || to !in tabs.indices) return tabs

        return tabs.toMutableList().apply {
            this[from] = tabs[to]
            this[to] = tabs[from]
        }
    }

    /** [tabs] in the order [order] names them; an order that isn't every tab once changes nothing. */
    fun reorder(tabs: List<TabSetting>, order: List<AppTab>): List<TabSetting> {
        if (order.toSet() != tabs.map { it.tab }.toSet() || order.size != tabs.size) return tabs

        return order.map { tab -> tabs.first { it.tab == tab } }
    }

    /** [tabs] with [tab] shown or hidden; Home stays shown. */
    fun show(tabs: List<TabSetting>, tab: AppTab, shown: Boolean): List<TabSetting> = tabs.map {
        if (it.tab == tab && tab != AppTab.Home) it.copy(hidden = !shown) else it
    }
}
