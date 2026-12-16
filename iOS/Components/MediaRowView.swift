import SwiftUI
import Shared

/// A row of posters under a header with "See all": loading is grey posters, a failure says why with Try again. The row
/// runs to the screen edge; its first tile sits at the margin and the next always peeks.
struct MediaRowView: View {
    let row: MediaRow
    let onOpen: (MediaItem) -> Void
    let onSeeAll: (SeeAll) -> Void
    let onRetry: () -> Void
    /// Posters are 112 on a phone and larger on a tablet.
    var tileWidth: CGFloat = 112
    /// The profile's finished downloads, for the downloaded mark when the row's look shows it.
    var downloadedIds: Set<String> = []
    /// The tile the loading row is drawn from: tall for posters, wide for clips such as special features.
    var placeholder: MediaItem = Placeholders.shared.posterTile

    private var cardWidth: CGFloat { tileWidth * CGFloat(row.look.widthScale) }

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private enum Phase { case loading, failed, ready }

    private var phase: Phase {
        row.loading ? .loading : (row.message != nil ? .failed : .ready)
    }

    var body: some View {
        VStack(alignment: .leading, spacing: Space.s3) {
            HStack {
                Text(row.title)
                    .sectionTitle()
                    // One line, so a long library name never makes the header taller.
                    .lineLimit(1)
                    .accessibilityAddTraits(.isHeader)
                Spacer()
                if let seeAll = row.seeAll, !row.items.isEmpty {
                    Button(Strings.shared.seeAll.titleCased()) { onSeeAll(seeAll) }
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                        .accessibilityLabel(Strings.shared.seeAllIn(row: row.title))
                }
            }
            .screenMargin()
            // The grey posters give way to the real ones with a short fade.
            Group {
                if row.loading {
                    SkeletonRow(tileWidth: cardWidth) {
                        ArtworkTile(
                            item: placeholder,
                            captionLines: row.look.titles ? 2 : 0,
                            picture: placeholder.placeholderPicture(artwork: row.look.artwork),
                            marks: row.look.marks(item: placeholder, downloadedIds: [])
                        )
                    }
                } else if let message = row.message {
                    LoadErrorView(message: message, onRetry: onRetry)
                        .screenMargin()
                } else {
                    tiles(row.items, width: cardWidth)
                }
            }
            .transition(.opacity)
        }
        .animation(reduceMotion ? nil : .easeOut(duration: 0.25), value: phase)
    }

    private func tiles(_ items: [MediaItem], width: CGFloat) -> some View {
        HorizontalRow {
            LazyHStack(alignment: .top, spacing: Space.s3) {
                ForEach(items, id: \.id) { item in
                    Button { onOpen(item) } label: {
                        ArtworkTile(
                            item: item,
                            captionLines: row.look.titles ? 2 : 0,
                            picture: item.cardPicture(artwork: row.look.artwork),
                            marks: row.look.marks(item: item, downloadedIds: downloadedIds)
                        )
                        .frame(width: width)
                    }
                        .tileButton(item)
                }
            }
            .animation(reduceMotion ? nil : .easeOut(duration: 0.25), value: items.map(\.id))
        }
    }
}
