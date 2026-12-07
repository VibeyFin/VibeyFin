import SwiftUI
import UIKit
import Shared

/// Keeps `ActivePalette` on the profile's theme and on Increase Contrast. Views read `Brand` and redraw in place when either changes,
/// so navigation and the player are kept.
final class ThemeObservable: ObservableObject {
    private let model = ThemeModel()
    private var themeId: String = BrandPalette.defaultId
    private var contrastObserver: NSObjectProtocol?

    init() {
        model.observe { [weak self] id in
            self?.themeId = id
            self?.apply()
        }
        contrastObserver = NotificationCenter.default.addObserver(
            forName: UIAccessibility.darkerSystemColorsStatusDidChangeNotification,
            object: nil,
            queue: .main
        ) { [weak self] _ in
            self?.apply()
        }
    }

    deinit {
        contrastObserver.map(NotificationCenter.default.removeObserver)
        model.close()
    }

    private func apply() {
        let palette = BrandPalette.byId(themeId, highContrast: UIAccessibility.isDarkerSystemColorsEnabled)
        if ActivePalette.shared.palette != palette { ActivePalette.shared.palette = palette }
    }
}
