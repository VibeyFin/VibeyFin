import SwiftUI
import Shared

@main
struct VibeyFinTVApp: App {
    init() {
        IosEntryKt.startKoinIos()
        ActiveLanguage.shared.start()
    }

    var body: some Scene {
        WindowGroup {
            TvRootView()
                .preferredColorScheme(.dark)
        }
    }
}
