import IntrospectionKit

extension NewProductViewModel: IntrospectionProviding {
    public var introspectionNode: any IntrospectionNode { Introspection(viewModel: self) }

    private struct Introspection: IntrospectionNode {
        unowned let viewModel: NewProductViewModel
        let name = "NewProduct"

        var state: [String: JSONValue] {
            [
                "name": .string(viewModel.state.name),
                "status": .string(viewModel.state.status.rawValue),
            ]
        }

        var actions: [IntrospectionAction] {
            [
                IntrospectionAction(title: "SetName", input: SetNameInput.self) {
                    viewModel.send(action: .setName($0.name))
                },
                IntrospectionAction(title: "Create") {
                    viewModel.send(action: .create)
                },
            ]
        }
    }
}

struct SetNameInput: IntrospectionInput {
    static let schema: [String: JSONType] = ["name": .string]
    let name: String
}
