import SwiftUI

struct TvRow: View {
    let title: String
    var subtitle: String?
    var selected: Bool = false
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack(alignment: .leading, spacing: Space.s1) {
                Text(title).tvType(TvType.heading).lineLimit(1)
                if let subtitle {
                    Text(subtitle).tvType(TvType.meta).lineLimit(1).opacity(0.7)
                }
            }
        }
        .buttonStyle(TvRowStyle(selected: selected))
    }
}
