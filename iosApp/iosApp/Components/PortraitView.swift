import Shared
import SwiftUI

/// A person's picture in a circle, over their initials while it loads or when there is none. A `logo` (a studio's) is drawn whole inside it.
struct PortraitView: View {
    let name: String
    let imageUrl: String?
    let size: CGFloat
    let initialsFont: Font
    var logo = false

    var body: some View {
        ZStack {
            Circle().fill(Brand.surface2)
            if !logo || imageUrl == nil {
                Text(Strings.shared.initials(name: name))
                    .font(initialsFont)
                    .foregroundStyle(.secondary)
                    .skeletonHidden()
            }
            if let url = imageUrl.flatMap({ URL(string: $0) }) {
                AsyncImage(url: url) { image in
                    if logo { image.resizable().scaledToFit() } else { image.resizable().scaledToFill() }
                } placeholder: {
                    Color.clear
                }
                .padding(logo ? size * 0.18 : 0)
                .clipShape(Circle())
            }
        }
        .frame(width: size, height: size)
    }
}
