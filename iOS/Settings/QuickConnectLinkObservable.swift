import SwiftUI
import Shared

enum QuickConnectLinkEvent: Equatable {
    case approve(code: String)
    case refused(message: String)
}

/// A scanned `vibeyfin://quick-connect` link, from the TV's QR code, held until the app is inside a profile.
final class QuickConnectLinkObservable: ObservableObject {
    @Published private(set) var event: QuickConnectLinkEvent?
    /// The code the approval page fills in when it opens; read once.
    private(set) var prefill: String?

    private let model = QuickConnectLinkModel()
    private var started = false

    /// Starts watching once the app is on screen, not from `init`, as SwiftUI may build this while it updates a view.
    func start() {
        guard !started else { return }
        started = true
        model.observe { [weak self] route in
            self?.event = Self.event(from: route)
        }
    }

    func open(_ url: URL) {
        model.onLinkOpened(url: url.absoluteString)
    }

    func setInApp(_ inApp: Bool) {
        model.onInApp(inApp: inApp)
    }

    func consume(prefilling code: String?) {
        prefill = code
        event = nil
        model.onRouted()
    }

    func takePrefill() -> String? {
        defer { prefill = nil }
        return prefill
    }

    private static func event(from route: QuickConnectLinkRoute?) -> QuickConnectLinkEvent? {
        if let approve = route as? QuickConnectLinkRouteApprove { return .approve(code: approve.code) }
        if let refused = route as? QuickConnectLinkRouteRefused { return .refused(message: refused.message) }
        return nil
    }

    deinit {
        model.close()
    }
}

private struct QuickConnectLinkHandling: ViewModifier {
    @EnvironmentObject private var link: QuickConnectLinkObservable
    let openApproval: () -> Void

    @State private var refusal: String?

    func body(content: Content) -> some View {
        content
            .onAppear { link.setInApp(true) }
            .onDisappear { link.setInApp(false) }
            .onChange(of: link.event) { _, event in handle(event) }
            .alert(
                refusal ?? "",
                isPresented: Binding(get: { refusal != nil }, set: { if !$0 { refusal = nil } })
            ) {
                Button(Strings.shared.close.titleCased(), role: .cancel) {}
            }
    }

    private func handle(_ event: QuickConnectLinkEvent?) {
        switch event {
        case .approve(let code):
            link.consume(prefilling: code)
            openApproval()
        case .refused(let message):
            link.consume(prefilling: nil)
            refusal = message
        case nil:
            break
        }
    }
}

extension View {
    /// Opens the Quick Connect approval page for a scanned link, or says why it can't be approved.
    func handlesQuickConnectLinks(openApproval: @escaping () -> Void) -> some View {
        modifier(QuickConnectLinkHandling(openApproval: openApproval))
    }
}
