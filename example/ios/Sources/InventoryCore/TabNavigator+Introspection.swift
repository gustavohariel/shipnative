import IntrospectionKit

extension TabNavigator: IntrospectionProviding {
    public var introspectionNode: any IntrospectionNode { Introspection(viewModel: self) }

    /// Lends `selectTab` to the selected tab's stack, which is its child.
    private struct Introspection: IntrospectionNode {
        unowned let viewModel: TabNavigator
        let name = "TabNavigator"

        var state: [String: JSONValue] {
            [
                "tabs": .array(viewModel.state.tabs.map { .string($0.rawValue) }),
                "selected": .string(viewModel.state.selected.rawValue),
            ]
        }

        var actions: [IntrospectionAction] {
            [
                IntrospectionAction(title: "selectTab", input: SelectTabInput.self) {
                    viewModel.send(action: .selectTab($0.tab))
                },
            ]
        }

        var child: (any IntrospectionNode)? {
            viewModel.stack(for: viewModel.state.selected).introspectionNode
        }
    }
}

/// A tab that does not exist fails to decode, so the session refuses it.
struct SelectTabInput: IntrospectionInput {
    static let schema: [String: JSONType] = ["tab": .string]
    let tab: TabNavigator.Tab
}
