import SwiftUI
import Shared

/// A collection's title, facts and overview: the library's and a Seerr one's. The page draws the picture behind it, as the item page does.
struct CollectionHeaderView: View {
    let title: String
    let facts: [String]
    let overview: String?
    let centered: Bool

    var body: some View {
        VStack(alignment: centered ? .center : .leading, spacing: Space.s2) {
            Text(title)
                .font(.brandDisplay)
                .tracking(-0.4)
                .foregroundStyle(.primary)
                .multilineTextAlignment(centered ? .center : .leading)
                .lineLimit(3)
                .fixedSize(horizontal: false, vertical: true)
            if !facts.isEmpty {
                Text(Strings.shared.factsLine(facts: facts))
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(.secondary)
                    .multilineTextAlignment(centered ? .center : .leading)
            }
            if let overview {
                Text(overview)
                    .font(.subheadline)
                    .foregroundStyle(.primary)
                    .multilineTextAlignment(centered ? .center : .leading)
                    .lineLimit(4)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
        .frame(maxWidth: .infinity, alignment: centered ? .center : .leading)
    }
}
