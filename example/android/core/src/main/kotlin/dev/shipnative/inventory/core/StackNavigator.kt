package dev.shipnative.inventory.core

import kotlinx.coroutines.CoroutineDispatcher

sealed interface Route {
    data class InventoryList(val viewModel: InventoryListViewModel) : Route
    data class InventoryDetail(val viewModel: InventoryDetailViewModel) : Route
    data class Settings(val viewModel: SettingsViewModel) : Route
}

class StackNavigator internal constructor(
    dispatcher: CoroutineDispatcher,
) : ViewModel<StackNavigator.State, StackNavigator.Action, StackNavigator.Message>(State(), dispatcher, Message::ViewAction) {
    data class State(val routes: List<Route> = emptyList())

    sealed interface Action {
        data object GoBack : Action
    }

    sealed interface Message {
        data class ViewAction(val action: Action) : Message
        data class Push(val route: Route) : Message
        data object PopToRoot : Message
    }

    override fun update(state: State, message: Message): State = when (message) {
        is Message.ViewAction -> when (message.action) {
            Action.GoBack -> if (state.routes.size > 1) state.copy(routes = state.routes.dropLast(1)) else state
        }
        is Message.Push -> state.copy(routes = state.routes + message.route)
        Message.PopToRoot -> state.copy(routes = state.routes.take(1))
    }
}
