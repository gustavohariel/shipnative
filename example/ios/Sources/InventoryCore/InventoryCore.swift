import Foundation

/// The app root. The app and the CLI build it with their own transport, storage and secrets. It owns the
/// session: signed out it shows SignIn, signed in it shows Home, and every deep link enters here.
public final class InventoryCore: ViewModel<InventoryCore.State, InventoryCore.Action, InventoryCore.Message> {
    public enum Screen {
        case signedOut(SignInViewModel)
        case signedIn(Home)
    }

    @MainActor @Observable
    public final class State {
        /// Nil only until `init` has read the stored session.
        public internal(set) var screen: Screen?
        /// A link opened while signed out, followed after sign in.
        var pendingLink: DeepLink?
    }

    public enum Action: Sendable {
        case openLink(url: String)
    }

    public enum Message: ViewModelMessage {
        case viewAction(Action)
        case launched
        case sessionChanged(Session)
    }

    private let transport: any HTTPTransport
    private let storage: any Storage
    private let secrets: any SecretStorage

    public init(transport: any HTTPTransport, storage: any Storage, secrets: any SecretStorage) {
        self.transport = transport
        self.storage = storage
        self.secrets = secrets
        super.init(state: State())
        send(message: .launched)
    }

    override func update(state: State, message: Message) {
        switch message {
        case .viewAction(.openLink(let url)):
            guard let link = DeepLink(url: url) else { return }
            if case .signedIn(let home)? = state.screen {
                home.follow(link)
            } else {
                state.pendingLink = link
            }
        case .launched:
            show(Session(secrets: secrets), in: state)
        case .sessionChanged(let session):
            session.save(to: secrets)
            show(session, in: state)
        }
    }

    private func show(_ session: Session, in state: State) {
        switch session {
        case .signedOut:
            let signIn = SignInViewModel(service: InventoryAPI(transport: transport)) { [weak self] token, email in
                self?.send(message: .sessionChanged(.signedIn(token: token, email: email)))
            }
            state.screen = .signedOut(signIn)
        case .signedIn(let token, let email):
            let service = InventoryAPI(transport: transport, token: token)
            let home = Home(service: service, storage: storage, email: email) { [weak self] in
                self?.send(message: .sessionChanged(.signedOut))
            }
            state.screen = .signedIn(home)
            if let link = state.pendingLink {
                state.pendingLink = nil
                home.follow(link)
            }
        }
    }
}
