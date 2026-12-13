import SwiftUI
import Shared

/// A person's titles from Seerr, as either person page shows them: a row of each kind, or one row of both, on a phone, a grid of
/// each on an iPad, and the error with Try again when Seerr didn't answer.
struct SeerrCreditsView: View {
    let credits: SeerrCreditsUi
    let wide: Bool
    let onOpen: (SeerrTitle) -> Void
    let onRetry: () -> Void

    var body: some View {
        if !credits.empty {
            VStack(alignment: .leading, spacing: Space.s5) {
                ForEach(credits.rows.filter(\.isVisible), id: \.title) { section($0) }
                if let message = credits.message {
                    LoadErrorView(message: message, onRetry: onRetry).screenMargin()
                }
            }
        }
    }

    @ViewBuilder
    private func section(_ row: SeerrRow) -> some View {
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
