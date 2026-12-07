import XCTest
@testable import VibeyFin

final class NewTitlesSchedulerTests: XCTestCase {
    private let now = Date(timeIntervalSince1970: 1_000_000)

    func testARunIsSubmittedWhenNoneIsPending() {
        XCTAssertTrue(NewTitlesScheduler.needsSubmit(pendingStart: nil, pending: false, hours: 4, now: now))
    }

    func testAPendingRunThatStartsSoonerThanAskedIsKept() {
        let start = now.addingTimeInterval(2 * 3600)

        XCTAssertFalse(NewTitlesScheduler.needsSubmit(pendingStart: start, pending: true, hours: 4, now: now))
    }

    func testAPendingRunThatStartsLaterThanAskedIsReplaced() {
        let start = now.addingTimeInterval(24 * 3600)

        XCTAssertTrue(NewTitlesScheduler.needsSubmit(pendingStart: start, pending: true, hours: 4, now: now))
    }

    func testAPendingRunWithNoStartIsReplaced() {
        XCTAssertTrue(NewTitlesScheduler.needsSubmit(pendingStart: nil, pending: true, hours: 4, now: now))
    }
}
