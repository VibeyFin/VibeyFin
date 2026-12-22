import Shared
import SwiftUI

/// Audio and subtitles on the right edge. It opens on the chosen audio track; Back closes it.
struct TvPlayerTrackPanel: View {
    let audio: [TrackOption]
    let subtitles: [TrackOption]
    var focus: FocusState<TvPlayerFocus?>.Binding
    let onSelectAudio: (Int32) -> Void
    let onSelectSubtitle: (Int32) -> Void
    let onDismiss: () -> Void

    var body: some View {
        TvSidePanel(title: Strings.shared.audioAndSubtitles.titleCased(), onDismiss: onDismiss) {
            ScrollView {
                VStack(alignment: .leading, spacing: Space.s3) {
                    if !audio.isEmpty {
                        section(Strings.shared.audio.titleCased())
                        ForEach(audio, id: \.index) { track in
                            row(track, focused: .audio(track.index)) { onSelectAudio(track.index) }
                        }
                    }
                    if !subtitles.isEmpty {
                        section(Strings.shared.subtitles.titleCased())
                        ForEach(subtitles, id: \.index) { track in
                            row(track, focused: .subtitle(track.index)) { onSelectSubtitle(track.index) }
                        }
                    }
                }
                .padding(.vertical, Space.s4)
            }
            .scrollClipDisabled()
        }
    }

    private func section(_ title: String) -> some View {
        Text(title)
            .tvType(TvType.meta)
            .foregroundStyle(Brand.inkMuted)
            .padding(.top, Space.s3)
    }

    private func row(_ track: TrackOption, focused: TvPlayerFocus, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(track.label).tvType(TvType.body).lineLimit(1)
        }
        .buttonStyle(TvRowStyle(selected: track.selected))
        .focused(focus, equals: focused)
    }

    /// The row the panel opens on: the chosen audio track, else the chosen subtitle, else the first row.
    static func firstFocus(audio: [TrackOption], subtitles: [TrackOption]) -> TvPlayerFocus? {
        if let track = audio.first(where: { $0.selected }) ?? audio.first { return .audio(track.index) }
        if let track = subtitles.first(where: { $0.selected }) ?? subtitles.first { return .subtitle(track.index) }
        return nil
    }
}
