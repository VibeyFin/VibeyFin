import SwiftUI
import Shared

extension EnvironmentValues {
    /// A library show's Seerr title, while the page can ask Seerr for its missing seasons.
    @Entry var seerrRequestMore: SeerrTitleObservable?
}

struct SeerrRequestMoreButton: View {
    @ObservedObject var model: SeerrTitleObservable

    var body: some View {
        if model.state?.canRequest == true {
            Button { model.request() } label: {
                Label(Strings.shared.seerrRequestMoreSeasons.titleCased(), systemImage: "plus")
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(.primary)
                    .frame(minHeight: 44)
                    .contentShape(Rectangle())
            }
            .buttonStyle(PressableButtonStyle())
        }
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
