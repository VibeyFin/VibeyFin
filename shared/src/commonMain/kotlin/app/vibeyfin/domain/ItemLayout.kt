package app.vibeyfin.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The parts of a title's page under its hero, in today's order. */
enum class ItemSection { Episodes, Cast, Extras, Collections, MoreLikeThis, TechnicalInfo }

/** One section as the profile arranged it: shown, or [hidden]. */
@Serializable
data class ItemSectionSetting(val section: ItemSection, override val hidden: Boolean = false) : Arranged<ItemSection, ItemSectionSetting> {
    override val key: ItemSection get() = section

    override fun withHidden(hidden: Boolean): ItemSectionSetting = copy(hidden = hidden)
}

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
}
