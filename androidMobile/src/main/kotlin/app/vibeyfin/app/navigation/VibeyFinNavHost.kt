@file:OptIn(ExperimentalSharedTransitionApi::class)

package app.vibeyfin.app.navigation

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import app.vibeyfin.app.addserver.AddServerRoute
import app.vibeyfin.app.children.ChildrenRoute
import app.vibeyfin.app.components.TileMenuSheet
import app.vibeyfin.app.downloads.DownloadConfirmDialog
import app.vibeyfin.app.downloads.DownloadsRoute
import app.vibeyfin.app.downloads.RemoveConfirmDialog
import app.vibeyfin.app.downloads.rememberDownloadNotificationPermission
import app.vibeyfin.app.filtered.FilteredListRoute
import app.vibeyfin.app.home.HomeRoute
import app.vibeyfin.app.home.HomeSession
import app.vibeyfin.app.home.OfflineHomeRoute
import app.vibeyfin.app.item.ItemRoute
import app.vibeyfin.app.person.PersonRoute
import app.vibeyfin.app.player.PlayerRoute
import app.vibeyfin.app.player.rememberPlayerTurns
import app.vibeyfin.app.search.SearchRoute
import app.vibeyfin.app.seerr.MyRequestsRoute
import app.vibeyfin.app.seerr.SeerrCollectionRoute
import app.vibeyfin.app.seerr.SeerrCompanyRoute
import app.vibeyfin.app.seerr.SeerrListRoute
import app.vibeyfin.app.seerr.SeerrMenuSheet
import app.vibeyfin.app.seerr.SeerrPersonRoute
import app.vibeyfin.app.seerr.SeerrTitleRoute
import app.vibeyfin.app.servers.ServerDetailsRoute
import app.vibeyfin.app.servers.ServersRoute
import app.vibeyfin.app.settings.QuickConnectApproveRoute
import app.vibeyfin.app.settings.QuickConnectConfirmSheet
import app.vibeyfin.app.settings.SeerrSettingsRoute
import app.vibeyfin.app.settings.SettingsRoute
import app.vibeyfin.app.settings.pageIdOrRoot
import app.vibeyfin.app.startup.StartupRoute
import app.vibeyfin.app.theme.FixedColors
import app.vibeyfin.app.theme.isTabletWidth
import app.vibeyfin.app.theme.keyboardHeight
import app.vibeyfin.app.theme.navigationBarHeight
import app.vibeyfin.app.whoswatching.SignInFlight
import app.vibeyfin.app.whoswatching.WhoIsWatchingRoute
import app.vibeyfin.app.whoswatching.rememberSignInFlight
import app.vibeyfin.domain.HomeFilter
import app.vibeyfin.domain.OfflineMode
import app.vibeyfin.domain.StartDestination
import app.vibeyfin.domain.model.ItemKind
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.domain.model.ProfileRef
import app.vibeyfin.domain.model.SearchKind
import app.vibeyfin.domain.model.SeerrCompany
import app.vibeyfin.domain.model.SeerrCompanyKind
import app.vibeyfin.domain.model.SeerrMediaType
import app.vibeyfin.domain.model.SeerrTitle
import app.vibeyfin.ui.banner.AppBannerViewModel
import app.vibeyfin.ui.home.HomeExit
import app.vibeyfin.ui.home.HomeViewModel
import app.vibeyfin.ui.home.SeeAll
import app.vibeyfin.ui.item.Trailer
import app.vibeyfin.ui.notifications.NotificationOpenViewModel
import app.vibeyfin.ui.notifications.NotificationRoute
import app.vibeyfin.ui.quickconnect.QuickConnectLinkRoute
import app.vibeyfin.ui.quickconnect.QuickConnectLinkViewModel
import app.vibeyfin.ui.seerr.SeerrListKind
import app.vibeyfin.ui.seerr.SeerrNoticeAction
import app.vibeyfin.ui.settings.SettingsPageId
import app.vibeyfin.ui.tabs.TabsUiState
import app.vibeyfin.ui.tabs.TabsViewModel
import app.vibeyfin.ui.tile.TileMenuViewModel
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

private const val SLIDE_MS = PageTransitions.SLIDE_MS

private const val DETAIL_FADE_MS = 300

// Quicker than the page fades in, so it dims first and the page rises out of the dark
private const val DETAIL_UNDER_FADE_MS = 200

// Home rising under the profile's picture as it flies to the button
private const val SIGN_IN_FADE_MS = 400

private const val TAB_FADE_MS = PageTransitions.SWITCH_FADE_MS

private const val PLAYER_FADE_MS = 320

private const val PLAYER_START_SCALE = 0.94f

private fun NavBackStackEntry.opensPlayer() = destination.hasRoute<Player>()

private fun NavBackStackEntry.isTabRoot() = destination.hasRoute<Home>() || destination.hasRoute<Search>() || destination.hasRoute<Library>() || destination.hasRoute<Downloads>()

private fun NavBackStackEntry.isDetail() = destination.hasRoute<Item>()

private fun enter(target: NavBackStackEntry, from: NavBackStackEntry, playerTurns: Boolean) = if (target.opensPlayer() && playerTurns) {
    EnterTransition.None
} else if (from.destination.hasRoute<WhoIsWatching>() && target.isTabRoot()) {
    fadeIn(tween(SIGN_IN_FADE_MS))
} else if (target.isDetail()) {
    // The poster grows into the page's picture (a shared element), so the page itself only fades in under it
    fadeIn(tween(DETAIL_FADE_MS))
} else if (target.isTabRoot()) {
    fadeIn(tween(TAB_FADE_MS))
} else if (target.opensPlayer()) {
    fadeIn(tween(PLAYER_FADE_MS)) + scaleIn(tween(PLAYER_FADE_MS), initialScale = PLAYER_START_SCALE)
} else {
    PageTransitions.open()
}

private fun exit(target: NavBackStackEntry, from: NavBackStackEntry, playerTurns: Boolean) = if (target.opensPlayer() && playerTurns) {
    ExitTransition.None
} else {
    fadeOut(
        tween(
            if (from.destination.hasRoute<WhoIsWatching>() && target.isTabRoot()) {
                SIGN_IN_FADE_MS
            } else if (target.isDetail()) {
                DETAIL_UNDER_FADE_MS
            } else if (target.isTabRoot()) {
                TAB_FADE_MS
            } else if (target.opensPlayer()) {
                PLAYER_FADE_MS
            } else {
                SLIDE_MS
            },
        ),
    )
}

private fun popEnter(leaving: NavBackStackEntry, playerTurns: Boolean) = if (leaving.opensPlayer() && playerTurns) {
    EnterTransition.None
} else if (leaving.opensPlayer()) {
    fadeIn(tween(PLAYER_FADE_MS))
} else if (leaving.isDetail()) {
    fadeIn(tween(DETAIL_FADE_MS))
} else {
    PageTransitions.back()
}

private fun popExit(leaving: NavBackStackEntry, playerTurns: Boolean) = if (leaving.opensPlayer() && playerTurns) {
    ExitTransition.None
} else if (leaving.opensPlayer()) {
    fadeOut(tween(PLAYER_FADE_MS)) + scaleOut(tween(PLAYER_FADE_MS), targetScale = PLAYER_START_SCALE)
} else if (leaving.isDetail()) {
    fadeOut(tween(DETAIL_FADE_MS))
} else {
    PageTransitions.backOut()
}

@Composable
fun VibeyFinNavHost(notificationOpen: NotificationOpenViewModel, quickConnectLink: QuickConnectLinkViewModel) {
    val navController = rememberNavController()
    val homeSession: HomeSession = viewModel()
    val signInFlight = rememberSignInFlight()

    val open: (MediaItem) -> Unit = navController::openItem

    // Leaves the tabs and everything opened from them. Servers goes underneath "Who's watching?" so
    // back from it has somewhere to go. The tabs' saved back stacks belong to this profile: dropped.
    val leave: (HomeExit) -> Unit = { exit ->
        navController.navigate(Servers) { popUpTo(navController.graph.id) }
        Tab.entries.forEach { navController.clearBackStack(it.graph) }

        if (exit is HomeExit.WhoIsWatching) navController.navigate(WhoIsWatching(exit.serverId))
    }

    val appOffline: OfflineMode = koinInject()
    val offline by appOffline.isOffline.collectAsStateWithLifecycle()
    val bannerModel: AppBannerViewModel = koinViewModel()

    ToastEffect(bannerModel)

    val backStackEntry by navController.currentBackStackEntryAsState()

    // The bar belongs to the three tabs and what opens from them; sign-in, settings and the player are without it
    val currentTab = backStackEntry?.destination?.hierarchy?.let { path ->
        Tab.entries.firstOrNull { tab -> path.any { it.hasRoute(tab.graph::class) } }
    }

    val select: (Tab) -> Unit = { tab ->
        if (tab == currentTab) {
            navController.popBackStack(tab.root, inclusive = false)
        } else {
            navController.navigate(tab.graph) {
                // Everything above the root graph is a tab's stack: keep it for when the tab returns
                popUpTo(navController.graph.id) { saveState = true }

                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val tabsViewModel: TabsViewModel = koinViewModel()
    val tabsState: TabsUiState by tabsViewModel.uiState.collectAsStateWithLifecycle()
    val tabs: List<Tab> = tabsState.tabs.map { Tab.valueOf(it.name) }

    NotificationRouteEffect(notificationOpen, backStackEntry, currentTab, select, leave, navController)
    QuickConnectLinkEffect(quickConnectLink, backStackEntry)

    // Back from the root of Library or Downloads goes to Home, as on any app with a bar, not out of the app
    val atOtherRoot = currentTab != null && currentTab != Tab.Home && backStackEntry?.destination?.hasRoute(currentTab.root::class) == true

    BackHandler(enabled = atOtherRoot) { select(Tab.Home) }

    val onPlayer = backStackEntry?.opensPlayer() == true

    TabsEffects(tabsViewModel, tabsState, currentTab, onPlayer, navController, select)

    val playerTurns = rememberPlayerTurns()

    // Less the keyboard, which pageInsetsPadding lifts the page by: the two would otherwise add up
    val bottomBarPadding = (navigationBarHeight() + (if (currentTab != null) FLOATING_BAR_SPACE else 0.dp) - keyboardHeight()).coerceAtLeast(0.dp)

    Scaffold(
        // A black window behind the player, so no edge of the page's color shows beside the picture as it turns
        containerColor = if (onPlayer) FixedColors.videoBackground else MaterialTheme.colorScheme.background,
        // No insets: pages draw edge to edge and keep their own text and controls clear of the bars and cut-outs
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        val tileMenu: TileMenuViewModel = koinViewModel()
        val uriHandler = LocalUriHandler.current
        val openTrailerUrl: (String) -> Unit = { url -> uriHandler.openUri(url) }

        val notices = remember { SnackbarHostState() }

        TileMenuHost(tileMenu, navController, notices, openTrailerUrl)

        var seerrMenu by remember { mutableStateOf<SeerrTitle?>(null) }

        seerrMenu?.let { title ->
            SeerrMenuHost(title, navController, notices, openTrailerUrl, onReopen = { seerrMenu = it }) { seerrMenu = null }
        }

        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                SharedTransitionLayout(Modifier.weight(1f)) {
                    CompositionLocalProvider(
                        LocalSharedTransitionScope provides this,
                        LocalBottomBarPadding provides bottomBarPadding,
                        LocalProfileButton provides profileButtonSlot(navController, offline, leave, signInFlight),
                        LocalAppOffline provides offline,
                        LocalTileLongPress provides { item -> tileMenu.onOpen(item) },
                        // A title the library has gets the library's own menu; the Seerr one is for what can still be requested
                        LocalSeerrLongPress provides { title -> title.jellyfinItemId?.let(tileMenu::onOpenById) ?: run { seerrMenu = title } },
                        LocalOpenTrailerUrl provides openTrailerUrl,
                    ) {
                        NavHost(
                            navController = navController,
                            modifier = Modifier,
                            startDestination = Startup,
                            enterTransition = { enter(targetState, initialState, playerTurns.opening) },
                            exitTransition = { exit(targetState, initialState, playerTurns.opening) },
                            popEnterTransition = { popEnter(initialState, playerTurns.leaving) },
                            popExitTransition = { popExit(initialState, playerTurns.leaving) },
                            // The back gesture scrubs these two. Left alone they are the library's own scale-down, which
                            // looks nothing like the slide the back button plays, so they are the pop pair again.
                            predictivePopEnterTransition = { popEnter(initialState, playerTurns.leaving) },
                            predictivePopExitTransition = { popExit(initialState, playerTurns.leaving) },
                        ) {
                            appGraph(navController, select, leave, homeSession, signInFlight, tabsViewModel::onProfileOpened)
                        }
                    }
                }
            }

            signInFlight.Overlay()
            // What a request from a Seerr poster menu came to, over whatever screen the menu was on
            SnackbarHost(
                notices,
                Modifier.align(Alignment.BottomCenter).bottomOverlayPadding(bottomBarPadding),
            )

            if (currentTab != null) {
                FloatingNavigationBar(
                    selected = currentTab,
                    tabs = tabs,
                    onSelect = select,
                    modifier = Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)),
                )
            }
        }
    }
}

private fun NavGraphBuilder.details(navController: NavHostController, leave: (HomeExit) -> Unit) {
    val open: (MediaItem) -> Unit = navController::openItem

    sharedComposable<Children> { entry ->
        val route = entry.toRoute<Children>()

        CompositionLocalProvider(LocalGridScale provides route.gridScale) {
            ChildrenRoute(
                parentId = route.parentId,
                title = route.title,
                collectionHint = route.collection,
                imageHint = route.imageUrl,
                onBack = { navController.popBackStack() },
                onOpen = open,
                onOpenSeries = { seriesId -> navController.navigate(Item(seriesId)) },
                onExit = leave,
            )
        }
    }

    sharedComposable<FilteredList> { entry ->
        val route = entry.toRoute<FilteredList>()

        CompositionLocalProvider(LocalGridScale provides route.gridScale) {
            FilteredListRoute(
                filter = route.toFilter(),
                onBack = { navController.popBackStack() },
                onOpen = open,
                onExit = leave,
            )
        }
    }

    sharedComposable<Item> { entry ->
        val itemId = entry.toRoute<Item>().itemId

        ItemRoute(
            itemId = itemId,
            onBack = { navController.popBackStack() },
            onPlay = { playId, startOver -> navController.navigate(Player(playId, startOver)) },
            onOpen = open,
            onOpenSeries = { seriesId -> navController.navigate(Item(seriesId)) },
            onOpenPerson = { personId -> navController.navigate(Person(personId)) },
            onExit = leave,
            onOpenSeerr = navController::openSeerr,
        )
    }

    sharedComposable<SeerrPage> { entry ->
        val route = entry.toRoute<SeerrPage>()

        SeerrTitleRoute(
            type = if (route.mediaType == "tv") SeerrMediaType.Show else SeerrMediaType.Movie,
            tmdbId = route.tmdbId,
            onBack = { navController.popBackStack() },
            // The library has it: its own page takes this one's place
            onOpenItem = { itemId -> navController.navigate(Item(itemId)) { popUpTo<SeerrPage> { inclusive = true } } },
            onOpenSeerr = navController::openSeerr,
            onOpenCollection = { navController.navigate(SeerrCollectionPage(it.id, it.name, it.backdropUrl ?: it.posterUrl)) },
            onOpenCompany = navController::openSeerrCompany,
            onOpenPerson = navController::openSeerrPerson,
        )
    }

    sharedComposable<SeerrPersonPage> { entry ->
        SeerrPersonRoute(
            personId = entry.toRoute<SeerrPersonPage>().personId,
            onBack = { navController.popBackStack() },
            onOpen = navController::openSeerr,
            onOpenLibraryPerson = { personId -> navController.navigate(Person(personId)) { popUpTo<SeerrPersonPage> { inclusive = true } } },
        )
    }

    sharedComposable<SeerrCollectionPage> { entry ->
        val route = entry.toRoute<SeerrCollectionPage>()

        SeerrCollectionRoute(route.collectionId, route.name, route.imageHint, onBack = { navController.popBackStack() }, onOpen = navController::openSeerr)
    }

    sharedComposable<SeerrCompanyPage> { entry ->
        val route = entry.toRoute<SeerrCompanyPage>()
        val kind = SeerrCompanyKind.entries.firstOrNull { it.name == route.kind } ?: SeerrCompanyKind.Studio

        SeerrCompanyRoute(kind, route.companyId, onBack = { navController.popBackStack() }, onOpen = navController::openSeerr)
    }

    sharedComposable<SeerrList> { entry ->
        val kind = SeerrListKind.entries.firstOrNull { it.name == entry.toRoute<SeerrList>().kind } ?: SeerrListKind.Trending

        SeerrListRoute(kind, onBack = { navController.popBackStack() }, onOpen = navController::openSeerr)
    }

    sharedComposable<MyRequests> {
        MyRequestsRoute(onBack = { navController.popBackStack() }, onOpen = navController::openSeerr)
    }

    sharedComposable<Person> { entry ->
        PersonRoute(
            personId = entry.toRoute<Person>().personId,
            onBack = { navController.popBackStack() },
            onOpen = open,
            onOpenSeerr = navController::openSeerr,
            onExit = leave,
        )
    }
}

@Composable
private fun TileMenuHost(tileMenu: TileMenuViewModel, navController: NavHostController, notices: SnackbarHostState, openTrailerUrl: (String) -> Unit) {
    val menu by tileMenu.uiState.collectAsStateWithLifecycle()
    val ensureNotifications = rememberDownloadNotificationPermission()
    val actionMessage = menu.actionMessage

    // The menu has closed by the time a change is refused, so the reason shows under it.
    LaunchedEffect(actionMessage) {
        if (actionMessage != null) {
            notices.showSnackbar(actionMessage, duration = SnackbarDuration.Short)
            tileMenu.onDismissMessage()
        }
    }

    TileMenuSheet(
        state = menu,
        onDetails = {
            val item = menu.item

            tileMenu.onClose()

            if (item != null) navController.openItem(item)
        },
        onTrailer = { trailer ->
            tileMenu.onClose()

            when (trailer) {
                is Trailer.Local -> navController.navigate(Player(trailer.itemId))
                is Trailer.Remote -> openTrailerUrl(trailer.url)
            }
        },
        onMyList = tileMenu::onToggleFavorite,
        onDownload = tileMenu::onDownload,
        onDownloadAction = tileMenu::onDownloadAction,
        onDismiss = tileMenu::onClose,
    )

    menu.downloadPrompt?.let { prompt ->
        DownloadConfirmDialog(
            prompt,
            onToggleUnwatched = tileMenu::onToggleUnwatchedOnly,
            onConfirm = {
                ensureNotifications()
                tileMenu.onConfirmDownload()
            },
            onDismiss = tileMenu::onDismissDownloadPrompt,
        )
    }

    menu.removePrompt?.let { RemoveConfirmDialog(it, onConfirm = tileMenu::onConfirmRemove, onDismiss = tileMenu::onDismissRemoval) }
}

// The Seerr poster menu, over the whole app; what a request came to shows in the snackbar under it
@Composable
private fun SeerrMenuHost(
    title: SeerrTitle,
    navController: NavHostController,
    notices: SnackbarHostState,
    openTrailerUrl: (String) -> Unit,
    onReopen: (SeerrTitle) -> Unit,
    onClose: () -> Unit,
) {
    val scope = rememberCoroutineScope()

    SeerrMenuSheet(
        title = title,
        onDetails = {
            onClose()
            navController.openSeerr(title)
        },
        onTrailer = { url ->
            onClose()
            openTrailerUrl(url)
        },
        onNotice = { notice ->
            scope.launch {
                val result = notices.showSnackbar(notice.text, actionLabel = notice.actionLabel, duration = SnackbarDuration.Short)

                // View opens the title; Try again brings the menu back for it (the request is one tap away again)
                if (result == SnackbarResult.ActionPerformed) {
                    when (notice.action) {
                        SeerrNoticeAction.View -> navController.openSeerr(title)
                        SeerrNoticeAction.TryAgain -> onReopen(title)
                        null -> Unit
                    }
                }
            }
        },
        onDismiss = onClose,
    )
}

private fun NavHostController.openItem(item: MediaItem) {
    navigate(if (item.opensList) Children(item.id, item.title, item.kind == ItemKind.Collection, item.backdropUrl ?: item.posterUrl) else Item(item.id))
}

private fun NavGraphBuilder.appGraph(
    navController: NavHostController,
    select: (Tab) -> Unit,
    leave: (HomeExit) -> Unit,
    homeSession: HomeSession,
    signInFlight: SignInFlight,
    onProfileOpened: () -> Unit,
) {
    entryScreens(navController, homeSession, signInFlight, onProfileOpened)
    tabGraphs(navController, select, leave, homeSession)
    appScreens(navController, leave)
}

// Startup and signing in: everything before the tabs
private fun NavGraphBuilder.entryScreens(navController: NavHostController, homeSession: HomeSession, signInFlight: SignInFlight, onProfileOpened: () -> Unit) {
    composable<Startup> {
        StartupRoute(
            onDecided = { destination ->
                when (destination) {
                    StartDestination.Servers ->
                        navController.navigate(Servers) { popUpTo(Startup) { inclusive = true } }

                    is StartDestination.WhoIsWatching -> {
                        // Servers sits underneath so back from "Who's watching?" has somewhere to go
                        navController.navigate(Servers) { popUpTo(Startup) { inclusive = true } }
                        navController.navigate(WhoIsWatching(destination.serverId, destination.pinFor?.userId))
                    }

                    StartDestination.Home -> {
                        onProfileOpened()
                        navController.navigate(HomeTab) { popUpTo(Startup) { inclusive = true } }
                    }
                }
            },
        )
    }

    val backToServers = {
        if (!navController.popBackStack(Servers, inclusive = false)) navController.navigate(Servers) { popUpTo(navController.graph.id) }
    }

    composable<Servers> {
        ServersRoute(
            onOpenServer = { navController.navigate(WhoIsWatching(it.id)) },
            onServerDetails = { navController.navigate(ServerDetails(it.id)) },
            onAddServer = { navController.navigate(AddServer()) },
            onDiscoveredServer = { navController.navigate(AddServer(address = it.address)) },
        )
    }

    composable<WhoIsWatching> { entry ->
        val route = entry.toRoute<WhoIsWatching>()
        var homeStarted by remember { mutableStateOf(false) }

        if (homeStarted) koinViewModel<HomeViewModel>(viewModelStoreOwner = homeSession.owner)

        WhoIsWatchingRoute(
            serverId = route.serverId,
            pinFor = route.pinUserId?.let { ProfileRef(route.serverId, it) },
            onSwitchServer = { backToServers() },
            onServerDetails = { navController.navigate(ServerDetails(route.serverId)) },
            flight = signInFlight,
            onSigningIn = {
                homeSession.renew()
                homeStarted = true
            },
            // Home becomes the root: back from it leaves the app instead of returning to sign-in
            onSignedIn = {
                onProfileOpened()
                navController.navigate(HomeTab) { popUpTo(Servers) { inclusive = true } }
            },
        )
    }

    composable<AddServer> { entry ->
        val route = entry.toRoute<AddServer>()

        AddServerRoute(
            initialAddress = route.address,
            showNext = !route.backAfterSave,
            onBack = { navController.popBackStack() },
            onSaved = { serverId ->
                if (route.backAfterSave) {
                    navController.popBackStack()
                } else {
                    navController.navigate(WhoIsWatching(serverId)) { popUpTo<AddServer> { inclusive = true } }
                }
            },
        )
    }

    composable<ServerDetails> { entry ->
        ServerDetailsRoute(
            serverId = entry.toRoute<ServerDetails>().serverId,
            onBack = { navController.popBackStack() },
            onAddAddress = { navController.navigate(AddServer(backAfterSave = true)) },
            onRemoved = { backToServers() },
        )
    }
}

private fun NavGraphBuilder.tabGraphs(
    navController: NavHostController,
    select: (Tab) -> Unit,
    leave: (HomeExit) -> Unit,
    homeSession: HomeSession,
) {
    val open: (MediaItem) -> Unit = navController::openItem

    // One graph per tab, each with the screens that open inside it: the same Item and Children
    // screens, once per graph, so each tab has its own back stack.
    navigation<HomeTab>(startDestination = Home) {
        sharedComposable<Home> {
            // Read as the page draws, not when the graph was built: the graph is not rebuilt when the app goes on or offline
            if (LocalAppOffline.current) {
                OfflineHomeRoute(
                    onPlay = { itemId -> navController.navigate(Player(itemId)) },
                    onOpenDownloads = { select(Tab.Downloads) },
                    onExit = leave,
                )
            } else {
                HomeRoute(
                    viewModel = koinViewModel(viewModelStoreOwner = homeSession.owner),
                    onExit = leave,
                    onOpen = open,
                    onOpenSeerr = navController::openSeerr,
                    onSeerrSeeAll = { kind -> navController.navigate(SeerrList(kind.name)) },
                    onMyRequests = { navController.navigate(MyRequests) },
                    onPlay = { itemId -> navController.navigate(Player(itemId)) },
                    onDetails = { itemId -> navController.navigate(Item(itemId)) },
                    onOpenList = { navController.navigate(it.toRoute()) },
                    onSeeAll = { target, gridScale -> navController.navigate(target.toRoute(gridScale)) },
                )
            }
        }

        details(navController, leave)
    }

    navigation<SearchTab>(startDestination = Search) {
        sharedComposable<Search> {
            val offline: Boolean = LocalAppOffline.current

            SearchRoute(
                onOpenSeerr = navController::openSeerr,
                onOpenCompany = navController::openSeerrCompany,
                onOpenSeerrPerson = navController::openSeerrPerson,
                onOpenResult = { result ->
                    navController.navigate(
                        when {
                            // Offline there is no page to open: what was found is on the device, so it plays
                            offline && (result.kind == SearchKind.Movie || result.kind == SearchKind.Episode) -> Player(result.id)

                            result.kind == SearchKind.Person -> Person(result.id)

                            result.kind == SearchKind.Collection -> Children(result.id, result.title, collection = true, imageUrl = result.backdropUrl ?: result.imageUrl)

                            else -> Item(result.id)
                        },
                    )
                },
                onExit = leave,
            )
        }

        details(navController, leave)
    }

    navigation<LibraryTab>(startDestination = Library) {
        sharedComposable<Library> {
            FilteredListRoute(filter = HomeFilter.Library, isRoot = true, onBack = {}, onOpen = open, onExit = leave)
        }

        details(navController, leave)
    }

    navigation<DownloadsTab>(startDestination = Downloads) {
        sharedComposable<Downloads> {
            DownloadsRoute(
                onOpen = { itemId -> navController.navigate(Item(itemId)) },
                onPlay = { itemId -> navController.navigate(Player(itemId)) },
                offline = LocalAppOffline.current,
                onExit = leave,
            )
        }

        details(navController, leave)
    }
}

// Playback and Settings, which are opened from the tabs and leave them
private fun NavGraphBuilder.appScreens(navController: NavHostController, leave: (HomeExit) -> Unit) {
    composable<Player> { entry ->
        val route = entry.toRoute<Player>()

        PlayerRoute(
            itemId = route.itemId,
            startOver = route.startOver,
            onBack = { navController.popBackStack() },
            onExit = leave,
        )
    }

    composable<Settings> {
        SettingsRoute(
            pageId = SettingsPageId.Root,
            onOpen = { navController.navigate(SettingsPageRoute(it.name)) },
            onExit = leave,
            onBack = { navController.popBackStack() },
            twoPane = isTabletWidth(),
        )
    }

    composable<SettingsMyRequests> {
        MyRequestsRoute(onBack = { navController.popBackStack() }, onOpen = navController::openSeerr)
    }

    composable<SettingsPageRoute> { entry ->
        // An id this build does not know opens the root page instead of crashing
        val id = pageIdOrRoot(entry.toRoute<SettingsPageRoute>().id)

        // One SettingsViewModel for the whole Settings flow, kept by the root entry: the PIN is asked once and
        // leaving Settings discards it. Without a root entry on the stack (deep link, restored state) the page keeps its own.
        val settingsRoot = remember(entry) { runCatching { navController.getBackStackEntry<Settings>() }.getOrNull() }

        // Seerr has an address field, which the shared Settings rows don't draw: it is a screen of its own
        if (id == SettingsPageId.Seerr) {
            SeerrSettingsRoute(onBack = { navController.popBackStack() }, onMyRequests = { navController.navigate(SettingsMyRequests) })
            return@composable
        }

        if (id == SettingsPageId.QuickConnect) {
            QuickConnectApproveRoute(onBack = { navController.popBackStack() })
            return@composable
        }

        SettingsRoute(
            pageId = id,
            viewModel = koinViewModel(viewModelStoreOwner = settingsRoot ?: entry),
            onOpen = { navController.navigate(SettingsPageRoute(it.name)) },
            onExit = leave,
            onBack = { navController.popBackStack() },
        )
    }
}

// Going offline is said once, in the system's own toast, not a strip over the page
@Composable
private fun ToastEffect(bannerModel: AppBannerViewModel) {
    val toast by bannerModel.toast.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(toast) {
        val message = toast ?: return@LaunchedEffect

        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        bannerModel.onToastShown()
    }
}

// A tapped new-title notification is routed once the app is inside a profile, never during startup or "Who's watching?"
@Composable
private fun NotificationRouteEffect(
    notificationOpen: NotificationOpenViewModel,
    backStackEntry: NavBackStackEntry?,
    currentTab: Tab?,
    select: (Tab) -> Unit,
    leave: (HomeExit) -> Unit,
    navController: NavHostController,
) {
    val inApp = backStackEntry?.destination?.isInProfile() == true

    LaunchedEffect(inApp) { notificationOpen.onInApp(inApp) }

    val notificationRoute by notificationOpen.route.collectAsStateWithLifecycle()

    LaunchedEffect(notificationRoute) {
        when (val route = notificationRoute ?: return@LaunchedEffect) {
            is NotificationRoute.Item -> {
                // The item opens inside the tab the user is on, or inside Home from the player or Settings
                if (currentTab == null) select(Tab.Home)

                navController.navigate(Item(route.itemId))
            }

            is NotificationRoute.WhoIsWatching -> leave(HomeExit.WhoIsWatching(route.serverId))
        }

        notificationOpen.onRouted()
    }
}

// A scanned Quick Connect link asks to approve the code in a sheet over the current page, once the app is inside a profile
@Composable
private fun QuickConnectLinkEffect(quickConnectLink: QuickConnectLinkViewModel, backStackEntry: NavBackStackEntry?) {
    val inApp: Boolean = backStackEntry?.destination?.isInProfile() == true
    val context: Context = LocalContext.current
    val route: QuickConnectLinkRoute? by quickConnectLink.route.collectAsStateWithLifecycle()
    var codeToConfirm: String? by remember { mutableStateOf(null) }

    LaunchedEffect(inApp) { quickConnectLink.onInApp(inApp) }

    LaunchedEffect(route) {
        when (val current: QuickConnectLinkRoute = route ?: return@LaunchedEffect) {
            is QuickConnectLinkRoute.Approve -> codeToConfirm = current.code
            is QuickConnectLinkRoute.Refused -> Toast.makeText(context, current.message, Toast.LENGTH_LONG).show()
        }

        quickConnectLink.onRouted()
    }

    codeToConfirm?.let { code -> QuickConnectConfirmSheet(code, onDismiss = { codeToConfirm = null }) }
}

private fun NavDestination.isInProfile() = !(hasRoute<Startup>() || hasRoute<Servers>() || hasRoute<WhoIsWatching>() || hasRoute<AddServer>() || hasRoute<ServerDetails>())

/** Whether the app is offline now, for the pages inside the nav graph, which is built once and must not capture it. */
val LocalAppOffline: ProvidableCompositionLocal<Boolean> = compositionLocalOf { false }

/** How much wider than usual a poster grid's smallest poster is: a Home row's See all sets it from the row's grid density. */
val LocalGridScale: ProvidableCompositionLocal<Float> = compositionLocalOf { 1f }
