@testable import InventoryCore
import Testing

@MainActor @Suite(.timeLimit(.minutes(1)))
struct SessionTests {
    @Test func theSessionIsKeptWithTheSecretsAndNotInStorage() async throws {
        let transport = HeldTransport()
        let storage = MemoryStorage()
        let secrets = MemoryStorage()
        let core = InventoryCore(transport: transport, storage: storage, secrets: secrets)
        guard case .signedOut(let signIn)? = core.state.screen else { Issue.record("not on SignIn"); return }

        signIn.send(action: .submit)
        await transport.respond(to: "POST /session", status: 200, body: #"{"token": "token-ana", "email": "ana@example.com"}"#)
        await transport.respond(to: "GET /products", status: 200, body: "[]")

        #expect(secrets.string(forKey: "session.token") == "token-ana")
        #expect(storage.string(forKey: "session.token") == nil)
        #expect(storage.string(forKey: "session.email") == nil)

        let relaunched = InventoryCore(transport: transport, storage: storage, secrets: secrets)
        #expect(relaunched.modal != nil)
        await transport.respond(to: "GET /products", status: 200, body: "[]")
    }
}
