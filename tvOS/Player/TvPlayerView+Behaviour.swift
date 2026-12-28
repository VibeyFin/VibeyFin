import Shared
import SwiftUI
import UIKit

extension PlayerMove {
    init?(_ direction: MoveCommandDirection) {
        switch direction {
        case .left: self = .left
        case .right: self = .right
        case .up: self = .up
        case .down: self = .down
        @unknown default: return nil
        }
    }
}

extension TvPlayerView {
    // MARK: - Lifecycle

    func appeared() {
        bindPlayer()
        pip.allow(false)
        model.start()
        controller.activateAudioSession()
        installRemoteCommands()
        UIApplication.shared.isIdleTimerDisabled = true
        focus = .surface
    }

    func disappeared() {
        hideTask?.cancel()
        scrubTask?.cancel()
        remote.remove()
        if !closed {
            closed = true
            model.closed(controller.leave())
        }
        controller.tearDown()
        UIApplication.shared.isIdleTimerDisabled = false
    }

    /// Gives the shared model what the player does.
    func bindPlayer() {
        controller.events = PlayerEvents(
            playing: { model.playing($0) },
            paused: { model.paused($0) },
            seeked: { model.seeked($0) },
            position: { model.position($0) },
            ended: { model.ended($0) },
            failed: { model.failed($0) },
            diagnostics: { model.diagnostics($0) }
        )
    }

    /// Hands the shared model's new state to the player and the Now Playing card.
    func stateChanged(_ state: PlaybackUiState?) {
        if let stream = state?.stream {
            controller.open(stream, bufferAheadSeconds: state?.bufferAheadSeconds ?? 0)
        } else if state?.message != nil {
            controller.clear()
        }
        applySeekRequest(state?.pendingSeekMs?.int64Value)
        controller.wantAudio(state?.audioChoice)
        controller.wantSubtitle(state?.subtitleChoice)
        controller.setSpeed(state?.speed ?? 1)
        controller.setVideoFit(state?.videoFit ?? .fit)
        controller.setNowPlaying(title: state?.title, subtitle: state?.subtitle, artworkUrl: state?.artworkUrl)
        remote.setSkipIntervals(back: skipBackSeconds, forward: skipForwardSeconds)
    }

    /// A skip asks the player to seek through the state; each request is acted on once.
    func applySeekRequest(_ seekTo: Int64?) {
        guard let seekTo else {
            lastSkipSeekMs = nil
            return
        }
        guard seekTo != lastSkipSeekMs else { return }
        lastSkipSeekMs = seekTo
        controller.seek(to: TimeInterval(seekTo) / 1000)
        model.seekHandled()
    }

    func scenePhaseChanged(_ phase: ScenePhase) {
        if phase == .background {
            controller.pause()
            model.backgrounded(controller.currentMilliseconds)
        } else if phase == .active {
            model.screenShown()
        }
    }

    func installRemoteCommands() {
        remote.install(PlayerRemoteCommands.Handlers(
            play: { controller.play() },
            pause: { controller.pause() },
            togglePlayPause: { togglePlay() },
            skip: { side in skip(side, fromControls: true) },
            seek: { controller.seek(to: $0) }
        ))
    }

    // MARK: - Leaving

    /// Menu out of the player: the server hears where the viewer stopped, then the screen goes.
    func closePlayer() {
        guard !closed else { return }
        closed = true
        model.closed(controller.leave())
        onClose()
    }

    func finish() {
        guard !closed else { return }
        closed = true
        onClose()
    }

    func leave(for exit: HomeExit) {
        guard !closed else { return }
        closed = true
        onExit(exit)
    }

    // MARK: - Back

    func back() {
        guard state?.message == nil,
              let next = PlayerRemoteRules.back(from: overlay, panelOpenedOver: panelOpenedOver) else {
            closePlayer()
            return
        }
        scrubTask?.cancel()
        scrubPosition = nil
        overlay = next
    }

    // MARK: - Overlay

    func overlayChanged(from previous: PlayerOverlay, to next: PlayerOverlay) {
        model.userInteraction()
        let target: TvPlayerFocus? = focusTarget(from: previous, to: next)
        DispatchQueue.main.async { focus = target }
        if next == .controls { scheduleHide() } else { hideTask?.cancel() }
    }

    func focusTarget(from previous: PlayerOverlay, to next: PlayerOverlay) -> TvPlayerFocus? {
        switch next {
        case .hidden: return .surface
        case .controls: return previous == .panel && panelOpenedOver == .controls ? .tracks : .scrubber
        case .panel: return TvPlayerTrackPanel.firstFocus(audio: state?.audioTracks ?? [], subtitles: state?.subtitleTracks ?? [])
        }
    }

    func showControls() {
        overlay = .controls
        scheduleHide()
    }

    func openPanel() {
        guard hasTrackChoices, overlay != .panel else { return }
        panelOpenedOver = overlay
        overlay = .panel
    }

    func focusChanged() {
        if focus != .scrubber, scrubPosition != nil { commitScrub() }
        guard overlay == .controls else { return }
        model.userInteraction()
        scheduleHide()
    }

    /// Hides the controls after a quiet moment, but only while playing and never mid-scrub.
    func scheduleHide() {
        hideTask?.cancel()
        guard overlay == .controls, controller.isPlaying, scrubPosition == nil, state?.message == nil else { return }
        hideTask = Task { @MainActor in
            try? await Task.sleep(nanoseconds: hideDelay)
            guard !Task.isCancelled, overlay == .controls else { return }
            overlay = .hidden
        }
    }

    // MARK: - Remote

    func handleMove(_ direction: MoveCommandDirection, onScrubber: Bool) {
        guard let move = PlayerMove(direction) else { return }
        model.userInteraction()
        switch PlayerRemoteRules.action(for: move, overlay: overlay, onScrubber: onScrubber) {
        case .skipBack: skip(.back, fromControls: false)
        case .skipForward: skip(.forward, fromControls: false)
        case .scrubBack: scrub(forward: false)
        case .scrubForward: scrub(forward: true)
        case .showControls: showControls()
        case .openPanel: openPanel()
        case .none: break
        }
    }

    /// Select with the controls hidden: pauses (or plays) and shows the controls.
    func selectOnSurface() {
        model.userInteraction()
        controller.togglePlayPause()
        showControls()
    }

    func selectOnScrubber() {
        model.userInteraction()
        if scrubPosition != nil {
            commitScrub()
        } else {
            controller.togglePlayPause()
            scheduleHide()
        }
    }

    func togglePlay() {
        model.userInteraction()
        controller.togglePlayPause()
        if overlay == .controls { scheduleHide() }
    }

    // MARK: - Skip and scrub

    /// Skips by the profile's seconds: the model answers with a seek that `stateChanged` hands to the player.
    func skip(_ side: SeekSide, fromControls: Bool) {
        guard hasStream, !isWaiting else { return }
        model.userInteraction()
        let positionMs: Int64 = PlayerTime.milliseconds(controller.position)
        switch side {
        case .back:
            model.skipBack(positionMs, fromControls: fromControls)
        case .forward:
            model.skipForward(positionMs, durationMs: PlayerTime.milliseconds(controller.duration), fromControls: fromControls)
        }
        scheduleHide()
    }

    /// A press on the scrubber moves the shown position; the seek follows after a short rest or on Select.
    func scrub(forward: Bool) {
        let now: Date = Date()
        let continuing: Bool = lastScrubAt.map { now.timeIntervalSince($0) < 0.6 } ?? false
        scrubStreak = continuing ? scrubStreak + 1 : 0
        lastScrubAt = now
        let from: TimeInterval = scrubPosition ?? controller.position
        scrubPosition = ScrubStep.target(from: from, duration: controller.duration, forward: forward, streak: scrubStreak)
        hideTask?.cancel()
        scrubTask?.cancel()
        scrubTask = Task { @MainActor in
            try? await Task.sleep(nanoseconds: 800_000_000)
            guard !Task.isCancelled else { return }
            commitScrub()
        }
    }

    func commitScrub() {
        scrubTask?.cancel()
        guard let target = scrubPosition else { return }
        scrubPosition = nil
        controller.seek(to: target)
        scheduleHide()
    }
}
