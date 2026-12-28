import SwiftUI
import Shared

private enum AddServerFocus: Hashable {
    case saved(String)
    case address
}

/// Saved servers, then the address field. Apple TV has no network search. A server that connects is saved at once.
struct TvAddServerView: View {
    @StateObject private var servers = ServersObservable()
    @StateObject private var addServer = AddServerObservable(initialAddress: nil, saveOnConnect: true)
    @FocusState private var focus: AddServerFocus?

    let onOpenServer: (String) -> Void

    private var address: Binding<String> {
        Binding(get: { addServer.state?.address ?? "" }, set: { addServer.setAddress($0) })
    }

    var body: some View {
        let saved: [ServerRow] = servers.state?.servers ?? []
        let step: AddServerStep? = addServer.state?.step
        let failed: AddServerStepFailed? = step as? AddServerStepFailed
        let busy: Bool = step is AddServerStepChecking || addServer.state?.saving == true || addServer.state?.savedServerId != nil

        VStack(spacing: Space.s4) {
            Text(Strings.shared.addServer.titleCased()).tvType(TvType.title)

            ForEach(saved, id: \.server.id) { row in
                TvRow(title: row.server.name, subtitle: row.server.addresses.first) { onOpenServer(row.server.id) }
                    .focused($focus, equals: .saved(row.server.id))
            }

            TvTextField(label: Strings.shared.serverAddress, text: address, isError: failed != nil, onSubmit: { addServer.connect() })
                .focused($focus, equals: .address)
            Text(failed?.message ?? Strings.shared.serverAddressHelp)
                .tvType(TvType.meta)
                .foregroundStyle(failed == nil ? Brand.inkMuted : Color(.systemRed))
                .frame(maxWidth: .infinity, alignment: .leading)

            Button { addServer.connect() } label: {
                Text((busy ? Strings.shared.connecting : Strings.shared.addServer).titleCased())
            }
            .buttonStyle(TvButtonStyle())
            .disabled(addServer.state?.canConnect != true)
        }
        .frame(maxWidth: 880)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Brand.bg.ignoresSafeArea())
        .onAppear {
            servers.start()
            addServer.start()
        }
        .onChange(of: saved.first?.server.id) { _, first in
            focus = first.map { .saved($0) } ?? .address
        }
        .onChange(of: addServer.state?.savedServerId) { _, id in
            if let id { onOpenServer(id) }
        }
        .defaultFocus($focus, saved.first.map { .saved($0.server.id) } ?? .address)
    }
}
