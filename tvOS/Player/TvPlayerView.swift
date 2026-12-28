import Shared
import SwiftUI

/// Plays one item full screen with one custom player for every file: controls over the video, the shared model
/// deciding what to play and reporting to the server. Back closes the panel, then the controls, then the player.
struct TvPlayerView: View {
    @StateObject var model: PlaybackObservable
    @StateObject var controller: PlaybackScreenController = PlaybackScreenController(engine: PlaybackEngineFactory.make())
    @StateObject var pip: PlayerPictureInPicture = PlayerPictureInPicture()
    @State var remote: PlayerRemoteCommands = PlayerRemoteCommands()

    @State var overlay: PlayerOverlay = .hidden
    @State var panelOpenedOver: PlayerOverlay = .hidden
    @State var scrubPosition: TimeInterval?
    @State var scrubStreak: Int = 0
    @State var lastScrubAt: Date?
    @State var scrubTask: Task<Void, Never>?
    @State var hideTask: Task<Void, Never>?
    @State var lastSkipSeekMs: Int64?
    @State var closed: Bool = false
    @FocusState var focus: TvPlayerFocus?

    @Environment(\.scenePhase) var scenePhase

    let onClose: () -> Void
    let onExit: (HomeExit) -> Void

    init(itemId: String, startOver: Bool, onClose: @escaping () -> Void, onExit: @escaping (HomeExit) -> Void) {
        _model = StateObject(wrappedValue: PlaybackObservable(itemId: itemId, startOver: startOver, advanceMode: .manual))
        self.onClose = onClose
        self.onExit = onExit
    }

    var state: PlaybackUiState? { model.state }
    var hasStream: Bool { state?.stream != nil }
    var hasTrackChoices: Bool { !(state?.audioTracks.isEmpty ?? true) || !(state?.subtitleTracks.isEmpty ?? true) }
    var isWaiting: Bool { state?.message == nil && (state?.loading ?? true || controller.isBuffering) }

    var hideDelay: UInt64 {
        UInt64(state?.controlsHideSeconds ?? ProfileSettings.Companion.shared.DEFAULT_CONTROLS_HIDE_SECONDS) * 1_000_000_000
    }

    var skipBackSeconds: Int {
        Int(state?.skipBackSeconds ?? ProfileSettings.Companion.shared.DEFAULT_SKIP_BACK_SECONDS)
    }

    var skipForwardSeconds: Int {
        Int(state?.skipForwardSeconds ?? ProfileSettings.Companion.shared.DEFAULT_SKIP_FORWARD_SECONDS)
    }

    var body: some View {
        ZStack {
            Brand.onAction.ignoresSafeArea()
            TvPlayerSurface(controller: controller, pip: pip).ignoresSafeArea()
            SubtitleOverlay(
                source: state?.subtitleSource,
                onUnauthorized: { controller.subtitleRejected() },
                position: { controller.engine.currentSeconds },
                font: .system(size: 44, weight: .semibold),
                horizontalInset: tvSideMargin,
                bottomInset: Space.s7
            )
            .ignoresSafeArea()
            if let message = state?.message {
                TvPlayerMessage(title: state?.title ?? "", message: message, focus: $focus) { model.retry() }
            } else {
                playingLayers
            }
        }
        .onExitCommand { back() }
        .onPlayPauseCommand { togglePlay() }
        .tint(Brand.onMedia)
        .onAppear { appeared() }
        .onDisappear { disappeared() }
        .onReceive(model.$state) { stateChanged($0) }
        .onChange(of: overlay) { previous, next in overlayChanged(from: previous, to: next) }
        .onChange(of: state?.message) { _, message in
            overlay = .hidden
            focus = message == nil ? .surface : .retry
        }
        .onChange(of: focus) { _, _ in focusChanged() }
        .onChange(of: controller.isPlaying) { _, isPlaying in
            if isPlaying { scheduleHide() } else { hideTask?.cancel() }
        }
        .onChange(of: scenePhase) { _, phase in scenePhaseChanged(phase) }
        .onChange(of: state?.finished == true) { _, finished in
            if finished { finish() }
        }
        .onChange(of: state?.exit != nil) { _, hasExit in
            if hasExit, let exit = state?.exit { leave(for: exit) }
        }
    }

    @ViewBuilder
    private var playingLayers: some View {
        Button { selectOnSurface() } label: {
            Color.clear.frame(maxWidth: .infinity, maxHeight: .infinity).contentShape(Rectangle())
        }
        .buttonStyle(TvBareButtonStyle())
        .focused($focus, equals: .surface)
        .onMoveCommand { handleMove($0, onScrubber: false) }
        .disabled(overlay != .hidden)
        if isWaiting {
            ProgressView().scaleEffect(2).tint(Brand.onMedia)
        }
        if let run = state?.skipRun, overlay == .hidden {
            Text(Strings.shared.seekTotal(forward: run.forward, seconds: run.seconds))
                .tvType(TvType.title)
                .foregroundStyle(Brand.onMedia)
                .shadow(color: Brand.scrimStrong, radius: 8)
        }
        controls
            .opacity(overlay == .hidden ? 0 : 1)
            .allowsHitTesting(overlay == .controls)
            .disabled(overlay != .controls)
            .animation(.easeOut(duration: 0.2), value: overlay)
        if overlay == .panel, let state {
            TvPlayerTrackPanel(
                audio: state.audioTracks,
                subtitles: state.subtitleTracks,
                focus: $focus,
                onSelectAudio: { model.selectAudio($0) },
                onSelectSubtitle: { model.selectSubtitle($0) },
                onDismiss: { back() }
            )
            .transition(.move(edge: .trailing))
        }
    }

    private var controls: some View {
        TvPlayerControls(
            title: state?.title ?? "",
            meta: Strings.shared.metaLine(subtitle: state?.subtitle, badge: state?.badge) ?? "",
            clock: controller.clock,
            duration: controller.duration,
            scrubPosition: scrubPosition,
            showsTotal: state?.showTotalTime ?? false,
            isPlaying: controller.isPlaying,
            showsSkips: state?.seekButtons ?? true,
            skipBackSeconds: skipBackSeconds,
            skipForwardSeconds: skipForwardSeconds,
            showsTracks: hasTrackChoices,
            focus: $focus,
            onScrubberSelect: { selectOnScrubber() },
            onScrubberMove: { handleMove($0, onScrubber: true) },
            onSkipBack: { skip(.back, fromControls: true) },
            onTogglePlay: { togglePlay() },
            onSkipForward: { skip(.forward, fromControls: true) },
            onOpenTracks: { openPanel() },
            onButtonsMove: { handleMove($0, onScrubber: false) }
        )
    }
}
