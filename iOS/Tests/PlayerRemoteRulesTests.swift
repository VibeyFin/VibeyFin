import XCTest
@testable import VibeyFin

final class PlayerRemoteRulesTests: XCTestCase {
    func testHiddenControlsSkipOnLeftAndRight() {
        XCTAssertEqual(PlayerRemoteRules.action(for: .left, overlay: .hidden, onScrubber: false), .skipBack)
        XCTAssertEqual(PlayerRemoteRules.action(for: .right, overlay: .hidden, onScrubber: false), .skipForward)
    }

    func testHiddenControlsOpenThePanelOnSwipeDownAndShowOnUp() {
        XCTAssertEqual(PlayerRemoteRules.action(for: .down, overlay: .hidden, onScrubber: false), .openPanel)
        XCTAssertEqual(PlayerRemoteRules.action(for: .up, overlay: .hidden, onScrubber: false), .showControls)
    }

    func testTheScrubberScrubsAndLeavesVerticalMovesToFocus() {
        XCTAssertEqual(PlayerRemoteRules.action(for: .left, overlay: .controls, onScrubber: true), .scrubBack)
        XCTAssertEqual(PlayerRemoteRules.action(for: .right, overlay: .controls, onScrubber: true), .scrubForward)
        XCTAssertEqual(PlayerRemoteRules.action(for: .down, overlay: .controls, onScrubber: true), .none)
    }

    func testTheButtonRowOpensThePanelOnDownOnly() {
        XCTAssertEqual(PlayerRemoteRules.action(for: .down, overlay: .controls, onScrubber: false), .openPanel)
        XCTAssertEqual(PlayerRemoteRules.action(for: .left, overlay: .controls, onScrubber: false), .none)
        XCTAssertEqual(PlayerRemoteRules.action(for: .up, overlay: .controls, onScrubber: false), .none)
    }

    func testTheOpenPanelTakesNoMoves() {
        for move in [PlayerMove.left, .right, .up, .down] {
            XCTAssertEqual(PlayerRemoteRules.action(for: move, overlay: .panel, onScrubber: false), .none)
        }
    }

    func testBackClosesThePanelThenTheControlsThenThePlayer() {
        XCTAssertEqual(PlayerRemoteRules.back(from: .panel, panelOpenedOver: .controls), .controls)
        XCTAssertEqual(PlayerRemoteRules.back(from: .controls, panelOpenedOver: .hidden), .hidden)
        XCTAssertNil(PlayerRemoteRules.back(from: .hidden, panelOpenedOver: .hidden))
    }

    func testBackFromAPanelOpenedOverNothingReturnsToTheVideo() {
        XCTAssertEqual(PlayerRemoteRules.back(from: .panel, panelOpenedOver: .hidden), .hidden)
    }

    func testScrubStepsGrowWithTheStreak() {
        XCTAssertEqual(ScrubStep.seconds(streak: 0), 10)
        XCTAssertEqual(ScrubStep.seconds(streak: 3), 10)
        XCTAssertEqual(ScrubStep.seconds(streak: 4), 30)
        XCTAssertEqual(ScrubStep.seconds(streak: 10), 60)
    }

    func testScrubTargetStaysInsideTheVideo() {
        XCTAssertEqual(ScrubStep.target(from: 5, duration: 100, forward: false, streak: 0), 0)
        XCTAssertEqual(ScrubStep.target(from: 95, duration: 100, forward: true, streak: 0), 100)
        XCTAssertEqual(ScrubStep.target(from: 50, duration: 100, forward: true, streak: 0), 60)
    }

    func testScrubTargetWithoutALengthOnlyStopsAtTheStart() {
        XCTAssertEqual(ScrubStep.target(from: 50, duration: 0, forward: true, streak: 0), 60)
        XCTAssertEqual(ScrubStep.target(from: 3, duration: 0, forward: false, streak: 0), 0)
    }

    func testAPlayPauseThatArrivesTwiceCountsOnce() {
        var gate = PlayToggleGate(window: 0.3)
        let start = Date(timeIntervalSince1970: 1000)
        XCTAssertTrue(gate.accepts(at: start))
        XCTAssertFalse(gate.accepts(at: start.addingTimeInterval(0.1)))
        XCTAssertTrue(gate.accepts(at: start.addingTimeInterval(0.5)))
    }
}
