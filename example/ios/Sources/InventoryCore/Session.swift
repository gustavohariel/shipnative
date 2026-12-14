import Foundation

/// Who is using the app. The root reads it from the secrets when it is built and writes it on sign
/// in and sign out, so it survives a relaunch.
public enum Session: Equatable, Sendable {
    case signedOut
    case signedIn(token: String, email: String)

    private static let tokenKey = "session.token"
    private static let emailKey = "session.email"

    @MainActor
    init(secrets: any SecretStorage) {
        if let token = secrets.string(forKey: Self.tokenKey), let email = secrets.string(forKey: Self.emailKey) {
            self = .signedIn(token: token, email: email)
        } else {
            self = .signedOut
        }
    }

    @MainActor
    func save(to secrets: any SecretStorage) {
        switch self {
        case .signedOut:
            secrets.remove(forKey: Self.tokenKey)
            secrets.remove(forKey: Self.emailKey)
        case .signedIn(let token, let email):
            secrets.set(token, forKey: Self.tokenKey)
            secrets.set(email, forKey: Self.emailKey)
        }
    }
}
