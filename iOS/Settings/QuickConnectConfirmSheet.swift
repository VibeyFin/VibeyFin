import SwiftUI
import Shared

private let codeGroupLength: Int = 3

struct QuickConnectConfirmSheet: View {
    let code: String

    @StateObject private var model = ApproveQuickConnectObservable()
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        VStack(alignment: .leading, spacing: Space.s4) {
            Text(Strings.shared.quickConnectConfirmTitle.titleCased())
                .font(.title2.weight(.semibold))
            if let state = model.state {
                Text(Strings.shared.quickConnectConfirmLead(code: spacedCode, name: state.profileName))
                    .font(.body)
                    .foregroundStyle(.secondary)
                feedback(state)
                actions(state)
            }
        }
        .padding(Space.s5)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .background(Brand.bg.ignoresSafeArea())
        .presentationDetents([.medium])
        .presentationDragIndicator(.visible)
        .onAppear {
            model.start()
            model.setCode(code)
        }
    }

    private var spacedCode: String {
        "\(code.prefix(codeGroupLength)) \(code.dropFirst(codeGroupLength))"
    }

    @ViewBuilder
    private func feedback(_ state: ApproveQuickConnectUiState) -> some View {
        if let error = state.error {
            FieldError(message: error)
        } else if let done = state.done {
            Label(done, systemImage: "checkmark")
                .font(.body)
                .onAppear { UIAccessibility.post(notification: .announcement, argument: done) }
        }
    }

    @ViewBuilder
    private func actions(_ state: ApproveQuickConnectUiState) -> some View {
        if state.done == nil {
            PrimaryButton(Strings.shared.quickConnectApprove, busyTitle: Strings.shared.quickConnectApproving, busy: state.approving) {
                model.approve()
            }
            .disabled(!state.canApprove && !state.approving)
            Button(Strings.shared.cancel.titleCased(), role: .cancel) { dismiss() }
                .frame(maxWidth: .infinity)
        } else {
            PrimaryButton(Strings.shared.done) { dismiss() }
        }
    }
}
