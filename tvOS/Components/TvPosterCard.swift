import SwiftUI
import Shared

enum TvCardStyle {
    case poster
    case wide

    var artwork: RowArtwork { self == .poster ? .poster : .landscape }
    var width: CGFloat { self == .poster ? 216 : 320 }
    var aspectRatio: CGFloat { self == .poster ? 2.0 / 3.0 : 16.0 / 9.0 }
}

/// Posters carry their title in the art; wide cards (Continue watching, episodes) show it underneath. The system card style lifts the focused one.
struct TvPosterCard: View {
    let item: MediaItem
    let style: TvCardStyle
    let onSelect: () -> Void
    let onFocused: () -> Void
    var caption: String?
    var subtitle: String?
    var focus: FocusState<String?>.Binding?
    var focusID: String = ""

    @FocusState private var focused: Bool

    private var isFocused: Bool { focus.map { $0.wrappedValue == focusID } ?? focused }

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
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
            .modifier(TvCardFocus(focus: focus, focusID: focusID, fallback: $focused))
            .onChange(of: isFocused) { _, nowFocused in
                if nowFocused { onFocused() }
            }
            if style == .wide {
                Text(caption ?? item.title).tvType(TvType.meta).foregroundStyle(Brand.ink).lineLimit(1)
                if let subtitle {
                    Text(subtitle).tvType(TvType.meta).foregroundStyle(Brand.inkMuted).lineLimit(1)
                }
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

/// Lets a screen drive focus by id when it passes a binding; the card tracks its own focus otherwise.
private struct TvCardFocus: ViewModifier {
    let focus: FocusState<String?>.Binding?
    let focusID: String
    let fallback: FocusState<Bool>.Binding

    func body(content: Content) -> some View {
        if let focus {
            content.focused(focus, equals: focusID)
        } else {
            content.focused(fallback)
        }
    }
}
