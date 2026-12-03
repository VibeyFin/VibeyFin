import SwiftUI
import Shared

/// One page of the Settings tree, drawn from the shared `SettingsPage`: an inset grouped list, one `Section` per group. The root and every page
/// a link opens use this same view; what a page holds is decided in `shared/`.
struct SettingsPageView: View {
    let pageId: SettingsPageId
    @ObservedObject var model: SettingsObservable
    /// Called when the session ends from here (Switch profile, a confirmed Sign out) and the app should show "Who's watching?".
    let onExit: (HomeExit) -> Void
    /// Set in the iPad split view: a link row selects its page here instead of pushing it, and the list shows the selection.
    var selection: Binding<SettingKey?>?
    /// The page open as a picker sheet over this one (a language list), if any.
    @State private var sheetPage: SettingsPageId?
    /// A row of the Home rows page was tapped and its own page opens over this one.
    @State private var openingRow = false

    var body: some View {
        let page = model.page(pageId)
        Group {
            if let page {
                // Only the sidebar's list selects rows. A selection binding on a detail page makes every row selectable, so a tap
                // highlights it instead of reaching its toggle or picker.
                if let selection {
                    List(selection: selection) { rows(of: page).themedRows() }
                        .listStyle(.insetGrouped)
                        .themedList()
                } else {
                    List { rows(of: page).themedRows() }
                        .listStyle(.insetGrouped)
                        .themedList()
                        // The Home rows page's list is always in edit mode, so its rows show their reorder handles.
                        .environment(\.editMode, .constant(holds(SettingKey.homerowseditor) || holds(SettingKey.tabseditor) || holds(SettingKey.itemsectionseditor) ? .active : .inactive))
                }
            } else {
                // Only before the first state arrives: the shared state has every page from the start.
                ZStack {
                    Brand.bg.ignoresSafeArea()
                    ProgressView().accessibilityLabel(Strings.shared.loadingPage)
                }
            }
        }
        .onAppear {
            model.start()
            model.pageOpened(pageId)
        }
        .navigationDestination(isPresented: $openingRow) { SettingsPageView(pageId: .homerow, model: model, onExit: onExit) }
        // A language was picked from the sheet: it closes.
        .onChange(of: model.state?.closePage) { _, page in
            guard let page, page == sheetPage else { return }
            model.pageClosed()
            sheetPage = nil
        }
        .sheet(isPresented: Binding(get: { sheetPage != nil }, set: { if !$0 { sheetPage = nil } })) {
            if let id = sheetPage, let sheet = model.page(id) {
                SettingsPickerSheet(page: sheet, model: model)
            }
        }
        // The page the question comes from presents it, so the sheet is never on a view covered by a pushed page: Switch profile from the
        // Profile page (its action and the Kids mode switch are there; on iPad the sidebar root has none), the rest (change, remove, set) from the PIN page. The PIN to open Settings belongs to the entry view.
        .settingsPinSheet(model) { reason in
            switch pageId {
            case .profile: return reason == .switchprofile || reason == .kidsoff
            case .kidsandpin: return reason == .changepin || reason == .removepin || reason == .choosepin
            default: return false
            }
        }
        .navigationTitle((page?.title ?? "").titleCased())
        .navigationBarTitleDisplayMode(pageId == .root && selection == nil ? .large : .inline)
        // Only the chevron, no "Back" label. The swipe from the edge still goes back.
        .toolbarRole(.editor)
        // The confirmation belongs to the page that holds Sign out, so pages above it on the stack don't bind the same state.
        .confirmationDialog(
            Strings.shared.signOutConfirmTitle,
            isPresented: Binding(
                get: { holdsSignOut && model.state?.confirmSignOut == true },
                set: { if !$0 { model.dismissSignOut() } }
            ),
            titleVisibility: .visible
        ) {
            Button(Strings.shared.signOut.titleCased(), role: .destructive) {
                // The sign-out runs on the shared application scope, so leaving can't cancel the token revoke. The way out is
                // taken once the state says Disconnected (see SettingsEntryView).
                model.confirmSignOut()
            }
        } message: {
            Text(Strings.shared.signOutConfirmMessage)
        }
        .purgeDownloadsDialog(model, isHeld: holdsPurgeDownloads)
        .resetAllDialog(model, isHeld: holds(SettingKey.resetall))
        .modifier(SettingsSearch(page: model.page(pageId), onSearch: { model.search(pageId, $0) }))
    }

    private func holds(_ key: SettingKey) -> Bool {
        guard let page = model.page(pageId) else { return false }
        return page.sections.contains { section in section.items.contains { $0.key == key } }
    }

    @ViewBuilder
    private func rows(of page: SettingsPage) -> some View {
        // A section has no id of its own: page and position are stable for a page that never reorders.
        ForEach(page.sections.enumerated().map { (id: "\(page.id.name)-\($0.offset)", section: $0.element) }, id: \.id) { entry in
            sectionView(entry.section, in: page)
        }
    }

    private var holdsPurgeDownloads: Bool {
        guard let page = model.page(pageId) else { return false }
        return page.sections.contains { section in
            section.items.contains { $0.key == SettingKey.purgedownloads }
        }
    }

    private var holdsSignOut: Bool {
        guard let page = model.page(pageId) else { return false }
        return page.sections.contains { section in
            section.items.contains { $0.key == SettingKey.signout }
        }
    }

    private static let rowListKinds: Set<CustomKind> = [.homerowseditor, .tabseditor, .itemsectionseditor, .rowlookpreview]

    /// Home's rows, the tabs, or a row's preview: sections drawn whole, from what the shared state holds for them.
    @ViewBuilder
    private func rowListSection(_ kind: CustomKind, footer: String?) -> some View {
        if kind == .rowlookpreview {
            if let entry = model.state?.homeRowLook { Section { RowLookPreview(entry: entry) } }
        } else {
            Section {
                if kind == .tabseditor {
                    HomeRowsEditor(
                        rows: model.state?.tabs ?? [],
                        actions: RowListActions(show: { model.showTab($0, $1) }, move: { model.moveTab($0, $1) }, reorder: { model.reorderTabs($0) })
                    )
                } else if kind == .itemsectionseditor {
                    HomeRowsEditor(
                        rows: model.state?.itemSections ?? [],
                        actions: RowListActions(
                            show: { model.showItemSection($0, $1) },
                            move: { model.moveItemSection($0, $1) },
                            reorder: { model.reorderItemSections($0) }
                        )
                    )
                } else {
                    HomeRowsEditor(rows: model.state?.homeRows ?? [], actions: homeRowActions)
                }
            } footer: {
                if let footer { Text(footer) }
            }
        }
    }

    private var homeRowActions: RowListActions {
        RowListActions(
            show: { model.showHomeRow($0, $1) },
            move: { model.moveHomeRow($0, $1) },
            reorder: { model.reorderHomeRows($0) },
            rename: { model.renameHomeRow($0, $1) },
            open: { id in
                model.openHomeRow(id)
                openingRow = true
            }
        )
    }

    @ViewBuilder
    private func sectionView(_ section: SettingsSection, in page: SettingsPage) -> some View {
        let items = model.items(of: section)
        if let custom = items.first as? CustomItem, items.count == 1, Self.rowListKinds.contains(custom.kind) {
            rowListSection(custom.kind, footer: section.footer)
        } else if let themes = items.first as? ChoiceItem, items.count == 1, themes.themePreviews {
            Section {
                ThemePickerGrid(item: themes) { model.choose(themes.key, $0) }
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
            } footer: {
                if let footer = section.footer { Text(footer) }
            }
        } else if !items.isEmpty {
            Section {
                // Keyed by the row's own id, so rows that share a setting (one switch per speed) stay distinct.
                ForEach(items.map { (id: model.rowId($0), item: $0) }, id: \.id) { entry in
                    SettingsItemRow(item: entry.item, page: page, model: model, selection: selection, onAction: perform) { id in
                        // The list starts whole each time it opens.
                        model.pageOpened(id)
                        sheetPage = id
                    }
                }
            } footer: {
                if let footer = section.footer { Text(footer) }
            }
        }
    }

    private func perform(_ item: ActionItem) {
        // Switch profile may first ask for the PIN, so nothing leaves here: SettingsEntryView leaves once the state is Disconnected.
        model.perform(item.key)
    }
}

extension View {
    /// "Delete downloaded files" asks first. Like Sign out's confirmation it belongs to the page that holds the row.
    /// "Reset all settings" asks first, from the page that holds its row.
    func resetAllDialog(_ model: SettingsObservable, isHeld: Bool) -> some View {
        confirmationDialog(
            Strings.shared.resetAllConfirmTitle,
            isPresented: Binding(
                get: { isHeld && model.state?.confirmResetAll == true },
                set: { if !$0 { model.dismissResetAll() } }
            ),
            titleVisibility: .visible
        ) {
            Button(Strings.shared.resetAllConfirmAction.titleCased(), role: .destructive) {
                model.confirmResetAll()
            }
        } message: {
            Text(Strings.shared.resetAllConfirmMessage)
        }
    }

    func purgeDownloadsDialog(_ model: SettingsObservable, isHeld: Bool) -> some View {
        confirmationDialog(
            Strings.shared.purgeDownloadsConfirmTitle,
            isPresented: Binding(
                get: { isHeld && model.state?.confirmPurgeDownloads == true },
                set: { if !$0 { model.dismissPurgeDownloads() } }
            ),
            titleVisibility: .visible
        ) {
            Button(Strings.shared.deleteFiles.titleCased(), role: .destructive) {
                model.confirmPurgeDownloads()
            }
        } message: {
            Text(Strings.shared.purgeDownloadsConfirmMessage)
        }
    }

    /// The PIN sheet for the prompts of the reasons `presents` accepts. Each reason is accepted by exactly one view, so two pages of the
    /// stack never bind the same sheet.
    func settingsPinSheet(_ model: SettingsObservable, _ presents: @escaping (PinReason) -> Bool) -> some View {
        sheet(isPresented: Binding(
            get: { model.state?.pinPrompt.map { presents($0.reason) } ?? false },
            set: { if !$0 { model.dismissPin() } }
        )) {
            if let prompt = model.state?.pinPrompt {
                PinSheet(
                    prompt: prompt,
                    onSubmitPin: { model.submitPin($0) },
                    onForgotPin: { model.forgotPin() },
                    onSubmitPassword: { model.submitPassword($0) },
                    onDismiss: { model.dismissPin() }
                )
            }
        }
    }
}

/// A page marked as a sheet (a language list), drawn as the picker sheet the filters use: its search field on top, one row per option.
/// Picking saves it; the shared model then asks for the sheet to close.
private struct SettingsPickerSheet: View {
    let page: SettingsPage
    @ObservedObject var model: SettingsObservable

    var body: some View {
        let items = page.visibleOnly().sections.flatMap { $0.items }
        let choice = items.compactMap { $0 as? ChoiceItem }.first
        let rows = (choice?.options ?? []).map { option in
            PickerRow(id: option.code ?? "", label: option.label, selected: option.value == choice?.value)
        }
        PickerSheetView(
            title: page.title,
            rows: rows,
            loading: false,
            message: nil,
            // Nothing matches what was typed: the page's own row says so.
            emptyText: rows.isEmpty ? items.compactMap { $0 as? InfoItem }.first?.title : nil,
            onPick: { id in
                if let choice { model.chooseLanguage(choice.key, id) }
            },
            onRetry: {},
            search: page.search.map { _ in Binding(get: { model.page(page.id)?.search ?? "" }, set: { model.search(page.id, $0) }) },
            searchHint: page.searchPrompt ?? ""
        )
    }
}

/// The search field of a page that has one and is not a picker sheet (the root): it searches every page. It is the Search tab's bar,
/// floating over the bottom of the page in a capsule of glass, the list blurred under it.
private struct SettingsSearch: ViewModifier {
    let page: SettingsPage?
    let onSearch: (String) -> Void

    func body(content: Content) -> some View {
        if let page, let query = page.search, !page.sheet {
            content.safeAreaInset(edge: .bottom) {
                SettingsSearchBar(query: query, prompt: page.searchPrompt ?? "", onChange: onSearch)
            }
        } else {
            content
        }
    }
}

/// Keeps what is typed itself and reports each change, so a slow round trip through the shared state never resets the field under
/// the cursor.
private struct SettingsSearchBar: View {
    let query: String
    let prompt: String
    let onChange: (String) -> Void
    @State private var text = ""

    var body: some View {
        HStack(spacing: Space.s2) {
            SearchBar(text: $text, prompt: prompt, onSubmit: {}, glass: true)
                .frame(height: 48)
                .padding(.horizontal, Space.s1)
                .modifier(GlassCapsule())
            if !text.isEmpty {
                Button(action: clear) {
                    Image(systemName: "xmark")
                        .font(.body.weight(.semibold))
                        .foregroundStyle(.primary)
                        .frame(width: 48, height: 48)
                }
                .buttonStyle(.plain)
                .modifier(GlassCircle())
                .accessibilityLabel(Strings.shared.clearSearch)
                .transition(.opacity)
            }
        }
        .animation(.easeOut(duration: 0.15), value: text.isEmpty)
        .padding(.horizontal, Space.s4)
        .padding(.bottom, Space.s2)
            .onAppear { text = query }
            .onChange(of: text) { _, typed in onChange(typed) }
    }

    private func clear() {
        text = ""
        UIApplication.shared.sendAction(#selector(UIResponder.resignFirstResponder), to: nil, from: nil, for: nil)
    }
}

/// The glass of the clear button beside the search: Liquid Glass on iOS 26 and later, the thin material before it.
private struct GlassCircle: ViewModifier {
    func body(content: Content) -> some View {
        if #available(iOS 26.0, *) {
            content.glassEffect(.regular.interactive(), in: .circle)
        } else {
            content.background(.ultraThinMaterial, in: Circle())
        }
    }
}

/// Liquid Glass on iOS 26 and later, the thin material before it.
private struct GlassCapsule: ViewModifier {
    func body(content: Content) -> some View {
        if #available(iOS 26.0, *) {
            content.glassEffect(.regular.interactive(), in: .capsule)
        } else {
            content.background(.ultraThinMaterial, in: Capsule())
        }
    }
}
