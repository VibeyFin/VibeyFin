import SwiftUI
import Shared

/// The SF Symbol in front of a row on the Settings root, as in the design mockup; nil for a row with none.
enum SettingsIcon {
    static let symbols: [SettingKey: String] = [
        .kidsprofile: "figure.and.child.holdinghands",
        .skipping: "forward.end",
        .audiosubtitles: "captions.bubble",
        .quality: "dial.high",
        .featured: "sparkles.rectangle.stack",
        .homerows: "rectangle.grid.1x2",
        .tabs: "square.split.bottomrightquarter",
        .librarysearch: "magnifyingglass",
        .itempage: "doc.text.image",
        .theme: "paintpalette",
        .notifications: "bell",
        .downloadspage: "arrow.down.circle",
        .seerr: "tray.and.arrow.down",
        .thisdevicepage: "iphone",
        .advancedpage: "gearshape.2",
        .devflag: "hammer",
    ]

    static func symbol(for key: SettingKey) -> String? { symbols[key] }
}

/// The mockup's 29 pt rounded square with the row's symbol in it.
struct SettingsIconTile: View {
    let symbol: String

    var body: some View {
        Image(systemName: symbol)
            .font(.system(size: 14, weight: .medium))
            .foregroundStyle(Brand.ink)
            .frame(width: 29, height: 29)
            .background(Brand.surface2, in: RoundedRectangle(cornerRadius: 7, style: .continuous))
            .accessibilityHidden(true)
    }
}

/// The profile card at the top of the Settings root: a round avatar with the initial, the profile's name and what the row opens.
struct SettingsProfileCard: View {
    let name: String
    let caption: String

    var body: some View {
        HStack(spacing: Space.s4) {
            Text(String(name.prefix(1)).uppercased())
                .font(.title2.weight(.semibold))
                .foregroundStyle(Brand.ink)
                .frame(width: 56, height: 56)
                .background(Brand.surface3, in: Circle())
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 2) {
                Text(name).font(.title3.weight(.semibold)).foregroundStyle(.primary)
                Text(caption.titleCased()).font(.subheadline).foregroundStyle(.secondary)
            }
        }
        .padding(.vertical, Space.s1)
        .accessibilityElement(children: .combine)
    }
}
