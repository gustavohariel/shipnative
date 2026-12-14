import InventoryCore
import SwiftUI

struct InventoryListView: View {
    let viewModel: InventoryListViewModel

    var body: some View {
        let state = viewModel.state
        List(state.products) { product in
            Button {
                viewModel.send(action: .selectProduct(id: product.id))
            } label: {
                LabeledContent(product.name, value: "\(product.stockCount)")
            }
            .tint(.primary)
        }
        .overlay {
            switch state.status {
            case .loading where state.products.isEmpty:
                ProgressView()
            case .failed:
                ContentUnavailableView {
                    Label("Couldn't load products", systemImage: "wifi.exclamationmark")
                } actions: {
                    Button("Retry") { viewModel.send(action: .reload) }
                }
            default:
                EmptyView()
            }
        }
        .navigationTitle("Inventory")
        .toolbar {
            Button(state.sort == .name ? "Sort by stock" : "Sort by name") {
                viewModel.send(action: .toggleSort)
            }
            Button("Add", systemImage: "plus") {
                viewModel.send(action: .addProduct)
            }
        }
    }
}
