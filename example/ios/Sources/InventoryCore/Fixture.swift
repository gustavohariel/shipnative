import Foundation

/// What would come from outside the process, read from `fixtures/<Name>.json`:
///
///     {
///       "http": {
///         "GET /products": {"status": 200, "body": [...]},
///         "PUT /products/1": [{"status": 503}, {"status": 200}],
///         "POST /products": {"request": {"headers": {"Authorization": "Bearer t0k3n"}, "body": {"name": "Tea"}}, "status": 201}
///       },
///       "storage": {"inventory.sort": "stock"},
///       "secrets": {"session.token": "token-ana", "session.email": "ana@example.com"}
///     }
///
/// A list of responses is served in order and its last one repeats. A response with a `request` is
/// served only to a request that carries those headers and a body equal to that JSON.
public struct Fixture: Sendable {
    public var responses: [String: [CannedResponse]] = [:]
    public var storage: [String: String] = [:]
    public var secrets: [String: String] = [:]

    public init() {}

    public init(json: Data) throws {
        guard let root = try JSONSerialization.jsonObject(with: json) as? [String: Any] else {
            throw FixtureError("A fixture is a JSON object")
        }
        storage = root["storage"] as? [String: String] ?? [:]
        secrets = root["secrets"] as? [String: String] ?? [:]
        for (key, value) in root["http"] as? [String: Any] ?? [:] {
            responses[key] = try (value as? [Any] ?? [value]).map { entry in
                guard let entry = entry as? [String: Any], let status = entry["status"] as? Int else {
                    throw FixtureError("\(key) needs a status")
                }
                let body = try entry["body"].map {
                    try JSONSerialization.data(withJSONObject: $0, options: .fragmentsAllowed)
                }
                let request = entry["request"] as? [String: Any] ?? [:]
                return CannedResponse(
                    headers: request["headers"] as? [String: String] ?? [:],
                    body: try request["body"].map(canonicalJSON),
                    response: HTTPResponse(status: status, body: body ?? Data())
                )
            }
        }
    }

    /// `other` wins wherever both define the same request, storage key or secret.
    public func merging(_ other: Fixture) -> Fixture {
        var merged = self
        merged.responses.merge(other.responses) { _, new in new }
        merged.storage.merge(other.storage) { _, new in new }
        merged.secrets.merge(other.secrets) { _, new in new }
        return merged
    }
}

/// A response, and what the request must carry to get it. Unlisted headers and an unlisted body match anything.
public struct CannedResponse: Sendable {
    var headers: [String: String]
    /// Compact JSON with sorted keys.
    var body: String?
    var response: HTTPResponse

    /// Nil when `request` carries everything listed, otherwise what differs.
    func difference(from request: HTTPRequest) -> String? {
        var differences: [String] = []
        for (name, expected) in headers.sorted(by: { $0.key < $1.key }) {
            let sent = request.headers.first { $0.key.caseInsensitiveCompare(name) == .orderedSame }?.value
            if sent != expected {
                differences.append("header \(name) was \(sent.map { "\"\($0)\"" } ?? "missing"), expected \"\(expected)\"")
            }
        }
        if let body {
            let sent = request.body.map { data in
                (try? JSONSerialization.jsonObject(with: data, options: .fragmentsAllowed)).flatMap { try? canonicalJSON($0) }
                    ?? String(decoding: data, as: UTF8.self)
            }
            if sent != body { differences.append("body was \(sent ?? "empty"), expected \(body)") }
        }
        return differences.isEmpty ? nil : differences.joined(separator: "; ")
    }
}

private func canonicalJSON(_ value: Any) throws -> String {
    String(decoding: try JSONSerialization.data(withJSONObject: value, options: [.sortedKeys, .fragmentsAllowed, .withoutEscapingSlashes]), as: UTF8.self)
}

public struct FixtureError: Error, CustomStringConvertible {
    public let description: String
    init(_ description: String) { self.description = description }
}

/// Serves a fixture's responses. A request it has no matching response for gets an error, and
/// `onUnmatched` is told what was wrong.
@MainActor
public final class FixtureTransport: HTTPTransport {
    private var responses: [String: [CannedResponse]]
    private let onUnmatched: (String) -> Void

    public init(fixture: Fixture, onUnmatched: @escaping (String) -> Void = { _ in }) {
        self.responses = fixture.responses
        self.onUnmatched = onUnmatched
    }

    public func send(_ request: HTTPRequest) async throws -> HTTPResponse {
        let key = "\(request.method) \(request.path)"
        guard let queue = responses[key], let canned = queue.first else {
            return try unmatched("no fixture for \(key)")
        }
        if let difference = canned.difference(from: request) {
            return try unmatched("\(key): \(difference)")
        }
        if queue.count > 1 { responses[key] = Array(queue.dropFirst()) }
        return canned.response
    }

    private func unmatched(_ description: String) throws -> HTTPResponse {
        onUnmatched(description)
        throw FixtureError(description)
    }
}
