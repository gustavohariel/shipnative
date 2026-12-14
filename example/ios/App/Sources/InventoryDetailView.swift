import InventoryCore
import SwiftUI

struct InventoryDetailView: View {
    let viewModel: InventoryDetailViewModel

    var body: some View {
        let state = viewModel.state
        Form {
            LabeledContent("In stock") {
                TextField("Quantity", value: quantity, format: .number)
                    .keyboardType(.numberPad)
                    .multilineTextAlignment(.trailing)
            }
            Stepper("Adjust") {
                viewModel.send(action: .increment)
            } onDecrement: {
                viewModel.send(action: .decrement)
            }
            Button("Save") { viewModel.send(action: .save) }
            if state.isSaved {
                Label("Saved", systemImage: "checkmark.circle")
            }
            if state.saveFailed {
                Label("Could not save", systemImage: "exclamationmark.triangle")
            }
        }
        .navigationTitle("Product \(state.productId)")
    }

    private var quantity: Binding<Int> {
        Binding(
            get: { viewModel.state.stockCount },
            set: { viewModel.send(action: .setQuantity($0)) }
        )
    }
}
