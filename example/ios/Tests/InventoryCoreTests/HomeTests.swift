@testable import InventoryCore
import Testing

private let products = #"[{"id": "1", "name": "Oat milk", "stockCount": 2}]"#

/// A request can finish after the screen that sent it is gone. These hold each one until the test answers it.
@MainActor @Suite(.timeLimit(.minutes(1)))
struct HomeTests {
    let transport = HeldTransport()
    let core: InventoryCore

    init() {
        core = InventoryCore(
            transport: transport,
            storage: MemoryStorage(),
            secrets: MemoryStorage(["session.token": "token-ana", "session.email": "ana@example.com"])
        )
    }

    @Test func aSaveThatFinishesAfterSignOutChangesNothing() async throws {
        await transport.respond(to: "GET /products", status: 200, body: products)
        let list = try #require(core.list)
        await until { list.state.status == .loaded }
        list.send(action: .selectProduct(id: "1"))
        let detail = try #require(core.detail)

        detail.send(action: .save)
        try #require(core.settings).send(action: .signOut)
        await transport.respond(to: "PUT /products/1", status: 204)
        await until { detail.state.isSaved }

        #expect(core.isSignedOut)
        #expect(list.state.status == .loaded) // the signed-out list did not reload
    }

    @Test func aLinkWaitingForTheListOpensNothingAfterSignOut() async throws {
        let inventory = try #require(core.inventory)
        let list = try #require(core.list)
        core.send(action: .openLink(url: "inventory://products/1"))
        try #require(core.settings).send(action: .signOut)
        await transport.respond(to: "GET /products", status: 200, body: products)
        await until { list.state.status == .loaded }

        #expect(core.isSignedOut)
        #expect(inventory.state.routes.count == 1)
    }

    @Test func aNewerLinkReplacesOneWaitingForTheList() async throws {
        let inventory = try #require(core.inventory)
        let list = try #require(core.list)
        core.send(action: .openLink(url: "inventory://products/1"))
        core.send(action: .openLink(url: "inventory://settings"))
        await transport.respond(to: "GET /products", status: 200, body: products)
        await until { list.state.status == .loaded }

        #expect(core.modal?.tabs.state.selected == .settings)
        #expect(inventory.state.routes.count == 1)
    }

    @Test func aCreateThatFinishesLateClosesOnlyItsOwnSheet() async throws {
        await transport.respond(to: "GET /products", status: 200, body: products)
        let list = try #require(core.list)
        let modal = try #require(core.modal)
        list.send(action: .addProduct)
        let first = try #require(modal.newProduct)
        first.send(action: .setName("Chai syrup"))
        first.send(action: .create)
        modal.send(action: .dismiss)
        list.send(action: .addProduct)
        let second = try #require(modal.newProduct)

        await transport.respond(to: "POST /products", status: 201)
        await transport.respond(to: "GET /products", status: 200, body: products) // the list shows the new product

        #expect(modal.newProduct === second)
    }
}

extension InventoryCore {
    var isSignedOut: Bool {
        if case .signedOut? = state.screen { true } else { false }
    }

    // Each reads the tree fresh, so a test never keeps `Home` alive.
    var inventory: StackNavigator? {
        guard case .signedIn(let home)? = state.screen else { return nil }
        return home.modal.tabs.inventory
    }

    var modal: ModalNavigator? {
        guard case .signedIn(let home)? = state.screen else { return nil }
        return home.modal
    }

    var list: InventoryListViewModel? {
        guard case .signedIn(let home)? = state.screen, case .inventoryList(let list)? = home.modal.tabs.inventory.state.routes.first else { return nil }
        return list
    }

    var detail: InventoryDetailViewModel? {
        guard case .signedIn(let home)? = state.screen, case .inventoryDetail(let detail)? = home.modal.tabs.inventory.state.routes.last else { return nil }
        return detail
    }

    var settings: SettingsViewModel? {
        guard case .signedIn(let home)? = state.screen, case .settings(let settings)? = home.modal.tabs.settings.state.routes.first else { return nil }
        return settings
    }
}

extension ModalNavigator {
    var newProduct: NewProductViewModel? {
        guard case .newProduct(let newProduct)? = state.routes.last else { return nil }
        return newProduct
    }
}
