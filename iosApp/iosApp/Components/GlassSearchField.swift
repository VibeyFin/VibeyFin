import SwiftUI
import Shared

/// The app's one search field, on the Search tab and in Settings: the system field in a capsule of glass and, once something is
/// typed, a round glass button beside it that clears it and puts the keyboard away.
struct GlassSearchField: View {
    private static let height: CGFloat = 48

    @Binding var text: String
    let prompt: String
    var onSubmit: () -> Void = {}

    var body: some View {
        HStack(spacing: Space.s2) {
            SearchBar(text: $text, prompt: prompt, onSubmit: onSubmit)
                .frame(height: Self.height)
                .padding(.horizontal, Space.s1)
                .modifier(Glass(shape: Capsule()))
            if !text.isEmpty {
                Button(action: clear) {
                    Image(systemName: "xmark")
                        .font(.body.weight(.semibold))
                        .foregroundStyle(.primary)
                        .frame(width: Self.height, height: Self.height)
                }
                .buttonStyle(.plain)
                .modifier(Glass(shape: Circle()))
                .accessibilityLabel(Strings.shared.clearSearch)
                .transition(.opacity)
            }
        }
        .animation(.easeOut(duration: 0.15), value: text.isEmpty)
    }

    private func clear() {
        text = ""
        UIApplication.shared.sendAction(#selector(UIResponder.resignFirstResponder), to: nil, from: nil, for: nil)
    }
}

/// Liquid Glass on iOS 26 and later, the thin material before it.
private struct Glass<GlassShape: Shape>: ViewModifier {
    let shape: GlassShape

    func body(content: Content) -> some View {
        if #available(iOS 26.0, *) {
            content.glassEffect(.regular.interactive(), in: shape)
        } else {
            content.background(.ultraThinMaterial, in: shape)
        }
    }
}
