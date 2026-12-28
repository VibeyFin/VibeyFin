import SwiftUI

enum Space {
    static let s1: CGFloat = 4
    static let s2: CGFloat = 8
    static let s3: CGFloat = 12
    static let s4: CGFloat = 16
    static let s5: CGFloat = 24
    static let s6: CGFloat = 32
    static let s7: CGFloat = 48
}

enum Radius {
    /// Posters, thumbnails and the hero card. Use `.continuous` corners.
    static let artwork: CGFloat = 8
    /// Grouped containers; nested corners stay concentric.
    static let card: CGFloat = 16
}

enum Size {
    /// A Continue watching thumbnail on phones (16:9).
    static let thumbWidth: CGFloat = 224
}

extension Font {
    /// Scales with `.largeTitle`; apply `.tracking(-0.4)` at the call site.
    static let brandDisplay = brandDisplay(size: 40)

    static func brandDisplay(size: CGFloat) -> Font {
        custom("ArchivoCondensed-ExtraBold", size: size, relativeTo: .largeTitle)
    }
}

extension Color {
    init(hex: UInt32, alpha: Double = 1) {
        self.init(
            .sRGB,
            red: Double((hex >> 16) & 0xFF) / 255,
            green: Double((hex >> 8) & 0xFF) / 255,
            blue: Double(hex & 0xFF) / 255,
            opacity: alpha
        )
    }
}
