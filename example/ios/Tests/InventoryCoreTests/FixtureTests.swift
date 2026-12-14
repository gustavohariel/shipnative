import Foundation
@testable import InventoryCore
import Testing

private let fixtureJSON = #"""
{"http": {"PUT /products/1": [
  {"request": {"headers": {"Authorization": "Bearer t0k3n"}, "body": {"stockCount": 40, "note": "a/b"}}, "status": 204},
  {"status": 500}
]}}
"""#

private func put(headers: [String: String], body: String) -> HTTPRequest {
    HTTPRequest(method: "PUT", path: "/products/1", headers: headers, body: Data(body.utf8))
}

/// What the request carried: header names in any case, other headers, keys in any order.
private let matching = put(headers: ["authorization": "Bearer t0k3n", "Accept": "*/*"], body: #"{"note":"a/b","stockCount":40}"#)

@MainActor
struct FixtureTests {
    let fixture = try! Fixture(json: Data(fixtureJSON.utf8))

    @Test func aRequestThatCarriesWhatTheFixtureListsGetsItsResponse() async throws {
        let transport = FixtureTransport(fixture: fixture)
        #expect(try await transport.send(matching).status == 204)
        #expect(try await transport.send(matching).status == 500)
    }

    @Test(arguments: [
        (["Authorization": "Bearer other"], #"{"stockCount":40,"note":"a/b"}"#,
         #"PUT /products/1: header Authorization was "Bearer other", expected "Bearer t0k3n""#),
        ([:], #"{"stockCount":40,"note":"a/b"}"#,
         #"PUT /products/1: header Authorization was missing, expected "Bearer t0k3n""#),
        (["Authorization": "Bearer t0k3n"], #"{"stockCount":2,"note":"a/b"}"#,
         #"PUT /products/1: body was {"note":"a/b","stockCount":2}, expected {"note":"a/b","stockCount":40}"#),
    ])
    func aRequestThatDiffersIsRefusedAndNamesTheDifference(headers: [String: String], body: String, difference: String) async throws {
        var reported: [String] = []
        let transport = FixtureTransport(fixture: fixture) { reported.append($0) }

        await #expect(throws: FixtureError.self) { try await transport.send(put(headers: headers, body: body)) }
        #expect(reported == [difference])
        // the refused request used up nothing
        #expect(try await transport.send(matching).status == 204)
    }

    @Test func aRequestWithNoFixtureIsRefused() async {
        var reported: [String] = []
        let transport = FixtureTransport(fixture: fixture) { reported.append($0) }

        await #expect(throws: FixtureError.self) { try await transport.send(HTTPRequest(method: "GET", path: "/products")) }
        #expect(reported == ["no fixture for GET /products"])
    }
}
