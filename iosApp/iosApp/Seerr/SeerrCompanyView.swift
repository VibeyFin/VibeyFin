import SwiftUI
import Shared

/// Lets SwiftUI watch a studio's or network's Seerr page. `SeerrCompanyModel` calls back on the main thread.
final class SeerrCompanyObservable: ObservableObject {
    /// Nil until the shared ViewModel reports its first state.
    @Published private(set) var state: SeerrCompanyUiState?

    private let model: SeerrCompanyModel
    private var started = false

    init(kind: SeerrCompanyKind, companyId: Int32) {
        model = SeerrCompanyModel(kind: kind, companyId: companyId)
    }

    /// Starts watching. Called when the view appears, not from `init`.
    func start() {
        guard !started else { return }
        started = true
        model.observe { [weak self] in self?.state = $0 }
    }

    func retry() { model.onRetry() }
    func loadMore() { model.onLoadMore() }

    deinit { model.close() }
}

/// A studio's or network's page, drawn as a person's: its logo, name and facts, then its titles, loading more as they scroll.
struct SeerrCompanyView: View {
    @StateObject private var model: SeerrCompanyObservable
    @Environment(\.horizontalSizeClass) private var sizeClass
    let onOpen: (SeerrTitle) -> Void

    init(kind: SeerrCompanyKind, companyId: Int32, onOpen: @escaping (SeerrTitle) -> Void) {
        _model = StateObject(wrappedValue: SeerrCompanyObservable(kind: kind, companyId: companyId))
        self.onOpen = onOpen
    }

    private var wide: Bool { sizeClass == .regular }

    var body: some View {
        ProfilePageLayout(title: model.state?.company?.name ?? "") {
            Group {
                if let state = model.state, !state.loading {
                    content(state)
                } else {
                    skeleton
                }
            }
            .screenMargin()
        }
        .onAppear { model.start() }
    }

    @ViewBuilder
    private func content(_ state: SeerrCompanyUiState) -> some View {
        if let company = state.company, state.message == nil {
            ProfileHeaderView(name: company.name, imageUrl: company.logoUrl, facts: state.facts, about: state.about, aboutMissing: nil, logo: true, wide: wide)
            Text(state.titlesTitle).sectionTitle().lineLimit(1).accessibilityAddTraits(.isHeader).padding(.top, Space.s3)
            if let empty = state.emptyText {
                Text(empty).font(.body).foregroundStyle(.secondary)
            }
            TileGrid(
                items: state.titles,
                id: \.self,
                minimumWidth: posterMinimumWidth(wide: wide),
                onNearEnd: { if state.hasMore { model.loadMore() } },
                tile: { SeerrTileButton(title: $0, onOpen: onOpen) }
            )
            if state.loadingMore {
                LoadingIndicator()
            }
            if state.loadMoreFailed {
                LoadErrorView(message: Strings.shared.loadMoreFailed, onRetry: { model.retry() })
            }
        } else {
            LoadErrorView(message: state.message ?? "", onRetry: { model.retry() })
        }
    }

    private var skeleton: some View {
        let person: Person = Placeholders.shared.person
        return VStack(alignment: .leading, spacing: Space.s4) {
            ProfileHeaderView(name: person.name, imageUrl: nil, facts: [Strings.shared.seerrStudio], about: person.overview, aboutMissing: nil, wide: wide)
            SkeletonGrid(minimumWidth: posterMinimumWidth(wide: wide)) { SeerrPosterTile(title: Placeholders.shared.seerrTitle) }
        }
        .skeleton()
    }
}
