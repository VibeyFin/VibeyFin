package app.vibeyfin.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class TabLayoutTest {
    @Test
    fun nothingSavedIsTodaysTabs() {
        assertEquals(AppTab.entries.toList(), TabLayout.shown(TabLayout.parse(""), offline = false))
    }

    @Test
    fun aSavedOrderComesBackAndATabItDoesNotNameFollows() {
        val saved: String = TabLayout.serialize(listOf(TabSetting(AppTab.Downloads), TabSetting(AppTab.Home), TabSetting(AppTab.Search, hidden = true)))

        val tabs: List<TabSetting> = TabLayout.parse(saved)

        assertEquals(listOf(AppTab.Downloads, AppTab.Home, AppTab.Search, AppTab.Library), tabs.map { it.tab })
        assertEquals(listOf(AppTab.Downloads, AppTab.Home, AppTab.Library), TabLayout.shown(tabs, offline = false))
    }

    @Test
    fun homeCannotBeHidden() {
        val tabs: List<TabSetting> = TabLayout.show(TabLayout.parse(""), AppTab.Home, shown = false)

        assertEquals(AppTab.entries.toList(), TabLayout.shown(tabs, offline = false))
        assertEquals(AppTab.entries.toList(), TabLayout.shown(TabLayout.parse("""[{"tab":"Home","hidden":true}]"""), offline = false))
    }

    @Test
    fun offlineLeavesLibraryOutAndTheStartTabFallsBackToHome() {
        val tabs: List<TabSetting> = TabLayout.show(TabLayout.parse(""), AppTab.Downloads, shown = false)

        assertEquals(listOf(AppTab.Home, AppTab.Search), TabLayout.shown(tabs, offline = true))
        assertEquals(AppTab.Search, TabLayout.start(tabs, AppTab.Search.name, offline = false))
        assertEquals(AppTab.Home, TabLayout.start(tabs, AppTab.Library.name, offline = true))
        assertEquals(AppTab.Home, TabLayout.start(tabs, AppTab.Downloads.name, offline = false))
    }

    @Test
    fun movingAndReordering() {
        val tabs: List<TabSetting> = TabLayout.parse("")

        assertEquals(listOf(AppTab.Search, AppTab.Home, AppTab.Library, AppTab.Downloads), TabLayout.move(tabs, AppTab.Search, up = true).map { it.tab })
        assertEquals(tabs, TabLayout.move(tabs, AppTab.Home, up = true))
        assertEquals(AppTab.entries.reversed(), TabLayout.reorder(tabs, AppTab.entries.reversed()).map { it.tab })
        assertEquals(tabs, TabLayout.reorder(tabs, listOf(AppTab.Home)))
    }
}
