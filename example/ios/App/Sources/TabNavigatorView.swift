import InventoryCore
import SwiftUI

struct TabNavigatorView: View {
    let navigator: TabNavigator

    var body: some View {
        TabView(selection: selected) {
            ForEach(navigator.state.tabs, id: \.self) { tab in
                StackNavigatorView(navigator: navigator.stack(for: tab))
                    .tabItem {
                        Label(tab.rawValue.capitalized, systemImage: tab == .inventory ? "shippingbox" : "gearshape")
                    }
                    .tag(tab)
            }
        }
    }

    /// Picking a tab in the tab bar becomes `selectTab`.
    private var selected: Binding<TabNavigator.Tab> {
        Binding(
            get: { navigator.state.selected },
            set: { navigator.send(action: .selectTab($0)) }
        )
    }
}
