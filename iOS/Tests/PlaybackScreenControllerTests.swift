import AVFoundation
import Shared
import UIKit
import XCTest
@testable import VibeyFin

@MainActor
private final class FakeEngine: PlaybackEngine {
    var events = PlaybackEngineEvents()
    var currentSeconds: TimeInterval?
    var speed: Float = 1
    private(set) var opened: [Int32] = []
    private(set) var pauseCount = 0
    private(set) var closeCount = 0

    func open(_ stream: PlaybackStream, url: URL, bufferAheadSeconds: Int32) { opened.append(stream.id) }
    func close() {
        closeCount += 1
        currentSeconds = nil
    }
    func shutdown() {}
    func play() {}
    func pause() { pauseCount += 1 }
    func setSpeed(_ speed: Float, applyNow: Bool) {}
    func setVideoGravity(_ gravity: AVLayerVideoGravity) {}
    func seek(to seconds: TimeInterval, completion: @escaping (Bool) -> Void) { completion(true) }
    func wantAudio(_ choice: AudioChoice?) {}
    func wantDiagnostics(_ wanted: Bool) {}
    func makeVideoView(pip: PlayerPictureInPicture) -> UIView { UIView() }
}

@MainActor
final class PlaybackScreenControllerTests: XCTestCase {
    private func stream(id: Int32, startMs: Int64) -> PlaybackStream {
        PlaybackStream(
            id: id, url: "https://server.test/video.m3u8", headers: [:], startPositionMs: startMs, runtimeMs: nil,
            engine: .native, subtitleFiles: [], audioInPlayer: false, embeddedSubtitles: [],
            dynamicRange: .sdr, cast: false
        )
    }

    func testLeavingBeforeTheVideoIsReadyReportsTheResumePosition() {
        let engine = FakeEngine()
        let controller = PlaybackScreenController(engine: engine)
        controller.open(stream(id: 1, startMs: 600_000))
        engine.currentSeconds = 0

        XCTAssertEqual(controller.leave(), 600_000)
        XCTAssertEqual(engine.pauseCount, 1)
    }

    func testLeavingReportsThePlayingPositionAndSilencesLaterEvents() {
        let engine = FakeEngine()
        let controller = PlaybackScreenController(engine: engine)
        var heard: [Int64] = []
        controller.events.paused = { heard.append($0) }
        controller.open(stream(id: 1, startMs: 0))
        engine.events.state(true, false)
        engine.currentSeconds = 42.5

        XCTAssertEqual(controller.leave(), 42_500)
        engine.events.state(false, false)
        XCTAssertTrue(heard.isEmpty)
    }

    func testALostConnectionKeepsThePositionForTryAgain() {
        let engine = FakeEngine()
        let controller = PlaybackScreenController(engine: engine)
        controller.open(stream(id: 1, startMs: 0))
        engine.events.ready()
        engine.currentSeconds = 90
        engine.events.time(90, 95)
        controller.clear()

        XCTAssertEqual(controller.currentMilliseconds, 90_000)
        XCTAssertEqual(controller.leave(), 90_000)
    }

    func testTheSameStreamOpensOnceAndANewIdOpensAgain() {
        let engine = FakeEngine()
        let controller = PlaybackScreenController(engine: engine)
        controller.open(stream(id: 1, startMs: 0))
        controller.open(stream(id: 1, startMs: 0))
        controller.open(stream(id: 2, startMs: 30_000))

        XCTAssertEqual(engine.opened, [1, 2])
    }

    func testThePositionIsReportedOncePerSecond() {
        let engine = FakeEngine()
        let controller = PlaybackScreenController(engine: engine)
        var heard: [Int64] = []
        controller.events.position = { heard.append($0) }
        controller.open(stream(id: 1, startMs: 0))
        engine.events.ready()
        for time in [10.0, 10.4, 10.9, 11.1] {
            engine.currentSeconds = time
            engine.events.time(time, time)
        }

        XCTAssertEqual(heard, [10_000, 11_100])
    }

    func testAPlayPauseThatArrivesTwiceTogglesOnce() {
        var clock = Date(timeIntervalSince1970: 1000)
        let engine = FakeEngine()
        let controller = PlaybackScreenController(engine: engine, now: { clock })
        controller.open(stream(id: 1, startMs: 0))
        engine.events.state(true, false)

        controller.togglePlayPause()
        clock = clock.addingTimeInterval(0.05)
        controller.togglePlayPause()

        XCTAssertEqual(engine.pauseCount, 1)
    }
}
