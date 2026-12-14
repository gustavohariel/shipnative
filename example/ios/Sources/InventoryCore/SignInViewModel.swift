import Foundation
import Observation

public final class SignInViewModel: ViewModel<SignInViewModel.State, SignInViewModel.Action, SignInViewModel.Message> {
    public enum Status: String, Sendable {
        case editing, submitting, failed
    }

    @MainActor @Observable
    public final class State {
        public internal(set) var email = ""
        public internal(set) var password = ""
        public internal(set) var status = Status.editing
    }

    public enum Action: Sendable {
        case setEmail(String)
        case setPassword(String)
        case submit
    }

    public enum Message: ViewModelMessage {
        case viewAction(Action)
        case signedIn(token: String, email: String)
        case signInFailed
    }

    private let service: any SessionService
    private let onSignedIn: (_ token: String, _ email: String) -> Void

    init(service: any SessionService, onSignedIn: @escaping (_ token: String, _ email: String) -> Void) {
        self.service = service
        self.onSignedIn = onSignedIn
        super.init(state: State())
    }

    override func update(state: State, message: Message) {
        switch message {
        case .viewAction(.setEmail(let email)):
            state.email = email
            if state.status == .failed { state.status = .editing }
        case .viewAction(.setPassword(let password)):
            state.password = password
            if state.status == .failed { state.status = .editing }
        case .viewAction(.submit) where state.status != .submitting:
            state.status = .submitting
            let (email, password) = (state.email, state.password)
            Task {
                do {
                    let session = try await service.signIn(email: email, password: password)
                    send(message: .signedIn(token: session.token, email: session.email))
                } catch {
                    send(message: .signInFailed)
                }
            }
        case .signedIn(let token, let email):
            onSignedIn(token, email)
        case .signInFailed:
            state.status = .failed
        default:
            break // Submit while a request is in flight
        }
    }
}
