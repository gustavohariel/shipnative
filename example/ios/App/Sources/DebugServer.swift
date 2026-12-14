#if DEBUG
import Foundation
import IntrospectionKit
import InventoryCore
import Network

/// Speaks the CLI's `ls` and `do` on 127.0.0.1:8765 against the ViewModels on screen, so the
/// simulator updates as commands arrive: `bun run cli ios --port 8765`. Debug builds only.
@MainActor
enum DebugServer {
    private static var listener: NWListener?

    static func start(core: InventoryCore) {
        let parameters = NWParameters.tcp
        parameters.requiredInterfaceType = .loopback
        guard let listener = try? NWListener(using: parameters, on: 8765) else { return }
        listener.newConnectionHandler = { connection in
            MainActor.assumeIsolated {
                connection.start(queue: .main)
                receive(on: connection, buffer: Data(), core: core)
            }
        }
        listener.start(queue: .main)
        self.listener = listener
    }

    private static func receive(on connection: NWConnection, buffer: Data, core: InventoryCore) {
        connection.receive(minimumIncompleteLength: 1, maximumLength: 1 << 16) { data, _, isComplete, error in
            MainActor.assumeIsolated {
                var buffer = buffer + (data ?? Data())
                while let newline = buffer.firstIndex(of: UInt8(ascii: "\n")) {
                    let request = (try? JSONValue(parsing: Data(buffer[..<newline]))) ?? .null
                    buffer = Data(buffer[(newline + 1)...])
                    let reply = IntrospectionSession(root: core.introspectionNode).handle(request)
                    connection.send(content: Data((JSONValue.object(reply).json + "\n").utf8), completion: .idempotent)
                }
                if isComplete || error != nil {
                    connection.cancel()
                } else {
                    receive(on: connection, buffer: buffer, core: core)
                }
            }
        }
    }
}
#endif
