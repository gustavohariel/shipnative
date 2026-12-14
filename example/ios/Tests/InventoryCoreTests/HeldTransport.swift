import Foundation
@testable import InventoryCore

/// Holds every request until the test answers it, so the test decides when each one returns.
@MainActor
final class HeldTransport: HTTPTransport {
    private var held: [(request: HTTPRequest, reply: CheckedContinuation<HTTPResponse, any Error>)] = []
    private var arrival: CheckedContinuation<Void, Never>?

    func send(_ request: HTTPRequest) async throws -> HTTPResponse {
        try await withCheckedThrowingContinuation { reply in
            held.append((request, reply))
            arrival?.resume()
            arrival = nil
        }
    }

    /// Waits until `METHOD /path` has been sent, then answers it.
    func respond(to key: String, status: Int, body: String = "") async {
        while true {
            if let index = held.firstIndex(where: { "\($0.request.method) \($0.request.path)" == key }) {
                held.remove(at: index).reply.resume(returning: HTTPResponse(status: status, body: Data(body.utf8)))
                return
            }
            await withCheckedContinuation { arrival = $0 }
        }
    }
}

@MainActor
final class MemoryStorage: SecretStorage {
    private var values: [String: String]

    init(_ values: [String: String] = [:]) {
        self.values = values
    }

    func string(forKey key: String) -> String? { values[key] }
    func set(_ value: String, forKey key: String) { values[key] = value }
    func remove(forKey key: String) { values[key] = nil }
}

/// Lets queued main-actor work run until `condition` holds.
@MainActor
func until(_ condition: () -> Bool) async {
    while !condition() { await Task.yield() }
}
