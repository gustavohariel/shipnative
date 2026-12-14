import Foundation

// What Core needs from the host. The app passes real implementations, the CLI passes fixtures.

public struct HTTPRequest: Equatable, Sendable {
    public var method: String
    public var path: String
    public var headers: [String: String]
    public var body: Data?

    public init(method: String, path: String, headers: [String: String] = [:], body: Data? = nil) {
        self.method = method
        self.path = path
        self.headers = headers
        self.body = body
    }
}

public struct HTTPResponse: Equatable, Sendable {
    public var status: Int
    public var body: Data

    public init(status: Int, body: Data = Data()) {
        self.status = status
        self.body = body
    }
}

@MainActor
public protocol HTTPTransport: AnyObject {
    func send(_ request: HTTPRequest) async throws -> HTTPResponse
}

@MainActor
public protocol Storage: AnyObject {
    func string(forKey key: String) -> String?
    func set(_ value: String, forKey key: String)
    func remove(forKey key: String)
}

/// Storage the device encrypts and leaves out of backups: the Keychain in the app. The session lives here.
@MainActor
public protocol SecretStorage: Storage {}
