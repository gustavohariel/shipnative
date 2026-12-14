import IntrospectionKit

extension InventoryCore: IntrospectionProviding {
    public var introspectionNode: any IntrospectionNode { Introspection(core: self) }

    /// Lends `openLink`, so the CLI can do what the OS does when it hands the app a link.
    private struct Introspection: IntrospectionNode {
        unowned let core: InventoryCore
        let name = "InventoryCore"
        let state: [String: JSONValue] = [:]

        var actions: [IntrospectionAction] {
            [
                IntrospectionAction(title: "openLink", input: OpenLinkInput.self) {
                    core.send(action: .openLink(url: $0.url))
                },
            ]
        }

        var child: (any IntrospectionNode)? {
            switch core.state.screen {
            case .signedOut(let viewModel)?: viewModel.introspectionNode
            case .signedIn(let home)?: home.modal.introspectionNode
            case nil: nil
            }
        }
    }
}

struct OpenLinkInput: IntrospectionInput {
    static let schema: [String: JSONType] = ["url": .string]
    let url: String
}
