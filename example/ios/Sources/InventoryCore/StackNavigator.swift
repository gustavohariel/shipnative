import Foundation
import Observation

public enum Route: Hashable {
    case inventoryList(InventoryListViewModel)
    case inventoryDetail(InventoryDetailViewModel)
    case settings(SettingsViewModel)

    /// Two routes are equal when they hold the same ViewModel instance.
    private var id: ObjectIdentifier {
        switch self {
        case .inventoryList(let viewModel): ObjectIdentifier(viewModel)
        case .inventoryDetail(let viewModel): ObjectIdentifier(viewModel)
        case .settings(let viewModel): ObjectIdentifier(viewModel)
        }
    }

    public static func == (lhs: Route, rhs: Route) -> Bool { lhs.id == rhs.id }
    public func hash(into hasher: inout Hasher) { hasher.combine(id) }
}

public final class StackNavigator: ViewModel<StackNavigator.State, StackNavigator.Action, StackNavigator.Message> {
    @MainActor @Observable
    public final class State {
        public internal(set) var routes: [Route] = []
    }

    public enum Action: Sendable {
        case goBack
    }

    public enum Message: ViewModelMessage {
        case viewAction(Action)
        case push(Route)
        case popToRoot
    }

    init() {
        super.init(state: State())
    }

    override func update(state: State, message: Message) {
        switch message {
        case .viewAction(.goBack) where state.routes.count > 1:
            state.routes.removeLast()
        case .push(let route):
            state.routes.append(route)
        case .popToRoot:
            state.routes = Array(state.routes.prefix(1))
        default:
            break // goBack at the root
        }
    }
}
