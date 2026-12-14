import Foundation
import Observation

public enum ModalRoute: Identifiable {
    case newProduct(NewProductViewModel)

    /// Two routes are the same when they hold the same ViewModel instance.
    public var id: ObjectIdentifier {
        switch self {
        case .newProduct(let viewModel): ObjectIdentifier(viewModel)
        }
    }
}

/// Presents routes over the tabs. While one is presented, the tabs are not on screen.
public final class ModalNavigator: ViewModel<ModalNavigator.State, ModalNavigator.Action, ModalNavigator.Message> {
    @MainActor @Observable
    public final class State {
        public internal(set) var routes: [ModalRoute] = []
    }

    public enum Action: Sendable {
        case dismiss
    }

    public enum Message: ViewModelMessage {
        case viewAction(Action)
        case present(ModalRoute)
        /// Dismisses that route only, if it is still presented.
        case dismiss(ModalRoute)
        case dismissAll
    }

    public let tabs: TabNavigator

    init(tabs: TabNavigator) {
        self.tabs = tabs
        super.init(state: State())
    }

    override func update(state: State, message: Message) {
        switch message {
        case .viewAction(.dismiss) where !state.routes.isEmpty:
            state.routes.removeLast()
        case .present(let route):
            state.routes.append(route)
        case .dismiss(let route):
            state.routes.removeAll { $0.id == route.id }
        case .dismissAll:
            state.routes.removeAll()
        default:
            break // dismiss with nothing presented
        }
    }
}
