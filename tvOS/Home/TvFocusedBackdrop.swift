import Foundation
import Shared

/// The title whose backdrop Home shows: set only after focus has rested on a card, so a held remote loads no picture for the cards it passes.
final class TvFocusedBackdrop: ObservableObject {
    @Published private(set) var item: MediaItem?

    private let model = FocusedBackdropModel()
    private var started = false

    func start() {
        guard !started else { return }
        started = true
        model.observe { [weak self] item in
            self?.item = item
        }
    }

    func focused(_ item: MediaItem) { model.onFocused(item: item) }

    func focusLeft() { model.onFocusLeft() }

    deinit {
        model.close()
    }
}
