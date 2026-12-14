import InventoryCore
import SwiftUI

struct SettingsView: View {
    let viewModel: SettingsViewModel

    var body: some View {
        Form {
            LabeledContent("Signed in as", value: viewModel.state.email)
            Button("Sign out", role: .destructive) { viewModel.send(action: .signOut) }
        }
        .navigationTitle("Settings")
    }
}
