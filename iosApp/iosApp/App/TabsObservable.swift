import SwiftUI
import Shared

/// The profile's tabs, in order, and the tab the app opens on, from the shared `TabsViewModel`.
final class TabsObservable: ObservableObject {
    @Published private(set) var state = TabsUiState(tabs: AppTab.entries, start: .home, ready: false, goTo: nil, offlineSwitch: nil)
    private let model = TabsModel()

    init() {
        model.observe { [weak self] state in self?.state = state }
    }

    func tabShown(_ tab: AppTab) { model.onTabShown(tab: tab) }
    func playerShown(_ shown: Bool) { model.onPlayerShown(shown: shown) }
    func goToHandled() { model.onGoToHandled() }
    func offlineSwitchHandled() { model.onOfflineSwitchHandled() }

    deinit {
        model.close()
    }
}
