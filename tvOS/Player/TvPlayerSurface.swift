import SwiftUI
import UIKit

/// The video itself: the view the engine draws in, image subtitles included. Everything over it is SwiftUI.
struct TvPlayerSurface: UIViewRepresentable {
    let controller: PlaybackScreenController
    let pip: PlayerPictureInPicture

    func makeUIView(context: Context) -> UIView {
        controller.engine.makeVideoView(pip: pip)
    }

    func updateUIView(_ view: UIView, context: Context) {}
}

/// A button that draws only its label: it takes focus without any effect of its own.
struct TvBareButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
    }
}

enum TvPlayerFocus: Hashable {
    case surface
    case scrubber
    case skipBack
    case playPause
    case skipForward
    case tracks
    case audio(Int32)
    case subtitle(Int32)
    case retry
}
