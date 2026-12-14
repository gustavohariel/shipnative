import Foundation
import os

/// Blocks every real HTTP request in this process and counts the attempts. Every reply carries the
/// count, and the test SDK fails the test when it is not zero, even if the app recovered.
enum NetworkGuard {
    private static let count = OSAllocatedUnfairLock(initialState: 0)

    static var violations: Int { count.withLock { $0 } }

    static func install() {
        URLProtocol.registerClass(BlockedRequest.self)
    }

    static func reset() {
        count.withLock { $0 = 0 }
    }

    static func record(_ attempt: String) {
        count.withLock { $0 += 1 }
        FileHandle.standardError.write(Data("InventoryCLI: \(attempt)\n".utf8))
    }
}

private final class BlockedRequest: URLProtocol, @unchecked Sendable {
    override class func canInit(with request: URLRequest) -> Bool { true }
    override class func canonicalRequest(for request: URLRequest) -> URLRequest { request }

    override func startLoading() {
        NetworkGuard.record("blocked \(request.httpMethod ?? "GET") \(request.url?.absoluteString ?? "")")
        client?.urlProtocol(self, didFailWithError: URLError(.notConnectedToInternet))
    }

    override func stopLoading() {}
}
