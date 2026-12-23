import SwiftUI
import Shared

enum TvRoute: Hashable {
    case addServer
    case whoIsWatching(serverId: String, pinUserId: String?)
    case home
    case item(String)
    case list(kind: String, id: String?, name: String?)
    case player(itemId: String, startOver: Bool)
}

/// Decides the first screen, then shows it as the root: Menu on it leaves the app.
struct TvRootView: View {
    @StateObject private var startup = StartupObservable()
    @State private var root: TvRoute?
    @State private var path: [TvRoute] = []

    var body: some View {
        NavigationStack(path: $path) {
            rootContent
                .id(root)
                .navigationDestination(for: TvRoute.self) { content(for: $0) }
        }
        .onAppear {
            startup.start { destination in
                if destination is StartDestinationHome {
                    root = .home
                } else if let who = destination as? StartDestinationWhoIsWatching {
                    root = .whoIsWatching(serverId: who.serverId, pinUserId: who.pinFor?.userId)
                } else {
                    root = .addServer
                }
            }
        }
    }

    @ViewBuilder
    private var rootContent: some View {
        if let root {
            content(for: root)
        } else {
            TvStartView()
        }
    }

    private func openAsRoot(_ route: TvRoute) {
        path = []
        root = route
    }

    @ViewBuilder
    private func content(for route: TvRoute) -> some View {
        switch route {
        case .addServer:
            TvAddServerView { serverId in openAsRoot(.whoIsWatching(serverId: serverId, pinUserId: nil)) }
        case let .whoIsWatching(serverId, pinUserId):
            TvWhoIsWatchingView(
                serverId: serverId,
                pinFor: pinUserId.map { ProfileRef(serverId: serverId, userId: $0) },
                onSwitchServer: { path.append(.addServer) },
                onSignedIn: { openAsRoot(.home) }
            )
        case .home:
            TvHomeView(
                onExit: { exit in
                    if let who = exit as? HomeExitWhoIsWatching {
                        openAsRoot(.whoIsWatching(serverId: who.serverId, pinUserId: nil))
                    } else {
                        openAsRoot(.addServer)
                    }
                },
                onOpen: { path.append($0) }
            )
        case let .item(itemId):
            TvItemView(
                itemId: itemId,
                onPlay: { id, startOver in path.append(.player(itemId: id, startOver: startOver)) },
                onOpen: { item in path.append(.item(item.id)) }
            )
        case let .list(kind, id, name):
            TvCategoryView(
                filter: tvListFilter(kind: kind, id: id, name: name),
                onOpen: { path.append(.item($0.id)) },
                onExit: { exit in
                    if let who = exit as? HomeExitWhoIsWatching {
                        openAsRoot(.whoIsWatching(serverId: who.serverId, pinUserId: nil))
                    } else {
                        openAsRoot(.addServer)
                    }
                }
            )
        case .player:
            TvPlaceholderView()
        }
    }
}

private func tvListFilter(kind: String, id: String?, name: String?) -> HomeFilter {
    switch kind {
    case "shows": return HomeFilterShows.shared
    case "movies": return HomeFilterMovies.shared
    case "new": return HomeFilterNew.shared
    case "mylist": return HomeFilterMyList.shared
    case "library": return HomeFilterLibrary.shared
    default: return HomeFilterGenre(id: id ?? "", name: name ?? "")
    }
}

/// Stands in for a screen a later lane builds; it draws the background and nothing else.
struct TvPlaceholderView: View {
    var body: some View {
        Brand.bg.ignoresSafeArea()
    }
}

struct TvStartView: View {
    var body: some View {
        ZStack {
            Brand.bg.ignoresSafeArea()
            HStack(spacing: Space.s7) {
                Logo(markSize: 240, showsWordmark: false)
                Text(Strings.shared.appName)
                    .font(.brandDisplay(size: 144))
                    .foregroundStyle(LogoColors.mark)
            }
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(Strings.shared.appName)
        }
    }
}
