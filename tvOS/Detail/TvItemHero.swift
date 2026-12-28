import SwiftUI
import Shared

private let heroMinHeight: CGFloat = 560
private let heroTextWidth: CGFloat = 1000

struct TvItemHero: View {
    let state: ItemUiState
    let item: MediaItem
    var focus: FocusState<TvDetailFocus?>.Binding
    let onPlay: (_ startOver: Bool) -> Void
    let onPlayTrailer: (String) -> Void
    let onOptions: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: Space.s3) {
            VStack(alignment: .leading, spacing: Space.s3) {
                title
                if !facts.isEmpty {
                    Text(facts).tvType(TvType.meta).foregroundStyle(Brand.inkMuted).lineLimit(2)
                }
                if let overview = item.overview, !overview.isEmpty {
                    Text(overview).tvType(TvType.body).foregroundStyle(Brand.ink).lineLimit(3)
                }
            }
            .frame(maxWidth: heroTextWidth, alignment: .leading)
            buttons.padding(.vertical, Space.s4)
        }
        .padding(.horizontal, tvSideMargin)
        .frame(maxWidth: .infinity, minHeight: heroMinHeight, alignment: .bottomLeading)
    }

    private var facts: String {
        Strings.shared.factsLine(facts: [state.badge].compactMap { $0 } + state.facts)
    }

    @ViewBuilder
    private var title: some View {
        if let logo = item.logoUrl, let url = URL(string: logo) {
            CachedImage(url: url, fade: nil) { image in
                image.resizable().scaledToFit()
            } placeholder: {
                Color.clear
            }
            .frame(maxWidth: 560, maxHeight: 180, alignment: .leading)
            .accessibilityLabel(item.title)
        } else {
            Text(item.title).font(.brandDisplay(size: TvType.hero.size)).foregroundStyle(Brand.ink).lineLimit(2)
        }
    }

    private var buttons: some View {
        HStack(spacing: Space.s4) {
            if state.canPlay {
                Button { onPlay(false) } label: { Text(state.playLabel.titleCased()).lineLimit(1) }
                    .buttonStyle(TvButtonStyle())
                    .focused(focus, equals: .play)
            }
            if state.canPlay && state.canStartOver {
                Button { onPlay(true) } label: { Text(Strings.shared.startOver.titleCased()).lineLimit(1) }
                    .buttonStyle(TvButtonStyle())
            }
            if let local = TvTrailerKt.serverHostedOrNull(state.trailer) {
                Button { onPlayTrailer(local.itemId) } label: { Text(Strings.shared.trailer.titleCased()).lineLimit(1) }
                    .buttonStyle(TvButtonStyle())
            }
            Button(action: onOptions) { Text(Strings.shared.options.titleCased()).lineLimit(1) }
                .buttonStyle(TvButtonStyle())
                .focused(focus, equals: .options)
        }
    }
}

struct TvItemSkeleton: View {
    var body: some View {
        VStack(alignment: .leading, spacing: Space.s4) {
            block(width: 560, height: 88)
            block(width: 400, height: 30)
            block(width: heroTextWidth, height: 105)
            HStack(spacing: Space.s4) {
                block(width: 260, height: 72)
                block(width: 200, height: 72)
            }
        }
        .padding(.horizontal, tvSideMargin)
        .padding(.vertical, tvVerticalMargin)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomLeading)
        .accessibilityHidden(true)
    }

    private func block(width: CGFloat, height: CGFloat) -> some View {
        RoundedRectangle(cornerRadius: Radius.artwork, style: .continuous).fill(Brand.surface2).frame(width: width, height: height)
    }
}
