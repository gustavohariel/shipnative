import Foundation
import Observation

public final class InventoryListViewModel: ViewModel<
    InventoryListViewModel.State, InventoryListViewModel.Action, InventoryListViewModel.Message
> {
    public enum Status: String, Sendable {
        case loading, loaded, failed
    }

    public enum Sort: String, Sendable {
        case name, stock
    }

    @MainActor @Observable
    public final class State {
        public internal(set) var status = Status.loading
        public internal(set) var products: [Product] = []
        public internal(set) var sort: Sort
        /// A product to open once the list has loaded, from a deep link.
        var productToOpen: String?

        init(sort: Sort) {
            self.sort = sort
        }
    }

    public enum Action: Sendable {
        case reload
        case selectProduct(id: String)
        case toggleSort
        case addProduct
    }

    public enum Message: ViewModelMessage {
        case viewAction(Action)
        case loaded([Product])
        case loadFailed
        /// A link's product: opened now if the list has loaded, else once it does. A failed list loads again.
        case openWhenLoaded(productId: String)
        /// A newer link replaces one still waiting for the list.
        case cancelOpen
    }

    static let sortKey = "inventory.sort"

    private let service: any InventoryService
    private let storage: any Storage
    private let openProduct: (Product) -> Void
    private let addProduct: () -> Void

    init(
        service: any InventoryService,
        storage: any Storage,
        openProduct: @escaping (Product) -> Void,
        addProduct: @escaping () -> Void
    ) {
        self.service = service
        self.storage = storage
        self.openProduct = openProduct
        self.addProduct = addProduct
        super.init(state: State(sort: storage.string(forKey: Self.sortKey).flatMap(Sort.init) ?? .name))
        send(action: .reload)
    }

    override func update(state: State, message: Message) {
        switch message {
        case .viewAction(.reload):
            load(state)
        case .viewAction(.selectProduct(let id)):
            open(id, in: state)
        case .viewAction(.toggleSort):
            state.sort = state.sort == .name ? .stock : .name
            state.products = Self.sorted(state.products, by: state.sort)
            storage.set(state.sort.rawValue, forKey: Self.sortKey)
        case .viewAction(.addProduct):
            addProduct()
        case .loaded(let products):
            state.products = Self.sorted(products, by: state.sort)
            state.status = .loaded
            if let id = state.productToOpen {
                state.productToOpen = nil
                open(id, in: state)
            }
        case .loadFailed:
            state.status = .failed
            state.productToOpen = nil
        case .openWhenLoaded(let id) where state.status == .loaded:
            open(id, in: state)
        case .openWhenLoaded(let id):
            state.productToOpen = id
            if state.status == .failed { load(state) }
        case .cancelOpen:
            state.productToOpen = nil
        }
    }

    private func load(_ state: State) {
        state.status = .loading
        Task {
            do {
                send(message: .loaded(try await service.products()))
            } catch {
                send(message: .loadFailed)
            }
        }
    }

    /// An id that is not in the list opens nothing.
    private func open(_ id: String, in state: State) {
        if let product = state.products.first(where: { $0.id == id }) {
            openProduct(product)
        }
    }

    private static func sorted(_ products: [Product], by sort: Sort) -> [Product] {
        switch sort {
        case .name: products.sorted { $0.name < $1.name }
        case .stock: products.sorted { ($0.stockCount, $0.name) < ($1.stockCount, $1.name) }
        }
    }
}
