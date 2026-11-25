import SwiftUI
import Shared

/// The profile's tabs, in order, and the tab the app opens on, from the shared `TabsViewModel`.
final class TabsObservable: ObservableObject {
    @Published private(set) var state = TabsUiState(tabs: AppTab.entries, start: .home, ready: false)
    private let model = TabsModel()

    init() {
        model.observe { [weak self] state in self?.state = state }
    }

    deinit {
        model.close()
    }
}
