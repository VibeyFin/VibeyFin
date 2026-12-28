package app.vibeyfin.tv.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import app.vibeyfin.domain.StartDestination
import app.vibeyfin.domain.model.ProfileRef
import app.vibeyfin.tv.addserver.TvAddServerRoute
import app.vibeyfin.tv.category.TvCategoryRoute
import app.vibeyfin.tv.category.toFilter
import app.vibeyfin.tv.detail.TvItemRoute
import app.vibeyfin.tv.home.TvHomeRoute
import app.vibeyfin.tv.player.TvPlayerRoute
import app.vibeyfin.tv.start.TvStartScreen
import app.vibeyfin.tv.whoswatching.TvWhoIsWatchingRoute
import app.vibeyfin.ui.home.HomeExit
import app.vibeyfin.ui.startup.StartupViewModel
import org.koin.androidx.compose.koinViewModel

private fun NavHostController.openAsRoot(route: TvRoute) {
    navigate(route) { popUpTo(graph.id) { inclusive = true } }
}

@Composable
internal fun TvNavHost() {
    val navController: NavHostController = rememberNavController()

    NavHost(navController = navController, startDestination = TvRoute.Startup) {
        composable<TvRoute.Startup> {
            val startup: StartupViewModel = koinViewModel()
            val destination: StartDestination? by startup.destination.collectAsStateWithLifecycle()

            LaunchedEffect(destination) {
                when (val decided = destination) {
                    null -> Unit
                    StartDestination.Servers -> navController.openAsRoot(TvRoute.AddServer)
                    StartDestination.Home -> navController.openAsRoot(TvRoute.Home)
                    is StartDestination.WhoIsWatching -> navController.openAsRoot(TvRoute.WhoIsWatching(decided.serverId, decided.pinFor?.userId))
                }
            }

            TvStartScreen()
        }

        composable<TvRoute.AddServer> {
            TvAddServerRoute(onOpenServer = { serverId -> navController.openAsRoot(TvRoute.WhoIsWatching(serverId)) })
        }

        composable<TvRoute.WhoIsWatching> { entry ->
            val route: TvRoute.WhoIsWatching = entry.toRoute()

            TvWhoIsWatchingRoute(
                serverId = route.serverId,
                pinFor = route.pinUserId?.let { ProfileRef(route.serverId, it) },
                onSwitchServer = { navController.navigate(TvRoute.AddServer) },
                onSignedIn = { navController.openAsRoot(TvRoute.Home) },
            )
        }

        composable<TvRoute.Home> {
            TvHomeRoute(
                onExit = { exit ->
                    when (exit) {
                        is HomeExit.WhoIsWatching -> navController.openAsRoot(TvRoute.WhoIsWatching(exit.serverId))
                        HomeExit.Servers -> navController.openAsRoot(TvRoute.AddServer)
                    }
                },
                onOpenItem = { itemId -> navController.navigate(TvRoute.Item(itemId)) { launchSingleTop = true } },
                onPlay = { itemId -> navController.navigate(TvRoute.Player(itemId, startOver = false)) { launchSingleTop = true } },
                onOpenList = { target -> navController.navigate(TvRoute.FilteredList(target.kind, target.id, target.name)) { launchSingleTop = true } },
            )
        }

        composable<TvRoute.Item> { entry ->
            val route: TvRoute.Item = entry.toRoute()

            TvItemRoute(
                itemId = route.itemId,
                onPlay = { itemId, startOver -> navController.navigate(TvRoute.Player(itemId, startOver)) },
                onOpen = { item -> navController.navigate(TvRoute.Item(item.id)) },
                onExit = { exit ->
                    when (exit) {
                        is HomeExit.WhoIsWatching -> navController.openAsRoot(TvRoute.WhoIsWatching(exit.serverId))
                        HomeExit.Servers -> navController.openAsRoot(TvRoute.AddServer)
                    }
                },
            )
        }

        composable<TvRoute.FilteredList> { entry ->
            val route: TvRoute.FilteredList = entry.toRoute()

            TvCategoryRoute(
                filter = route.toFilter(),
                onOpen = { item -> navController.navigate(TvRoute.Item(item.id)) { launchSingleTop = true } },
                onExit = { exit ->
                    when (exit) {
                        is HomeExit.WhoIsWatching -> navController.openAsRoot(TvRoute.WhoIsWatching(exit.serverId))
                        HomeExit.Servers -> navController.openAsRoot(TvRoute.AddServer)
                    }
                },
            )
        }

        composable<TvRoute.Player> { entry ->
            val route: TvRoute.Player = entry.toRoute()

            TvPlayerRoute(
                itemId = route.itemId,
                startOver = route.startOver,
                onBack = { navController.popBackStack() },
                onExit = { exit ->
                    when (exit) {
                        is HomeExit.WhoIsWatching -> navController.openAsRoot(TvRoute.WhoIsWatching(exit.serverId))
                        HomeExit.Servers -> navController.openAsRoot(TvRoute.AddServer)
                    }
                },
            )
        }
    }
}
