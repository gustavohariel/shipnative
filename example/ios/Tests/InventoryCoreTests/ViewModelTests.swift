@testable import InventoryCore
import Testing

final class Toggle: ViewModel<Toggle.State, Toggle.Action, Toggle.Message> {
    @MainActor final class State {
        var isOn = false
        var log: [String] = []
    }

    enum Action { case flip }

    enum Message: ViewModelMessage {
        case viewAction(Action)
        case confirmed
    }

    init() { super.init(state: State()) }

    override func update(state: State, message: Message) {
        switch message {
        case .viewAction(.flip):
            state.isOn.toggle()
            state.log.append("flip")
        case .confirmed:
            state.log.append("confirmed")
        }
    }
}

@MainActor
struct ViewModelTests {
    @Test func sendActionReachesUpdateAsAViewAction() {
        let toggle = Toggle()
        toggle.send(action: .flip)
        #expect(toggle.state.isOn)
        toggle.send(action: .flip)
        #expect(!toggle.state.isOn)
        #expect(toggle.state.log == ["flip", "flip"])
    }

    @Test func messagesGoThroughUpdateInTheOrderSent() {
        let toggle = Toggle()
        toggle.send(action: .flip)
        toggle.send(message: .confirmed)
        #expect(toggle.state.log == ["flip", "confirmed"])
    }
}
