import SwiftUI

/// A profile's page, a person's or a studio's: its header and sections in one scrolling column under a see-through bar.
struct ProfilePageLayout<Content: View>: View {
    let title: String
    @ViewBuilder let content: () -> Content

    var body: some View {
        ZStack {
            Brand.bg.ignoresSafeArea()
            ScrollView {
                VStack(alignment: .leading, spacing: Space.s4) {
                    content()
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.vertical, Space.s5)
            }
        }
        .backMenuTitle(title)
        .toolbarBackground(.hidden, for: .navigationBar)
        .toolbarColorScheme(.dark, for: .navigationBar)
        .toolbarRole(.editor)
    }
}
