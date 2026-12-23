import SwiftUI
import Shared

private let gridSpacing: CGFloat = Space.s6
private let rowSpacing: CGFloat = Space.s7
private let loadMoreAhead: Int = 21

/// Posters at their own width, a row at a time: the row that takes focus is scrolled to the top edge, so no row is left cut off above.
/// The grid is lazy, so a library of hundreds draws only the rows on screen. The spacing leaves room for a focused card to lift.
struct TvPosterGrid<Footer: View>: View {
    let items: [MediaItem]
    var style: TvCardStyle = .poster
    var skeleton: Bool = false
    var focus: FocusState<String?>.Binding?
    let onOpen: (MediaItem) -> Void
    let onFocused: (MediaItem) -> Void
    var onNearEnd: () -> Void = {}
    @ViewBuilder let footer: () -> Footer

    @State private var focusedRow: Int = 0

    var body: some View {
        GeometryReader { proxy in
            let columns: Int = columnCount(width: proxy.size.width - 2 * tvSideMargin)

            ScrollViewReader { scroller in
                ScrollView {
                    LazyVGrid(columns: Array(repeating: GridItem(.fixed(style.width), spacing: gridSpacing), count: columns), alignment: .leading, spacing: rowSpacing) {
                        ForEach(Array(items.enumerated()), id: \.element.id) { index, item in
                            TvPosterCard(
                                item: item,
                                style: style,
                                onSelect: { onOpen(item) },
                                onFocused: { cardFocused(item, index: index, columns: columns, scroller: scroller) },
                                focus: focus,
                                focusID: tvPosterFocusID(item.id)
                            )
                            .id(item.id)
                            .onAppear { if index >= items.count - loadMoreAhead { onNearEnd() } }
                        }
                    }
                    .padding(.horizontal, tvSideMargin)
                    .padding(.top, Space.s4)
                    .padding(.bottom, tvVerticalMargin)
                    footer()
                }
                .scrollClipDisabled()
                .scrollDisabled(skeleton)
            }
        }
    }

    private func columnCount(width: CGFloat) -> Int {
        max(1, Int((width + gridSpacing) / (style.width + gridSpacing)))
    }

    private func cardFocused(_ item: MediaItem, index: Int, columns: Int, scroller: ScrollViewProxy) {
        let row: Int = index / columns

        onFocused(item)
        guard row != focusedRow, let first = items[safe: row * columns] else { return }
        focusedRow = row
        withAnimation(.easeOut(duration: 0.25)) { scroller.scrollTo(first.id, anchor: .top) }
    }
}

func tvPosterFocusID(_ itemID: String) -> String {
    "poster|\(itemID)"
}

private extension Array {
    subscript(safe index: Int) -> Element? { indices.contains(index) ? self[index] : nil }
}
