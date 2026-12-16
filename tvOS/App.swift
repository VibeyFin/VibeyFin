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
            WordmarkView()
                .preferredColorScheme(.dark)
        }
    }
}

private struct WordmarkView: View {
    var body: some View {
        ZStack {
            Brand.bg.ignoresSafeArea()
            Button {} label: {
                Text(Strings.shared.appName)
                    .font(.brandDisplay)
                    .padding(.horizontal, Space.s5)
                    .padding(.vertical, Space.s3)
            }
        }
    }
}
