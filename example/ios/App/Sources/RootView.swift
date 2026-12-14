import InventoryCore
import SwiftUI

struct RootView: View {
    let core: InventoryCore

    var body: some View {
        switch core.state.screen {
        case .signedOut(let viewModel)?: SignInView(viewModel: viewModel)
        case .signedIn(let home)?: ModalNavigatorView(navigator: home.modal)
        case nil: EmptyView()
        }
    }
}
