import SwiftUI
import Shared

private let episodeTitleLines = 2
private let castTileWidth: CGFloat = 200
private let castPicture: CGFloat = 150
private let placeholderEpisodes = 4
private let castFocusOutline: CGFloat = 4
private let castFocusScale: CGFloat = 1.08

/// One section of the page in the profile's order; each draws only when it has something.
struct TvItemSection: View {
    let section: ItemSection
    let state: ItemUiState
    let item: MediaItem
    let model: TvItemObservable
    let onPlay: (_ itemId: String, _ startOver: Bool) -> Void
    let onOpen: (MediaItem) -> Void

    var body: some View {
        switch section {
        case .episodes:
            if item.kind == ItemKind.series {
                TvSeasonsAndEpisodes(state: state, model: model, onPlay: onPlay)
            }
        case .cast:
            if !item.cast.isEmpty {
                TvCastRow(cast: item.cast)
            }
        case .extras:
            mediaRow(state.extras, style: .wide, onRetry: model.retryExtras)
        case .collections:
            mediaRow(state.collections, style: .poster, onRetry: model.retryCollections)
        case .morelikethis:
            mediaRow(state.similar, style: .poster, onRetry: model.retrySimilar)
        default:
            EmptyView()
        }
    }

    @ViewBuilder
    private func mediaRow(_ row: MediaRow?, style: TvCardStyle, onRetry: @escaping () -> Void) -> some View {
        if let row, let message = row.message, row.items.isEmpty {
            TvRowFailure(title: row.title, message: message, onRetry: onRetry)
        } else if let row, !row.items.isEmpty {
            TvMediaRow(title: row.title, items: row.items, style: style, onOpen: onOpen, onFocused: { _ in })
        }
    }
}

struct TvRowFailure: View {
    let title: String
    let message: String
    let onRetry: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: Space.s3) {
            Text(title).tvType(TvType.heading).foregroundStyle(Brand.ink).lineLimit(1)
            Text(message).tvType(TvType.body).foregroundStyle(Brand.inkMuted)
            Button(action: onRetry) { Text(Strings.shared.tryAgain.titleCased()) }
                .buttonStyle(TvButtonStyle())
        }
        .padding(.horizontal, tvSideMargin)
        .padding(.vertical, Space.s4)
    }
}

private struct TvSeasonsAndEpisodes: View {
    let state: ItemUiState
    let model: TvItemObservable
    let onPlay: (_ itemId: String, _ startOver: Bool) -> Void

    @Namespace private var chipScope

    var body: some View {
        if let message = state.seasons.message {
            TvRowFailure(title: Strings.shared.itemSectionEpisodes, message: message, onRetry: model.retrySeasons)
        } else if !state.seasons.seasons.isEmpty {
            VStack(alignment: .leading, spacing: Space.s3) {
                if state.seasons.seasons.count > 1 {
                    chips
                }
                Text(Strings.shared.itemSectionEpisodes).tvType(TvType.heading).foregroundStyle(Brand.ink).lineLimit(1).padding(.leading, tvSideMargin)
                episodes
            }
        }
    }

    private var chips: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            LazyHStack(spacing: Space.s3) {
                ForEach(state.seasons.seasons, id: \.id) { season in
                    TvSeasonChip(label: season.seasonLabel, selected: season.id == state.seasons.selectedId, onFocused: { model.selectSeason(season.id) })
                        .prefersDefaultFocus(season.id == state.seasons.selectedId, in: chipScope)
                }
            }
            .padding(.horizontal, tvSideMargin)
            .padding(.vertical, Space.s4)
        }
        .scrollClipDisabled()
        .focusSection()
        .focusScope(chipScope)
    }

    @ViewBuilder
    private var episodes: some View {
        let list = state.seasons.episodes

        if let message = list.message, list.items.isEmpty {
            TvRowFailure(title: Strings.shared.itemSectionEpisodes, message: message, onRetry: model.retryEpisodes)
        } else if list.items.isEmpty && !list.loading {
            Text(Strings.shared.noEpisodes).tvType(TvType.body).foregroundStyle(Brand.inkMuted).padding(.horizontal, tvSideMargin)
        } else if list.items.isEmpty {
            placeholders
        } else {
            ScrollView(.horizontal, showsIndicators: false) {
                LazyHStack(alignment: .top, spacing: Space.s6) {
                    ForEach(list.items, id: \.id) { episode in
                        TvEpisodeCard(episode: episode, onSelect: { onPlay(episode.id, false) })
                    }
                }
                .padding(.horizontal, tvSideMargin)
                .padding(.vertical, Space.s6)
            }
            .scrollClipDisabled()
        }
    }

    private var placeholders: some View {
        HStack(spacing: Space.s6) {
            ForEach(0..<placeholderEpisodes, id: \.self) { _ in
                RoundedRectangle(cornerRadius: Radius.artwork, style: .continuous)
                    .fill(Brand.surface2)
                    .frame(width: TvCardStyle.wide.width, height: TvCardStyle.wide.width / TvCardStyle.wide.aspectRatio)
            }
        }
        .padding(.horizontal, tvSideMargin)
        .padding(.vertical, Space.s6)
        .accessibilityHidden(true)
    }
}

private struct TvSeasonChip: View {
    let label: String
    let selected: Bool
    let onFocused: () -> Void

    @FocusState private var focused: Bool

    var body: some View {
        Button { if !selected { onFocused() } } label: { Text(label).lineLimit(1) }
            .buttonStyle(TvButtonStyle(selected: selected))
            .focused($focused)
            .onChange(of: focused) { _, isFocused in
                if isFocused && !selected { onFocused() }
            }
    }
}

private struct TvEpisodeCard: View {
    let episode: MediaItem
    let onSelect: () -> Void

    private let style: TvCardStyle = .wide

    var body: some View {
        VStack(alignment: .leading, spacing: Space.s3) {
            Button(action: onSelect) {
                Artwork(url: picture.url, title: episode.title, aspectRatio: style.aspectRatio, blurHash: picture.blurHash)
                    .overlay(alignment: .bottom) { progressBar }
                    .overlay(alignment: .topTrailing) { watchedMark }
            }
            .buttonStyle(.card)
            VStack(alignment: .leading, spacing: Space.s1) {
                if let tag = Strings.shared.episodeTag(season: episode.seasonNumber, episode: episode.episodeNumber) {
                    Text(tag).tvType(TvType.meta).foregroundStyle(Brand.inkMuted).lineLimit(1)
                }
                Text(episode.title).tvType(TvType.meta).foregroundStyle(Brand.ink).lineLimit(episodeTitleLines, reservesSpace: true)
            }
        }
        .frame(width: style.width)
    }

    private var picture: CardPicture { episode.cardPicture(artwork: style.artwork) }

    @ViewBuilder
    private var watchedMark: some View {
        if episode.played {
            Image(systemName: "checkmark.circle.fill").foregroundStyle(Brand.ink).padding(Space.s3).accessibilityLabel(Strings.shared.watched)
        }
    }

    @ViewBuilder
    private var progressBar: some View {
        if let progress = episode.progress?.floatValue {
            GeometryReader { proxy in
                ZStack(alignment: .leading) {
                    Rectangle().fill(Brand.scrim)
                    Rectangle().fill(Brand.spark).frame(width: proxy.size.width * CGFloat(min(max(progress, 0), 1)))
                }
            }
            .frame(height: 6)
        }
    }
}

private struct TvCastRow: View {
    let cast: [CastMember]

    private var uniqueCast: [CastMember] {
        var seen = Set<String>()
        return cast.filter { seen.insert($0.id).inserted }
    }

    var body: some View {
        VStack(alignment: .leading, spacing: Space.s3) {
            Text(Strings.shared.cast).tvType(TvType.heading).foregroundStyle(Brand.ink).lineLimit(1).padding(.leading, tvSideMargin)
            ScrollView(.horizontal, showsIndicators: false) {
                LazyHStack(alignment: .top, spacing: Space.s6) {
                    ForEach(uniqueCast, id: \.id) { member in
                        TvCastTile(member: member)
                    }
                }
                .padding(.horizontal, tvSideMargin)
                .padding(.vertical, Space.s5)
            }
            .scrollClipDisabled()
        }
    }
}

private struct TvCastTile: View {
    let member: CastMember

    @FocusState private var focused: Bool

    var body: some View {
        VStack(spacing: Space.s2) {
            Group {
                if let urlString = member.imageUrl, let url = URL(string: urlString) {
                    CachedImage(url: url, fade: nil) { image in
                        image.resizable().scaledToFill()
                    } placeholder: {
                        Brand.surface2
                    }
                } else {
                    castInitial
                }
            }
            .frame(width: castPicture, height: castPicture)
            .clipShape(Circle())
            Text(member.name).tvType(TvType.meta).foregroundStyle(Brand.ink).multilineTextAlignment(.center).lineLimit(2, reservesSpace: true)
            if let role = member.role {
                Text(role).tvType(TvType.meta).foregroundStyle(Brand.inkMuted).lineLimit(1)
            }
        }
        .frame(width: castTileWidth)
        .padding(Space.s3)
        .overlay(RoundedRectangle(cornerRadius: Radius.card, style: .continuous).stroke(Brand.ink, lineWidth: focused ? castFocusOutline : 0))
        .scaleEffect(focused ? castFocusScale : 1)
        .animation(.easeOut(duration: 0.15), value: focused)
        .focusable()
        .focused($focused)
    }

    private var castInitial: some View {
        ZStack {
            Brand.surface2
            Text(String(member.name.prefix(1)).uppercased()).tvType(TvType.title).foregroundStyle(Brand.inkMuted)
        }
    }
}
