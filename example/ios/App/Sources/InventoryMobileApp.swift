import Foundation
import InventoryCore
import SwiftUI

@main
struct InventoryMobileApp: App {
    private let core = InventoryCore(transport: makeTransport(), storage: UserDefaultsStorage(), secrets: KeychainStorage())

    init() {
        #if DEBUG
        DebugServer.start(core: core)
        #endif
    }

    var body: some Scene {
        WindowGroup {
            RootView(core: core)
                .onOpenURL { core.send(action: .openLink(url: $0.absoluteString)) }
        }
    }
}

@MainActor
private func makeTransport() -> any HTTPTransport {
    let baseURL = Bundle.main.object(forInfoDictionaryKey: "InventoryAPIBaseURL") as? String ?? ""
    if !baseURL.isEmpty, let url = URL(string: baseURL) {
        return URLSessionTransport(baseURL: url)
    }
    #if DEBUG
    let file = Bundle.main.url(forResource: "Inventory.stockCount2", withExtension: "json")!
    return FixtureTransport(fixture: try! Fixture(json: Data(contentsOf: file)))
    #else
    fatalError("Release builds need INVENTORY_API_BASE_URL")
    #endif
}
