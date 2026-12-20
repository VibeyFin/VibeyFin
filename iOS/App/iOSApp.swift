import SwiftUI
import Shared
import UserNotifications

@main
struct iOSApp: App {
    // Answers which orientations the app allows; the player turns phones to landscape through it.
    @UIApplicationDelegateAdaptor(AppDelegate.self) private var appDelegate
    @Environment(\.scenePhase) private var scenePhase
    @StateObject private var quickConnectLink = QuickConnectLinkObservable()

    init() {
        IosEntryKt.startKoinIos()
        ActiveLanguage.shared.start()
        // Both must be in place before launch ends: the background task's handler, and the delegate that gets a tap which launched the app.
        NewTitlesScheduler.register()
        DownloadSystemProgress.shared.register()
        DownloadSystemProgress.shared.start()
        UNUserNotificationCenter.current().delegate = NotificationTaps.shared
    }

    var body: some Scene {
        WindowGroup {
            RootView()
                .preferredColorScheme(.dark)
                .environmentObject(quickConnectLink)
                .onAppear { quickConnectLink.start() }
                .onOpenURL { quickConnectLink.open($0) }
        }
        // At launch and each time the app comes back: the next background check is asked for, or dropped when nobody wants one.
        .onChange(of: scenePhase) { _, phase in
            if phase == .active {
                ActiveLanguage.shared.deviceLanguageChanged()
                NewTitlesScheduler.refresh()
            }
        }
    }
}
