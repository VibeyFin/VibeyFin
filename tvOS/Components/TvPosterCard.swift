import SwiftUI
import Shared

enum TvCardStyle {
    case poster
    case wide

    var artwork: RowArtwork { self == .poster ? .poster : .landscape }
    var width: CGFloat { self == .poster ? 240 : 400 }
    var aspectRatio: CGFloat { self == .poster ? 2.0 / 3.0 : 16.0 / 9.0 }
}

/// Posters carry their title in the art; wide cards (Continue watching, episodes) show it underneath. The system card style lifts the focused one.
struct TvPosterCard: View {
    let item: MediaItem
    let style: TvCardStyle
    let onSelect: () -> Void
    let onFocused: () -> Void

    @FocusState private var focused: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: Space.s3) {
            Button(action: onSelect) {
                Artwork(
                    url: picture.url,
                    title: item.title,
                    aspectRatio: style.aspectRatio,
                    blurHash: picture.blurHash
                )
                .overlay(alignment: .bottom) { progressBar }
            }
            .buttonStyle(.card)
            .focused($focused)
            .onChange(of: focused) { _, isFocused in
                if isFocused { onFocused() }
            }
            if style == .wide {
                Text(item.title).tvType(TvType.meta).foregroundStyle(Brand.ink).lineLimit(1)
            }
        }
        .frame(width: style.width)
    }

    private var picture: CardPicture { item.cardPicture(artwork: style.artwork) }

    @ViewBuilder
    private var progressBar: some View {
        if let progress = item.progress?.floatValue {
            GeometryReader { proxy in
                ZStack(alignment: .leading) {
                    Rectangle().fill(Brand.scrim)
                    Rectangle().fill(Brand.spark).frame(width: proxy.size.width * CGFloat(min(max(progress, 0), 1)))
                }
            }
            .frame(height: 6)
        }
    }
}
