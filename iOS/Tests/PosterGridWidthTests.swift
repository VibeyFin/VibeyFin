import XCTest
@testable import VibeyFin

final class PosterGridWidthTests: XCTestCase {
    func testATabletGridUsesLargerPostersThanAPhoneOne() {
        XCTAssertEqual(posterMinimumWidth(wide: false), 130)
        XCTAssertEqual(posterMinimumWidth(wide: true), 168)
    }
}
