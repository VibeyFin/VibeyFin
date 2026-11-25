import SwiftUI
import Shared

/// Every row of Home, dragged by its handle to reorder (the page's list is in edit mode), with a switch to show it and a menu to move or
/// rename it; renaming asks for the name in an alert. The menu's Move up and Move down do the same for VoiceOver. Tapping a row's title
/// opens its own page.
struct HomeRowsEditor: View {
    let rows: [HomeRowEntry]
    @ObservedObject var model: SettingsObservable
    /// A row's title was tapped: its page is about it now and should open.
    let onOpenRow: (String) -> Void

    @State private var renaming: HomeRowEntry?
    @State private var name = ""

    var body: some View {
        ForEach(rows, id: \.id) { row in
            HStack(spacing: Space.s3) {
                // A button, not a link: the list is in edit mode, where links don't open
                Button { onOpenRow(row.id) } label: {
                    HStack {
                        Text(row.title).foregroundStyle(.primary)
                        Spacer(minLength: Space.s2)
                        Image(systemName: "chevron.right")
                            .font(.footnote.weight(.semibold))
                            .foregroundStyle(.tertiary)
                    }
                    .contentShape(Rectangle())
                }
                .buttonStyle(.borderless)
                Toggle(row.title, isOn: Binding(get: { row.shown }, set: { model.showHomeRow(row.id, $0) }))
                    .labelsHidden()
                    .tint(Brand.spark)
                Menu {
                    Button(Strings.shared.homeRowsMoveUp.titleCased()) { model.moveHomeRow(row.id, up: true) }.disabled(!row.canMoveUp)
                    Button(Strings.shared.homeRowsMoveDown.titleCased()) { model.moveHomeRow(row.id, up: false) }.disabled(!row.canMoveDown)
                    if row.canRename {
                        Button(Strings.shared.homeRowsRename.titleCased()) {
                            name = row.title
                            renaming = row
                        }
                    }
                    if row.name != nil {
                        Button(Strings.shared.homeRowsResetName.titleCased()) { model.renameHomeRow(row.id, "") }
                    }
                } label: {
                    Image(systemName: "ellipsis.circle")
                        .font(.body)
                        .foregroundStyle(.secondary)
                        .frame(minWidth: 44, minHeight: 44)
                        .contentShape(Rectangle())
                }
                .accessibilityLabel(Strings.shared.homeRowsActions(row: row.title))
            }
        }
        .onMove { from, to in
            var ids = rows.map(\.id)
            ids.move(fromOffsets: from, toOffset: to)
            model.reorderHomeRows(ids)
        }
        .alert(
            Strings.shared.homeRowsRenameTitle.titleCased(),
            isPresented: Binding(get: { renaming != nil }, set: { if !$0 { renaming = nil } })
        ) {
            TextField("", text: $name)
            Button(Strings.shared.cancel.titleCased(), role: .cancel) { renaming = nil }
            Button(Strings.shared.homeRowsRenameSave.titleCased()) {
                if let row = renaming { model.renameHomeRow(row.id, name) }
                renaming = nil
            }
        }
    }
}
