import SwiftUI
import Shared

/// The grid keeps the safe margin as padding, so it scrolls to the screen edge; the spacing leaves room for a focused card to lift.
struct TvPosterGrid<Header: View>: View {
    let items: [MediaItem]
    var style: TvCardStyle = .poster
    let onOpen: (MediaItem) -> Void
    let onFocused: (MediaItem) -> Void
    @ViewBuilder let header: () -> Header

    var body: some View {
        ScrollView {
            LazyVGrid(columns: [GridItem(.adaptive(minimum: style.width), spacing: Space.s6, alignment: .top)], alignment: .leading, spacing: Space.s7) {
                Section {
                    ForEach(items, id: \.id) { item in
                        TvPosterCard(item: item, style: style, onSelect: { onOpen(item) }, onFocused: { onFocused(item) })
                    }
                } header: {
                    header()
                }
            }
            .padding(.horizontal, tvSideMargin)
            .padding(.vertical, tvVerticalMargin)
        }
        .scrollClipDisabled()
    }
}
