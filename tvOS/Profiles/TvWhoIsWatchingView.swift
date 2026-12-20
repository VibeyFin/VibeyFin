import SwiftUI
import Shared

private let tileSize: CGFloat = 180
private let skeletonTiles = 4

private enum WhoFocus: Hashable {
    case profile(String)
    case quickConnect
    case otherUser
    case switchServer
    case retry
}

struct TvWhoIsWatchingView: View {
    @StateObject private var model: WhoIsWatchingObservable
    @Environment(\.scenePhase) private var scenePhase
    @FocusState private var focus: WhoFocus?

    let onSwitchServer: () -> Void
    let onSignedIn: () -> Void

    init(serverId: String, pinFor: ProfileRef?, onSwitchServer: @escaping () -> Void, onSignedIn: @escaping () -> Void) {
        _model = StateObject(wrappedValue: WhoIsWatchingObservable(serverId: serverId, pinFor: pinFor))
        self.onSwitchServer = onSwitchServer
        self.onSignedIn = onSignedIn
    }

    var body: some View {
        ZStack {
            Brand.bg.ignoresSafeArea()
            if let state = model.state {
                if let quickConnect = state.sheet as? SignInSheetQuickConnect {
                    TvQuickConnectView(sheet: quickConnect, serverName: state.serverName, onNewCode: { model.quickConnectTapped() }, onUsePassword: { model.otherUserTapped() })
                } else if let sheet = state.sheet {
                    TvPasswordView(
                        sheet: sheet,
                        state: state,
                        onSubmitPassword: { model.submitPassword($0) },
                        onSubmitOtherUser: { model.submitOtherUser(username: $0, password: $1) },
                        onQuickConnect: { model.quickConnectTapped() }
                    )
                } else {
                    profiles(state)
                }
            }
        }
        .onExitCommand(perform: exitAction)
        .onAppear { model.start() }
        .onChange(of: model.state?.loading) { _, loading in
            guard loading == false, model.state?.sheet == nil else { return }
            if model.state?.serverReachable == false {
                focus = .retry
            } else {
                focus = model.state?.profiles.first.map { .profile($0.userId) } ?? .otherUser
            }
        }
        .onChange(of: scenePhase) { _, phase in
            if phase == .active { model.appResumed() }
        }
        .onChange(of: model.state?.signedIn) { _, signedIn in
            if signedIn == true { onSignedIn() }
        }
    }

    private var exitAction: (() -> Void)? {
        if model.state?.pinPrompt != nil { return { model.dismissPin() } }
        if model.state?.sheet != nil { return { model.dismissSheet() } }
        return nil
    }

    @ViewBuilder
    private func profiles(_ state: WhoIsWatchingUiState) -> some View {
        if !state.serverReachable && !state.loading {
            unreachable(state)
        } else {
            VStack(spacing: Space.s3) {
                if let serverName = state.serverName {
                    Text(serverName).tvType(TvType.meta).foregroundStyle(Brand.inkMuted).lineLimit(1)
                }
                Text(Strings.shared.whoIsWatching.titleCased()).tvType(TvType.title)
                if let notice = state.notice {
                    Text(notice).tvType(TvType.body).foregroundStyle(Brand.inkMuted).multilineTextAlignment(.center)
                }
                if let error = state.error {
                    Text(error).tvType(TvType.body).foregroundStyle(Color(.systemRed)).multilineTextAlignment(.center)
                }
                tiles(state)
                Button { onSwitchServer() } label: { Text(Strings.shared.switchServer.titleCased()) }
                    .buttonStyle(TvButtonStyle())
                    .focused($focus, equals: .switchServer)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
    }

    private func unreachable(_ state: WhoIsWatchingUiState) -> some View {
        let tried: String? = state.triedAddresses.isEmpty ? nil : Strings.shared.triedAddresses(addresses: state.triedAddresses)
        let help: String = [tried, Strings.shared.cantReachServerHelp].compactMap { $0 }.joined(separator: " ")

        return VStack(spacing: Space.s3) {
            Text(Strings.shared.cantReachServer(name: state.serverName ?? "")).tvType(TvType.title).multilineTextAlignment(.center)
            Text(help).tvType(TvType.body).foregroundStyle(Brand.inkMuted).multilineTextAlignment(.center).frame(maxWidth: 1040)
            HStack(spacing: Space.s4) {
                Button { model.refresh() } label: { Text(Strings.shared.tryAgain.titleCased()) }
                    .buttonStyle(TvButtonStyle())
                    .focused($focus, equals: .retry)
                Button { onSwitchServer() } label: { Text(Strings.shared.switchServer.titleCased()) }
                    .buttonStyle(TvButtonStyle())
            }
            .padding(.top, Space.s4)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    private func tiles(_ state: WhoIsWatchingUiState) -> some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(alignment: .top, spacing: Space.s5) {
                if state.loading {
                    ForEach(0..<skeletonTiles, id: \.self) { _ in
                        TvProfileTile(profile: Placeholders.shared.profile, opening: false).redacted(reason: .placeholder)
                    }
                } else {
                    ForEach(state.profiles, id: \.userId) { profile in
                        let opening = state.openingUserId == profile.userId
                        Button { model.profileTapped(profile) } label: { TvProfileTile(profile: profile, opening: opening) }
                            .buttonStyle(TvTileStyle(size: tileSize))
                            .disabled(state.busy)
                            .opacity(state.busy && !opening ? 0.38 : 1)
                            .focused($focus, equals: .profile(profile.userId))
                            .accessibilityLabel(
                                Strings.shared.profileTile(name: profile.name, needsPassword: profile.locked, needsPin: profile.pinRequiredToOpen, opening: opening)
                            )
                    }
                    if state.quickConnectAvailable {
                        actionTile(Strings.shared.quickConnect, systemImage: "laptopcomputer.and.iphone", busy: state.busy) { model.quickConnectTapped() }
                            .focused($focus, equals: .quickConnect)
                    }
                    actionTile(Strings.shared.otherUser, systemImage: "person.badge.plus", busy: state.busy) { model.otherUserTapped() }
                        .focused($focus, equals: .otherUser)
                }
            }
            .padding(.horizontal, tvSideMargin)
            .padding(.vertical, Space.s5)
        }
        .scrollClipDisabled()
        .focusSection()
    }

    private func actionTile(_ label: String, systemImage: String, busy: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(spacing: Space.s3) {
                Image(systemName: systemImage)
                    .font(.system(size: tileSize * 0.32, weight: .light))
                    .foregroundStyle(Brand.inkMuted)
                    .frame(width: tileSize, height: tileSize)
                    .background(RoundedRectangle(cornerRadius: Radius.card, style: .continuous).fill(Brand.surface3))
                Text(label.titleCased()).tvType(TvType.heading).foregroundStyle(Brand.ink).multilineTextAlignment(.center).lineLimit(2)
            }
            .frame(width: tileSize)
        }
        .buttonStyle(TvTileStyle(size: tileSize))
        .disabled(busy)
        .opacity(busy ? 0.38 : 1)
    }
}

private struct TvProfileTile: View {
    let profile: Profile
    let opening: Bool

    var body: some View {
        VStack(spacing: Space.s3) {
            ZStack(alignment: .bottomTrailing) {
                ZStack {
                    Rectangle().fill(Brand.avatars[Int(AvatarTint.shared.of(name: profile.name))])
                    Text(String(profile.name.prefix(1)).uppercased()).tvType(TvType.hero).foregroundStyle(Brand.ink)
                }
                .frame(width: tileSize, height: tileSize)
                .clipShape(RoundedRectangle(cornerRadius: Radius.card, style: .continuous))

                if profile.locked || profile.pinRequiredToOpen {
                    Image(systemName: "lock.fill")
                        .font(.system(size: 28, weight: .bold))
                        .foregroundStyle(Brand.ink)
                        .frame(width: 56, height: 56)
                        .background(RoundedRectangle(cornerRadius: Radius.artwork, style: .continuous).fill(Brand.scrim))
                        .padding(Space.s3)
                }
                if opening {
                    ZStack {
                        RoundedRectangle(cornerRadius: Radius.card, style: .continuous).fill(Brand.scrim)
                        ProgressView().tint(Brand.ink)
                    }
                    .frame(width: tileSize, height: tileSize)
                }
            }
            Text(profile.name).tvType(TvType.heading).foregroundStyle(Brand.ink).multilineTextAlignment(.center).lineLimit(2)
        }
        .frame(width: tileSize)
    }
}
