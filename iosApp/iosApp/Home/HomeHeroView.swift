import SwiftUI
import Shared

/// The one featured item, above Continue watching, as a rounded card inside the page's margins: its backdrop under a scrim, the Logo
/// as the title, a line saying what it is and its genres, then Play beside My List. Tapping the picture opens the
/// item's page. Play plays: a movie, or the episode a show is up to.
struct HomeHeroView: View {
    let item: MediaItem
    let onPlay: () -> Void
    let onOpen: (String) -> Void
    let onMyList: () -> Void
    /// What VoiceOver reads for the card; a carousel page says which of how many it is.
    var label: String?
    /// Called when the poster menu comes up, so a carousel stops moving: it would slide away under the menu as it closes.
    var onLongPressed: () -> Void = {}

    @Environment(\.horizontalSizeClass) private var sizeClass
    @Environment(\.heroHeight) private var heroHeight
    private var wide: Bool { sizeClass == .regular }
    private var aspectRatio: CGFloat { CGFloat(HomeHeroKt.heroAspectRatio(wide: wide, height: heroHeight)) }

    var body: some View {
        // A banner rather than a full poster, so Continue watching stays close to the top: 4:3 on a phone, wider on an iPad.
        Artwork(url: item.backdropUrl, title: item.title, aspectRatio: aspectRatio, blurHash: item.backdropBlurHash)
            .overlay {
                LinearGradient(
                    stops: [.init(color: .clear, location: 0), .init(color: .clear, location: 0.4), .init(color: Brand.scrim, location: 0.75), .init(color: Brand.scrimStrong, location: 1)],
                    startPoint: .top,
                    endPoint: .bottom
                )
                .allowsHitTesting(false)
            }
            .overlay(alignment: wide ? .bottomLeading : .bottom) { details }
            .clipShape(RoundedRectangle(cornerRadius: Radius.artwork, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: Radius.artwork, style: .continuous).stroke(Brand.surface2, lineWidth: 1))
            .contentShape(Rectangle())
            .onTapGesture { onOpen(item.id) }
            .heroMenu(item, onShown: onLongPressed)
            .accessibilityElement(children: .contain)
            .accessibilityLabel(label ?? Strings.shared.featured(title: item.title))
    }

    private var details: some View {
        VStack(alignment: wide ? .leading : .center, spacing: Space.s2) {
            if let logo = item.logoUrl, let url = URL(string: logo) {
                CachedImage(url: url) { image in
                    image.resizable().scaledToFit()
                } placeholder: {
                    Color.clear
                }
                .frame(maxWidth: wide ? 240 : 200, maxHeight: wide ? 72 : 52, alignment: wide ? .leading : .center)
            }
            let facts = item.heroFacts
            if !facts.isEmpty {
                // "Show · Offbeat · Heartfelt · Comedy": what it is, then its genres.
                Text(Strings.shared.factsLine(facts: facts))
                    .font(.subheadline.weight(.medium))
                    .foregroundStyle(Brand.onMedia)
                    .lineLimit(1)
            }
            HStack(spacing: Space.s2) {
                Button(action: onPlay) {
                    Label(Strings.shared.play.titleCased(), systemImage: "play.fill")
                        .font(.body.weight(.semibold))
                        .foregroundStyle(Brand.onAction)
                        .frame(maxWidth: .infinity, minHeight: 40)
                        .background(Capsule().fill(Brand.action))
                }
                .buttonStyle(PressableButtonStyle())
                Button(action: onMyList) {
                    Label(Strings.shared.myList.titleCased(), systemImage: item.isFavorite ? "heart.fill" : "heart")
                        .font(.body.weight(.medium))
                        .foregroundStyle(Brand.onMedia)
                        .frame(maxWidth: .infinity, minHeight: 40)
                        .background(Capsule().fill(Brand.overlayWeak))
                }
                .buttonStyle(PressableButtonStyle())
                .accessibilityLabel(Strings.shared.myListAction(onList: item.isFavorite))
            }
            .frame(maxWidth: wide ? 360 : .infinity)
        }
        .padding(Space.s3)
    }
}

/// The hero's place while it is being picked: the real card drawn with placeholder data, so it has the same height. With `dots`, the
/// page dots' row under it is kept empty.
struct HomeHeroSkeleton: View {
    var dots = false

    var body: some View {
        VStack(spacing: 0) {
            HomeHeroView(item: Placeholders.shared.item, onPlay: {}, onOpen: { _ in }, onMyList: {})
                .skeleton()
            if dots { Color.clear.frame(height: HomeHeroCarousel.dotsHeight) }
        }
    }
}

private struct HeroHeightKey: EnvironmentKey {
    static let defaultValue: Int32 = ProfileSettings.Companion.shared.HERO_STANDARD
}

extension EnvironmentValues {
    /// How tall the hero is, from the profile; the cards and their grey stand-in take their shape from it.
    var heroHeight: Int32 {
        get { self[HeroHeightKey.self] }
        set { self[HeroHeightKey.self] = newValue }
    }
}
