package app.vibeyfin.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class ItemLayoutTest {
    @Test
    fun nothingSavedIsTodaysSections() {
        assertEquals(ItemSection.entries.toList(), ItemLayout.parse("").shownKeys())
    }

    @Test
    fun aSavedOrderComesBackWithItsHiddenSectionsAndNewOnesFollow() {
        val saved: String = ItemLayout.serialize(listOf(ItemSectionSetting(ItemSection.MoreLikeThis), ItemSectionSetting(ItemSection.Cast, hidden = true)))

        val sections: List<ItemSectionSetting> = ItemLayout.parse(saved)

        assertEquals(listOf(ItemSection.MoreLikeThis, ItemSection.Cast, ItemSection.Episodes, ItemSection.Extras, ItemSection.Collections, ItemSection.TechnicalInfo), sections.map { it.section })
        assertEquals(listOf(ItemSection.MoreLikeThis, ItemSection.Episodes, ItemSection.Extras, ItemSection.Collections, ItemSection.TechnicalInfo), sections.shownKeys())
    }

    @Test
    fun movingReorderingAndHiding() {
        val sections: List<ItemSectionSetting> = ItemLayout.parse("")

        assertEquals(ItemSection.Cast, sections.moved(ItemSection.Cast, MoveDirection.Up).first().section)
        assertEquals(sections, sections.moved(ItemSection.Episodes, MoveDirection.Up))
        assertEquals(ItemSection.entries.reversed(), sections.reordered(ItemSection.entries.reversed()).map { it.section })
        assertEquals(sections, sections.reordered(listOf(ItemSection.Cast)))
        assertEquals(ItemSection.entries - ItemSection.Extras, sections.withShown(ItemSection.Extras, shown = false).shownKeys())
    }

    @Test
    fun `a section this build doesn't know is left out and the rest stay as saved`() {
        val sections = ItemLayout.parse("[{\"section\":\"Trivia\"},{\"section\":\"Cast\",\"hidden\":true}]")

        assertEquals(ItemSectionSetting(ItemSection.Cast, hidden = true), sections.first())
        assertEquals(ItemSection.entries.size, sections.size)
    }
}
