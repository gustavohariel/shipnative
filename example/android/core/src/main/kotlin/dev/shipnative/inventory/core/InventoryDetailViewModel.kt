package dev.shipnative.inventory.core

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import java.io.IOException

class InventoryDetailViewModel internal constructor(
    product: Product,
    private val service: InventoryService,
    dispatcher: CoroutineDispatcher,
    private val onSaved: () -> Unit,
) : ViewModel<InventoryDetailViewModel.State, InventoryDetailViewModel.Action, InventoryDetailViewModel.Message>(
    State(productId = product.id, stockCount = product.stockCount),
    dispatcher,
    Message::ViewAction,
) {
    data class State(
        val productId: String,
        val stockCount: Int,
        val isSaved: Boolean = false,
        val saveFailed: Boolean = false,
    )

    sealed interface Action {
        data object Increment : Action
        data object Decrement : Action
        data object Save : Action
        data class SetQuantity(val quantity: Int) : Action
    }

    sealed interface Message {
        data class ViewAction(val action: Action) : Message
        data class Saved(val stockCount: Int) : Message
        data object SaveFailed : Message
    }

    override fun update(state: State, message: Message): State = when (message) {
        is Message.ViewAction -> when (val action = message.action) {
            Action.Increment -> state.copy(stockCount = state.stockCount + 1, isSaved = false, saveFailed = false)
            Action.Decrement ->
                if (state.stockCount > 0) state.copy(stockCount = state.stockCount - 1, isSaved = false, saveFailed = false) else state
            is Action.SetQuantity ->
                if (action.quantity >= 0) state.copy(stockCount = action.quantity, isSaved = false, saveFailed = false) else state
            Action.Save -> {
                scope.launch {
                    send(
                        try {
                            service.save(state.productId, state.stockCount)
                            Message.Saved(state.stockCount)
                        } catch (_: IOException) {
                            Message.SaveFailed
                        },
                    )
                }
                state.copy(saveFailed = false)
            }
        }
        // The count may have changed while the request was in flight.
        is Message.Saved -> {
            onSaved()
            state.copy(isSaved = state.stockCount == message.stockCount)
        }
        Message.SaveFailed -> state.copy(saveFailed = true)
    }
}
