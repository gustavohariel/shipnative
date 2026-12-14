import Foundation

/// What a signed-in user has: the tabs under the modal navigator. It builds that tree and wires the
/// screens to each other; the root keeps it to follow deep links. Only the root owns it: a screen's
/// callbacks hold it weakly, so a request that finishes after sign out changes nothing.
@MainActor
public final class Home {
    public let modal: ModalNavigator
    private let tabs: TabNavigator
    private let inventory: StackNavigator
    private let service: InventoryAPI
    private let storage: any Storage
    // Lazy so its callbacks can reach `self`.
    private lazy var list = InventoryListViewModel(
        service: service,
        storage: storage,
        openProduct: { [weak self] in self?.openProduct($0) },
        addProduct: { [weak self] in self?.addProduct() }
    )

    init(service: InventoryAPI, storage: any Storage, email: String, signOut: @escaping () -> Void) {
        let inventory = StackNavigator()
        let settings = StackNavigator()
        let tabs = TabNavigator(inventory: inventory, settings: settings)
        self.inventory = inventory
        self.tabs = tabs
        self.modal = ModalNavigator(tabs: tabs)
        self.service = service
        self.storage = storage
        inventory.send(message: .push(.inventoryList(list)))
        settings.send(message: .push(.settings(SettingsViewModel(email: email, signOut: signOut))))
    }

    func follow(_ link: DeepLink) {
        modal.send(message: .dismissAll)
        switch link {
        case .product(let id):
            tabs.send(action: .selectTab(.inventory))
            inventory.send(message: .popToRoot)
            list.send(message: .openWhenLoaded(productId: id))
        case .settings:
            list.send(message: .cancelOpen)
            tabs.send(action: .selectTab(.settings))
        }
    }

    private func openProduct(_ product: Product) {
        let detail = InventoryDetailViewModel(product: product, service: service) { [weak self] in
            self?.list.send(action: .reload)
        }
        inventory.send(message: .push(.inventoryDetail(detail)))
    }

    private func addProduct() {
        let newProduct = NewProductViewModel(service: service) { [weak self] created in
            guard let self else { return }
            modal.send(message: .dismiss(.newProduct(created)))
            list.send(action: .reload)
        }
        modal.send(message: .present(.newProduct(newProduct)))
    }
}
