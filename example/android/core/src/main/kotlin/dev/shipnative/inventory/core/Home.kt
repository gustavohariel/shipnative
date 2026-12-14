package dev.shipnative.inventory.core

import kotlinx.coroutines.CoroutineDispatcher

/**
 * What a signed-in user has: the tabs under the modal navigator. It builds that tree and wires the
 * screens to each other; the root keeps it to follow deep links. A request can finish after sign
 * out, so once the root closes it, the screens' callbacks change nothing.
 */
class Home internal constructor(
    private val service: InventoryApi,
    storage: Storage,
    email: String,
    private val dispatcher: CoroutineDispatcher,
    signOut: () -> Unit,
) {
    private val inventory = StackNavigator(dispatcher)
    private val settings = StackNavigator(dispatcher)
    private val tabs = TabNavigator(inventory, settings, dispatcher)
    val modal = ModalNavigator(tabs, dispatcher)
    private val list = InventoryListViewModel(service, storage, dispatcher, ::openProduct, ::addProduct)
    private var closed = false

    init {
        inventory.send(StackNavigator.Message.Push(Route.InventoryList(list)))
        settings.send(StackNavigator.Message.Push(Route.Settings(SettingsViewModel(email, dispatcher, signOut))))
    }

    internal fun close() {
        closed = true
    }

    internal fun follow(link: DeepLink) {
        modal.send(ModalNavigator.Message.DismissAll)
        when (link) {
            is DeepLink.Product -> {
                tabs.send(TabNavigator.Action.SelectTab(TabNavigator.Tab.Inventory))
                inventory.send(StackNavigator.Message.PopToRoot)
                list.send(InventoryListViewModel.Message.OpenWhenLoaded(link.id))
            }
            DeepLink.Settings -> {
                list.send(InventoryListViewModel.Message.CancelOpen)
                tabs.send(TabNavigator.Action.SelectTab(TabNavigator.Tab.Settings))
            }
        }
    }

    private fun openProduct(product: Product) {
        if (closed) return
        val detail = InventoryDetailViewModel(product, service, dispatcher) {
            if (!closed) list.send(InventoryListViewModel.Action.Reload)
        }
        inventory.send(StackNavigator.Message.Push(Route.InventoryDetail(detail)))
    }

    private fun addProduct() {
        val newProduct = NewProductViewModel(service, dispatcher) { created ->
            if (!closed) {
                modal.send(ModalNavigator.Message.Dismiss(ModalRoute.NewProduct(created)))
                list.send(InventoryListViewModel.Action.Reload)
            }
        }
        modal.send(ModalNavigator.Message.Present(ModalRoute.NewProduct(newProduct)))
    }
}
