import SwiftUI
import Shared

private enum HomeLayer {
    case none
    case menu
    case confirmSignOut
}

private let heroHeight: CGFloat = 564
private let headlineTop: CGFloat = 166
private let avatarSize: CGFloat = 68
private let heroAnchor: CGFloat = 0.14
private let headlineHeight: CGFloat = 300
private let headlineWidth: CGFloat = 760
private let topScrim: Double = 0.85
private let skeletonCards: Int = 8

struct TvHomeView: View {
    @StateObject private var model = HomeObservable()
    @Environment(\.scenePhase) private var scenePhase
    @State private var layer: HomeLayer = .none
    @FocusState private var focus: String?
    @State private var slide: Int = 0
    @State private var focusedRow: String?
    @State private var scrollRequest: TvScrollRequest?
    @State private var pendingFocus: String?
    @State private var pin: String = ""

    let onExit: (HomeExit) -> Void
    let onOpen: (TvRoute) -> Void

    var body: some View {
        ZStack {
            Brand.bg.ignoresSafeArea()
            if let state = model.state {
                page(state)
                    .disabled(modalOpen)
                    .onExitCommand(perform: backTarget(state).map { target in { focusFirstCard(of: target) } })
            } else {
                content(buttons: defaultButtons, userName: "", rows: skeletonRows, skeleton: true)
            }
            layers
        }
        .onAppear {
            model.start()
        }
        .onChange(of: scenePhase) { _, phase in
            if phase == .active { model.foreground() }
        }
        .onChange(of: model.state?.exit != nil) { _, hasExit in
            if hasExit, let exit = model.state?.exit { onExit(exit) }
        }
        .onChange(of: model.state?.openList != nil) { _, opened in
            if opened, let filter = model.state?.openList {
                onOpen(tvListRoute(filter))
                model.listOpened()
            }
        }
    }

    private var modalOpen: Bool {
        layer != .none || model.state?.sheet != nil || model.state?.pinPrompt != nil
    }

    private var slides: [MediaItem] {
        guard let state = model.state else { return [] }
        return TvHomeKt.tvHeroSlides(state: state, limit: TvHomeKt.TV_HERO_LIMIT)
    }

    private var defaultButtons: [TopButton] {
        [
            TopButton(kind: .shows, label: Strings.shared.filterShows),
            TopButton(kind: .movies, label: Strings.shared.filterMovies),
            TopButton(kind: .theNew, label: Strings.shared.filterNew),
            TopButton(kind: .categories, label: Strings.shared.filterCategories)
        ]
    }

    private var skeletonRows: [TvHomeRowModel] {
        [.loading(key: "skeleton-continue", style: .wide), .loading(key: "skeleton-posters", style: .poster)]
    }

    @ViewBuilder
    private func page(_ state: HomeUiState) -> some View {
        let phase: TvHomePhase = TvHomeKt.tvHomePhase(state: state)
        let rows: [TvHomeRowModel] = tvHomeRows(state: state, retryContinue: { model.retryContinue() }, retryRow: { model.retryRow($0) })
        let buttons: [TopButton] = state.buttons.map { TopButton(kind: $0.kind, label: $0.label) }
        let userName: String = state.userName ?? ""

        switch phase {
        case .unreachable:
            unreachable(state)
        case .loading:
            content(buttons: buttons, userName: userName, rows: skeletonRows, skeleton: true)
        case .content:
            content(buttons: buttons, userName: userName, rows: rows, skeleton: false)
                .defaultFocus($focus, slides.isEmpty ? rows.first(where: { !$0.cardItems.isEmpty }).flatMap(firstCardID) : "heroPlay")
        default:
            VStack(alignment: .leading, spacing: 0) {
                topBar(buttons: buttons, userName: userName, skeleton: false)
                emptyMessage
            }
            .defaultFocus($focus, buttons.first.map { buttonFocusID($0.kind) })
        }
    }

    private func content(buttons: [TopButton], userName: String, rows: [TvHomeRowModel], skeleton: Bool) -> some View {
        ZStack(alignment: .top) {
            rowsList(rows, skeleton: skeleton)
            topBar(buttons: buttons, userName: userName, skeleton: skeleton)
                .background(LinearGradient(colors: [Brand.bg.opacity(topScrim), Brand.bg.opacity(0)], startPoint: .top, endPoint: .bottom))
        }
    }

    private func skeletonRow(style: TvCardStyle) -> some View {
        TvMediaRow(
            title: Strings.shared.loadingPage,
            items: Placeholders.shared.posterTiles(count: Int32(skeletonCards)),
            style: style,
            onOpen: { _ in },
            onFocused: { _ in }
        )
        .redacted(reason: .placeholder)
        .disabled(true)
    }

    private func topBar(buttons: [TopButton], userName: String, skeleton: Bool) -> some View {
        HStack {
            HStack(spacing: Space.s4) {
                ForEach(buttons, id: \.kind) { button in
                    Button { model.category(button.kind) } label: { Text(button.label.titleCased()) }
                        .buttonStyle(TvButtonStyle())
                        .focused($focus, equals: buttonFocusID(button.kind))
                }
            }
            Spacer()
            Button { layer = .menu } label: {
                ZStack {
                    Circle().fill(Brand.surface3)
                    Text(String(userName.prefix(1)).uppercased()).tvType(TvType.button).foregroundStyle(Brand.ink)
                }
                .frame(width: avatarSize, height: avatarSize)
            }
                .buttonStyle(TvTileStyle(size: avatarSize))
                .focused($focus, equals: "profile")
        }
        .redacted(reason: skeleton ? .placeholder : [])
        .disabled(skeleton)
        .padding(.horizontal, tvSideMargin)
        .padding(.top, tvVerticalMargin)
        .focusSection()
    }

    private func hero(skeleton: Bool) -> some View {
        let all: [MediaItem] = slides
        let item: MediaItem? = skeleton ? nil : all[safe: min(slide, max(all.count - 1, 0))]
        let headline: FocusedHeadline? = item?.focusedHeadline()
        let label: String = item.map { Strings.shared.featuredPage(title: $0.title, index: Int32(slide + 1), count: Int32(all.count)) } ?? ""

        return ZStack(alignment: .topLeading) {
            TvBackdrop(imageUrl: item?.heroArtUrl)
                .frame(height: heroHeight)
                .clipped()
            VStack(alignment: .leading, spacing: Space.s3) {
                VStack(alignment: .leading, spacing: Space.s3) {
                    if let headline {
                        Text(headline.title).tvType(TvType.hero).foregroundStyle(Brand.ink).lineLimit(1)
                        if let meta = headline.meta {
                            Text(meta).tvType(TvType.meta).foregroundStyle(Brand.ink).lineLimit(1)
                        }
                        if let overview = headline.overview {
                            Text(overview).tvType(TvType.body).foregroundStyle(Brand.ink).lineLimit(3)
                        }
                    }
                }
                .frame(width: headlineWidth, height: headlineHeight, alignment: .topLeading)
                heroButtons(item: item, count: all.count, skeleton: skeleton)
            }
            .padding(.leading, tvSideMargin)
            .padding(.top, headlineTop)
        }
        .frame(height: heroHeight)
        .accessibilityElement(children: .contain)
        .accessibilityLabel(label)
    }

    private func heroButtons(item: MediaItem?, count: Int, skeleton: Bool) -> some View {
        HStack(spacing: Space.s4) {
            Button { if let item { playOrOpen(item) } } label: {
                Text((item?.resumePositionMs ?? 0) > 0 ? Strings.shared.resume.titleCased() : Strings.shared.play.titleCased())
            }
            .buttonStyle(TvButtonStyle())
            .focused($focus, equals: "heroPlay")
            .onMoveCommand { direction in page(direction, from: "heroPlay", count: count) }
            Button { if let item { onOpen(.item(item.id)) } } label: { Text(Strings.shared.moreInfo.titleCased()) }
                .buttonStyle(TvButtonStyle())
                .focused($focus, equals: "heroInfo")
                .onMoveCommand { direction in page(direction, from: "heroInfo", count: count) }
            if count > 1 && !skeleton {
                HStack(spacing: 12) {
                    ForEach(0..<count, id: \.self) { index in
                        Circle().fill(index == slide ? Brand.ink : Brand.inkSubtle).frame(width: 12, height: 12)
                    }
                }
                .padding(.leading, Space.s3)
            }
        }
        .redacted(reason: skeleton ? .placeholder : [])
        .disabled(skeleton)
        .onChange(of: focus == "heroPlay" || focus == "heroInfo") { _, focused in
            if focused { scrollRequest = TvScrollRequest(key: "hero") }
        }
    }

    private func page(_ direction: MoveCommandDirection, from id: String, count: Int) {
        let forward: Bool = id == "heroInfo"

        switch (direction, forward) {
        case (.left, false): slide = max(slide - 1, 0)
        case (.right, true): slide = min(slide + 1, max(count - 1, 0))
        case (.right, false): focus = "heroInfo"
        case (.left, true): focus = "heroPlay"
        default: break
        }
    }

    private func playOrOpen(_ item: MediaItem) {
        if item.playsDirectly() {
            onOpen(.player(itemId: item.id, startOver: false))
        } else {
            onOpen(.item(item.id))
        }
    }

    private func rowsList(_ rows: [TvHomeRowModel], skeleton: Bool) -> some View {
        ScrollViewReader { proxy in
            ScrollView {
                LazyVStack(alignment: .leading, spacing: 12) {
                    hero(skeleton: skeleton).id("hero")
                    ForEach(rows) { row in
                        rowView(row, isFirst: row.id == rows.first?.id).id(row.id)
                    }
                }
            }
            .onChange(of: scrollRequest) { _, request in
                guard let request else { return }
                withAnimation(.easeOut(duration: 0.25), completionCriteria: .logicallyComplete) {
                    proxy.scrollTo(request.key, anchor: request.key == "hero" ? .top : UnitPoint(x: 0.5, y: heroAnchor))
                } completion: {
                    if let id = pendingFocus {
                        focus = id
                        pendingFocus = nil
                    }
                }
            }
        }
    }

    @ViewBuilder
    private func rowView(_ row: TvHomeRowModel, isFirst: Bool) -> some View {
        switch row {
        case let .cards(key, title, style, items, continueCards):
            TvMediaRow(
                title: title,
                items: items,
                style: style,
                onOpen: { onOpen(.item($0.id)) },
                onFocused: { _ in
                    if focusedRow != key {
                        focusedRow = key
                        scrollRequest = TvScrollRequest(key: isFirst ? "hero" : key)
                    }
                },
                rowKey: key,
                focus: $focus,
                captionOf: { continueCards[$0.id]?.tvCaption() }
            )
        case let .loading(_, style):
            skeletonRow(style: style)
        case let .failed(_, title, message, retry):
            VStack(alignment: .leading, spacing: Space.s3) {
                Text(title).tvType(TvType.heading).foregroundStyle(Brand.ink).lineLimit(1)
                Text(message).tvType(TvType.body).foregroundStyle(Brand.inkMuted).lineLimit(2)
                Button(action: retry) { Text(Strings.shared.tryAgain.titleCased()) }.buttonStyle(TvButtonStyle())
            }
            .padding(.horizontal, tvSideMargin)
        }
    }

    private var emptyMessage: some View {
        VStack(spacing: Space.s4) {
            Text(Strings.shared.homeEmptyTitle).tvType(TvType.title).foregroundStyle(Brand.ink)
            Text(Strings.shared.homeEmptyText).tvType(TvType.body).foregroundStyle(Brand.inkMuted).multilineTextAlignment(.center).frame(maxWidth: 1000)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    private func unreachable(_ state: HomeUiState) -> some View {
        VStack(spacing: Space.s4) {
            Text(Strings.shared.cantReachServer(name: state.serverName ?? "")).tvType(TvType.title).foregroundStyle(Brand.ink).lineLimit(2)
            Text(Strings.shared.cantReachServerHelp).tvType(TvType.body).foregroundStyle(Brand.inkMuted).multilineTextAlignment(.center).frame(maxWidth: 1000)
            HStack(spacing: Space.s5) {
                Button { Task { await model.refresh() } } label: { Text(Strings.shared.tryAgain.titleCased()) }
                    .buttonStyle(TvButtonStyle())
                    .focused($focus, equals: "tryAgain")
                Button { model.switchServer() } label: { Text(Strings.shared.switchServer.titleCased()) }
                    .buttonStyle(TvButtonStyle())
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .defaultFocus($focus, "tryAgain")
    }

    @ViewBuilder
    private var layers: some View {
        if let sheet = model.state?.sheet {
            categorySheet(sheet)
        }
        if let prompt = model.state?.pinPrompt {
            pinPanel(prompt)
        }
        switch layer {
        case .none:
            EmptyView()
        case .menu:
            menu
        case .confirmSignOut:
            confirmSignOut
        }
    }

    private func categorySheet(_ sheet: FilterSheet) -> some View {
        TvSidePanel(title: sheet.title, onDismiss: { model.dismissSheet() }) {
            VStack(spacing: Space.s3) {
                if let message = sheet.message {
                    Text(message).tvType(TvType.body).foregroundStyle(Brand.inkMuted)
                    TvRow(title: Strings.shared.tryAgain.titleCased()) { model.retrySheet() }
                        .focused($focus, equals: "sheet")
                } else if sheet.isEmpty {
                    Text(sheet.emptyText).tvType(TvType.body).foregroundStyle(Brand.inkMuted)
                } else if sheet.loading {
                    Text(Strings.shared.loadingPage).tvType(TvType.body).foregroundStyle(Brand.inkMuted)
                } else {
                    ScrollView {
                        VStack(spacing: Space.s3) {
                            ForEach(sheet.options, id: \.id) { option in
                                TvRow(title: option.name) { model.pickOption(option.id) }
                                    .focused($focus, equals: option.id == sheet.options.first?.id ? "sheet" : nil)
                            }
                        }
                    }
                }
            }
            .defaultFocus($focus, "sheet")
        }
        .onAppear { focus = "sheet" }
        .onDisappear { focus = buttonFocusID(CategoryKind.categories) }
    }

    private func pinPanel(_ prompt: PinPrompt) -> some View {
        TvSidePanel(title: Strings.shared.pinTitle, onDismiss: { model.dismissPin() }) {
            VStack(alignment: .leading, spacing: Space.s3) {
                Text(prompt.message).tvType(TvType.body).foregroundStyle(Brand.ink)
                TvTextField(
                    label: prompt.forgot ? Strings.shared.password : Strings.shared.pinTitle,
                    text: $pin,
                    isSecure: true,
                    isError: prompt.error != nil,
                    onSubmit: { submitPin(prompt) }
                )
                .focused($focus, equals: "pin")
                if let error = prompt.error {
                    Text(error).tvType(TvType.meta).foregroundStyle(Color(.systemRed))
                }
                Button { submitPin(prompt) } label: { Text(Strings.shared.done.titleCased()) }
                    .buttonStyle(TvButtonStyle())
                if !prompt.forgot {
                    TvRow(title: Strings.shared.pinForgot) { model.forgotPin() }
                }
            }
        }
        .onAppear {
            pin = ""
            focus = "pin"
        }
        .onDisappear { focus = "profile" }
    }

    private func submitPin(_ prompt: PinPrompt) {
        if prompt.forgot { model.submitPassword(pin) } else { model.submitPin(pin) }
        pin = ""
    }

    private var menu: some View {
        TvSidePanel(title: model.state?.userName ?? "", onDismiss: { layer = .none }) {
            VStack(spacing: Space.s3) {
                TvRow(title: Strings.shared.switchProfile.titleCased()) { model.switchProfile() }
                    .focused($focus, equals: "switchProfile")
                TvRow(title: Strings.shared.switchServer.titleCased()) { model.switchServer() }
                if model.state?.kidsProfile != true {
                    TvRow(title: Strings.shared.signOut.titleCased()) { layer = .confirmSignOut }
                }
            }
            .defaultFocus($focus, "switchProfile")
        }
        .onAppear { focus = "switchProfile" }
        .onDisappear { focus = "profile" }
    }

    private var confirmSignOut: some View {
        VStack(spacing: Space.s4) {
            Text(Strings.shared.signOutConfirmTitle).tvType(TvType.title)
            Text(Strings.shared.signOutConfirmMessage).tvType(TvType.body).foregroundStyle(Brand.inkMuted).multilineTextAlignment(.center).frame(maxWidth: 1000)
            HStack(spacing: Space.s5) {
                Button { model.signOut() } label: { Text(Strings.shared.signOut.titleCased()) }
                    .buttonStyle(TvButtonStyle())
                    .focused($focus, equals: "confirm")
                Button { layer = .none } label: { Text(Strings.shared.cancel.titleCased()) }
                    .buttonStyle(TvButtonStyle())
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Brand.bg.ignoresSafeArea())
        .onExitCommand { layer = .menu }
        .onAppear { focus = "confirm" }
    }

    /// Menu on the first card of a lower row goes to the top row; from the top row it leaves the app.
    private func backTarget(_ state: HomeUiState) -> TvFocusTarget? {
        guard !modalOpen, let focus, focus.hasPrefix("card|") else { return nil }
        let parts: [String] = focus.split(separator: "|", maxSplits: 2).map(String.init)
        guard parts.count == 3 else { return nil }
        let rows: [TvHomeRowModel] = tvHomeRows(state: state, retryContinue: {}, retryRow: { _ in })
        let focusRows: [TvFocusRow] = rows.map { TvFocusRow(key: $0.id, itemIds: $0.cardItems.map { $0.id }) }
        let index: Int32 = Int32(rows.first { $0.id == parts[1] }?.cardItems.firstIndex { $0.id == parts[2] } ?? 0)
        return TvHomeKt.tvBackTarget(rows: focusRows, rowKey: parts[1], itemIndex: index)
    }

    private var firstRowKey: String? {
        model.state.flatMap { tvHomeRows(state: $0, retryContinue: {}, retryRow: { _ in }).first { !$0.cardItems.isEmpty }?.id }
    }

    private func focusFirstCard(of target: TvFocusTarget) {
        pendingFocus = tvCardFocusID(rowKey: target.rowKey, itemID: target.itemId)
        scrollRequest = TvScrollRequest(key: target.rowKey == firstRowKey ? "hero" : target.rowKey)
    }

    private func firstCardID(_ row: TvHomeRowModel) -> String? {
        row.cardItems.first.map { tvCardFocusID(rowKey: row.id, itemID: $0.id) }
    }

    private func buttonFocusID(_ kind: CategoryKind) -> String {
        "button|\(kind.name)"
    }

    private func tvListRoute(_ filter: HomeFilter) -> TvRoute {
        switch filter {
        case let genre as HomeFilterGenre: return .list(kind: "genre", id: genre.id, name: genre.name)
        case is HomeFilterShows: return .list(kind: "shows", id: nil, name: nil)
        case is HomeFilterMovies: return .list(kind: "movies", id: nil, name: nil)
        case is HomeFilterMyList: return .list(kind: "mylist", id: nil, name: nil)
        case is HomeFilterLibrary: return .list(kind: "library", id: nil, name: nil)
        default: return .list(kind: "new", id: nil, name: nil)
        }
    }
}

private struct TopButton {
    let kind: CategoryKind
    let label: String
}

private struct TvScrollRequest: Equatable {
    let key: String
    let token: UUID = UUID()
}

private extension Array {
    subscript(safe index: Int) -> Element? { indices.contains(index) ? self[index] : nil }
}
