import SwiftUI
import Shared

private enum HomeLayer {
    case none
    case menu
    case confirmSignOut
}

private enum HomeFocus: Hashable {
    case profileButton
    case switchProfile
    case confirm
}

struct TvHomeView: View {
    @StateObject private var model = HomeObservable()
    @Environment(\.scenePhase) private var scenePhase
    @State private var layer: HomeLayer = .none
    @FocusState private var focus: HomeFocus?

    let onExit: (HomeExit) -> Void

    var body: some View {
        ZStack {
            Brand.bg.ignoresSafeArea()
            lockup
            profileButton
            switch layer {
            case .none:
                EmptyView()
            case .menu:
                menu
            case .confirmSignOut:
                confirmSignOut
            }
        }
        .onAppear { model.start() }
        .onChange(of: scenePhase) { _, phase in
            if phase == .active { model.foreground() }
        }
        .onChange(of: model.state?.exit != nil) { _, hasExit in
            if hasExit, let exit = model.state?.exit { onExit(exit) }
        }
    }

    private var lockup: some View {
        HStack(spacing: Space.s7) {
            Logo(markSize: 240, showsWordmark: false)
            Text(Strings.shared.appName)
                .font(.brandDisplay(size: 144))
                .foregroundStyle(LogoColors.mark)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(Strings.shared.appName)
    }

    private var profileButton: some View {
        VStack {
            HStack {
                Spacer()
                Button { layer = .menu } label: { Text(model.state?.userName ?? "") }
                    .buttonStyle(TvButtonStyle())
                    .disabled(layer != .none)
                    .focused($focus, equals: .profileButton)
            }
            Spacer()
        }
        .defaultFocus($focus, .profileButton)
    }

    private var menu: some View {
        TvSidePanel(title: model.state?.userName ?? "", onDismiss: { layer = .none }) {
            VStack(spacing: Space.s3) {
                TvRow(title: Strings.shared.switchProfile.titleCased()) { model.switchProfile() }
                    .focused($focus, equals: .switchProfile)
                TvRow(title: Strings.shared.switchServer.titleCased()) { model.switchServer() }
                if model.state?.kidsProfile != true {
                    TvRow(title: Strings.shared.signOut.titleCased()) { layer = .confirmSignOut }
                }
            }
            .defaultFocus($focus, .switchProfile)
        }
        .onAppear { focus = .switchProfile }
        .onDisappear { focus = .profileButton }
    }

    private var confirmSignOut: some View {
        VStack(spacing: Space.s4) {
            Text(Strings.shared.signOutConfirmTitle).tvType(TvType.title)
            Text(Strings.shared.signOutConfirmMessage).tvType(TvType.body).foregroundStyle(Brand.inkMuted).multilineTextAlignment(.center).frame(maxWidth: 1000)
            HStack(spacing: Space.s5) {
                Button { model.signOut() } label: { Text(Strings.shared.signOut.titleCased()) }
                    .buttonStyle(TvButtonStyle())
                    .focused($focus, equals: .confirm)
                Button { layer = .none } label: { Text(Strings.shared.cancel.titleCased()) }
                    .buttonStyle(TvButtonStyle())
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Brand.bg.ignoresSafeArea())
        .onExitCommand { layer = .menu }
        .onAppear { focus = .confirm }
    }
}
