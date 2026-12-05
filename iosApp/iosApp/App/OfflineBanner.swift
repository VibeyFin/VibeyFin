import SwiftUI
import Shared

/// Lets SwiftUI watch the toast as the app goes offline. `AppBannerModel` calls back on the main thread, with nil when there is nothing
/// to say. Offline is only ever said with this toast: there is no strip across the top.
final class AppBannerObservable: ObservableObject {
    @Published private(set) var toast: String?

    private let model = AppBannerModel()
    private var started = false

    func start() {
        guard !started else { return }
        started = true
        model.observeToast { [weak self] message in
            // Shown once: the model forgets it, and the toast keeps its own copy until it goes.
            guard let message else { return }
            self?.toast = message
            self?.model.onToastShown()
        }
    }

    func dismissToast() { toast = nil }

    deinit {
        model.close()
    }
}

/// Whether the app is offline: no network, or Offline mode on. The shell shows three tabs while it is.
final class OfflineModeObservable: ObservableObject {
    @Published private(set) var isOffline = false

    private let model = OfflineModeModel()
    private var started = false

    func start() {
        guard !started else { return }
        started = true
        model.observe { [weak self] value in
            self?.isOffline = value.boolValue
        }
    }

    deinit {
        model.close()
    }
}

extension View {
    func offlineToast(_ model: AppBannerObservable) -> some View {
        modifier(OfflineToast(model: model))
    }
}

private struct OfflineToast: ViewModifier {
    @ObservedObject var model: AppBannerObservable

    func body(content: Content) -> some View {
        content.toast(model.toast, bottom: 96) { model.dismissToast() }
    }
}
