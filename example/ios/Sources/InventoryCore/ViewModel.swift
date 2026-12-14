import Foundation

/// A Message enum satisfies this with `case viewAction(Action)`.
public protocol ViewModelMessage<Action> {
    associatedtype Action
    static func viewAction(_ action: Action) -> Self
}

/// Actions in, state out. A view reads `state` and calls `send(action:)`. `update` is the only
/// place state changes, and `send(message:)` is its only caller. Service results come back as
/// messages too.
@MainActor
public class ViewModel<State: AnyObject, Action, Message: ViewModelMessage> where Message.Action == Action {
    public let state: State

    init(state: State) {
        self.state = state
    }

    func update(state: State, message: Message) {}

    public func send(action: Action) {
        send(message: .viewAction(action))
    }

    func send(message: Message) {
        update(state: state, message: message)
    }
}
