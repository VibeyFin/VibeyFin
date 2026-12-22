import SwiftUI
import Shared

let tvSideMargin: CGFloat = 80
let tvVerticalMargin: CGFloat = 60

/// The row runs edge to edge: the first card sits on the safe margin and the next one peeks in at the trailing edge. The vertical padding is the room a focused card lifts into.
struct TvMediaRow: View {
    let title: String
    let items: [MediaItem]
    let style: TvCardStyle
    let onOpen: (MediaItem) -> Void
    let onFocused: (MediaItem) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: Space.s3) {
            Text(title)
                .tvType(TvType.heading)
                .foregroundStyle(Brand.ink)
                .lineLimit(1)
                .padding(.leading, tvSideMargin)
            ScrollView(.horizontal, showsIndicators: false) {
                LazyHStack(alignment: .top, spacing: Space.s6) {
                    ForEach(items, id: \.id) { item in
                        TvPosterCard(item: item, style: style, onSelect: { onOpen(item) }, onFocused: { onFocused(item) })
                    }
                }
                .padding(.horizontal, tvSideMargin)
                .padding(.vertical, Space.s6)
            }
            .scrollClipDisabled()
        }
    }
}
