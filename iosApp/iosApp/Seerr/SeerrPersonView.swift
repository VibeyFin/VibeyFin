import SwiftUI
import Shared

/// Lets SwiftUI watch a person's Seerr page. `SeerrPersonModel` calls back on the main thread.
final class SeerrPersonObservable: ObservableObject {
    /// Nil until the shared ViewModel reports its first state.
    @Published private(set) var state: SeerrPersonUiState?

    private let model: SeerrPersonModel
    private var started = false

    init(personId: Int32) {
        model = SeerrPersonModel(personId: personId)
    }

    /// Starts watching. Called when the view appears, not from `init`.
    func start() {
        guard !started else { return }
        started = true
        model.observe { [weak self] in self?.state = $0 }
    }

    func retry() { model.onRetry() }

    deinit { model.close() }
}

/// A person's Seerr page, drawn as the library's person page: their portrait, name, facts and biography, then their movies and shows.
struct SeerrPersonView: View {
    @StateObject private var model: SeerrPersonObservable
    @Environment(\.horizontalSizeClass) private var sizeClass
    let onOpen: (SeerrTitle) -> Void
    let onOpenLibraryPerson: (String) -> Void

    init(personId: Int32, onOpen: @escaping (SeerrTitle) -> Void, onOpenLibraryPerson: @escaping (String) -> Void) {
        _model = StateObject(wrappedValue: SeerrPersonObservable(personId: personId))
        self.onOpen = onOpen
        self.onOpenLibraryPerson = onOpenLibraryPerson
    }

    private var wide: Bool { sizeClass == .regular }

    var body: some View {
        ProfilePageLayout(title: model.state?.person?.name ?? "") {
            if let state = model.state, !state.loading {
                content(state)
            } else {
                skeleton
            }
        }
        .onAppear { model.start() }
    }

    @ViewBuilder
    private func content(_ state: SeerrPersonUiState) -> some View {
        if let message = state.message {
            LoadErrorView(message: message, onRetry: { model.retry() }).screenMargin()
        } else if let person = state.person {
            header(person, facts: state.facts, libraryPersonId: state.libraryPersonId)
            VStack(alignment: .leading, spacing: Space.s5) {
                if state.movies.isVisible { credits(state.movies) }
                if state.shows.isVisible { credits(state.shows) }
                if let message = state.creditsMessage {
                    LoadErrorView(message: message, onRetry: { model.retry() }).screenMargin()
                }
                if let empty = state.noCreditsText {
                    Text(empty).font(.body).foregroundStyle(.secondary).screenMargin()
                }
            }
        }
    }

    @ViewBuilder
    private func credits(_ row: SeerrRow) -> some View {
        if wide {
            VStack(alignment: .leading, spacing: Space.s3) {
                Text(row.title.titleCased()).sectionTitle().lineLimit(1).accessibilityAddTraits(.isHeader)
                if row.loading {
                    SkeletonGrid(minimumWidth: posterMinimumWidth(wide: true)) { SeerrPosterTile(title: Placeholders.shared.seerrTitle) }
                } else {
                    TileGrid(items: row.titles, id: \.self, minimumWidth: posterMinimumWidth(wide: true)) { SeerrTileButton(title: $0, onOpen: onOpen) }
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .screenMargin()
        } else {
            SeerrRowView(row: row, onOpen: onOpen, onSeeAll: nil)
        }
    }

    private func header(_ person: SeerrPersonDetails, facts: [String], libraryPersonId: String?) -> some View {
        ProfileHeaderView(
            name: person.name,
            imageUrl: person.photoUrl,
            facts: facts,
            about: person.biography,
            aboutMissing: Strings.shared.noBiography,
            action: libraryPersonId.map { id in ProfileHeaderAction(title: Strings.shared.seerrPersonInLibrary) { onOpenLibraryPerson(id) } },
            wide: wide
        )
        .screenMargin()
    }

    private var skeleton: some View {
        let person: SeerrPersonDetails = Placeholders.shared.seerrPerson
        return header(person, facts: [person.birthplace ?? ""], libraryPersonId: nil)
            .skeleton()
    }
}
