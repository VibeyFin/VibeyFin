import SwiftUI
import Shared

/// Lets SwiftUI watch a collection's Seerr page and send it events. `SeerrCollectionModel` calls back on the main thread.
final class SeerrCollectionObservable: ObservableObject, SeerrPickerActions {
    /// Nil until the shared ViewModel reports its first state.
    @Published private(set) var state: SeerrCollectionUiState?

    private let model: SeerrCollectionModel
    private var started = false

    init(collectionId: Int32) {
        model = SeerrCollectionModel(collectionId: collectionId)
    }

    /// Starts watching. Called when the view appears, not from `init`.
    func start() {
        guard !started else { return }
        started = true
        model.observe { [weak self] in self?.state = $0 }
    }

    func retry() { model.onRetry() }
    func requestMissing() { model.onRequestMissing() }
    func pickerConfirm() { model.onPickerConfirm() }
    func pickerQuality(_ is4k: Bool) { model.onPickerQuality(is4k: is4k) }
    func pickerProfile(_ id: Int32) { model.onPickerProfile(id: id) }
    func pickerDismiss() { model.onPickerDismiss() }
    func retryRequest() { model.onRetryRequest() }
    func noticeShown() { model.onNoticeShown() }

    /// A collection's sheet has no seasons.
    func pickerAllMissing(_ on: Bool) {}
    func pickerSeason(_ number: Int32) {}

    deinit { model.close() }
}

/// A collection's Seerr page, as the library's collection page: the picture behind the header, then its movies in a poster grid
/// with their Seerr state, and one button that asks for the missing ones. `name` and `imageHint` show before the collection is read.
struct SeerrCollectionView: View {
    @StateObject private var model: SeerrCollectionObservable
    @State private var notice: SeerrNotice?
    @Environment(\.horizontalSizeClass) private var sizeClass

    let name: String
    let imageHint: String?
    let onOpen: (SeerrTitle) -> Void

    init(collectionId: Int32, name: String, imageHint: String?, onOpen: @escaping (SeerrTitle) -> Void) {
        _model = StateObject(wrappedValue: SeerrCollectionObservable(collectionId: collectionId))
        self.name = name
        self.imageHint = imageHint
        self.onOpen = onOpen
    }

    private var wide: Bool { sizeClass == .regular }

    private var title: String {
        guard let state = model.state, !state.name.isEmpty else { return name }
        return state.name
    }

    private var picture: String? { model.state?.backdropUrl ?? model.state?.posterUrl ?? imageHint }

    var body: some View {
        ZStack {
            Brand.bg.ignoresSafeArea()
            CollectionPageLayout(
                title: title,
                pictureUrl: picture,
                blurHash: nil,
                wide: wide,
                header: { CollectionHeaderView(title: title, facts: model.state?.facts ?? [], overview: model.state?.overview, centered: $0) },
                content: { content }
            )
        }
        .onAppear { model.start() }
        .backMenuTitle(title)
        .toolbarBackground(.hidden, for: .navigationBar)
        .toolbarColorScheme(.dark, for: .navigationBar)
        .toolbarRole(.editor)
        .onChange(of: model.state?.notice) { _, shown in
            guard let shown else { return }
            notice = shown
            model.noticeShown()
        }
        .seerrNoticeBanner(
            notice,
            showsAction: notice?.action == .tryagain,
            onAction: { model.retryRequest() },
            onDismiss: { notice = nil }
        )
        .sheet(isPresented: Binding(get: { model.state?.picker != nil }, set: { if !$0 { model.pickerDismiss() } })) {
            if let picker = model.state?.picker {
                SeerrSeasonPickerView(picker: picker, sending: model.state?.sending == true, model: model)
            }
        }
    }

    @ViewBuilder
    private var content: some View {
        let minimumWidth: CGFloat = wide ? 168 : 130
        VStack(alignment: .leading, spacing: Space.s4) {
            if let state = model.state, !state.loading {
                if let message = state.message {
                    LoadErrorView(message: message, onRetry: { model.retry() })
                } else {
                    if let primary = state.primary {
                        SeerrPrimaryButtonView(primary: primary, sending: state.sending && state.picker == nil, centered: !wide, quietSymbol: { Image(systemName: "checkmark") }) {
                            model.requestMissing()
                        }
                    }
                    LazyVGrid(columns: [GridItem(.adaptive(minimum: minimumWidth), spacing: Space.s3, alignment: .top)], alignment: .leading, spacing: Space.s4) {
                        ForEach(state.parts, id: \.self) { part in
                            SeerrTileButton(title: part, onOpen: onOpen)
                        }
                    }
                }
            } else {
                SeerrPrimaryButtonView(primary: Placeholders.shared.seerrPrimary, sending: false, centered: !wide, quietSymbol: { Image(systemName: "checkmark") }, action: {})
                    .skeleton()
                SkeletonGrid(minimumWidth: minimumWidth) { SeerrPosterTile(title: Placeholders.shared.seerrTitle) }
            }
        }
    }
}
