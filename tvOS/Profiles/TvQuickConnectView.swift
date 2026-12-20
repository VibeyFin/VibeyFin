import SwiftUI
import Shared

private let expiredOpacity: Double = 0.5
private let scanCardWidth: CGFloat = 440
private let enterCardWidth: CGFloat = 940

private enum QuickConnectFocus: Hashable {
    case primary
}

/// The code to approve in a phone app signed in to the server; Menu stops waiting.
struct TvQuickConnectView: View {
    let sheet: SignInSheetQuickConnect
    let serverName: String?
    let onNewCode: () -> Void
    let onUsePassword: () -> Void

    @FocusState private var focus: QuickConnectFocus?

    private var expired: Bool { sheet.stop == QuickConnectStop.expired }

    var body: some View {
        VStack(spacing: Space.s5) {
            if let serverName { Text(serverName).tvType(TvType.meta).foregroundStyle(Brand.inkMuted).lineLimit(1) }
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
                stepsAndScan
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

    private var stepsAndScan: some View {
        HStack(alignment: .top, spacing: Space.s5) {
            if let link = sheet.link { scanCard(link) }
            enterCard
        }
        .fixedSize(horizontal: false, vertical: true)
    }

    private func scanCard(_ link: String) -> some View {
        VStack(spacing: Space.s4) {
            TvQrCode(text: link)
            Text(Strings.shared.quickConnectScan).tvType(TvType.body).multilineTextAlignment(.center)
        }
        .frame(width: scanCardWidth)
        .frame(maxHeight: .infinity)
        .modifier(CardBackground())
    }

    private var enterCard: some View {
        VStack(alignment: .leading, spacing: Space.s3) {
            Text(Strings.shared.quickConnectOrEnterCode).tvType(TvType.meta).foregroundStyle(Brand.inkMuted)
            code
            steps
        }
        .frame(width: enterCardWidth, alignment: .leading)
        .frame(maxHeight: .infinity)
        .modifier(CardBackground())
    }

    private var steps: some View {
        VStack(alignment: .leading, spacing: Space.s2) {
            ForEach(Array(Strings.shared.quickConnectSteps.enumerated()), id: \.offset) { index, step in
                Text("\(index + 1). \(step)").tvType(TvType.body).foregroundStyle(Brand.inkMuted)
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

private struct CardBackground: ViewModifier {
    func body(content: Content) -> some View {
        content
            .padding(.horizontal, Space.s6)
            .padding(.vertical, Space.s5)
            .background(Brand.surface1, in: RoundedRectangle(cornerRadius: Radius.card, style: .continuous))
    }
}
