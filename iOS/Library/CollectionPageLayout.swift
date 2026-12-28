import SwiftUI
import Shared

/// A collection's page, the library's or a Seerr one's. The picture stays put behind the page and darkens as it scrolls. On a phone
/// the header goes up over it and the list covers it; at a regular width the header sits in a column on the left.
struct CollectionPageLayout<Header: View, Content: View>: View {
    let title: String
    let pictureUrl: String?
    let blurHash: String?
    let wide: Bool
    /// Given whether it is centred (a phone) or at the start (a regular width).
    @ViewBuilder let header: (Bool) -> Header
    @ViewBuilder let content: () -> Content

    @State private var scrollOffset: CGFloat = 0

    var body: some View {
        GeometryReader { proxy in
            if wide { wideLayout(size: proxy.size) } else { phoneLayout(width: proxy.size.width) }
        }
        .ignoresSafeArea(edges: .top)
    }

    private func phoneLayout(width: CGFloat) -> some View {
        let backdropHeight: CGFloat = width * 1.5
        return ZStack(alignment: .top) {
            PinnedItemBackdrop(title: title, url: pictureUrl, blurHash: blurHash, height: backdropHeight, progress: scrollOffset / max(backdropHeight * ScrollDarkening.darkenOver, 1))
            ScrollView {
                VStack(alignment: .leading, spacing: 0) {
                    ScrollOffsetReader { scrollOffset = max($0, 0) }.frame(height: 0)
                    header(true)
                        .screenMargin()
                        .padding(.bottom, Space.s4)
                        .frame(minHeight: width * 1.0, alignment: .bottom)
                    content()
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .screenMargin()
                        .padding(.bottom, Space.s5)
                        .background(Brand.bg)
                }
            }
        }
    }

    private func wideLayout(size: CGSize) -> some View {
        ZStack {
            WideItemBackdrop(title: title, url: pictureUrl, blurHash: blurHash, progress: scrollOffset / max(size.height * 0.7, 1))
            ScrollView {
                VStack(alignment: .leading, spacing: 0) {
                    ScrollOffsetReader { scrollOffset = max($0, 0) }.frame(height: 0)
                    Color.clear.frame(height: size.height * 0.3)
                    header(false)
                        .frame(maxWidth: min(size.width * 0.46, 520), alignment: .leading)
                        .screenMargin()
                        .padding(.bottom, Space.s4)
                    content()
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .screenMargin()
                        .padding(.bottom, Space.s5)
                }
            }
        }
    }
}
