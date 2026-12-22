import SwiftUI

/// Fills the screen and is not clipped to the safe area; `scrim` darkens the left, where the text sits, and the bottom, where the rows start.
struct TvBackdrop: View {
    let imageUrl: String?

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        ZStack {
            Brand.bg
            if let imageUrl, let url = URL(string: imageUrl) {
                CachedImage(url: url, fade: reduceMotion ? nil : .easeIn(duration: 0.4)) { image in
                    image.resizable().scaledToFill()
                } placeholder: {
                    Color.clear
                }
                .id(imageUrl)
                .transition(.opacity)
            }
            LinearGradient(
                stops: [.init(color: Brand.scrim, location: 0), .init(color: Brand.scrim, location: 0.52), .init(color: Brand.scrim.opacity(0), location: 0.8)],
                startPoint: .leading,
                endPoint: .trailing
            )
            LinearGradient(
                stops: [.init(color: Brand.bg.opacity(0), location: 0), .init(color: Brand.bg.opacity(0), location: 0.38), .init(color: Brand.bg, location: 0.96)],
                startPoint: .top,
                endPoint: .bottom
            )
        }
        .animation(reduceMotion ? nil : .easeInOut(duration: 0.4), value: imageUrl)
        .ignoresSafeArea()
        .accessibilityHidden(true)
    }
}
