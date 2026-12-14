import InventoryCore
import SwiftUI

struct ModalNavigatorView: View {
    let navigator: ModalNavigator

    var body: some View {
        TabNavigatorView(navigator: navigator.tabs)
            .sheet(item: presented) { route in
                NavigationStack {
                    Group {
                        switch route {
                        case .newProduct(let viewModel): NewProductView(viewModel: viewModel)
                        }
                    }
                    .toolbar {
                        ToolbarItem(placement: .cancellationAction) {
                            Button("Cancel") { navigator.send(action: .dismiss) }
                        }
                    }
                }
            }
    }

    /// The top presented route. SwiftUI sets it to nil when the user swipes the sheet away; that becomes `dismiss`.
    private var presented: Binding<ModalRoute?> {
        Binding(
            get: { navigator.state.routes.last },
            set: { route in
                if route == nil { navigator.send(action: .dismiss) }
            }
        )
    }
}
