import Shared
import SwiftUI

/// The controls over the picture: title, scrubber, skip and play buttons, and the audio and subtitles button.
struct TvPlayerControls: View {
    let title: String
    let meta: String
    let clock: PlayerClock
    let duration: TimeInterval
    let scrubPosition: TimeInterval?
    let showsTotal: Bool
    let isPlaying: Bool
    let showsSkips: Bool
    let skipBackSeconds: Int
    let skipForwardSeconds: Int
    let showsTracks: Bool
    var focus: FocusState<TvPlayerFocus?>.Binding
    let onScrubberSelect: () -> Void
    let onScrubberMove: (MoveCommandDirection) -> Void
    let onSkipBack: () -> Void
    let onTogglePlay: () -> Void
    let onSkipForward: () -> Void
    let onOpenTracks: () -> Void
    let onButtonsMove: (MoveCommandDirection) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: Space.s4) {
            VStack(alignment: .leading, spacing: Space.s1) {
                Text(title).tvType(TvType.heading).lineLimit(1)
                if !meta.isEmpty {
                    Text(meta).tvType(TvType.meta).lineLimit(1).opacity(0.7)
                }
            }
            .foregroundStyle(Brand.onMedia)
            Spacer(minLength: 0)
            Button(action: onScrubberSelect) {
                TvPlayerScrubber(clock: clock, duration: duration, scrubPosition: scrubPosition, showsTotal: showsTotal)
            }
            .buttonStyle(TvBareButtonStyle())
            .focused(focus, equals: .scrubber)
            .onMoveCommand(perform: onScrubberMove)
            buttons
        }
        .padding(.horizontal, tvSideMargin)
        .padding(.vertical, tvVerticalMargin)
        .background(alignment: .bottom) {
            LinearGradient(colors: [Brand.scrim.opacity(0), Brand.scrim], startPoint: .top, endPoint: .bottom)
                .ignoresSafeArea()
        }
        .focusSection()
    }

    private var buttons: some View {
        HStack(spacing: Space.s5) {
            Spacer(minLength: 0)
            if showsSkips {
                Button(action: onSkipBack) { Image(systemName: Self.symbol("gobackward", seconds: skipBackSeconds)) }
                    .focused(focus, equals: .skipBack)
                    .accessibilityLabel(Strings.shared.skipBackLabel(seconds: Int32(skipBackSeconds)))
            }
            Button(action: onTogglePlay) { Image(systemName: isPlaying ? "pause.fill" : "play.fill") }
                .focused(focus, equals: .playPause)
                .accessibilityLabel(isPlaying ? Strings.shared.pause : Strings.shared.play)
            if showsSkips {
                Button(action: onSkipForward) { Image(systemName: Self.symbol("goforward", seconds: skipForwardSeconds)) }
                    .focused(focus, equals: .skipForward)
                    .accessibilityLabel(Strings.shared.skipForwardLabel(seconds: Int32(skipForwardSeconds)))
            }
            if showsTracks {
                Button(action: onOpenTracks) {
                    Label(Strings.shared.audioAndSubtitles.titleCased(), systemImage: "captions.bubble")
                }
                .focused(focus, equals: .tracks)
            }
            Spacer(minLength: 0)
        }
        .buttonStyle(TvButtonStyle())
        .onMoveCommand(perform: onButtonsMove)
    }

    /// The numbered symbols exist only for these steps; anything else falls back to the plain arrow.
    static func symbol(_ base: String, seconds: Int) -> String {
        [5, 10, 15, 30, 45, 60].contains(seconds) ? "\(base).\(seconds)" : base
    }
}
