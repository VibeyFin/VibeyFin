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
            StartView()
                .preferredColorScheme(.dark)
        }
    }
}

private struct StartView: View {
    var body: some View {
        ZStack {
            Brand.bg.ignoresSafeArea()
            HStack(spacing: Space.s7) {
                Logo(markSize: 240, showsWordmark: false)
                Text(Strings.shared.appName)
                    .font(.brandDisplay(size: 144))
                    .foregroundStyle(LogoColors.mark)
            }
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(Strings.shared.appName)
        }
    }
}
