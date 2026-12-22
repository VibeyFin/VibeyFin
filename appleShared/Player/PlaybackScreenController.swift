import AVFoundation
import Foundation
import MediaPlayer
import Shared
import UIKit

/// Drives the Apple TV player screen: opens the stream the shared state names on its `PlaybackEngine`, keeps the
/// position and duration the controls draw, and turns what the engine does into `PlayerEvents`. Main thread only.
@MainActor
final class PlaybackScreenController: ObservableObject {
    let engine: PlaybackEngine
    let clock: PlayerClock = PlayerClock()

    @Published private(set) var duration: TimeInterval = 0
    @Published private(set) var isPlaying: Bool = false
    @Published private(set) var isBuffering: Bool = false

    var events: PlayerEvents = PlayerEvents()

    private var openedStreamId: Int32?
    private var lastPushedSecond: Int = -1
    private var pendingStart: TimeInterval?
    private var failureReported: Bool = false
    private var endReported: Bool = false
    private var serverRuntime: TimeInterval = 0
    private var toggleGate: PlayToggleGate = PlayToggleGate()
    private let now: () -> Date

    private var nowPlayingTitle: String?
    private var nowPlayingSubtitle: String?
    private var nowPlayingArtworkUrl: String?
    private var nowPlayingArtwork: MPMediaItemArtwork?
    private var artworkTask: Task<Void, Never>?

    init(engine: PlaybackEngine, now: @escaping () -> Date = Date.init) {
        self.engine = engine
        self.now = now
        engine.events = PlaybackEngineEvents(
            state: { [weak self] intendsToPlay, waiting in self?.stateChanged(intendsToPlay: intendsToPlay, waiting: waiting) },
            ready: { [weak self] in self?.pendingStart = nil },
            duration: { [weak self] seconds in self?.duration = max(seconds, self?.serverRuntime ?? 0) },
            time: { [weak self] position, buffered in self?.tick(position: position, buffered: buffered) },
            ended: { [weak self] in self?.reportEnded() },
            failed: { [weak self] failure in self?.reportFailure(failure) },
            diagnostics: { [weak self] diagnostics in self?.events.diagnostics(diagnostics) }
        )
    }

    var position: TimeInterval { clock.position }

    /// The position in milliseconds the shared model hears. Until the item is ready the engine says 0:00, which would
    /// overwrite the position being resumed, so the start stands in for it.
    var currentMilliseconds: Int64 {
        if let pendingStart { return Int64(pendingStart * 1000) }
        let seconds: TimeInterval = engine.currentSeconds.map { max(0, $0) } ?? clock.position
        return Int64(seconds * 1000)
    }

    // MARK: - Opening

    /// Opens `stream` unless it is the one already open. A new `id` is a new stream: the first, a retry, or the transcode fallback.
    func open(_ stream: PlaybackStream, bufferAheadSeconds: Int32 = 0) {
        guard stream.id != openedStreamId else { return }
        openedStreamId = stream.id
        failureReported = false
        endReported = false
        lastPushedSecond = -1
        pendingStart = nil
        isPlaying = false

        guard let url = URL(string: stream.url) else {
            engine.close()
            reportFailure(.unsupported)
            return
        }
        let start: TimeInterval = TimeInterval(stream.startPositionMs) / 1000
        clock.position = start
        clock.bufferedPosition = start
        serverRuntime = TimeInterval(stream.runtimeMs?.int64Value ?? 0) / 1000
        duration = 0
        if start > 0 { pendingStart = start }
        engine.open(stream, url: url, bufferAheadSeconds: bufferAheadSeconds)
    }

    /// Drops the stream, e.g. after the last attempt failed and the shared state shows a message. The position stays.
    func clear() {
        let lastMilliseconds: Int64 = currentMilliseconds
        openedStreamId = nil
        pendingStart = nil
        isPlaying = false
        isBuffering = false
        engine.close()
        clock.position = TimeInterval(lastMilliseconds) / 1000
    }

    /// Stops playing for good and returns the position the server should hear, taken before anything stops.
    /// Nothing the engine says afterwards reaches the shared model, so `Stopped` is the last report.
    func leave() -> Int64 {
        let milliseconds: Int64 = currentMilliseconds
        events = PlayerEvents()
        engine.pause()
        return milliseconds
    }

    /// Releases everything. Called when the screen goes away.
    func tearDown() {
        events = PlayerEvents()
        nowPlayingTitle = nil
        nowPlayingArtworkUrl = nil
        nowPlayingArtwork = nil
        artworkTask?.cancel()
        MPNowPlayingInfoCenter.default().nowPlayingInfo = nil
        openedStreamId = nil
        pendingStart = nil
        isPlaying = false
        isBuffering = false
        engine.close()
        engine.shutdown()
        clock.position = 0
        duration = 0
        try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation)
    }

    func activateAudioSession() {
        let session: AVAudioSession = AVAudioSession.sharedInstance()
        try? session.setCategory(.playback, mode: .moviePlayback)
        try? session.setActive(true)
    }

    // MARK: - Tracks and picture

    func wantAudio(_ choice: AudioChoice?) {
        engine.wantAudio(choice)
    }

    func wantSubtitle(_ choice: SubtitleChoice?) {
        engine.wantSubtitle(choice)
    }

    func setVideoFit(_ fit: VideoFit) {
        engine.setVideoGravity(VideoGravity.of(fit))
    }

    func setSpeed(_ speed: Float) {
        engine.setSpeed(speed, applyNow: isPlaying)
    }

    // MARK: - Commands

    func play() {
        engine.play()
    }

    func pause() {
        engine.pause()
    }

    func togglePlayPause() {
        guard toggleGate.accepts(at: now()) else { return }
        if isPlaying { pause() } else { play() }
    }

    /// Moves to `seconds`, or the nearest keyframe. `seeked` follows once the player got there.
    func seek(to seconds: TimeInterval) {
        let limit: TimeInterval = duration > 0 ? duration : seconds
        let target: TimeInterval = min(max(0, seconds), limit)
        clock.position = target
        updateNowPlayingInfo()
        engine.seek(to: target) { [weak self] finished in
            guard finished, let self else { return }
            self.events.seeked(self.currentMilliseconds)
        }
    }

    // MARK: - Engine state

    private func stateChanged(intendsToPlay: Bool, waiting: Bool) {
        isBuffering = waiting && openedStreamId != nil
        guard intendsToPlay != isPlaying else { return }
        isPlaying = intendsToPlay
        updateNowPlayingInfo()
        guard openedStreamId != nil else { return }
        if intendsToPlay {
            events.playing(currentMilliseconds)
        } else {
            events.paused(currentMilliseconds)
        }
    }

    private func tick(position time: TimeInterval, buffered: TimeInterval) {
        guard openedStreamId != nil else { return }
        clock.position = time
        if abs(buffered - clock.bufferedPosition) >= 0.1 { clock.bufferedPosition = buffered }
        let second: Int = Int(time)
        guard second != lastPushedSecond else { return }
        lastPushedSecond = second
        events.position(currentMilliseconds)
        updateNowPlayingInfo()
    }

    /// The server turned down the token on a subtitle request; the shared model asks again, and its call ends the session.
    func subtitleRejected() {
        reportFailure(.unauthorized)
    }

    private func reportFailure(_ failure: PlaybackFailure) {
        guard !failureReported else { return }
        failureReported = true
        events.failed(failure)
    }

    private func reportEnded() {
        guard !endReported else { return }
        endReported = true
        events.ended(currentMilliseconds)
    }

    // MARK: - Now playing

    func setNowPlaying(title: String?, subtitle: String?, artworkUrl: String?) {
        if artworkUrl != nowPlayingArtworkUrl { loadArtwork(artworkUrl) }
        guard title != nowPlayingTitle || subtitle != nowPlayingSubtitle else { return }
        nowPlayingTitle = title
        nowPlayingSubtitle = subtitle
        updateNowPlayingInfo()
    }

    private func loadArtwork(_ urlString: String?) {
        artworkTask?.cancel()
        nowPlayingArtworkUrl = urlString
        nowPlayingArtwork = nil
        guard let urlString, let url = URL(string: urlString) else { return }
        artworkTask = Task { @MainActor [weak self] in
            guard let (data, _) = try? await URLSession.shared.data(from: url), !Task.isCancelled,
                  let image = UIImage(data: data), let self, self.nowPlayingArtworkUrl == urlString else { return }
            self.nowPlayingArtwork = MPMediaItemArtwork(boundsSize: image.size) { _ in image }
            self.updateNowPlayingInfo()
        }
    }

    private func updateNowPlayingInfo() {
        guard let title = nowPlayingTitle, !title.isEmpty, openedStreamId != nil else {
            MPNowPlayingInfoCenter.default().nowPlayingInfo = nil
            return
        }
        var info: [String: Any] = [
            MPNowPlayingInfoPropertyMediaType: MPNowPlayingInfoMediaType.video.rawValue,
            MPNowPlayingInfoPropertyDefaultPlaybackRate: Double(engine.speed),
            MPMediaItemPropertyTitle: title,
            MPNowPlayingInfoPropertyElapsedPlaybackTime: clock.position,
            MPNowPlayingInfoPropertyPlaybackRate: isPlaying ? Double(engine.speed) : 0,
        ]
        if let nowPlayingSubtitle { info[MPMediaItemPropertyArtist] = nowPlayingSubtitle }
        if duration > 0 { info[MPMediaItemPropertyPlaybackDuration] = duration }
        if let nowPlayingArtwork { info[MPMediaItemPropertyArtwork] = nowPlayingArtwork }
        MPNowPlayingInfoCenter.default().nowPlayingInfo = info
    }
}
