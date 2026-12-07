import SwiftUI
import Shared

/// Titles as rows of a list: a small poster, the name and its facts, and the watched check. Rows near the end tell `onNearEnd` they
/// appeared.
struct ArtworkList: View {
    let items: [MediaItem]
    let ratings: ShownRatings
    let onOpen: (MediaItem) -> Void
    var onNearEnd: () -> Void = {}
    /// Ask for the next page when one of this many last items scrolls into view.
    private let loadAhead = 6

    var body: some View {
        LazyVStack(alignment: .leading, spacing: Space.s3) {
            ForEach(items, id: \.id) { item in
                Button { onOpen(item) } label: { ArtworkListRow(item: item, ratings: ratings) }
                    .tileButton(item)
                    .onAppear {
                        if items.suffix(loadAhead).contains(where: { $0.id == item.id }) { onNearEnd() }
                    }
            }
        }
    }
}

/// One title as a row.
struct ArtworkListRow: View {
    let item: MediaItem
    let ratings: ShownRatings

    var body: some View {
        HStack(spacing: Space.s3) {
            Artwork(url: item.posterUrl, title: item.title, aspectRatio: CGFloat(item.posterAspectRatio), blurHash: item.posterBlurHash)
                .frame(width: 64)
                .clipShape(RoundedRectangle(cornerRadius: Radius.artwork, style: .continuous))
                .zoomSource(item.id)
            VStack(alignment: .leading, spacing: Space.s1) {
                Text(item.title)
                    .font(.headline)
                    .foregroundStyle(.primary)
                    .lineLimit(2)
                    .multilineTextAlignment(.leading)
                let facts = item.factsLine(ratings: ratings)
                if !facts.isEmpty {
                    Text(facts).font(.caption).foregroundStyle(.secondary).lineLimit(1)
                }
            }
            Spacer(minLength: 0)
            if item.played { WatchedBadge() }
        }
        .contentShape(Rectangle())
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(
            item.played
                ? Strings.shared.cardLabel(title: item.title, year: item.year) + ", " + Strings.shared.watched
                : Strings.shared.cardLabel(title: item.title, year: item.year)
        )
        .accessibilityAddTraits(.isButton)
    }
}
