import SwiftUI
import Shared

/// The row as it will look, drawn with grey sample cards: their shape, size, titles and marks follow the row's look as it changes.
struct RowLookPreview: View {
    let entry: HomeRowLookEntry

    private let cards = 4
    private var width: CGFloat { 112 * CGFloat(entry.previewWidthScale) }
    private var aspect: CGFloat { entry.previewWide ? 16.0 / 9.0 : 2.0 / 3.0 }

    var body: some View {
        VStack(alignment: .leading, spacing: Space.s3) {
            Text(entry.title).font(.headline).lineLimit(1)
            HStack(alignment: .top, spacing: Space.s3) {
                ForEach(0..<cards, id: \.self) { index in
                    sampleCard(entry.previewMarks(index: Int32(index)))
                }
            }
            .frame(minWidth: 0, maxWidth: .infinity, alignment: .leading)
            .clipped()
        }
        .padding(.vertical, Space.s2)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(Strings.shared.homeRowPreview)
    }

    private func sampleCard(_ marks: CardMarks) -> some View {
        VStack(alignment: .leading, spacing: Space.s2) {
            Brand.surface3
                .aspectRatio(aspect, contentMode: .fit)
                .overlay(alignment: .topTrailing) { if marks.watched { WatchedBadge().padding(Space.s2) } }
                .overlay { CardMarksOverlay(marks: marks) }
                .clipShape(RoundedRectangle(cornerRadius: Radius.artwork, style: .continuous))
            if marks.showsTitle {
                Capsule().fill(Brand.surface3).frame(width: width * 0.8, height: 10)
            }
        }
        .frame(width: width, alignment: .leading)
    }
}
