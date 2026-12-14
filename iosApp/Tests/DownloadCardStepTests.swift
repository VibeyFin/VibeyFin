import XCTest
@testable import VibeyFin

final class DownloadCardStepTests: XCTestCase {
    func testARunningTaskIsUpdatedWhileThereIsSomethingToShow() {
        XCTAssertEqual(DownloadCardStep.next(wanted: true, running: true, requested: true, canSubmit: false), .update)
    }

    func testATaskIsAskedForOnceWhenTheAppMayAsk() {
        XCTAssertEqual(DownloadCardStep.next(wanted: true, running: false, requested: false, canSubmit: true), .submit)
        XCTAssertEqual(DownloadCardStep.next(wanted: true, running: false, requested: true, canSubmit: true), .nothing)
        XCTAssertEqual(DownloadCardStep.next(wanted: true, running: false, requested: false, canSubmit: false), .nothing)
    }

    func testARunningTaskIsClosedWhenThereIsNothingToShow() {
        XCTAssertEqual(DownloadCardStep.next(wanted: false, running: true, requested: true, canSubmit: true), .close)
    }

    func testARequestThatHasNotStartedIsWithdrawnWhenThereIsNothingToShow() {
        XCTAssertEqual(DownloadCardStep.next(wanted: false, running: false, requested: true, canSubmit: true), .withdraw)
    }

    func testNothingIsDoneWithNoTaskAndNoRequest() {
        XCTAssertEqual(DownloadCardStep.next(wanted: false, running: false, requested: false, canSubmit: true), .nothing)
    }
}
