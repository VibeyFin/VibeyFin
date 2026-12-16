import SwiftUI
import Shared

/// A poster or a library tile with its title underneath, unless the picture already says it.
struct ArtworkTile: View {
    let item: MediaItem
    /// In a row that scrolls sideways: the caption always takes this many lines, so a long title in one tile never makes
    /// the row taller (and pushes everything under it down) when it scrolls into view. 0 leaves it as it falls.
    var captionLines = 0
    /// The picture a Home row's artwork asks for; nil is the poster.
    var picture: CardPicture?
    /// What a Home row's look shows on the card; nil is the poster's own marks (watched) and its caption.
    var marks: CardMarks?

    var body: some View {
        let shown = picture ?? item.cardPicture(artwork: .poster)
        VStack(alignment: .leading, spacing: Space.s2) {
            Artwork(
                url: shown.url,
                title: item.title,
                aspectRatio: CGFloat(shown.aspectRatio),
                blurHash: shown.blurHash
            )
                .overlay(alignment: .topTrailing) {
                    if marks?.watched ?? item.played { WatchedBadge().padding(Space.s2) }
                }
                .overlay { if let marks { CardMarksOverlay(marks: marks) } }
                .clipShape(RoundedRectangle(cornerRadius: Radius.artwork, style: .continuous))
                // On iOS 18 the page zooms out of this poster, and back into it.
                .zoomSource(item.id)
            if marks?.showsTitle != false && (!item.nameIsOnPoster || captionLines > 0) {
                // A tile whose picture already says its name keeps the same empty space, so the row stays one height.
                Text(item.nameIsOnPoster ? "" : item.title)
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(.primary)
                    .lineLimit(captionLines > 0 ? captionLines : 2, reservesSpace: captionLines > 0)
                    .multilineTextAlignment(.leading)
            }
        }
        // One element for VoiceOver: the title and year, whether the title is written under the
        // picture or on it.
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(
            item.played
                ? Strings.shared.cardLabel(title: item.title, year: item.year) + ", " + Strings.shared.watched
                : Strings.shared.cardLabel(title: item.title, year: item.year)
        )
        .accessibilityAddTraits(.isButton)
    }
}

/// The check on a watched poster's top-right corner, on the scrim so it reads over any picture.
/// VoiceOver reads the tile's own label, so the badge itself is hidden from it.
struct WatchedBadge: View {
    var body: some View {
        Image(systemName: "checkmark")
            .font(.caption.weight(.bold))
            .foregroundStyle(Brand.onMedia)
            .frame(width: 24, height: 24)
            .background(Brand.scrim, in: Circle())
            .accessibilityHidden(true)
    }
}

/// The downloaded mark, the rating and the progress bar a Home row's look adds to its cards.
struct CardMarksOverlay: View {
    let marks: CardMarks

    var body: some View {
        ZStack {
            if marks.downloaded {
                DownloadedBadge().padding(Space.s2).frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            }
            if let rating = marks.rating {
                Text(rating)
                    .font(.caption2.weight(.semibold))
                    .foregroundStyle(Brand.onMedia)
                    .padding(.horizontal, Space.s2)
                    .padding(.vertical, 2)
                    .background(Brand.scrim, in: RoundedRectangle(cornerRadius: Radius.artwork, style: .continuous))
                    .padding(Space.s2)
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomLeading)
                    .accessibilityHidden(true)
            }
            if let progress = marks.progress {
                PosterProgressBar(progress: CGFloat(progress.floatValue)).frame(maxHeight: .infinity, alignment: .bottom)
            }
        }
    }
}

/// The mark on a card whose title is downloaded, on the scrim so it reads over any picture.
struct DownloadedBadge: View {
    var body: some View {
        Image(systemName: "arrow.down.circle.fill")
            .font(.caption.weight(.bold))
            .foregroundStyle(Brand.onMedia)
            .frame(width: 24, height: 24)
            .background(Brand.scrim, in: Circle())
            .accessibilityHidden(true)
    }
}

/// How far in the user is, along the bottom of a poster.
struct PosterProgressBar: View {
    let progress: CGFloat

    var body: some View {
        GeometryReader { proxy in
            ZStack(alignment: .leading) {
                Brand.progressTrack
                Brand.spark.frame(width: proxy.size.width * min(max(progress, 0), 1))
            }
        }
        .frame(height: 3)
    }
}

extension EnvironmentValues {
    /// How much wider than usual a poster grid's smallest poster is: a Home row's See all sets it from the row's grid density.
    @Entry var gridScale: CGFloat = 1
}

/// The smallest poster in a grid of titles: larger on a tablet.
func posterMinimumWidth(wide: Bool) -> CGFloat { wide ? 168 : 130 }

/// A grid of library tiles; each opens through `onOpen`. Tiles near the end tell `onNearEnd` they appeared.
struct ArtworkGrid: View {
    let items: [MediaItem]
    let minimumWidth: CGFloat
    let onOpen: (MediaItem) -> Void
    var onNearEnd: () -> Void = {}

    var body: some View {
        TileGrid(items: items, id: \.id, minimumWidth: minimumWidth, onNearEnd: onNearEnd) { item in
            Button { onOpen(item) } label: { ArtworkTile(item: item) }
                .tileButton(item)
        }
    }
}

/// A grid of any tiles, drawn by `tile`. Tiles near the end tell `onNearEnd` they appeared.
struct TileGrid<Item, ID: Hashable, Tile: View>: View {
    let items: [Item]
    let id: KeyPath<Item, ID>
    let minimumWidth: CGFloat
    var onNearEnd: () -> Void = {}
    @ViewBuilder let tile: (Item) -> Tile
    /// Ask for the next page when one of this many last items scrolls into view.
    private let loadAhead = 6
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.gridScale) private var gridScale

    var body: some View {
        LazyVGrid(
            columns: [GridItem(.adaptive(minimum: minimumWidth * gridScale), spacing: Space.s3, alignment: .top)],
            alignment: .leading,
            spacing: Space.s4
        ) {
            ForEach(items, id: id) { item in
                tile(item)
                    .onAppear {
                        if items.suffix(loadAhead).contains(where: { $0[keyPath: id] == item[keyPath: id] }) { onNearEnd() }
                    }
            }
        }
        .animation(reduceMotion ? nil : .easeOut(duration: 0.25), value: items.map { $0[keyPath: id] })
    }
}

struct LoadingIndicator: View {
    var body: some View {
        ProgressView()
            .progressViewStyle(.circular)
            .frame(maxWidth: .infinity, minHeight: 120)
    }
}

/// What went wrong and a way to try again.
struct LoadErrorView: View {
    let message: String
    let onRetry: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: Space.s3) {
            Text(message)
                .font(.body)
                .foregroundStyle(.primary)
            SecondaryButton(title: Strings.shared.tryAgain, action: onRetry)
                .frame(maxWidth: 200)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
