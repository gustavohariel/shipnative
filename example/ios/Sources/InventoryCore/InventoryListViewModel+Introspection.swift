import IntrospectionKit

extension InventoryListViewModel: IntrospectionProviding {
    public var introspectionNode: any IntrospectionNode { Introspection(viewModel: self) }

    private struct Introspection: IntrospectionNode {
        unowned let viewModel: InventoryListViewModel
        let name = "InventoryList"

        var state: [String: JSONValue] {
            [
                "status": .string(viewModel.state.status.rawValue),
                "products": .array(viewModel.state.products.map { product in
                    .object([
                        "id": .string(product.id),
                        "name": .string(product.name),
                        "stockCount": .number(product.stockCount),
                    ])
                }),
                "sort": .string(viewModel.state.sort.rawValue),
            ]
        }

        var actions: [IntrospectionAction] {
            [
                IntrospectionAction(title: "Reload") {
                    viewModel.send(action: .reload)
                },
                IntrospectionAction(title: "SelectProduct", input: SelectProductInput.self) {
                    viewModel.send(action: .selectProduct(id: $0.id))
                },
                IntrospectionAction(title: "ToggleSort") {
                    viewModel.send(action: .toggleSort)
                },
                IntrospectionAction(title: "AddProduct") {
                    viewModel.send(action: .addProduct)
                },
            ]
        }
    }
}

struct SelectProductInput: IntrospectionInput {
    static let schema: [String: JSONType] = ["id": .string]
    let id: String
}
