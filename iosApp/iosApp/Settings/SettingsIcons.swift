import SwiftUI
import Shared

/// The SF Symbol in front of a row that opens a page (and the root's switches), the same rows Android gives a Material Symbol; nil for none.
enum SettingsIcon {
    static let symbols: [SettingKey: String] = [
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
        .autoplaypage: "play.circle",
        .bufferingpage: "hourglass",
        .gesturesscreenpage: "hand.draw",
        .picturecontrolspage: "aspectratio",
        .pinpage: "lock",
        .seekingpage: "arrow.left.and.right",
        .speedresumepage: "gauge.with.dots.needle.67percent",
        .subtitlestylepage: "textformat",
        .audiolanguage: "speaker.wave.2",
        .subtitlelanguage: "captions.bubble",
        .choosegenres: "theatermasks",
        .offeredspeeds: "list.bullet",
        .quickconnect: "key",
    ]

    static func symbol(for key: SettingKey) -> String? { symbols[key] }
}

/// The mockup's 29 pt rounded square with the row's symbol in it, a step lighter than the row.
struct SettingsIconTile: View {
    let symbol: String

    var body: some View {
        Image(systemName: symbol)
            .font(.system(size: 14, weight: .medium))
            .foregroundStyle(Brand.ink)
            .frame(width: 29, height: 29)
            .background(Brand.surface3, in: RoundedRectangle(cornerRadius: 7, style: .continuous))
            .accessibilityHidden(true)
    }
}

/// The profile's picture: its initial on the profile's own colour, a rounded square like its tile in "Who's watching?".
struct ProfileAvatar: View {
    let name: String
    let size: CGFloat

    var body: some View {
        Text(String(name.prefix(1)).uppercased())
            .font(.title.weight(.heavy))
            .foregroundStyle(.primary)
            .frame(width: size, height: size)
            .background(Brand.avatars[Int(AvatarTint.shared.of(name: name))], in: RoundedRectangle(cornerRadius: Radius.card, style: .continuous))
            .accessibilityHidden(true)
    }
}

/// The card at the top of the Settings root: the profile's picture, its name and what the row opens.
struct SettingsProfileCard: View {
    let name: String
    let caption: String

    var body: some View {
        HStack(spacing: Space.s4) {
            ProfileAvatar(name: name, size: 56)
            VStack(alignment: .leading, spacing: 2) {
                Text(name).font(.title3.weight(.semibold)).foregroundStyle(.primary)
                Text(caption.titleCased()).font(.subheadline).foregroundStyle(.secondary)
            }
        }
        .padding(.vertical, Space.s1)
        .accessibilityElement(children: .combine)
    }
}
