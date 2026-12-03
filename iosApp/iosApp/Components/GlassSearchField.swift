import SwiftUI

/// The Search tab's search bar, the same component with its clear button, in a capsule of the system's glass: Liquid Glass on iOS 26
/// and later, the thin material before it, so what scrolls under it shows through blurred. It keeps what is typed itself and reports
/// each change, so a slow round trip through the shared state never resets the field under the cursor.
struct GlassSearchField: View {
    let query: String
    let prompt: String
    let onChange: (String) -> Void
    @State private var text = ""

    var body: some View {
        SearchBar(text: $text, prompt: prompt, onSubmit: {}, glass: true)
            .padding(.horizontal, Space.s1)
            .frame(minHeight: 48)
            .modifier(GlassCapsule())
            .onAppear { text = query }
            .onChange(of: text) { _, typed in onChange(typed) }
    }
}

private struct GlassCapsule: ViewModifier {
    func body(content: Content) -> some View {
        if #available(iOS 26.0, *) {
            content.glassEffect(.regular.interactive(), in: .capsule)
        } else {
            content.background(.ultraThinMaterial, in: Capsule())
        }
    }
}
