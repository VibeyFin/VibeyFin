import SwiftUI

/// A labelled field: the label sits above it. The system keyboard opens on select.
struct TvTextField: View {
    let label: String
    @Binding var text: String
    var isSecure: Bool = false
    var isError: Bool = false
    var onSubmit: () -> Void = {}

    var body: some View {
        VStack(alignment: .leading, spacing: Space.s2) {
            Text(label).tvType(TvType.meta).foregroundStyle(Brand.inkMuted)
            field
                .autocorrectionDisabled()
                .onSubmit(onSubmit)
                .overlay(RoundedRectangle(cornerRadius: Radius.card, style: .continuous).stroke(Color(.systemRed), lineWidth: isError ? 3 : 0))
        }
    }

    @ViewBuilder
    private var field: some View {
        if isSecure {
            SecureField("", text: $text)
        } else {
            TextField("", text: $text).keyboardType(.URL)
        }
    }
}
