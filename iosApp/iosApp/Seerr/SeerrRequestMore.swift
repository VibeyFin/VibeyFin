import SwiftUI
import Shared

extension EnvironmentValues {
    /// A library show's Seerr title, while the page can ask Seerr for its missing seasons.
    @Entry var seerrRequestMore: SeerrTitleObservable?
}

struct SeerrRequestMoreButton: View {
    @ObservedObject var model: SeerrTitleObservable
    let width: CGFloat

    var body: some View {
        // Beside Play, which stays the one white button; a skeleton of itself while Seerr is asked.
        if model.state?.loading ?? true {
            button.skeleton()
        } else if model.state?.canRequest == true {
            button
        }
    }

    private var button: some View {
        Button { model.request() } label: {
            Image(systemName: "plus").frame(maxWidth: .infinity)
        }
        .buttonStyle(.bordered)
        .buttonBorderShape(.capsule)
        .controlSize(.large)
        .tint(Brand.lineStrong)
        .foregroundStyle(.primary)
        .frame(width: width)
        .accessibilityLabel(Strings.shared.seerrRequestMoreSeasons)
    }
}

struct SeerrRequestMoreSheet: View {
    @ObservedObject var model: SeerrTitleObservable
    let onNotice: (String) -> Void

    var body: some View {
        Color.clear
            .onChange(of: model.state?.notice) { _, shown in
                guard let shown else { return }
                model.noticeShown()
                onNotice(shown.text)
            }
            .sheet(isPresented: Binding(get: { model.state?.picker != nil }, set: { if !$0 { model.pickerDismiss() } })) {
                if let picker = model.state?.picker {
                    SeerrSeasonPickerView(picker: picker, sending: model.state?.sending == true, model: model)
                }
            }
    }
}
