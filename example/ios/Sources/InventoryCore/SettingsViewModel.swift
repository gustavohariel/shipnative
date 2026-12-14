import Foundation
import Observation

public final class SettingsViewModel: ViewModel<SettingsViewModel.State, SettingsViewModel.Action, SettingsViewModel.Message> {
    @MainActor @Observable
    public final class State {
        public let email: String

        init(email: String) {
            self.email = email
        }
    }

    public enum Action: Sendable {
        case signOut
    }

    public enum Message: ViewModelMessage {
        case viewAction(Action)
    }

    private let signOut: () -> Void

    init(email: String, signOut: @escaping () -> Void) {
        self.signOut = signOut
        super.init(state: State(email: email))
    }

    override func update(state: State, message: Message) {
        switch message {
        case .viewAction(.signOut):
            signOut()
        }
    }
}
