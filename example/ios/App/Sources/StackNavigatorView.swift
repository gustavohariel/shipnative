import InventoryCore
import SwiftUI

struct StackNavigatorView: View {
    let navigator: StackNavigator

    var body: some View {
        NavigationStack(path: path) {
            if let root = navigator.state.routes.first {
                RouteView(route: root)
                    .navigationDestination(for: Route.self) { RouteView(route: $0) }
            }
        }
    }

    /// The routes above the root. SwiftUI shortens this on Back or a swipe; that becomes `goBack`.
    private var path: Binding<[Route]> {
        Binding(
            get: { Array(navigator.state.routes.dropFirst()) },
            set: { path in
                for _ in 0..<max(0, navigator.state.routes.count - 1 - path.count) {
                    navigator.send(action: .goBack)
                }
            }
        )
    }
}

struct RouteView: View {
    let route: Route

    var body: some View {
        switch route {
        case .inventoryList(let viewModel): InventoryListView(viewModel: viewModel)
        case .inventoryDetail(let viewModel): InventoryDetailView(viewModel: viewModel)
        case .settings(let viewModel): SettingsView(viewModel: viewModel)
        }
    }
}
