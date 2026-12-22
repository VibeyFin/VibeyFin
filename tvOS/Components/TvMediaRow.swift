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
    var rowKey: String = ""
    var focus: FocusState<String?>.Binding?
    var captionOf: (MediaItem) -> String? = { _ in nil }
    var subtitleOf: (MediaItem) -> String? = { _ in nil }

    @State private var focusedIndex: Int = 0

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text(title)
                .tvType(TvType.heading)
                .foregroundStyle(Brand.ink)
                .lineLimit(1)
                .padding(.leading, tvSideMargin)
            ScrollViewReader { proxy in
                ScrollView(.horizontal, showsIndicators: false) {
                    LazyHStack(alignment: .top, spacing: 24) {
                        ForEach(items, id: \.id) { item in
                            TvPosterCard(
                                item: item,
                                style: style,
                                onSelect: { onOpen(item) },
                                onFocused: {
                                    focusedIndex = items.firstIndex { $0.id == item.id } ?? 0
                                    onFocused(item)
                                },
                                caption: captionOf(item),
                                subtitle: subtitleOf(item),
                                focus: focus,
                                focusID: tvCardFocusID(rowKey: rowKey, itemID: item.id)
                            )
                            .id(item.id)
                        }
                    }
                    .padding(.horizontal, tvSideMargin)
                    .padding(.vertical, 16)
                }
                .scrollClipDisabled()
                .onExitCommand(perform: focusedIndex > 0 ? { backToStart(proxy) } : nil)
            }
        }
    }

    /// Menu on a card further along the row scrolls back to the row's first card, then moves focus to it.
    private func backToStart(_ proxy: ScrollViewProxy) {
        guard let first = items.first, let focus else { return }
        withAnimation(.easeOut(duration: 0.25), completionCriteria: .logicallyComplete) {
            proxy.scrollTo(first.id, anchor: .leading)
        } completion: {
            focus.wrappedValue = tvCardFocusID(rowKey: rowKey, itemID: first.id)
        }
    }
}

func tvCardFocusID(rowKey: String, itemID: String) -> String {
    "card|\(rowKey)|\(itemID)"
}
