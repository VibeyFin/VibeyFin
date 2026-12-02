import SwiftUI
import Shared

struct HomeView: View {
    @ObservedObject var model: HomeObservable
    @StateObject private var seerr = SeerrHomeObservable()
    @Environment(\.scenePhase) private var scenePhase
    @Environment(\.playerSession) private var player
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    /// Called when the screen should be left: the user chose to, or the session ended.
    let onExit: (HomeExit) -> Void
    let onOpen: (MediaItem) -> Void
    /// Opens an item's page, from a Continue watching card's menu.
    let onDetails: (String) -> Void
    /// A category button or a genre in the Categories list was chosen: its page opens over Home.
    let onOpenList: (HomeFilter) -> Void
    /// A Seerr poster: its Seerr page, or the library's when the library has it.
    var onOpenSeerr: (SeerrTitle) -> Void = { _ in }
    /// A Seerr discover row's See all.
    var onSeerrSeeAll: (SeerrListKind) -> Void = { _ in }
    /// My requests' See all.
    var onMyRequests: () -> Void = {}
    /// A row's See all, with how much wider than usual its grid's posters are.
    var onSeeAll: (SeeAll, Float) -> Void = { _, _ in }

    var body: some View {
        ZStack {
            Brand.bg.ignoresSafeArea()
            VStack(alignment: .leading, spacing: 0) {
                // The same header as the other tabs: the page name and the profile, no logo.
                TabHeader(title: Strings.shared.home)
                // No side margin on the scroll content: the Continue watching row runs to the screen
                // edge, so it and the rows under it apply the margin themselves.
                if let state = model.state, state.serverId != nil {
                    // The category buttons stay put under the header while the page scrolls, as the Library's do. Home itself is
                    // never filtered: a button opens a page of its own.
                    CategoryButtonRow(buttons: state.buttons) { model.category($0.kind) }
                        .padding(.bottom, Space.s3)
                    ScrollView {
                        VStack(alignment: .leading, spacing: Space.s5) {
                            // While it is being picked a grey card of the same size stands in, so the hero does not just appear.
                            if state.heroes.isEmpty && state.heroLoading {
                                HomeHeroSkeleton(dots: state.heroSlots >= 2).screenMargin().transition(.opacity)
                                    .environment(\.heroHeight, state.heroHeight)
                            }
                            // The featured items, when there are any: full width, under the buttons and above what is being watched.
                            if !state.heroes.isEmpty {
                                HomeHeroCarousel(
                                    items: state.heroes,
                                    onPlay: { model.heroPlay($0) },
                                    onOpen: onDetails,
                                    onMyList: { model.heroMyList($0) },
                                    advanceMillis: state.heroAdvanceMillis
                                )
                                .environment(\.heroHeight, state.heroHeight)
                                .screenMargin()
                            }
                            // Everything under the hero, in the order the profile arranged it, hidden rows left out. Seerr's rows keep
                            // their own identity (and scroll position) when the rows around them change.
                            ForEach(state.layout, id: \.key) { block in
                                layoutBlock(block, state: state)
                            }
                            if state.rowsHidden {
                                Text(Strings.shared.homeRowsHidden)
                                    .font(.subheadline)
                                    .foregroundStyle(Brand.inkMuted)
                                    .multilineTextAlignment(.center)
                                    .frame(maxWidth: .infinity)
                                    .padding(.vertical, Space.s6)
                                    .screenMargin()
                            }
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(.bottom, Space.s5)
                        // Rows that arrive, leave or change height slide and fade into place instead of snapping.
                        .animation(reduceMotion ? nil : .easeOut(duration: 0.25), value: state.layout.map { $0.key })
                        .animation(reduceMotion ? nil : .easeOut(duration: 0.25), value: state.continueRow.isVisible)
                        // The grey stand-ins for the hero and the rows leave the same way, so when nothing replaces one the
                        // page closes up smoothly instead of jumping.
                        .animation(reduceMotion ? nil : .easeInOut(duration: 0.3), value: state.heroLoading)
                        .animation(reduceMotion ? nil : .easeInOut(duration: 0.3), value: state.heroes.map { $0.id })
                        .animation(reduceMotion ? nil : .easeInOut(duration: 0.3), value: state.continueRow.loading)
                        .animation(reduceMotion ? nil : .easeInOut(duration: 0.3), value: state.loadingLibraries)
                    }
                    .refreshable {
                        seerr.refresh()
                        await model.refresh()
                    }
                }
                Spacer(minLength: 0)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .failureBanner(
            model.state?.actionMessage,
            actionLabel: model.state?.actionLabel,
            onRetry: { model.retryAction() },
            onDismiss: { model.dismissMessage() }
        )
        .onAppear {
            model.start()
            seerr.start()
        }
        // The question before a Continue watching card's download is deleted.
        .downloadPrompts(
            prompt: nil,
            removal: model.state?.removePrompt,
            onToggleUnwatched: {},
            onConfirm: {},
            onDismiss: {},
            onConfirmRemove: { model.confirmRemove() },
            onDismissRemoval: { model.dismissRemoval() }
        )
        .onChange(of: scenePhase) { _, phase in
            if phase == .active {
                model.foreground()
                seerr.foreground()
            }
        }
        .onChange(of: model.state?.exit != nil) { _, hasExit in
            if hasExit, let exit = model.state?.exit { onExit(exit) }
        }
        // The hero's Play found what to play (an episode for a show): the player opens on it, or the page when none was found.
        .onChange(of: model.state?.heroNav != nil) { _, has in
            guard has, let nav = model.state?.heroNav else { return }
            if let play = nav as? HeroNavPlay {
                player.play(play.itemId)
            } else if let details = nav as? HeroNavDetails {
                onDetails(details.itemId)
            }
            model.heroNavHandled()
        }
        .onChange(of: model.state?.openList != nil) { _, opened in
            if opened, let filter = model.state?.openList {
                onOpenList(filter)
                model.listOpened()
            }
        }
        .sheet(isPresented: Binding(
            get: { model.state?.sheet != nil },
            set: { if !$0 { model.dismissSheet() } }
        )) {
            if let sheet = model.state?.sheet {
                PickerSheetView(
                    title: sheet.title,
                    rows: sheet.options.map { option in
                        PickerRow(
                            id: option.id,
                            label: option.name,
                            detail: option.count.map { String($0.int32Value) },
                            description: option.count.map { Strings.shared.titleCount(name: option.name, count: $0.int32Value) }
                        )
                    },
                    loading: sheet.loading,
                    message: sheet.message,
                    emptyText: sheet.isEmpty ? sheet.emptyText : nil,
                    onPick: { model.pickOption($0) },
                    onRetry: { model.retrySheet() }
                )
            }
        }
    }

    @ViewBuilder
    private func layoutBlock(_ block: HomeBlock, state: HomeUiState) -> some View {
        if let continueBlock = block as? HomeBlockContinueWatching {
            ContinueRowView(
                row: state.continueRow,
                onPlay: { player.play($0) },
                onDetails: onDetails,
                onMarkWatched: { model.markWatched($0) },
                onRemove: { model.removeFromContinueWatching($0) },
                onRetry: { model.retryContinue() },
                downloads: state.downloads,
                canDownload: state.canDownload,
                onDownload: { model.download($0) },
                onDownloadAction: { model.act($0, $1) },
                title: continueBlock.title,
                widthScale: CGFloat(continueBlock.look.size.scale)
            )
        } else if let requestsBlock = block as? HomeBlockRequests {
            if let requests = seerr.state?.requests {
                SeerrRowView(row: requests, onOpen: onOpenSeerr, onSeeAll: onMyRequests, widthScale: CGFloat(requestsBlock.look.size.scale))
                    .transition(.opacity)
            }
        } else if let discover = block as? HomeBlockDiscover {
            seerrDiscover(discover)
        } else if block is HomeBlockPlaceholder {
            // Until the libraries are known two grey rows hold the place, so the rows that replace them don't push the rows below.
            RowPlaceholder()
            RowPlaceholder()
        } else if let rowBlock = block as? HomeBlockRow {
            mediaRow(rowBlock.row, state: state)
        }
    }

    private func mediaRow(_ row: MediaRow, state: HomeUiState) -> some View {
        MediaRowView(
            row: row,
            onOpen: onOpen,
            onSeeAll: { onSeeAll($0, row.look.grid.scale) },
            onRetry: { model.retryRow(row.id) },
            downloadedIds: state.downloadedIds
        )
        .transition(.opacity)
    }

    @ViewBuilder
    private func seerrDiscover(_ block: HomeBlockDiscover) -> some View {
        if let row = seerr.state?.discover.first(where: { $0.kind == block.kind }) {
            SeerrRowView(row: row, onOpen: onOpenSeerr, onSeeAll: { onSeerrSeeAll(block.kind) }, widthScale: CGFloat(block.look.size.scale))
                .transition(.opacity)
        }
    }
}
