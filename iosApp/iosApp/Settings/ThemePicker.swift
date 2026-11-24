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

    var body: some View {
        VStack(alignment: .leading, spacing: 7) {
            Capsule().fill(palette.ink).frame(width: 52, height: 6)
            HStack(spacing: 5) {
                poster(progress: true)
                poster(progress: false)
                poster(progress: false)
            }
            HStack {
                Capsule().fill(palette.inkMuted).frame(width: 40, height: 5)
                Spacer()
                Capsule()
                    .fill(palette.spark)
                    .frame(width: 26, height: 15)
                    .overlay(alignment: .trailing) { Circle().fill(palette.onSpark).frame(width: 11, height: 11).padding(2) }
            }
        }
        .padding(10)
        .frame(maxWidth: .infinity, minHeight: 104, alignment: .topLeading)
        .background(RoundedRectangle(cornerRadius: 10, style: .continuous).fill(palette.bg))
        .accessibilityHidden(true)
    }

    private func poster(progress: Bool) -> some View {
        RoundedRectangle(cornerRadius: 4, style: .continuous)
            .fill(palette.surface2)
            .frame(width: 30, height: 44)
            .overlay(alignment: .bottomLeading) {
                if progress {
                    Rectangle().fill(palette.spark).frame(width: 30 * 0.62, height: 3)
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: 4, style: .continuous))
    }
}
