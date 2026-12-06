package app.vibeyfin.ui.item

import app.vibeyfin.domain.ItemSection
import app.vibeyfin.ui.common.Placeholders
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ItemPlaceholderTest {
    @Test
    fun `the placeholder page keeps the profile's sections in their order`() {
        val sections: List<ItemSection> = listOf(ItemSection.MoreLikeThis, ItemSection.Cast)

        assertEquals(sections, placeholderItemPage(ItemUiState(sections = sections)).sections)
    }

    @Test
    fun `only the first poster row the profile shows loads in the placeholder`() {
        val page: ItemUiState = placeholderItemPage(ItemUiState(sections = listOf(ItemSection.Cast, ItemSection.Collections, ItemSection.Extras)))

        assertTrue(page.collections?.loading == true)
        assertNull(page.extras)
        assertNull(page.similar)
    }

    @Test
    fun `a profile that hides every poster row gets none in the placeholder`() {
        val page: ItemUiState = placeholderItemPage(ItemUiState(sections = listOf(ItemSection.Cast, ItemSection.TechnicalInfo)))

        assertNull(page.extras)
        assertNull(page.collections)
        assertNull(page.similar)
    }

    @Test
    fun `before the page has a state the placeholder shows every section`() {
        assertEquals(ItemSection.entries, placeholderItemPage(null).sections)
    }

    @Test
    fun `the placeholder shows only the ratings the profile shows`() {
        val hidden = ShownRatings(community = false, critic = false, age = false)

        val page: ItemUiState = placeholderItemPage(ItemUiState(ratings = hidden))

        assertEquals(Placeholders.item.facts(hidden), page.facts)
        assertEquals(hidden, page.ratings)
    }
}
