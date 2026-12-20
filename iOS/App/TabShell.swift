import SwiftUI
import Shared

/// What opens inside a tab, over its root.
enum TabRoute: Hashable {
    /// The root page of Settings; the pages its links open are `settingsPage`.
    case settings
    case settingsPage(SettingsPageId)
    /// What is inside a library, folder, series or season; `title` shows while it loads.
    case children(parentId: String, title: String, gridScale: Float = 1)
    case item(itemId: String)
    /// A cast member's page.
    case person(personId: String)
    /// A category page; `id` and `name` are the genre's own.
    case filtered(kind: CategoryPage, id: String?, name: String?, gridScale: Float = 1)
    /// The Seerr page of a title that isn't in the library, by TMDB id.
    case seerrTitle(type: SeerrMediaType, tmdbId: Int32)
    /// A TMDB collection's Seerr page; `name` and `imageHint` show before it is read.
    case seerrCollection(collectionId: Int32, name: String, imageHint: String?)
    /// A studio's or network's Seerr page.
    case seerrCompany(kind: SeerrCompanyKind, companyId: Int32)
    /// A person's Seerr page, by TMDB id.
    case seerrPerson(personId: Int32)
    /// A Seerr discover list's See all.
    case seerrList(kind: SeerrListKind)
    /// The profile's Seerr requests.
    case myRequests
}

/// Which category page a `TabRoute.filtered` opens.
enum CategoryPage: Hashable {
    case shows, movies, new, myList, library, genre
}

private extension TabRoute {
    /// The route for a category button or a genre, from what the shared Home state asked to open.
    static func opening(_ filter: HomeFilter) -> TabRoute {
        if let genre = filter as? HomeFilterGenre {
            return .filtered(kind: .genre, id: genre.id, name: genre.name)
        }
        if filter is HomeFilterMovies { return .filtered(kind: .movies, id: nil, name: nil) }
        if filter is HomeFilterNew { return .filtered(kind: .new, id: nil, name: nil) }
        if filter is HomeFilterMyList { return .filtered(kind: .myList, id: nil, name: nil) }
        if filter is HomeFilterLibrary { return .filtered(kind: .library, id: nil, name: nil) }
        return .filtered(kind: .shows, id: nil, name: nil)
    }

    /// A Home row's See all: the library's page, My List or the genre's page, its grid as the row's look says.
    static func seeAll(_ target: SeeAll, gridScale: Float) -> TabRoute? {
        if let library = target as? SeeAllLibrary {
            return .children(parentId: library.library.id, title: library.library.title, gridScale: gridScale)
        }
        if let genre = target as? SeeAllGenre {
            return .filtered(kind: .genre, id: genre.filter.id, name: genre.filter.name, gridScale: gridScale)
        }
        return target is SeeAllMyList ? .filtered(kind: .myList, id: nil, name: nil, gridScale: gridScale) : nil
    }

    /// The shared filter a category page is built from.
    func filter() -> HomeFilter? {
        guard case .filtered(let kind, let id, let name, _) = self else { return nil }
        switch kind {
        case .movies: return HomeFilterMovies.shared
        case .new: return HomeFilterNew.shared
        case .myList: return HomeFilterMyList.shared
        case .library: return HomeFilterLibrary.shared
        case .genre: return HomeFilterGenre(id: id ?? "", name: name ?? "")
        case .shows: return HomeFilterShows.shared
        }
    }
}

/// Holds the open Settings' model by reference. The stack can build a pushed page with the destination closure of the body before the
/// push, so a model held in `@State` directly was still nil there on the first open (an empty, black page) and the previous one after.
private final class SettingsSession {
    var current: SettingsObservable?
}

private enum MainTab: Hashable {
    case home, search, library, downloads

    init(_ tab: AppTab) {
        switch tab {
        case .search: self = .search
        case .library: self = .library
        case .downloads: self = .downloads
        default: self = .home
        }
    }

    var appTab: AppTab {
        switch self {
        case .home: .home
        case .search: .search
        case .library: .library
        case .downloads: .downloads
        }
    }
}

/// Home, Library and Downloads, each with its own navigation stack, so a tab keeps its place while
/// another is open. The system draws the bar (floating glass on iOS 26).
struct TabShell: View {
    /// Called when the tabs should be left: the user chose to, or the session ended.
    let onExit: (HomeExit) -> Void
    let home: HomeObservable

    @State private var selection: MainTab = .home
    @Namespace private var zoomNamespace
    @StateObject private var tileMenu = TileMenuObservable()
    @StateObject private var seerrMenu = SeerrMenuOpener()
    /// One shared Settings ViewModel for the whole page tree, made again each time Settings opens so the PIN to open it is asked every time.
    @State private var settings = SettingsSession()
    @StateObject private var player = PlayerSession()
    // Offline (no network, or the switch in Settings): three tabs, from what is on the device. A toast says so as it starts.
    @StateObject private var offlineMode = OfflineModeObservable()
    @StateObject private var banner = AppBannerObservable()
    @StateObject private var tabsModel = TabsObservable()
    /// The profile button in every tab's header: one model for all four, so its PIN sheet and its exit are handled here once.
    @StateObject private var profileMenu = ProfileMenuObservable()
    @Environment(\.openURL) private var openURL
    @State private var homePath: [TabRoute] = []
    @State private var searchPath: [TabRoute] = []
    @State private var libraryPath: [TabRoute] = []
    @State private var downloadsPath: [TabRoute] = []
    @ObservedObject private var taps = NotificationTaps.shared

    private var offline: Bool { offlineMode.isOffline }
    /// Raised each time the app comes back online: every page in the stacks is built again, so it reads afresh.
    @State private var onlineEpoch = 0
    private func applyOfflineSwitch(_ change: OfflineSwitch) {
        if change == .gooffline {
            homePath = []
            searchPath = []
            libraryPath = []
            downloadsPath = []
            selection = .home
        } else {
            onlineEpoch += 1
        }
    }

    var body: some View {
        VStack(spacing: 0) {
            tabs
        }
        // Going offline is said once, in a toast over the bottom, not a strip across the top.
        .offlineToast(banner)
        .onAppear {
            offlineMode.start()
            banner.start()
            profileMenu.start()
        }
        .onChange(of: profileMenu.state?.exit != nil) { _, hasExit in
            if hasExit, let exit = profileMenu.state?.exit { onExit(exit) }
        }
        // The PIN for Switch profile and Switch server.
        .sheet(isPresented: Binding(
            get: { profileMenu.state?.pinPrompt != nil },
            set: { if !$0 { profileMenu.dismissPin() } }
        )) {
            if let prompt = profileMenu.state?.pinPrompt {
                PinSheet(
                    prompt: prompt,
                    onSubmitPin: { profileMenu.submitPin($0) },
                    onForgotPin: { profileMenu.forgotPin() },
                    onSubmitPassword: { profileMenu.submitPassword($0) },
                    onDismiss: { profileMenu.dismissPin() }
                )
            }
        }
        .onChange(of: profileMenu.state?.openQuickConnect == true) { _, open in
            if open { openQuickConnect() }
        }
        .onChange(of: selection, initial: true) { _, tab in tabsModel.tabShown(tab.appTab) }
        .onChange(of: player.request != nil, initial: true) { _, shown in tabsModel.playerShown(shown) }
        .onChange(of: tabsModel.state.goTo) { _, goTo in
            guard let goTo else { return }
            selection = MainTab(goTo)
            tabsModel.goToHandled()
        }
        .onChange(of: tabsModel.state.offlineSwitch) { _, change in
            guard let change else { return }
            applyOfflineSwitch(change)
            tabsModel.offlineSwitchHandled()
        }
    }

    private var shownTabs: [MainTab] { tabsModel.state.tabs.map(MainTab.init) }

    private var tabs: some View {
        TabView(selection: tappedSelection) {
            ForEach(shownTabs, id: \.self) { tab in tabPage(tab) }
        }
        .tint(Brand.spark)
        .onAppear { TabLabel.applyColours() }
        .onChange(of: Brand.ink) { _, _ in TabLabel.applyColours() }
        .environment(\.zoomNamespace, zoomNamespace)
        .environmentObject(profileMenu)
        .environment(\.profileButtonContext, ProfileButtonContext(offline: offline, onSettings: openSettings))
        .environment(\.tileMenu, tileMenu)
        .onAppear {
            tileMenu.start()
            seerrMenu.handlers = SeerrMenuHandlers(
                details: { openSeerrFromMenu($0) },
                trailer: { trailer in
                    if let url = URL(string: trailer) { openURL(url) }
                }
            )
            tileMenu.handlers = TileMenuHandlers(
                details: { openFromMenu($0) },
                trailer: { trailer in
                    if let local = trailer as? TrailerLocal {
                        player.play(local.itemId)
                    } else if let remote = trailer as? TrailerRemote, let url = URL(string: remote.url) {
                        openURL(url)
                    }
                }
            )
        }
        .onReceive(taps.$pending) { tap in
            if let tap { openTapped(tap) }
        }
        .onReceive(taps.$pendingDownloads) { tap in
            if let tap { openDownloadsTapped(tap) }
        }
        .downloadPrompts(
            prompt: tileMenu.overlay.prompt,
            removal: tileMenu.overlay.removal,
            onToggleUnwatched: { tileMenu.toggleUnwatchedOnly() },
            onConfirm: { tileMenu.confirmDownload() },
            onDismiss: { tileMenu.dismissDownloadPrompt() },
            onConfirmRemove: { tileMenu.confirmRemove() },
            onDismissRemoval: { tileMenu.dismissRemoval() }
        )
        .alert(
            tileMenu.overlay.message ?? "",
            isPresented: Binding(get: { tileMenu.overlay.message != nil }, set: { if !$0 { tileMenu.dismissMessage() } })
        ) {
            Button(Strings.shared.close.titleCased(), role: .cancel) {}
        }
        .handlesQuickConnectLinks(openApproval: openQuickConnectPage)
        .environment(\.seerrMenu, seerrMenu)
        // A show's Request from a Seerr poster's menu: the season picker, over whatever screen the menu was on.
        .sheet(isPresented: Binding(get: { seerrMenu.showsPicker }, set: { if !$0 { seerrMenu.pickerDismiss() } })) {
            if let model = seerrMenu.model { SeerrMenuPickerSheet(model: model) }
        }
        // What a request from a Seerr poster menu came to, over whatever screen the menu was on.
        .seerrNoticeBanner(
            seerrMenu.notice,
            // View opens the title; Try again sends the request again.
            onAction: {
                guard let title = seerrMenu.noticeTitle else { return }
                if seerrMenu.notice?.action == .tryagain { seerrMenu.retryRequest() } else { openSeerrFromMenu(title) }
            },
            onDismiss: { seerrMenu.notice = nil }
        )
        .environment(\.playerSession, player)
        // Playback covers the tabs, and goes out of sight while picture-in-picture plays, so the page it was opened from shows.
        .overlay {
            if let request = player.request {
                PlayerView(itemId: request.id, startOver: request.startOver, onExit: onExit)
                    .id(request.token)
                    .environment(\.playerSession, player)
                    .opacity(player.minimised ? 0 : 1)
                    .allowsHitTesting(!player.minimised)
                    .accessibilityHidden(player.minimised)
                    .transition(.opacity)
            }
        }
        .animation(.easeInOut(duration: 0.2), value: player.request)
    }

    /// Choosing the tab you are already on goes back to its root.
    private var homeTab: some View {
        stack($homePath) {
            if offline {
                OfflineHomeView(onOpenDownloads: { selection = .downloads }, onExit: onExit)
                .navigationBarBackButtonHidden(true)
                .tabRootBar(title: Strings.shared.home)
            } else {
                HomeView(
                    model: home,
                    onExit: onExit,
                    onOpen: { open($0, in: $homePath) },
                    onDetails: { homePath.append(.item(itemId: $0)) },
                    onOpenList: { homePath.append(TabRoute.opening($0)) },
                    onOpenSeerr: { openSeerr($0, in: $homePath) },
                    onSeerrSeeAll: { homePath.append(.seerrList(kind: $0)) },
                    onMyRequests: { homePath.append(.myRequests) },
                    onSeeAll: { target, scale in
                        if let route = TabRoute.seeAll(target, gridScale: scale) { homePath.append(route) }
                    }
                )
                .navigationBarBackButtonHidden(true)
                .backMenuTitle(Strings.shared.tabHome.titleCased())
                .tabRootBar(title: Strings.shared.home)
            }
        }
        .tabItem { TabLabel(title: Strings.shared.tabHome, symbol: "house") }
        .tag(MainTab.home)
    }

    private var searchTab: some View {
        stack($searchPath) {
            SearchView(
                onOpenSeerr: { openSeerr($0, in: $searchPath) },
                onOpenCompany: { openSeerrCompany($0, in: $searchPath) },
                onOpenSeerrPerson: { searchPath.append(.seerrPerson(personId: $0)) },
                onOpenResult: { result in
                    // Offline there is no page to open: what was found is on the device, so it plays (a show opens its downloads).
                    if offline {
                        if result.kind == .movie || result.kind == .episode {
                            player.play(result.id)
                        } else {
                            selection = .downloads
                        }
                        return
                    }
                    switch result.kind {
                    case .person: searchPath.append(.person(personId: result.id))
                    case .collection: searchPath.append(.children(parentId: result.id, title: result.title))
                    default: searchPath.append(.item(itemId: result.id))
                    }
                },
                onExit: onExit
            )
        }
        .tabItem { TabLabel(title: Strings.shared.tabSearch, symbol: "magnifyingglass") }
        .tag(MainTab.search)
    }

    @ViewBuilder
    private func tabPage(_ tab: MainTab) -> some View {
        switch tab {
        case .home:
            homeTab
        case .search:
            searchTab
        case .library:
            stack($libraryPath) { FilteredListView(filter: HomeFilterLibrary.shared, isRoot: true, onOpen: { open($0, in: $libraryPath) }, onExit: onExit) }
                .tabItem { TabLabel(title: Strings.shared.tabLibrary, symbol: "play.rectangle.on.rectangle") }
                .tag(MainTab.library)
        case .downloads:
            stack($downloadsPath) {
                DownloadsView(onOpen: { downloadsPath.append(.item(itemId: $0)) }, offline: offline, onExit: onExit)
            }
            .tabItem { TabLabel(title: Strings.shared.tabDownloads, symbol: "arrow.down.circle") }
            .tag(MainTab.downloads)
        }
    }

    private var tappedSelection: Binding<MainTab> {
        Binding(
            get: { selection },
            set: { tab in
                if tab == selection {
                    switch tab {
                    case .home: homePath = []
                    case .search: searchPath = []
                    case .library: libraryPath = []
                    case .downloads: downloadsPath = []
                    }
                }
                selection = tab
            }
        )
    }

    /// A tapped new-title notification opens the title's page on Home, but only for the profile signed in now: it already got past any
    /// PIN to open. A notification for another profile changes nothing, since leaving this one could skip its PIN to switch profile.
    private func openTapped(_ tap: NewTitleTap) {
        taps.pending = nil
        guard NewTitlesModel().isSignedIn(serverId: tap.serverId, userId: tap.userId) else { return }
        selection = .home
        homePath.append(.item(itemId: tap.itemId))
    }

    /// A tapped download notification opens the Downloads tab, under the same rule: only for the profile signed in now.
    private func openDownloadsTapped(_ tap: DownloadTap) {
        taps.pendingDownloads = nil
        guard NewTitlesModel().isSignedIn(serverId: tap.serverId, userId: tap.userId) else { return }
        selection = .downloads
    }

    /// Settings from the profile button: opens in the tab on screen, with a new model so its PIN is asked each time.
    private func openSettings() {
        settings.current = SettingsObservable()
        switch selection {
        case .home: homePath.append(.settings)
        case .search: searchPath.append(.settings)
        case .library: libraryPath.append(.settings)
        case .downloads: downloadsPath.append(.settings)
        }
    }

    /// Settings › Quick Connect from the profile button, once the shared state says so (after the PIN to open Settings, if any).
    /// Watched here, not by each tab's button, so it opens once.
    private func openQuickConnect() {
        openQuickConnectPage()
        profileMenu.quickConnectOpened()
    }

    private func openQuickConnectPage() {
        switch selection {
        case .home: homePath.append(.settingsPage(.quickconnect))
        case .search: searchPath.append(.settingsPage(.quickconnect))
        case .library: libraryPath.append(.settingsPage(.quickconnect))
        case .downloads: downloadsPath.append(.settingsPage(.quickconnect))
        }
    }

    /// Details from a poster's menu: opens in the tab on screen.
    private func openFromMenu(_ item: MediaItem) {
        switch selection {
        case .home: open(item, in: $homePath)
        case .search: open(item, in: $searchPath)
        case .library: open(item, in: $libraryPath)
        case .downloads: open(item, in: $downloadsPath)
        }
    }

    /// A Seerr title: the library's page when the library has it, otherwise Seerr's.
    private func openSeerr(_ title: SeerrTitle, in path: Binding<[TabRoute]>) {
        if let itemId = title.jellyfinItemId {
            path.wrappedValue.append(.item(itemId: itemId))
        } else {
            path.wrappedValue.append(.seerrTitle(type: title.type, tmdbId: title.tmdbId))
        }
    }

    /// Details (or View) from a Seerr poster's menu: opens in the tab on screen.
    private func openSeerrCompany(_ company: SeerrCompany, in path: Binding<[TabRoute]>) {
        path.wrappedValue.append(.seerrCompany(kind: company.kind, companyId: company.id))
    }

    private func openSeerrFromMenu(_ title: SeerrTitle) {
        switch selection {
        case .home: openSeerr(title, in: $homePath)
        case .search: openSeerr(title, in: $searchPath)
        case .library: openSeerr(title, in: $libraryPath)
        case .downloads: openSeerr(title, in: $downloadsPath)
        }
    }

    /// A folder opens its list; anything else opens its page.
    private func open(_ item: MediaItem, in path: Binding<[TabRoute]>) {
        path.wrappedValue.append(item.opensList ? .children(parentId: item.id, title: item.title) : .item(itemId: item.id))
    }

    @ViewBuilder
    private func settingsDestination(_ route: TabRoute, in path: Binding<[TabRoute]>) -> some View {
        switch route {
        case .settings:
            if let model = settings.current { SettingsEntryView(model: model, onExit: onExit) }
        case .settingsPage(let id):
            if id == .seerr {
                // Seerr has an address field, which the shared Settings rows don't draw.
                SeerrSettingsView(onMyRequests: { path.wrappedValue.append(.myRequests) })
            } else if id == .quickconnect {
                ApproveQuickConnectView()
            } else if let model = settings.current {
                SettingsPageView(pageId: id, model: model, onExit: onExit)
            }
        default:
            EmptyView()
        }
    }

    @ViewBuilder
    private func seerrDestination(_ route: TabRoute, in path: Binding<[TabRoute]>) -> some View {
        switch route {
        case .seerrTitle(let type, let tmdbId):
            SeerrTitleView(
                type: type,
                tmdbId: tmdbId,
                // The library has it: its own page takes this one's place.
                onOpenItem: { itemId in
                    if !path.wrappedValue.isEmpty { path.wrappedValue.removeLast() }
                    path.wrappedValue.append(.item(itemId: itemId))
                },
                onOpenSeerr: { openSeerr($0, in: path) },
                onOpenCollection: { path.wrappedValue.append(.seerrCollection(collectionId: $0.id, name: $0.name, imageHint: $0.backdropUrl ?? $0.posterUrl)) },
                onOpenCompany: { openSeerrCompany($0, in: path) },
                onOpenPerson: { path.wrappedValue.append(.seerrPerson(personId: $0)) }
            )
        case .seerrCollection(let collectionId, let name, let imageHint):
            SeerrCollectionView(collectionId: collectionId, name: name, imageHint: imageHint, onOpen: { openSeerr($0, in: path) })
        case .seerrCompany(let kind, let companyId):
            SeerrCompanyView(kind: kind, companyId: companyId, onOpen: { openSeerr($0, in: path) })
        case .seerrPerson(let personId):
            SeerrPersonView(
                personId: personId,
                onOpen: { openSeerr($0, in: path) },
                onOpenLibraryPerson: { libraryPersonId in
                    if !path.wrappedValue.isEmpty { path.wrappedValue.removeLast() }
                    path.wrappedValue.append(.person(personId: libraryPersonId))
                }
            )
        case .seerrList(let kind):
            SeerrListView(kind: kind, onOpen: { openSeerr($0, in: path) })
        case .myRequests:
            MyRequestsView(onOpen: { openSeerr($0, in: path) })
        default:
            EmptyView()
        }
    }

    private func stack<Root: View>(_ path: Binding<[TabRoute]>, @ViewBuilder root: () -> Root) -> some View {
        NavigationStack(path: path) {
            root()
                .id(onlineEpoch)
                .navigationDestination(for: TabRoute.self) { route in
                    destination(route, in: path).id(onlineEpoch)
                }
        }
        .environment(\.openSettingsPage) { path.wrappedValue.append(.settingsPage($0)) }
        // Settings has no tab bar. Decided here from the path, not by the pushed page, so the bar is back as soon as the way back
        // starts instead of after the page has left.
        .toolbar(path.wrappedValue.contains(where: \.isSettings) ? .hidden : .automatic, for: .tabBar)
        .tint(Brand.ink)
    }

    @ViewBuilder
    private func destination(_ route: TabRoute, in path: Binding<[TabRoute]>) -> some View {
        switch route {
        case .settings, .settingsPage:
            settingsDestination(route, in: path)
        case .children(let parentId, let title, let gridScale):
            ChildrenView(parentId: parentId, title: title, onOpen: { open($0, in: path) }, onOpenSeries: { path.wrappedValue.append(.item(itemId: $0)) }, onExit: onExit)
                .environment(\.gridScale, CGFloat(gridScale))
        case .item(let itemId):
            // On iOS 18 the page zooms out of the poster that was tapped.
            ItemView(itemId: itemId, onOpen: { open($0, in: path) }, onOpenSeries: { path.wrappedValue.append(.item(itemId: $0)) }, onOpenPerson: { path.wrappedValue.append(.person(personId: $0)) }, onExit: onExit, onOpenSeerr: { openSeerr($0, in: path) })
                .zoomDestination(itemId)
        case .person(let personId):
            PersonView(personId: personId, onOpen: { open($0, in: path) }, onOpenSeerr: { openSeerr($0, in: path) }, onExit: onExit)
        case .filtered(_, _, _, let gridScale):
            if let filter = route.filter() {
                FilteredListView(filter: filter, onOpen: { open($0, in: path) }, onExit: onExit)
                    .environment(\.gridScale, CGFloat(gridScale))
            }
        case .seerrTitle, .seerrCollection, .seerrCompany, .seerrPerson, .seerrList, .myRequests:
            seerrDestination(route, in: path)
        }
    }
}

private extension TabRoute {
    var isSettings: Bool {
        switch self {
        case .settings, .settingsPage: return true
        default: return false
        }
    }
}

/// A tab's icon and title. Every icon is one colour: the theme's ink when not selected, the state colour (the bar's tint) when selected.
/// Two-layer symbols (Library, Downloads) would otherwise draw their second layer grey.
private struct TabLabel: View {
    let title: String
    let symbol: String

    var body: some View {
        Label {
            Text(title.titleCased())
        } icon: {
            Image(systemName: symbol).symbolRenderingMode(.monochrome)
        }
    }

    static func applyColours() {
        UITabBar.appearance().unselectedItemTintColor = UIColor(Brand.ink)
    }
}
