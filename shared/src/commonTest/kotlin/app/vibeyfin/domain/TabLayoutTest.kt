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
        val tabs: List<TabSetting> = TabLayout.parse("").withShown(AppTab.Home, shown = false)

        assertEquals(AppTab.entries.toList(), TabLayout.shown(tabs, offline = false))
        assertEquals(AppTab.entries.toList(), TabLayout.shown(TabLayout.parse("""[{"tab":"Home","hidden":true}]"""), offline = false))
    }

    @Test
    fun offlineLeavesLibraryOutAndTheStartTabFallsBackToHome() {
        val tabs: List<TabSetting> = TabLayout.parse("").withShown(AppTab.Downloads, shown = false)

        assertEquals(listOf(AppTab.Home, AppTab.Search), TabLayout.shown(tabs, offline = true))
        assertEquals(AppTab.Search, TabLayout.start(tabs, AppTab.Search.name, offline = false))
        assertEquals(AppTab.Home, TabLayout.start(tabs, AppTab.Library.name, offline = true))
        assertEquals(AppTab.Home, TabLayout.start(tabs, AppTab.Downloads.name, offline = false))
    }

    @Test
    fun movingAndReordering() {
        val tabs: List<TabSetting> = TabLayout.parse("")

        assertEquals(listOf(AppTab.Search, AppTab.Home, AppTab.Library, AppTab.Downloads), tabs.moved(AppTab.Search, MoveDirection.Up).map { it.tab })
        assertEquals(tabs, tabs.moved(AppTab.Home, MoveDirection.Up))
        assertEquals(AppTab.entries.reversed(), tabs.reordered(AppTab.entries.reversed()).map { it.tab })
        assertEquals(tabs, tabs.reordered(listOf(AppTab.Home)))
    }

    @Test
    fun `a tab this build doesn't know is left out and the rest stay as saved`() {
        val tabs = TabLayout.parse("[{\"tab\":\"Radio\"},{\"tab\":\"Search\",\"hidden\":true}]")

        assertEquals(TabSetting(AppTab.Search, hidden = true), tabs.first())
        assertEquals(AppTab.entries.size, tabs.size)
    }
}
