import SwiftUI
import Shared

private let expiredOpacity: Double = 0.5

private enum QuickConnectFocus: Hashable {
    case primary
}

/// The code to approve in a phone app signed in to the server; Menu stops waiting.
struct TvQuickConnectView: View {
    let sheet: SignInSheetQuickConnect
    let onNewCode: () -> Void
    let onUsePassword: () -> Void

    @FocusState private var focus: QuickConnectFocus?

    private var expired: Bool { sheet.stop == QuickConnectStop.expired }

    var body: some View {
        VStack(spacing: Space.s5) {
            Text(Strings.shared.quickConnect.titleCased()).tvType(TvType.title)

            if sheet.approved {
                approved
            } else if sheet.stop == QuickConnectStop.off {
                Text(sheet.message ?? "").tvType(TvType.body).multilineTextAlignment(.center)
                Button(action: onUsePassword) { Text(Strings.shared.signInWithPassword.titleCased()) }
                    .buttonStyle(TvButtonStyle())
                    .focused($focus, equals: .primary)
            } else {
                Text(Strings.shared.quickConnectLead).tvType(TvType.body).foregroundStyle(Brand.inkMuted)
                steps
                code
                if sheet.stop != nil {
                    Text(sheet.message ?? "").tvType(TvType.body).foregroundStyle(Color(.systemRed)).multilineTextAlignment(.center)
                    HStack(spacing: Space.s5) {
                        Button(action: onNewCode) { Text((expired ? Strings.shared.quickConnectNewCode : Strings.shared.tryAgain).titleCased()) }
                            .buttonStyle(TvButtonStyle())
                            .focused($focus, equals: .primary)
                        Button(action: onUsePassword) { Text(Strings.shared.signInWithPassword.titleCased()) }
                            .buttonStyle(TvButtonStyle())
                    }
                } else {
                    waiting(sheet.status ?? Strings.shared.quickConnectGettingCode)
                    Button(action: onUsePassword) { Text(Strings.shared.signInWithPassword.titleCased()) }
                        .buttonStyle(TvButtonStyle())
                        .focused($focus, equals: .primary)
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .defaultFocus($focus, .primary)
    }

    private var steps: some View {
        VStack(alignment: .leading, spacing: Space.s2) {
            ForEach(Array(Strings.shared.quickConnectSteps.enumerated()), id: \.offset) { index, step in
                Text("\(index + 1). \(step)").tvType(TvType.body)
            }
        }
    }

    private var code: some View {
        Text(sheet.shownCode ?? Strings.shared.quickConnectGettingCode)
            .tvType(sheet.shownCode == nil ? TvType.body : TvType.code)
            .monospacedDigit()
            .tracking(8)
            .strikethrough(expired)
            .foregroundStyle(expired || sheet.shownCode == nil ? Brand.inkMuted.opacity(expiredOpacity) : Brand.ink)
            .accessibilityLabel(sheet.spokenCode ?? "")
    }

    private var approved: some View {
        VStack(spacing: Space.s3) {
            Image(systemName: "checkmark").font(.system(size: 64, weight: .bold))
            Text(Strings.shared.quickConnectApproved.titleCased()).tvType(TvType.title)
            waiting(Strings.shared.quickConnectSigningIn)
        }
    }

    private func waiting(_ text: String) -> some View {
        HStack(spacing: Space.s3) {
            ProgressView()
            Text(text).tvType(TvType.body).monospacedDigit().foregroundStyle(Brand.inkMuted)
        }
    }
}
