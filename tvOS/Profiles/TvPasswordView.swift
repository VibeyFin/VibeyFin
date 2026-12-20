import SwiftUI
import Shared

private enum PasswordFocus: Hashable {
    case username
    case password
}

/// Password for a profile, or username and password for Other user. Menu returns to the profiles.
struct TvPasswordView: View {
    let sheet: SignInSheet
    let state: WhoIsWatchingUiState
    let onSubmitPassword: (String) -> Void
    let onSubmitOtherUser: (String, String) -> Void
    let onQuickConnect: () -> Void

    @State private var username: String = ""
    @State private var password: String = ""
    @FocusState private var focus: PasswordFocus?

    private var profile: Profile? { (sheet as? SignInSheetPassword)?.profile }
    private var canSubmit: Bool {
        !state.signingIn && (profile != nil || !username.trimmingCharacters(in: .whitespaces).isEmpty)
    }

    var body: some View {
        VStack(spacing: Space.s4) {
            Text(profile.map { Strings.shared.signInAs(name: $0.name) } ?? Strings.shared.signInAsAnotherUser).tvType(TvType.title)
            if let notice = state.sheetNotice {
                Text(notice).tvType(TvType.body).foregroundStyle(Brand.inkMuted).multilineTextAlignment(.center)
            }
            VStack(spacing: Space.s3) {
                if profile == nil {
                    TvTextField(label: Strings.shared.username, text: $username, isError: state.error != nil)
                        .focused($focus, equals: .username)
                }
                TvTextField(label: Strings.shared.password, text: $password, isSecure: true, isError: state.error != nil, onSubmit: submit)
                    .focused($focus, equals: .password)
                if let error = state.error {
                    Text(error).tvType(TvType.meta).foregroundStyle(Color(.systemRed)).frame(maxWidth: .infinity, alignment: .leading)
                }
            }
            .frame(maxWidth: 880)

            Button(action: submit) { Text((state.signingIn ? Strings.shared.signingIn : Strings.shared.signIn).titleCased()) }
                .buttonStyle(TvButtonStyle())
                .disabled(!canSubmit)
            if state.quickConnectAvailable {
                Button(action: onQuickConnect) { Text(Strings.shared.useQuickConnectInstead.titleCased()) }
                    .buttonStyle(TvButtonStyle())
            }
            Text(Strings.shared.passwordNotKept).tvType(TvType.meta).foregroundStyle(Brand.inkMuted)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .defaultFocus($focus, profile == nil ? .username : .password)
    }

    private func submit() {
        guard canSubmit else { return }
        if profile != nil {
            onSubmitPassword(password)
        } else {
            onSubmitOtherUser(username, password)
        }
    }
}
