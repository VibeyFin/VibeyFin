import AVFoundation
import Shared
import XCTest
@testable import VibeyFin

final class VideoGravityTests: XCTestCase {
    func testEachPictureSizeHasItsGravity() {
        XCTAssertEqual(VideoGravity.of(.fit), .resizeAspect)
        XCTAssertEqual(VideoGravity.of(.fill), .resize)
        XCTAssertEqual(VideoGravity.of(.zoom), .resizeAspectFill)
    }
}
