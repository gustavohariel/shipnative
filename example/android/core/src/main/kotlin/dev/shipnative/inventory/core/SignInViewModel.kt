package dev.shipnative.inventory.core

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import java.io.IOException

class SignInViewModel internal constructor(
    private val service: SessionService,
    dispatcher: CoroutineDispatcher,
    private val onSignedIn: (Session.SignedIn) -> Unit,
) : ViewModel<SignInViewModel.State, SignInViewModel.Action, SignInViewModel.Message>(State(), dispatcher, Message::ViewAction) {
    enum class Status { Editing, Submitting, Failed }

    data class State(val email: String = "", val password: String = "", val status: Status = Status.Editing)

    sealed interface Action {
        data class SetEmail(val email: String) : Action
        data class SetPassword(val password: String) : Action
        data object Submit : Action
    }

    sealed interface Message {
        data class ViewAction(val action: Action) : Message
        data class SignedIn(val session: Session.SignedIn) : Message
        data object SignInFailed : Message
    }

    override fun update(state: State, message: Message): State = when (message) {
        is Message.ViewAction -> when (val action = message.action) {
            is Action.SetEmail -> state.copy(email = action.email, status = editedStatus(state))
            is Action.SetPassword -> state.copy(password = action.password, status = editedStatus(state))
            Action.Submit ->
                if (state.status == Status.Submitting) {
                    state
                } else {
                    scope.launch {
                        send(
                            try {
                                Message.SignedIn(service.signIn(state.email, state.password))
                            } catch (_: IOException) {
                                Message.SignInFailed
                            },
                        )
                    }
                    state.copy(status = Status.Submitting)
                }
        }
        is Message.SignedIn -> {
            onSignedIn(message.session)
            state
        }
        Message.SignInFailed -> state.copy(status = Status.Failed)
    }

    /** Typing after a failure clears it. */
    private fun editedStatus(state: State) = if (state.status == Status.Failed) Status.Editing else state.status
}
