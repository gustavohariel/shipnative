import IntrospectionKit

extension SignInViewModel: IntrospectionProviding {
    public var introspectionNode: any IntrospectionNode { Introspection(viewModel: self) }

    private struct Introspection: IntrospectionNode {
        unowned let viewModel: SignInViewModel
        let name = "SignIn"

        var state: [String: JSONValue] {
            [
                "email": .string(viewModel.state.email),
                "passwordLength": .number(viewModel.state.password.count),
                "status": .string(viewModel.state.status.rawValue),
            ]
        }

        var actions: [IntrospectionAction] {
            [
                IntrospectionAction(title: "SetEmail", input: SetEmailInput.self) {
                    viewModel.send(action: .setEmail($0.email))
                },
                IntrospectionAction(title: "SetPassword", input: SetPasswordInput.self) {
                    viewModel.send(action: .setPassword($0.password))
                },
                IntrospectionAction(title: "Submit") {
                    viewModel.send(action: .submit)
                },
            ]
        }
    }
}

struct SetEmailInput: IntrospectionInput {
    static let schema: [String: JSONType] = ["email": .string]
    let email: String
}

struct SetPasswordInput: IntrospectionInput {
    static let schema: [String: JSONType] = ["password": .string]
    let password: String
}
