// Runs InventoryCore headless on macOS. One JSON request per line on stdin, one reply per line on
// stdout. Besides the session's `ls` and `do`, it answers `launch` (rebuild the core from named
// fixtures) and `relaunch` (rebuild it, keeping storage and secrets, as when the user reopens the app).
import Foundation
import IntrospectionKit
import InventoryCore

@MainActor
final class Host {
    private let fixturesDirectory: URL
    private var transport: FixtureTransport?
    private var storage = InMemoryStorage()
    private var secrets = InMemoryStorage()
    private var core: InventoryCore?

    init(fixturesDirectory: URL) {
        self.fixturesDirectory = fixturesDirectory
    }

    func handle(_ line: String) -> String {
        var reply: [String: JSONValue]
        do {
            guard var request = try? JSONValue(parsing: Data(line.utf8)) else {
                throw CLIError("Not a JSON request: \(line)")
            }
            switch request["cmd"] {
            case .string("launch"):
                try launch(fixtures: request["fixtures"] ?? .array([]))
                request = .object(["cmd": .string("ls")])
            case .string("relaunch"):
                try relaunch()
                request = .object(["cmd": .string("ls")])
            default:
                break
            }
            guard let core else { throw CLIError(#"Send {"cmd":"launch","fixtures":[...]} first"#) }
            reply = IntrospectionSession(root: core.introspectionNode).handle(request)
        } catch {
            reply = ["ok": .bool(false), "error": .string("\(error)")]
        }
        reply["networkViolations"] = .number(NetworkGuard.violations)
        return JSONValue.object(reply).json
    }

    private func launch(fixtures: JSONValue) throws {
        guard case .array(let names) = fixtures else { throw CLIError("fixtures is a list of names") }
        var fixture = Fixture()
        for case .string(let name) in names {
            let url = fixturesDirectory.appendingPathComponent("\(name).json")
            guard let data = FileManager.default.contents(atPath: url.path) else {
                throw CLIError("No fixture named \(name) in \(fixturesDirectory.path)")
            }
            fixture = fixture.merging(try Fixture(json: data))
        }
        NetworkGuard.reset()
        // A request with no matching canned response would have gone to the network, so it counts too.
        transport = FixtureTransport(fixture: fixture) { NetworkGuard.record($0) }
        storage = InMemoryStorage(fixture.storage)
        secrets = InMemoryStorage(fixture.secrets)
        try relaunch()
    }

    private func relaunch() throws {
        guard let transport else { throw CLIError("Nothing to relaunch; send launch first") }
        core = InventoryCore(transport: transport, storage: storage, secrets: secrets)
    }
}

struct CLIError: Error, CustomStringConvertible {
    let description: String
    init(_ description: String) { self.description = description }
}

NetworkGuard.install()
let host = Host(fixturesDirectory: URL(fileURLWithPath: ProcessInfo.processInfo.environment["FIXTURES_DIR"] ?? "fixtures"))
// Awaiting stdin leaves the main actor free, so async work (a load, a save) finishes between requests.
for try await line in FileHandle.standardInput.bytes.lines {
    FileHandle.standardOutput.write(Data((host.handle(line) + "\n").utf8))
}
