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
}
