import AVFoundation
import Shared
import XCTest
@testable import VibeyFin

final class VideoFitTests: XCTestCase {
    func testEachPictureSizeHasItsGravity() {
        XCTAssertEqual(VideoFit.gravity(ProfileSettings.Companion.shared.VIDEO_FIT), .resizeAspect)
        XCTAssertEqual(VideoFit.gravity(ProfileSettings.Companion.shared.VIDEO_FILL), .resize)
        XCTAssertEqual(VideoFit.gravity(ProfileSettings.Companion.shared.VIDEO_ZOOM), .resizeAspectFill)
    }

    func testAnUnknownSizeFitsTheWholePicture() {
        XCTAssertEqual(VideoFit.gravity(9), .resizeAspect)
    }
}
