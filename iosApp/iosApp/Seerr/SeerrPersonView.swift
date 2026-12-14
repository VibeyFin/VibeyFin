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

    func libraryPersonOpened() { model.onLibraryPersonOpened() }

    deinit { model.close() }
}

/// The Seerr page of someone the library doesn't have, drawn as the library's person page: their portrait, name, facts and
/// biography, then their movies and shows. Someone the library has opens the library's page in this one's place.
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
        .onChange(of: model.state?.openLibraryPerson) { _, personId in
            guard let personId else { return }
            model.libraryPersonOpened()
            onOpenLibraryPerson(personId)
        }
    }

    @ViewBuilder
    private func content(_ state: SeerrPersonUiState) -> some View {
        if let message = state.message {
            LoadErrorView(message: message, onRetry: { model.retry() }).screenMargin()
        } else if let person = state.person {
            header(person, facts: state.facts)
            VStack(alignment: .leading, spacing: Space.s5) {
                SeerrCreditsView(credits: state.credits, wide: wide, onOpen: onOpen, onRetry: { model.retry() })
                if let empty = state.noCreditsText {
                    Text(empty).font(.body).foregroundStyle(.secondary).screenMargin()
                }
            }
        }
    }

    private func header(_ person: SeerrPersonDetails, facts: [String]) -> some View {
        ProfileHeaderView(
            name: person.name,
            imageUrl: person.photoUrl,
            facts: facts,
            about: person.biography,
            aboutMissing: Strings.shared.noBiography,
            wide: wide
        )
        .screenMargin()
    }

    private var skeleton: some View {
        let person: SeerrPersonDetails = Placeholders.shared.seerrPerson
        return header(person, facts: [person.birthplace ?? ""])
            .skeleton()
    }
}
