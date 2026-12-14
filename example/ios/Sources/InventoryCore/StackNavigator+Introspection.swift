import IntrospectionKit

extension StackNavigator: IntrospectionProviding {
    public var introspectionNode: any IntrospectionNode { Introspection(viewModel: self) }

    /// Lends `goBack` to the route on top, which is its child.
    private struct Introspection: IntrospectionNode {
        unowned let viewModel: StackNavigator
        let name = "StackNavigator"

        var state: [String: JSONValue] {
            ["routes": .array(viewModel.state.routes.map { .string($0.introspectionNode.name) })]
        }

        var actions: [IntrospectionAction] {
            [
                IntrospectionAction(title: "goBack") {
                    viewModel.send(action: .goBack)
                },
            ]
        }

        var child: (any IntrospectionNode)? {
            viewModel.state.routes.last?.introspectionNode
        }
    }
}

extension Route {
    @MainActor
    var introspectionNode: any IntrospectionNode {
        switch self {
        case .inventoryList(let viewModel): viewModel.introspectionNode
        case .inventoryDetail(let viewModel): viewModel.introspectionNode
        case .settings(let viewModel): viewModel.introspectionNode
        }
    }
}
