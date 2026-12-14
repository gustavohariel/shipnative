package dev.shipnative.inventory.core

import kotlinx.coroutines.CoroutineDispatcher

sealed interface ModalRoute {
    data class NewProduct(val viewModel: NewProductViewModel) : ModalRoute
}

/** Presents routes over the tabs. While one is presented, the tabs are not on screen. */
class ModalNavigator internal constructor(
    val tabs: TabNavigator,
    dispatcher: CoroutineDispatcher,
) : ViewModel<ModalNavigator.State, ModalNavigator.Action, ModalNavigator.Message>(State(), dispatcher, Message::ViewAction) {
    data class State(val routes: List<ModalRoute> = emptyList())

    sealed interface Action {
        data object Dismiss : Action
    }

    sealed interface Message {
        data class ViewAction(val action: Action) : Message
        data class Present(val route: ModalRoute) : Message

        /** Dismisses that route only, if it is still presented. */
        data class Dismiss(val route: ModalRoute) : Message
        data object DismissAll : Message
    }

    override fun update(state: State, message: Message): State = when (message) {
        is Message.ViewAction -> when (message.action) {
            Action.Dismiss -> state.copy(routes = state.routes.dropLast(1))
        }
        is Message.Present -> state.copy(routes = state.routes + message.route)
        is Message.Dismiss -> state.copy(routes = state.routes - message.route)
        Message.DismissAll -> state.copy(routes = emptyList())
    }
}
