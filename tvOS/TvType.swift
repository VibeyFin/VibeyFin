import SwiftUI

struct TvTextStyle {
    let size: CGFloat
    let line: CGFloat
    let weight: Font.Weight
}

/// The `tvos-*` styles of design/tokens.json.
enum TvType {
    static let hero = TvTextStyle(size: 88, line: 96, weight: .heavy)
    static let title = TvTextStyle(size: 57, line: 68, weight: .bold)
    static let heading = TvTextStyle(size: 38, line: 45, weight: .semibold)
    static let body = TvTextStyle(size: 29, line: 35, weight: .regular)
    static let meta = TvTextStyle(size: 25, line: 30, weight: .regular)
    static let button = TvTextStyle(size: 31, line: 37, weight: .semibold)
    static let code = TvTextStyle(size: 128, line: 140, weight: .heavy)
}

extension View {
    func tvType(_ style: TvTextStyle) -> some View {
        font(.system(size: style.size, weight: style.weight))
            .lineSpacing(max(0, style.line - style.size * 1.2))
    }
}
