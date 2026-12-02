import SwiftUI
import Shared

/// A choice whose options are themes (`ChoiceItem.themePreviews`): each one a card in its own colours, the profile's one ticked.
struct ThemePickerGrid: View {
    let item: ChoiceItem
    let onChoose: (Int32) -> Void

    private let columns: [GridItem] = [GridItem(.flexible(), spacing: Space.s3), GridItem(.flexible(), spacing: Space.s3)]

    var body: some View {
        VStack(alignment: .leading, spacing: Space.s3) {
            if let help = item.help {
                Text(help).font(.footnote).foregroundStyle(.secondary)
            }
            LazyVGrid(columns: columns, spacing: Space.s3) {
                ForEach(item.options, id: \.value) { option in
                    ThemeCard(option: option, selected: option.value == item.value) { onChoose(option.value) }
                }
            }
        }
    }
}

private struct ThemeCard: View {
    let option: SettingOption
    let selected: Bool
    let onTap: () -> Void

    var body: some View {
        Button(action: onTap) {
            VStack(alignment: .leading, spacing: Space.s2) {
                ThemePreview(palette: BrandPalette.byId(option.code))
                HStack {
                    Text(option.label).font(.subheadline).foregroundStyle(.primary)
                    Spacer(minLength: Space.s1)
                    if selected {
                        Image(systemName: "checkmark.circle.fill")
                            .symbolRenderingMode(.palette)
                            .foregroundStyle(Brand.onSpark, Brand.spark)
                            .accessibilityHidden(true)
                    }
                }
                .frame(minHeight: 22)
                .padding(.horizontal, 2)
            }
            .padding(Space.s2)
            .background(RoundedRectangle(cornerRadius: Radius.card, style: .continuous).fill(Brand.surface1))
            .overlay {
                if selected {
                    RoundedRectangle(cornerRadius: Radius.card, style: .continuous).strokeBorder(Brand.spark, lineWidth: 2)
                }
            }
            .contentShape(RoundedRectangle(cornerRadius: Radius.card, style: .continuous))
        }
        .buttonStyle(.plain)
        .accessibilityLabel(option.label)
        .accessibilityAddTraits(selected ? .isSelected : [])
    }
}

/// A Home row in miniature: a title, three posters (one with progress) and a switch that is on, in the theme's own colours.
private struct ThemePreview: View {
    let palette: BrandPalette

    // A miniature, drawn at the same sizes as on Android (ThemePicker.kt).
    private static let height: CGFloat = 100
    private static let corner: CGFloat = 12
    private static let titleBar = CGSize(width: 52, height: 6)
    private static let lineBar = CGSize(width: 40, height: 5)
    private static let poster = CGSize(width: 30, height: 44)
    private static let posterCorner: CGFloat = 4
    private static let progressHeight: CGFloat = 3
    private static let progressShare: CGFloat = 0.62
    private static let toggle = CGSize(width: 28, height: 16)
    private static let toggleInset: CGFloat = 2
    private static let toggleThumb: CGFloat = 12

    var body: some View {
        VStack(alignment: .leading, spacing: Space.s2) {
            Capsule().fill(palette.ink).frame(width: Self.titleBar.width, height: Self.titleBar.height)
            HStack(spacing: Space.s1) {
                poster(progress: true)
                poster(progress: false)
                poster(progress: false)
            }
            HStack {
                Capsule().fill(palette.inkMuted).frame(width: Self.lineBar.width, height: Self.lineBar.height)
                Spacer()
                Capsule()
                    .fill(palette.spark)
                    .frame(width: Self.toggle.width, height: Self.toggle.height)
                    .overlay(alignment: .trailing) {
                        Circle().fill(palette.onSpark).frame(width: Self.toggleThumb, height: Self.toggleThumb).padding(Self.toggleInset)
                    }
            }
        }
        .padding(Space.s2)
        .frame(maxWidth: .infinity, minHeight: Self.height, alignment: .topLeading)
        .background(RoundedRectangle(cornerRadius: Self.corner, style: .continuous).fill(palette.bg))
        .accessibilityHidden(true)
    }

    private func poster(progress: Bool) -> some View {
        RoundedRectangle(cornerRadius: Self.posterCorner, style: .continuous)
            .fill(palette.surface2)
            .frame(width: Self.poster.width, height: Self.poster.height)
            .overlay(alignment: .bottomLeading) {
                if progress {
                    Rectangle().fill(palette.spark).frame(width: Self.poster.width * Self.progressShare, height: Self.progressHeight)
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: Self.posterCorner, style: .continuous))
    }
}
