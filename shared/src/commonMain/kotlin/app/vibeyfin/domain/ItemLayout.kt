package app.vibeyfin.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The parts of a title's page under its hero, in today's order. */
enum class ItemSection { Episodes, Cast, Extras, Collections, MoreLikeThis, TechnicalInfo }

/** One section as the profile arranged it: shown, or [hidden]. */
@Serializable
data class ItemSectionSetting(val section: ItemSection, val hidden: Boolean = false)

/** The order of a title page's sections and which are hidden, stored per profile as JSON. */
object ItemLayout {
    private val json: Json = Json { ignoreUnknownKeys = true }

    /** Every section, in the stored order; sections the stored text doesn't name follow in today's order. */
    fun parse(value: String): List<ItemSectionSetting> {
        val saved: List<ItemSectionSetting> =
            if (value.isBlank()) emptyList() else runCatching { json.decodeFromString<List<ItemSectionSetting>>(value) }.getOrDefault(emptyList())
        val known: List<ItemSectionSetting> = saved.distinctBy { it.section }

        return known + ItemSection.entries.filter { section -> known.none { it.section == section } }.map { ItemSectionSetting(it) }
    }

    fun serialize(sections: List<ItemSectionSetting>): String = json.encodeToString(sections)

    /** The sections a page draws, in order. */
    fun shown(sections: List<ItemSectionSetting>): List<ItemSection> = sections.filterNot { it.hidden }.map { it.section }

    /** [sections] with [section] swapped with its neighbour above ([up]) or below; the same at either end. */
    fun move(sections: List<ItemSectionSetting>, section: ItemSection, up: Boolean): List<ItemSectionSetting> {
        val from: Int = sections.indexOfFirst { it.section == section }
        val to: Int = if (up) from - 1 else from + 1

        if (from < 0 || to !in sections.indices) return sections

        return sections.toMutableList().apply {
            this[from] = sections[to]
            this[to] = sections[from]
        }
    }

    /** [sections] in the order [order] names them; an order that isn't every section once changes nothing. */
    fun reorder(sections: List<ItemSectionSetting>, order: List<ItemSection>): List<ItemSectionSetting> {
        if (order.size != sections.size || order.toSet() != sections.map { it.section }.toSet()) return sections

        return order.map { section -> sections.first { it.section == section } }
    }

    /** [sections] with [section] shown or hidden. */
    fun show(sections: List<ItemSectionSetting>, section: ItemSection, shown: Boolean): List<ItemSectionSetting> = sections.map { if (it.section == section) it.copy(hidden = !shown) else it }
}
