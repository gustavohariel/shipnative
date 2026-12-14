import Foundation

public struct Product: Codable, Equatable, Identifiable, Sendable {
    public let id: String
    public let name: String
    public let stockCount: Int
}

@MainActor
protocol SessionService: AnyObject {
    func signIn(email: String, password: String) async throws -> (token: String, email: String)
}

@MainActor
protocol InventoryService: AnyObject {
    func products() async throws -> [Product]
    func save(productId: String, stockCount: Int) async throws
    func create(name: String) async throws
}

struct HTTPStatusError: Error {
    let request: HTTPRequest
    let status: Int
}

/// Signed out it has no token and is used only to sign in. Signed in, every request carries the token.
@MainActor
final class InventoryAPI: SessionService, InventoryService {
    private let transport: any HTTPTransport
    private let token: String?

    init(transport: any HTTPTransport, token: String? = nil) {
        self.transport = transport
        self.token = token
    }

    func signIn(email: String, password: String) async throws -> (token: String, email: String) {
        struct Response: Decodable {
            let token: String
            let email: String
        }
        let body = try JSONEncoder().encode(["email": email, "password": password])
        let response = try await send(HTTPRequest(method: "POST", path: "/session", body: body))
        let session = try JSONDecoder().decode(Response.self, from: response.body)
        return (session.token, session.email)
    }

    func products() async throws -> [Product] {
        let response = try await send(HTTPRequest(method: "GET", path: "/products"))
        return try JSONDecoder().decode([Product].self, from: response.body)
    }

    func save(productId: String, stockCount: Int) async throws {
        let body = try JSONEncoder().encode(["stockCount": stockCount])
        _ = try await send(HTTPRequest(method: "PUT", path: "/products/\(productId)", body: body))
    }

    func create(name: String) async throws {
        let body = try JSONEncoder().encode(["name": name])
        _ = try await send(HTTPRequest(method: "POST", path: "/products", body: body))
    }

    private func send(_ request: HTTPRequest) async throws -> HTTPResponse {
        var request = request
        if let token { request.headers["Authorization"] = "Bearer \(token)" }
        let response = try await transport.send(request)
        guard (200..<300).contains(response.status) else {
            throw HTTPStatusError(request: request, status: response.status)
        }
        return response
    }
}
