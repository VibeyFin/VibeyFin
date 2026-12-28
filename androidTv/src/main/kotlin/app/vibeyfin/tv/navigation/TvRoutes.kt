package app.vibeyfin.tv.navigation

import kotlinx.serialization.Serializable

@Serializable
internal sealed interface TvRoute {
    @Serializable
    data object Startup : TvRoute

    @Serializable
    data object AddServer : TvRoute

    @Serializable
    data class WhoIsWatching(val serverId: String, val pinUserId: String? = null) : TvRoute

    @Serializable
    data object Home : TvRoute

    @Serializable
    data class Item(val itemId: String) : TvRoute

    @Serializable
    data class FilteredList(val kind: String, val id: String? = null, val name: String? = null) : TvRoute

    @Serializable
    data class Player(val itemId: String, val startOver: Boolean = false) : TvRoute
}
