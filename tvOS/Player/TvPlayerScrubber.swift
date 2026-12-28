import Shared
import SwiftUI

private let trackHeight: CGFloat = 8
private let focusedTrackHeight: CGFloat = 16
private let thumbSize: CGFloat = 40

/// The progress line with the elapsed and remaining time. It is the one part of the controls that observes the clock.
struct TvPlayerScrubber: View {
    @ObservedObject var clock: PlayerClock
    let duration: TimeInterval
    let scrubPosition: TimeInterval?
    let showsTotal: Bool

    @Environment(\.isFocused) private var focused: Bool

    private var shownPosition: TimeInterval { scrubPosition ?? clock.position }

    private var fraction: CGFloat {
        guard duration > 0 else { return 0 }
        return CGFloat(min(max(shownPosition / duration, 0), 1))
    }

    private var bufferedFraction: CGFloat {
        guard duration > 0 else { return 0 }
        return CGFloat(min(max(clock.bufferedPosition / duration, 0), 1))
    }

    var body: some View {
        VStack(spacing: Space.s3) {
            GeometryReader { proxy in
                ZStack(alignment: .leading) {
                    Capsule().fill(Brand.progressTrack)
                    Capsule().fill(Brand.onMedia.opacity(0.3)).frame(width: proxy.size.width * bufferedFraction)
                    Capsule().fill(Brand.spark).frame(width: proxy.size.width * fraction)
                    if focused {
                        Circle()
                            .fill(Brand.action)
                            .frame(width: thumbSize, height: thumbSize)
                            .shadow(color: Brand.scrimStrong, radius: 8)
                            .offset(x: proxy.size.width * fraction - thumbSize / 2)
                    }
                }
                .frame(height: focused ? focusedTrackHeight : trackHeight)
                .frame(maxHeight: .infinity)
            }
            .frame(height: thumbSize)
            HStack {
                Text(Strings.shared.clock(milliseconds: PlayerTime.milliseconds(shownPosition)))
                Spacer()
                if duration > 0 {
                    Text(Strings.shared.scrubberEndTime(
                        positionMs: PlayerTime.milliseconds(shownPosition),
                        durationMs: PlayerTime.milliseconds(duration),
                        showTotal: showsTotal
                    ))
                }
            }
            .tvType(TvType.meta)
            .monospacedDigit()
            .foregroundStyle(Brand.onMedia)
        }
        .animation(.easeOut(duration: 0.15), value: focused)
        .accessibilityElement(children: .ignore)
        .accessibilityValue(Strings.shared.positionDescription(
            positionMs: PlayerTime.milliseconds(shownPosition),
            durationMs: PlayerTime.milliseconds(duration)
        ))
    }
}
