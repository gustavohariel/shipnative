import IntrospectionKit

extension ModalNavigator: IntrospectionProviding {
    public var introspectionNode: any IntrospectionNode { Introspection(viewModel: self) }

    /// Lends `dismiss`. Its child is the top presented route, or the tabs when nothing is presented.
    private struct Introspection: IntrospectionNode {
        unowned let viewModel: ModalNavigator
        let name = "ModalNavigator"

        var state: [String: JSONValue] {
            ["routes": .array(viewModel.state.routes.map { .string($0.introspectionNode.name) })]
        }

        var actions: [IntrospectionAction] {
            [
                IntrospectionAction(title: "dismiss") {
                    viewModel.send(action: .dismiss)
                },
            ]
        }

        var child: (any IntrospectionNode)? {
            viewModel.state.routes.last?.introspectionNode ?? viewModel.tabs.introspectionNode
        }
    }
}

extension ModalRoute {
    @MainActor
    var introspectionNode: any IntrospectionNode {
        switch self {
        case .newProduct(let viewModel): viewModel.introspectionNode
        }
    }
}
