package app.vibeyfin.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class ItemLayoutTest {
    @Test
    fun nothingSavedIsTodaysSections() {
        assertEquals(ItemSection.entries.toList(), ItemLayout.shown(ItemLayout.parse("")))
    }

    @Test
    fun aSavedOrderComesBackWithItsHiddenSectionsAndNewOnesFollow() {
        val saved: String = ItemLayout.serialize(listOf(ItemSectionSetting(ItemSection.MoreLikeThis), ItemSectionSetting(ItemSection.Cast, hidden = true)))

        val sections: List<ItemSectionSetting> = ItemLayout.parse(saved)

        assertEquals(listOf(ItemSection.MoreLikeThis, ItemSection.Cast, ItemSection.Episodes, ItemSection.Extras, ItemSection.Collections, ItemSection.TechnicalInfo), sections.map { it.section })
        assertEquals(listOf(ItemSection.MoreLikeThis, ItemSection.Episodes, ItemSection.Extras, ItemSection.Collections, ItemSection.TechnicalInfo), ItemLayout.shown(sections))
    }

    @Test
    fun movingReorderingAndHiding() {
        val sections: List<ItemSectionSetting> = ItemLayout.parse("")

        assertEquals(ItemSection.Cast, ItemLayout.move(sections, ItemSection.Cast, up = true).first().section)
        assertEquals(sections, ItemLayout.move(sections, ItemSection.Episodes, up = true))
        assertEquals(ItemSection.entries.reversed(), ItemLayout.reorder(sections, ItemSection.entries.reversed()).map { it.section })
        assertEquals(sections, ItemLayout.reorder(sections, listOf(ItemSection.Cast)))
        assertEquals(ItemSection.entries - ItemSection.Extras, ItemLayout.shown(ItemLayout.show(sections, ItemSection.Extras, shown = false)))
    }
}
