import SwiftUI
import Shared

enum TvDetailFocus: Hashable {
    case play
    case options
    case retry
}

struct TvItemView: View {
    let itemId: String
    let onPlay: (_ itemId: String, _ startOver: Bool) -> Void
    let onOpen: (MediaItem) -> Void

    @StateObject private var model: TvItemObservable
    @State private var optionsOpen = false
    @State private var startFocused = false
    @FocusState private var focus: TvDetailFocus?

    init(itemId: String, onPlay: @escaping (_ itemId: String, _ startOver: Bool) -> Void, onOpen: @escaping (MediaItem) -> Void) {
        self.itemId = itemId
        self.onPlay = onPlay
        self.onOpen = onOpen
        _model = StateObject(wrappedValue: TvItemObservable(itemId: itemId))
    }

    var body: some View {
        ZStack {
            Brand.bg.ignoresSafeArea()
            TvBackdrop(imageUrl: model.state?.item.flatMap { $0.backdropUrl ?? $0.landscapeUrl ?? $0.posterUrl })
            content
            if optionsOpen, let state = model.state {
                options(state)
            }
        }
        .onAppear { model.start() }
    }

    @ViewBuilder
    private var content: some View {
        if let state = model.state, let item = state.item {
            page(state, item)
        } else if let state = model.state, !state.loading {
            failed(state.message ?? "")
        } else {
            TvItemSkeleton()
        }
    }

    private func page(_ state: ItemUiState, _ item: MediaItem) -> some View {
        ScrollView {
            VStack(alignment: .leading, spacing: Space.s4) {
                TvItemHero(
                    state: state,
                    item: item,
                    focus: $focus,
                    onPlay: { startOver in onPlay(state.playTarget?.id ?? itemId, startOver) },
                    onPlayTrailer: { trailerId in onPlay(trailerId, false) },
                    onOptions: { optionsOpen = true }
                )
                ForEach(state.sections, id: \.self) { section in
                    TvItemSection(section: section, state: state, item: item, model: model, onPlay: onPlay, onOpen: onOpen)
                }
            }
            .padding(.vertical, tvVerticalMargin)
            .disabled(optionsOpen)
        }
        .scrollClipDisabled()
        .onChange(of: state.playLoading, initial: true) { _, loading in startFocus(state, loading: loading) }
    }

    private func startFocus(_ state: ItemUiState, loading: Bool) {
        guard !loading, !startFocused else { return }
        startFocused = true
        focus = state.canPlay ? .play : .options
    }

    private func options(_ state: ItemUiState) -> some View {
        TvSidePanel(title: Strings.shared.options.titleCased(), onDismiss: { optionsOpen = false }) {
            VStack(spacing: Space.s3) {
                if state.canMark {
                    TvRow(title: state.markLabel.titleCased()) {
                        model.togglePlayed()
                        optionsOpen = false
                    }
                }
                TvRow(title: Strings.shared.myListAction(onList: state.isFavorite).titleCased()) {
                    model.toggleFavorite()
                    optionsOpen = false
                }
            }
        }
        .onDisappear { focus = .options }
    }

    private func failed(_ message: String) -> some View {
        VStack(spacing: Space.s4) {
            Text(message).tvType(TvType.title).multilineTextAlignment(.center).foregroundStyle(Brand.ink)
            Button { model.retry() } label: { Text(Strings.shared.tryAgain.titleCased()) }
                .buttonStyle(TvButtonStyle())
                .focused($focus, equals: .retry)
        }
        .padding(.horizontal, tvSideMargin)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .onAppear { focus = .retry }
    }
}
