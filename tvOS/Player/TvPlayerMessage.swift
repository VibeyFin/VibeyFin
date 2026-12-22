import Shared
import SwiftUI

/// A video that would not play, or a lost connection: what happened and Try again. Back closes the player.
struct TvPlayerMessage: View {
    let title: String
    let message: String
    var focus: FocusState<TvPlayerFocus?>.Binding
    let onRetry: () -> Void

    var body: some View {
        VStack(spacing: Space.s4) {
            if !title.isEmpty {
                Text(title).tvType(TvType.title).foregroundStyle(Brand.onMedia).lineLimit(1)
            }
            Text(message)
                .tvType(TvType.body)
                .multilineTextAlignment(.center)
                .foregroundStyle(Brand.onMedia)
                .frame(maxWidth: 1100)
            Button(action: onRetry) { Text(Strings.shared.tryAgain.titleCased()) }
                .buttonStyle(TvButtonStyle())
                .focused(focus, equals: .retry)
        }
        .padding(.horizontal, tvSideMargin)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Brand.scrimStrong.ignoresSafeArea())
        .focusSection()
    }
}
