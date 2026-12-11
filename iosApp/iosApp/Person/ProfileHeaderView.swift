import SwiftUI
import Shared

/// The top of a person's page, and of a studio's: the round picture, the name, the facts and the text about them. Centred on a
/// phone, beside the picture at a regular width.
struct ProfileHeaderView: View {
    let name: String
    let imageUrl: String?
    let facts: [String]
    let about: String?
    /// Said in place of `about` when there is none; nil leaves the space out.
    let aboutMissing: String?
    /// A studio's logo, drawn whole inside the circle.
    var logo = false
    /// A button under the text, such as the way from a Seerr person to the library's.
    var action: ProfileHeaderAction?
    let wide: Bool

    @State private var expanded = false

    private let portraitSize: CGFloat = 160
    /// The header stops here, so the text stays readable on a wide iPad.
    private let contentMaxWidth: CGFloat = 720

    var body: some View {
        if wide {
            HStack(alignment: .top, spacing: Space.s5) {
                portrait
                details(alignment: .leading).padding(.top, Space.s2)
            }
            .frame(maxWidth: contentMaxWidth, alignment: .leading)
            .frame(maxWidth: .infinity, alignment: .leading)
        } else {
            VStack(spacing: Space.s2) {
                portrait
                details(alignment: .center).padding(.top, Space.s2)
            }
            .frame(maxWidth: .infinity)
        }
    }

    private var portrait: some View {
        PortraitView(name: name, imageUrl: imageUrl, size: portraitSize, initialsFont: .brandDisplay, logo: logo)
            .accessibilityLabel(name)
    }

    private func details(alignment: HorizontalAlignment) -> some View {
        let textAlignment: TextAlignment = alignment == .center ? .center : .leading

        return VStack(alignment: alignment, spacing: Space.s2) {
            Text(name)
                .font(.brandDisplay)
                .tracking(-0.4)
                .multilineTextAlignment(textAlignment)
                .lineLimit(3)
                .accessibilityAddTraits(.isHeader)
            if !facts.isEmpty {
                Text(Strings.shared.factsLine(facts: facts))
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(.secondary)
                    .multilineTextAlignment(textAlignment)
            }
            if let text = about ?? aboutMissing {
                Text(text)
                    .font(.subheadline)
                    .foregroundStyle(about == nil ? .secondary : .primary)
                    .multilineTextAlignment(textAlignment)
                    .lineLimit(expanded ? nil : 4)
                    .padding(.top, Space.s2)
            }
            if let about, about.count > 180 {
                Button((expanded ? Strings.shared.less : Strings.shared.more).titleCased()) { expanded.toggle() }
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            }
            if let action {
                Button(action.title.titleCased(), action: action.perform)
                    .buttonStyle(.bordered)
                    .padding(.top, Space.s2)
            }
        }
    }
}

/// What a profile header's button says and does.
struct ProfileHeaderAction {
    let title: String
    let perform: () -> Void
}
