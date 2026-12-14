package dev.shipnative.inventory.core

import kotlinx.coroutines.CoroutineDispatcher

class SettingsViewModel internal constructor(
    email: String,
    dispatcher: CoroutineDispatcher,
    private val signOut: () -> Unit,
) : ViewModel<SettingsViewModel.State, SettingsViewModel.Action, SettingsViewModel.Message>(
    State(email),
    dispatcher,
    Message::ViewAction,
) {
    data class State(val email: String)

    sealed interface Action {
        data object SignOut : Action
    }

    sealed interface Message {
        data class ViewAction(val action: Action) : Message
    }

    override fun update(state: State, message: Message): State = when (message) {
        is Message.ViewAction -> when (message.action) {
            Action.SignOut -> {
                signOut()
                state
            }
        }
    }
}
