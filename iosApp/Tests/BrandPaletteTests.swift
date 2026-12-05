import XCTest
@testable import VibeyFin

final class BrandPaletteTests: XCTestCase {
    func testAnUnknownOrMissingIdIsTheDefaultPalette() {
        XCTAssertEqual(BrandPalette.byId(nil).action, BrandPalette.defaultPalette.action)
        XCTAssertEqual(BrandPalette.byId("no-such-theme").spark, BrandPalette.defaultPalette.spark)
        XCTAssertEqual(BrandPalette.byId("no-such-theme", highContrast: true), BrandPalette.byId(nil, highContrast: true))
    }

    func testTheDefaultThemeIsOneOfTheThemes() {
        XCTAssertNotNil(BrandPalette.all[BrandPalette.defaultId])
    }

    func testEveryThemeHasAHighContrastVariant() {
        XCTAssertEqual(Set(BrandPalette.all.keys), Set(BrandPalette.allHighContrast.keys))
    }

    func testAHighContrastVariantBrightensTextAndLinesAndKeepsTheThemesColours() {
        let standard = BrandPalette.byId("midnight")
        let highContrast = BrandPalette.byId("midnight", highContrast: true)

        XCTAssertEqual(highContrast.ink, standard.onMedia)
        XCTAssertEqual(highContrast.line, standard.lineStrong)
        XCTAssertEqual(highContrast.spark, standard.spark)
        XCTAssertEqual(highContrast.bg, standard.bg)
    }

    func testEachThemeHasItsOwnBackgroundAndStateColour() {
        XCTAssertNotEqual(BrandPalette.byId("midnight").bg, BrandPalette.byId("vibeyfin").bg)
        XCTAssertNotEqual(BrandPalette.byId("forest").spark, BrandPalette.byId("vibeyfin").spark)
    }

    func testTheActivePaletteDrivesTheBrandColours() {
        let before = ActivePalette.shared.palette
        defer { ActivePalette.shared.palette = before }

        ActivePalette.shared.palette = BrandPalette.byId("dusk")

        XCTAssertEqual(Brand.spark, BrandPalette.byId("dusk").spark)
        XCTAssertEqual(Brand.bg, BrandPalette.byId("dusk").bg)
    }
}
