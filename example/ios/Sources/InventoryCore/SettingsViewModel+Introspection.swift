import IntrospectionKit

extension SettingsViewModel: IntrospectionProviding {
    public var introspectionNode: any IntrospectionNode { Introspection(viewModel: self) }

    private struct Introspection: IntrospectionNode {
        unowned let viewModel: SettingsViewModel
        let name = "Settings"

        var state: [String: JSONValue] {
            ["email": .string(viewModel.state.email)]
        }

        var actions: [IntrospectionAction] {
            [
                IntrospectionAction(title: "SignOut") {
                    viewModel.send(action: .signOut)
                },
            ]
        }
    }
}
