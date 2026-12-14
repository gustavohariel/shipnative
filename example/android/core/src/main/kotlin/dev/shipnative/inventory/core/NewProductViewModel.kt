package dev.shipnative.inventory.core

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import java.io.IOException

/** [onCreated] is given this screen, so the caller closes this one and not whatever is on top. */
class NewProductViewModel internal constructor(
    private val service: InventoryService,
    dispatcher: CoroutineDispatcher,
    private val onCreated: (NewProductViewModel) -> Unit,
) : ViewModel<NewProductViewModel.State, NewProductViewModel.Action, NewProductViewModel.Message>(
    State(),
    dispatcher,
    Message::ViewAction,
) {
    enum class Status { Editing, Creating, Failed }

    data class State(val name: String = "", val status: Status = Status.Editing)

    sealed interface Action {
        data class SetName(val name: String) : Action
        data object Create : Action
    }

    sealed interface Message {
        data class ViewAction(val action: Action) : Message
        data object Created : Message
        data object CreateFailed : Message
    }

    override fun update(state: State, message: Message): State = when (message) {
        is Message.ViewAction -> when (val action = message.action) {
            is Action.SetName ->
                state.copy(name = action.name, status = if (state.status == Status.Failed) Status.Editing else state.status)
            Action.Create ->
                if (state.name.isEmpty() || state.status == Status.Creating) {
                    state
                } else {
                    scope.launch {
                        send(
                            try {
                                service.create(state.name)
                                Message.Created
                            } catch (_: IOException) {
                                Message.CreateFailed
                            },
                        )
                    }
                    state.copy(status = Status.Creating)
                }
        }
        Message.Created -> {
            onCreated(this)
            state
        }
        Message.CreateFailed -> state.copy(status = Status.Failed)
    }
}
