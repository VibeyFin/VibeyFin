import SwiftUI
import UIKit

/// The system's search field on its own, with no fill, no Cancel and no clear button: `GlassSearchField` draws the glass around it
/// and the clear button beside it.
struct SearchBar: UIViewRepresentable {
    @Binding var text: String
    let prompt: String
    let onSubmit: () -> Void

    func makeUIView(context: Context) -> UISearchBar {
        let bar = UISearchBar()
        bar.searchBarStyle = .minimal
        bar.autocapitalizationType = .none
        bar.returnKeyType = .search
        bar.backgroundImage = UIImage()
        bar.setSearchFieldBackgroundImage(UIImage(), for: .normal)
        bar.searchTextField.clearButtonMode = .never
        bar.delegate = context.coordinator
        return bar
    }

    func updateUIView(_ bar: UISearchBar, context: Context) {
        context.coordinator.parent = self
        if bar.text != text {
            bar.text = text
            bar.resignFirstResponder()
        }
        bar.placeholder = prompt
    }

    func makeCoordinator() -> Coordinator { Coordinator(self) }

    final class Coordinator: NSObject, UISearchBarDelegate {
        var parent: SearchBar

        init(_ parent: SearchBar) { self.parent = parent }

        func searchBar(_ bar: UISearchBar, textDidChange text: String) { parent.text = text }

        func searchBarSearchButtonClicked(_ bar: UISearchBar) {
            parent.onSubmit()
            bar.resignFirstResponder()
        }
    }
}
