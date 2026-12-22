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
            LinearGradient(colors: [Brand.scrim, Brand.scrim.opacity(0)], startPoint: .leading, endPoint: .trailing)
            LinearGradient(colors: [Brand.scrim.opacity(0), Brand.bg], startPoint: .top, endPoint: .bottom)
        }
        .animation(reduceMotion ? nil : .easeInOut(duration: 0.4), value: imageUrl)
        .ignoresSafeArea()
        .accessibilityHidden(true)
    }
}
