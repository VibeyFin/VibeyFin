import SwiftUI

private let focusedScale: CGFloat = 1.08

/// Grey until focused, then the white `action` fill, lifted. The primary button is no exception on Apple TV.
struct TvButtonStyle: ButtonStyle {
    var selected: Bool = false

    func makeBody(configuration: Configuration) -> some View {
        TvButtonBody(configuration: configuration, selected: selected)
    }
}

private struct TvButtonBody: View {
    let configuration: ButtonStyleConfiguration
    let selected: Bool

    @Environment(\.isFocused) private var focused: Bool
    @Environment(\.isEnabled) private var enabled: Bool

    var body: some View {
        HStack(spacing: Space.s3) {
            if selected {
                Image(systemName: "checkmark").foregroundStyle(Brand.spark)
            }
            configuration.label
        }
        .tvType(TvType.button)
        .foregroundStyle(focused ? Brand.onAction : Brand.ink)
        .padding(.horizontal, Space.s6)
        .frame(minHeight: 72)
        .background(Capsule().fill(focused ? Brand.action : Brand.surface3))
        .scaleEffect(focused ? focusedScale : 1)
        .shadow(color: Brand.scrimStrong.opacity(focused ? 1 : 0), radius: 24, y: 12)
        .opacity(enabled ? 1 : 0.4)
        .animation(.easeOut(duration: 0.15), value: focused)
    }
}

/// A full-width choice: a server, or an entry of the profile menu.
struct TvRowStyle: ButtonStyle {
    var selected: Bool = false

    func makeBody(configuration: Configuration) -> some View {
        TvRowBody(configuration: configuration, selected: selected)
    }
}

private struct TvRowBody: View {
    let configuration: ButtonStyleConfiguration
    let selected: Bool

    @Environment(\.isFocused) private var focused: Bool

    var body: some View {
        HStack(spacing: Space.s4) {
            configuration.label
            Spacer(minLength: 0)
            if selected {
                Image(systemName: "checkmark")
            }
        }
        .foregroundStyle(focused ? Brand.onAction : (selected ? Brand.onSparkSoft : Brand.ink))
        .padding(.horizontal, Space.s6)
        .padding(.vertical, Space.s4)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(RoundedRectangle(cornerRadius: Radius.card, style: .continuous).fill(focused ? Brand.action : (selected ? Brand.sparkSoft : Brand.surface2)))
        .scaleEffect(focused ? 1.04 : 1)
        .shadow(color: Brand.scrimStrong.opacity(focused ? 1 : 0), radius: 24, y: 12)
        .animation(.easeOut(duration: 0.15), value: focused)
    }
}

/// A profile or action tile: the picture lifts and gets a white outline when focused.
struct TvTileStyle: ButtonStyle {
    let size: CGFloat

    func makeBody(configuration: Configuration) -> some View {
        TvTileBody(configuration: configuration, size: size)
    }
}

private struct TvTileBody: View {
    let configuration: ButtonStyleConfiguration
    let size: CGFloat

    @Environment(\.isFocused) private var focused: Bool

    var body: some View {
        configuration.label
            .scaleEffect(focused ? focusedScale : 1)
            .shadow(color: Brand.scrimStrong.opacity(focused ? 1 : 0), radius: 24, y: 12)
            .animation(.easeOut(duration: 0.15), value: focused)
    }
}
