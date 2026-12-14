import Foundation

/// A link the app can follow: `inventory://products/<id>` or `inventory://settings`.
public enum DeepLink: Equatable, Sendable {
    case product(id: String)
    case settings

    /// Nil for anything that is not one of the links above.
    public init?(url: String) {
        let scheme = "inventory://"
        guard url.hasPrefix(scheme) else { return nil }
        switch url.dropFirst(scheme.count).split(separator: "/", omittingEmptySubsequences: false) {
        case ["settings"]:
            self = .settings
        case let parts where parts.count == 2 && parts[0] == "products" && !parts[1].isEmpty:
            self = .product(id: String(parts[1]))
        default:
            return nil
        }
    }
}
