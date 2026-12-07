import SwiftUI
import Shared

/// The item page while it loads, laid out like `ItemView`: the picture is a plain block (2:3 pinned at the top of a phone, the whole
/// screen on a regular width) and the hero's details are the real `HeroDetailsView` drawn with placeholder data. Under them, a library
/// title's `page` puts the cast and one row of posters where the profile's sections have them; without one, a row of posters.
struct ItemSkeleton<Details: View>: View {
    let wide: Bool
    /// The page's side margin, as `ItemView` sets it.
    let margin: CGFloat
    /// The placeholder page (`placeholderItemPage`), for a library title; nil for a page with no sections of its own.
    var page: ItemUiState?
    /// The hero's details, centred or not, drawn from placeholder data.
    @ViewBuilder let details: (Bool) -> Details

    var body: some View {
        GeometryReader { proxy in
            ZStack(alignment: .top) {
                picture(width: proxy.size.width, height: proxy.size.height)
                ScrollView {
                    VStack(alignment: .leading, spacing: 0) {
                        if wide {
                            Color.clear.frame(height: proxy.size.height * 0.3)
                            details(false).skeleton()
                                .frame(maxWidth: min(proxy.size.width * 0.46, 520), alignment: .leading)
                                .padding(.horizontal, margin)
                        } else {
                            details(true).skeleton()
                                .padding(.horizontal, Space.s4)
                                .padding(.bottom, Space.s4)
                                .frame(maxWidth: .infinity, minHeight: phoneHeroHeight(width: proxy.size.width), alignment: .bottom)
                        }
                        VStack(alignment: .leading, spacing: Space.s5) {
                            if let page {
                                ForEach(page.sections, id: \.self) { section in
                                    sectionSkeleton(section, page: page)
                                }
                            } else {
                                posterRow(extras: false)
                            }
                        }
                        .padding(.vertical, Space.s5)
                    }
                }
                .scrollDisabled(true)
            }
            .frame(height: wide ? proxy.size.height : min(phoneHeroHeight(width: proxy.size.width), proxy.size.height))
        }
        .environment(\.screenMarginOverride, wide ? Space.s6 : nil)
        .ignoresSafeArea(edges: wide ? .all : .top)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(Strings.shared.loadingPage)
    }

    /// A section of the placeholder page as the real page draws it: the cast, or the poster row that loads first.
    @ViewBuilder
    private func sectionSkeleton(_ section: ItemSection, page: ItemUiState) -> some View {
        switch section {
        case .cast:
            if let cast = page.item?.cast, !cast.isEmpty {
                CastSectionView(cast: cast.map(CastPerson.init), tile: wide ? 112 : 88, margin: margin)
                    .padding(.horizontal, margin)
                    .skeleton()
            }
        case .extras:
            if page.extras != nil { posterRow(extras: true) }
        case .collections:
            if page.collections != nil { posterRow(extras: false) }
        case .morelikethis:
            if page.similar != nil { posterRow(extras: false) }
        default:
            EmptyView()
        }
    }

    /// A row of posters under its title; special features are wide clips, as `ItemView` draws them.
    private func posterRow(extras: Bool) -> some View {
        VStack(alignment: .leading, spacing: Space.s3) {
            Text(Placeholders.shared.mediaRow(count: 0).title)
                .sectionTitle()
                .lineLimit(1)
                .padding(.horizontal, margin)
                .skeleton()
            SkeletonRow(tileWidth: extras ? (wide ? 260 : 200) : (wide ? 168 : 112)) {
                ArtworkTile(item: extras ? Placeholders.shared.extraTile : Placeholders.shared.posterTile, captionLines: 2)
            }
        }
    }

    private func phoneHeroHeight(width: CGFloat) -> CGFloat {
        width / CGFloat(MediaAspect.shared.POSTER)
    }

    /// The backdrop's stand-in, fading into the page's colour where the text starts.
    private func picture(width: CGFloat, height: CGFloat) -> some View {
        ZStack {
            Brand.surface2.skeletonShimmer()
            LinearGradient(
                stops: wide
                    ? [.init(color: .clear, location: 0.6), .init(color: Brand.bg, location: 1)]
                    : [.init(color: .clear, location: 0.4), .init(color: Brand.bg, location: 1)],
                startPoint: .top,
                endPoint: .bottom
            )
        }
        .frame(width: width, height: wide ? height : phoneHeroHeight(width: width))
    }
}

/// A library title's hero details: the real `HeroDetailsView` with `Placeholders.item`.
struct ItemHeroPlaceholder: View {
    var page: ItemUiState = ItemPlaceholderKt.placeholderItemPage(loading: nil)
    let centered: Bool

    var body: some View {
        HeroDetailsView(
            item: Placeholders.shared.item,
            state: page,
            centered: centered,
            onPlay: { _ in },
            onOpenSeries: { _ in },
            onToggleFavorite: {},
            onPlayTrailer: { _ in },
            onTogglePlayed: {},
            onToggleSeasonPlayed: {},
            downloads: DownloadActions()
        )
    }
}
