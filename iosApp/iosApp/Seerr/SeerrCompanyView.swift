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

/// A studio's or network's page, laid out as a person's: its logo in the round picture, its name and facts, then its titles as a
/// grid that loads more as it scrolls.
struct SeerrCompanyView: View {
    @StateObject private var model: SeerrCompanyObservable
    @Environment(\.horizontalSizeClass) private var sizeClass
    let onOpen: (SeerrTitle) -> Void

    init(kind: SeerrCompanyKind, companyId: Int32, onOpen: @escaping (SeerrTitle) -> Void) {
        _model = StateObject(wrappedValue: SeerrCompanyObservable(kind: kind, companyId: companyId))
        self.onOpen = onOpen
    }

    private var wide: Bool { sizeClass == .regular }
    private var minimumWidth: CGFloat { wide ? 168 : 130 }

    var body: some View {
        ZStack {
            Brand.bg.ignoresSafeArea()
            ScrollView {
                VStack(alignment: .leading, spacing: Space.s4) {
                    if let state = model.state, !state.loading {
                        content(state)
                    } else {
                        skeleton
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .screenMargin()
                .padding(.vertical, Space.s5)
            }
        }
        .onAppear { model.start() }
        .backMenuTitle(model.state?.company?.name ?? "")
        .toolbarBackground(.hidden, for: .navigationBar)
        .toolbarColorScheme(.dark, for: .navigationBar)
        .toolbarRole(.editor)
    }

    @ViewBuilder
    private func content(_ state: SeerrCompanyUiState) -> some View {
        if let company = state.company, state.message == nil {
            ProfileHeaderView(name: company.name, imageUrl: company.logoUrl, facts: state.facts, about: state.about, aboutMissing: nil, logo: true, wide: wide)
            Text(state.titlesTitle).sectionTitle().lineLimit(1).accessibilityAddTraits(.isHeader).padding(.top, Space.s3)
            if let empty = state.emptyText {
                Text(empty).font(.body).foregroundStyle(.secondary)
            }
            LazyVGrid(columns: [GridItem(.adaptive(minimum: minimumWidth), spacing: Space.s3, alignment: .top)], alignment: .leading, spacing: Space.s4) {
                ForEach(Array(state.titles.enumerated()), id: \.element) { index, title in
                    SeerrTileButton(title: title, onOpen: onOpen)
                        .onAppear { if index >= state.titles.count - 6 { model.loadMore() } }
                }
            }
            if state.loadMoreFailed {
                LoadErrorView(message: Strings.shared.loadMoreFailed, onRetry: { model.retry() })
            } else if state.loadingMore {
                ProgressView().frame(maxWidth: .infinity)
            }
        } else {
            LoadErrorView(message: state.message ?? "", onRetry: { model.retry() })
        }
    }

    private var skeleton: some View {
        let person: Person = Placeholders.shared.person
        return VStack(alignment: .leading, spacing: Space.s4) {
            ProfileHeaderView(name: person.name, imageUrl: nil, facts: [Strings.shared.seerrStudio], about: person.overview, aboutMissing: nil, wide: wide)
            SkeletonGrid(minimumWidth: minimumWidth) { SeerrPosterTile(title: Placeholders.shared.seerrTitle) }
        }
        .skeleton()
    }
}
