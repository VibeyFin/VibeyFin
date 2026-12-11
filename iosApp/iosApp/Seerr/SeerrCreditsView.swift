import SwiftUI
import Shared

/// A person's movies and shows from Seerr, as either person page shows them: the heading when there is one, then a row of each
/// on a phone or a grid of each on an iPad, and the error with Try again when Seerr didn't answer.
struct SeerrCreditsView: View {
    let credits: SeerrCreditsUi
    let wide: Bool
    let onOpen: (SeerrTitle) -> Void
    let onRetry: () -> Void

    var body: some View {
        if !credits.empty {
            VStack(alignment: .leading, spacing: Space.s5) {
                if let heading = credits.heading {
                    Text(heading.titleCased()).sectionTitle().accessibilityAddTraits(.isHeader).screenMargin()
                }
                if credits.movies.isVisible { kind(credits.movies) }
                if credits.shows.isVisible { kind(credits.shows) }
                if let message = credits.message {
                    LoadErrorView(message: message, onRetry: onRetry).screenMargin()
                }
            }
        }
    }

    @ViewBuilder
    private func kind(_ row: SeerrRow) -> some View {
        if wide {
            VStack(alignment: .leading, spacing: Space.s3) {
                Text(row.title.titleCased()).sectionTitle().lineLimit(1).accessibilityAddTraits(.isHeader)
                if row.loading {
                    SkeletonGrid(minimumWidth: posterMinimumWidth(wide: true)) { SeerrPosterTile(title: Placeholders.shared.seerrTitle) }
                } else {
                    TileGrid(items: row.titles, id: \.self, minimumWidth: posterMinimumWidth(wide: true)) { SeerrTileButton(title: $0, onOpen: onOpen) }
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .screenMargin()
        } else {
            SeerrRowView(row: row, onOpen: onOpen, onSeeAll: nil)
        }
    }
}
