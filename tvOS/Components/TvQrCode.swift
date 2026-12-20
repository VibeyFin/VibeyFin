import SwiftUI
import Shared

private let quietZoneModules: Int = 4
private let panelSize: CGFloat = 280

/// The white action fill and its black label: the same in every theme, which scanners need; the panel carries its own quiet zone.
struct TvQrCode: View {
    let text: String

    var body: some View {
        let matrix: QrMatrix = QrCode.shared.encode(text: text)

        Canvas { context, size in
            let modulesAcross: Int = Int(matrix.size) + quietZoneModules * 2
            let modulePoints: CGFloat = max(1, (min(size.width, size.height) / CGFloat(modulesAcross)).rounded(.down))
            let origin: CGFloat = (min(size.width, size.height) - modulePoints * CGFloat(modulesAcross)) / 2 + modulePoints * CGFloat(quietZoneModules)
            var modules: Path = Path()

            for y in 0..<Int(matrix.size) {
                for x in 0..<Int(matrix.size) where matrix.isDark(x: Int32(x), y: Int32(y)) {
                    modules.addRect(CGRect(x: origin + CGFloat(x) * modulePoints, y: origin + CGFloat(y) * modulePoints, width: modulePoints, height: modulePoints))
                }
            }
            context.fill(modules, with: .color(Brand.onAction))
        }
        .frame(width: panelSize, height: panelSize)
        .background(Brand.action, in: RoundedRectangle(cornerRadius: Radius.artwork))
        .accessibilityHidden(true)
    }
}
