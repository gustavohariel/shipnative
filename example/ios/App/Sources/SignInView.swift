import InventoryCore
import SwiftUI

struct SignInView: View {
    let viewModel: SignInViewModel

    var body: some View {
        NavigationStack {
            Form {
                TextField("Email", text: email)
                    .keyboardType(.emailAddress)
                    .textContentType(.username)
                    .textInputAutocapitalization(.never)
                SecureField("Password", text: password)
                    .textContentType(.password)
                Button("Sign in") { viewModel.send(action: .submit) }
                if viewModel.state.status == .failed {
                    Label("Could not sign in", systemImage: "exclamationmark.triangle")
                }
            }
            .navigationTitle("Sign in")
        }
    }

    private var email: Binding<String> {
        Binding(get: { viewModel.state.email }, set: { viewModel.send(action: .setEmail($0)) })
    }

    private var password: Binding<String> {
        Binding(get: { viewModel.state.password }, set: { viewModel.send(action: .setPassword($0)) })
    }
}
