import SwiftUI
import Shared

private let skeletonPosters: Int32 = 28
private let messageWidth: CGFloat = 1000

private func chipFocusID(_ kind: ListChipKind) -> String {
    "chip|\(kind.name)"
}

private let tryAgainFocusID: String = "tryAgain"

struct TvCategoryView: View {
    @StateObject private var model: TvCategoryObservable
    @FocusState private var focus: String?
    @State private var openedFrom: ListChipKind?

    let onOpen: (MediaItem) -> Void
    let onExit: (HomeExit) -> Void

    init(filter: HomeFilter, onOpen: @escaping (MediaItem) -> Void, onExit: @escaping (HomeExit) -> Void) {
        _model = StateObject(wrappedValue: TvCategoryObservable(filter: filter))
        self.onOpen = onOpen
        self.onExit = onExit
    }

    private var state: FilteredListUiState { model.state }
    private var phase: TvCategoryPhase { TvCategoryKt.tvCategoryPhase(state: state) }
    private var buttonsPending: Bool { TvCategoryKt.tvCategoryButtonsPending(state: state) }

    var body: some View {
        ZStack {
            Brand.bg.ignoresSafeArea()
            VStack(alignment: .leading, spacing: Space.s4) {
                header
                bodyContent
            }
            .disabled(state.sheet != nil)
            if let sheet = state.sheet {
                sheetPanel(sheet)
            }
        }
        .onAppear { model.start() }
        .onChange(of: state.list.exit != nil) { _, hasExit in
            if hasExit, let exit = state.list.exit { onExit(exit) }
        }
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: Space.s4) {
            Text(model.title).tvType(TvType.title).foregroundStyle(Brand.ink).lineLimit(1)
            HStack(spacing: Space.s4) {
                ForEach(state.tvChips, id: \.kind) { chip in
                    Button {
                        openedFrom = chip.kind
                        model.chip(chip.kind)
                    } label: { Text(chip.label) }
                        .buttonStyle(TvButtonStyle(selected: chip.active))
                        .focused($focus, equals: chipFocusID(chip.kind))
                }
            }
            .padding(.vertical, Space.s2)
            .redacted(reason: buttonsPending ? .placeholder : [])
            .disabled(buttonsPending)
            .focusSection()
        }
        .padding(.horizontal, tvSideMargin)
        .padding(.top, tvVerticalMargin)
    }

    @ViewBuilder
    private var bodyContent: some View {
        switch phase {
        case .loading:
            TvPosterGrid(items: Placeholders.shared.posterTiles(count: skeletonPosters), skeleton: true, onOpen: { _ in }, onFocused: { _ in }, footer: { EmptyView() })
                .redacted(reason: .placeholder)
                .disabled(true)
        case .content:
            TvPosterGrid(
                items: state.list.items,
                focus: $focus,
                onOpen: onOpen,
                onFocused: { _ in },
                onNearEnd: { if state.list.hasMore { model.loadMore() } },
                footer: { loadMoreFailed }
            )
            .opacity(state.list.refreshing ? 0.45 : 1)
            .defaultFocus($focus, state.list.items.first.map { tvPosterFocusID($0.id) })
        case .empty:
            Text(state.list.emptyText)
                .tvType(TvType.body)
                .foregroundStyle(Brand.inkMuted)
                .frame(maxWidth: messageWidth, alignment: .leading)
                .padding(.horizontal, tvSideMargin)
                .defaultFocus($focus, state.tvChips.first.map { chipFocusID($0.kind) })
            Spacer(minLength: 0)
        default:
            VStack(spacing: Space.s4) {
                Text(state.list.message ?? "").tvType(TvType.body).foregroundStyle(Brand.ink).multilineTextAlignment(.center).frame(maxWidth: messageWidth)
                Button { model.retry() } label: { Text(Strings.shared.tryAgain.titleCased()) }
                    .buttonStyle(TvButtonStyle())
                    .focused($focus, equals: tryAgainFocusID)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .defaultFocus($focus, tryAgainFocusID)
        }
    }

    @ViewBuilder
    private var loadMoreFailed: some View {
        if state.list.loadMoreFailed {
            Button { model.retry() } label: { Text(Strings.shared.tryAgain.titleCased()) }
                .buttonStyle(TvButtonStyle())
                .frame(maxWidth: .infinity)
        }
    }

    private func sheetPanel(_ sheet: ListSheet) -> some View {
        let startID: String = "sheet|\((sheet.rows.first { $0.selected } ?? sheet.rows.first)?.id ?? "")"

        return TvSidePanel(title: sheet.title, onDismiss: { model.dismissSheet() }) {
            if sheet.loading {
                Text(Strings.shared.loadingPage).tvType(TvType.body).foregroundStyle(Brand.inkMuted)
            } else if let message = sheet.message {
                Text(message).tvType(TvType.body).foregroundStyle(Brand.inkMuted)
                TvRow(title: Strings.shared.tryAgain.titleCased()) { model.retrySheet() }
                    .focused($focus, equals: "sheet|retry")
            } else {
                ScrollView {
                    VStack(spacing: Space.s3) {
                        ForEach(sheet.rows, id: \.id) { row in
                            TvRow(title: row.label, subtitle: sheet.kind == .sort ? row.detail : nil, selected: row.selected) { model.pick(row.id) }
                                .focused($focus, equals: "sheet|\(row.id)")
                        }
                    }
                }
            }
        }
        .onAppear { focus = sheet.message == nil ? startID : "sheet|retry" }
        .onDisappear { focus = openedFrom.map(chipFocusID) }
    }
}
