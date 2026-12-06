package app.vibeyfin.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.decodeFromJsonElement

/** The entries of the stored JSON list [value]. An entry this build can't read costs only itself; text that is no list reads as empty. */
internal inline fun <reified T> Json.decodeEntries(value: String): List<T> {
    val entries: JsonArray = runCatching { parseToJsonElement(value) as? JsonArray }.getOrNull() ?: return emptyList()

    return entries.mapNotNull { entry -> runCatching { decodeFromJsonElement<T>(entry) }.getOrNull() }
}
