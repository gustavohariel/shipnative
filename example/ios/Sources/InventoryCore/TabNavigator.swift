import Foundation
import Observation

/// One stack per tab. Switching tabs leaves each stack as it was.
public final class TabNavigator: ViewModel<TabNavigator.State, TabNavigator.Action, TabNavigator.Message> {
    public enum Tab: String, CaseIterable, Decodable, Sendable {
        case inventory, settings
    }

    @MainActor @Observable
    public final class State {
        public let tabs = Tab.allCases
        public internal(set) var selected = Tab.inventory
    }

    public enum Action: Sendable {
        case selectTab(Tab)
    }

    public enum Message: ViewModelMessage {
        case viewAction(Action)
    }

    public let inventory: StackNavigator
    public let settings: StackNavigator

    init(inventory: StackNavigator, settings: StackNavigator) {
        self.inventory = inventory
        self.settings = settings
        super.init(state: State())
    }

    public func stack(for tab: Tab) -> StackNavigator {
        switch tab {
        case .inventory: inventory
        case .settings: settings
        }
    }

    override func update(state: State, message: Message) {
        switch message {
        case .viewAction(.selectTab(let tab)):
            state.selected = tab
        }
    }
}
