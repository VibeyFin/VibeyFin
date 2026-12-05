import UIKit
import XCTest
@testable import VibeyFin

final class SettingsIconsTests: XCTestCase {
    func testEverySettingsIconIsASymbolThatExists() {
        for (key, symbol) in SettingsIcon.symbols {
            XCTAssertNotNil(UIImage(systemName: symbol), "\(key): \(symbol)")
        }
    }
}
