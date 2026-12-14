import InventoryCore
import SwiftUI

struct NewProductView: View {
    let viewModel: NewProductViewModel

    var body: some View {
        Form {
            TextField("Name", text: name)
            Button("Create") { viewModel.send(action: .create) }
            if viewModel.state.status == .failed {
                Label("Could not create the product", systemImage: "exclamationmark.triangle")
            }
        }
        .navigationTitle("New product")
    }

    private var name: Binding<String> {
        Binding(get: { viewModel.state.name }, set: { viewModel.send(action: .setName($0)) })
    }
}
