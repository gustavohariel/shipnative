package dev.shipnative.inventory.core

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Actions in, state out. A view reads [state] and calls `send(action)`. [update] is the only place
 * state changes, and `send(message)` is its only caller. Service results come back as messages
 * too, on the dispatcher passed in: Main in the app, a single thread in the CLI.
 */
abstract class ViewModel<State, Action, Message>(
    initialState: State,
    dispatcher: CoroutineDispatcher,
    private val viewAction: (Action) -> Message,
) {
    private val mutableState = MutableStateFlow(initialState)
    val state: StateFlow<State> = mutableState.asStateFlow()
    protected val scope = CoroutineScope(SupervisorJob() + dispatcher)

    protected abstract fun update(state: State, message: Message): State

    fun send(action: Action) {
        send(viewAction(action))
    }

    internal fun send(message: Message) {
        mutableState.value = update(mutableState.value, message)
    }
}
