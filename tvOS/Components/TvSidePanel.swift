import SwiftUI

private let panelWidth: CGFloat = 640

/// A panel on the right edge over the page. Menu closes it.
struct TvSidePanel<Content: View>: View {
    let title: String
    let onDismiss: () -> Void
    @ViewBuilder let content: () -> Content

    var body: some View {
        HStack(spacing: 0) {
            Spacer(minLength: 0)
            VStack(alignment: .leading, spacing: Space.s4) {
                Text(title).tvType(TvType.title).lineLimit(1)
                content()
                Spacer(minLength: 0)
            }
            .padding(Space.s6)
            .frame(width: panelWidth)
            .frame(maxHeight: .infinity)
            .background(Brand.surface1.ignoresSafeArea())
            .focusSection()
        }
        .onExitCommand(perform: onDismiss)
    }
}
