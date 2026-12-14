package dev.shipnative.inventory.core

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import java.io.IOException

class InventoryListViewModel internal constructor(
    private val service: InventoryService,
    private val storage: Storage,
    dispatcher: CoroutineDispatcher,
    private val openProduct: (Product) -> Unit,
    private val addProduct: () -> Unit,
) : ViewModel<InventoryListViewModel.State, InventoryListViewModel.Action, InventoryListViewModel.Message>(
    State(sort = Sort.entries.firstOrNull { it.key == storage.string(SORT_KEY) } ?: Sort.Name),
    dispatcher,
    Message::ViewAction,
) {
    enum class Status { Loading, Loaded, Failed }

    enum class Sort {
        Name, Stock;

        val key get() = name.lowercase()
    }

    data class State(
        val status: Status = Status.Loading,
        val products: List<Product> = emptyList(),
        val sort: Sort,
        /** A product to open once the list has loaded, from a deep link. */
        val productToOpen: String? = null,
    )

    sealed interface Action {
        data object Reload : Action
        data class SelectProduct(val id: String) : Action
        data object ToggleSort : Action
        data object AddProduct : Action
    }

    sealed interface Message {
        data class ViewAction(val action: Action) : Message
        data class Loaded(val products: List<Product>) : Message
        data object LoadFailed : Message
        /** A link's product: opened now if the list has loaded, else once it does. A failed list loads again. */
        data class OpenWhenLoaded(val productId: String) : Message

        /** A newer link replaces one still waiting for the list. */
        data object CancelOpen : Message
    }

    init {
        send(Action.Reload)
    }

    override fun update(state: State, message: Message): State = when (message) {
        is Message.ViewAction -> when (val action = message.action) {
            Action.Reload -> load(state)
            is Action.SelectProduct -> {
                open(action.id, state)
                state
            }
            Action.ToggleSort -> {
                val sort = if (state.sort == Sort.Name) Sort.Stock else Sort.Name
                storage.set(SORT_KEY, sort.key)
                state.copy(sort = sort, products = sorted(state.products, sort))
            }
            Action.AddProduct -> {
                addProduct()
                state
            }
        }
        is Message.Loaded -> {
            val loaded = state.copy(status = Status.Loaded, products = sorted(message.products, state.sort), productToOpen = null)
            state.productToOpen?.let { open(it, loaded) }
            loaded
        }
        Message.LoadFailed -> state.copy(status = Status.Failed, productToOpen = null)
        is Message.OpenWhenLoaded -> when (state.status) {
            Status.Loaded -> {
                open(message.productId, state)
                state
            }
            Status.Loading -> state.copy(productToOpen = message.productId)
            Status.Failed -> load(state.copy(productToOpen = message.productId))
        }
        Message.CancelOpen -> state.copy(productToOpen = null)
    }

    private fun load(state: State): State {
        scope.launch {
            send(
                try {
                    Message.Loaded(service.products())
                } catch (_: IOException) {
                    Message.LoadFailed
                },
            )
        }
        return state.copy(status = Status.Loading)
    }

    /** An id that is not in the list opens nothing. */
    private fun open(id: String, state: State) {
        state.products.firstOrNull { it.id == id }?.let(openProduct)
    }

    private fun sorted(products: List<Product>, sort: Sort) = when (sort) {
        Sort.Name -> products.sortedBy { it.name }
        Sort.Stock -> products.sortedWith(compareBy({ it.stockCount }, { it.name }))
    }

    private companion object {
        const val SORT_KEY = "inventory.sort"
    }
}
