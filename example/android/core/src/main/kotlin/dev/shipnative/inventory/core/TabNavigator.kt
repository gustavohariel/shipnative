package dev.shipnative.inventory.core

import kotlinx.coroutines.CoroutineDispatcher

/** One stack per tab. Switching tabs leaves each stack as it was. */
class TabNavigator internal constructor(
    val inventory: StackNavigator,
    val settings: StackNavigator,
    dispatcher: CoroutineDispatcher,
) : ViewModel<TabNavigator.State, TabNavigator.Action, TabNavigator.Message>(State(), dispatcher, Message::ViewAction) {
    enum class Tab {
        Inventory, Settings;

        val key get() = name.lowercase()
    }

    data class State(val tabs: List<Tab> = Tab.entries, val selected: Tab = Tab.Inventory)

    sealed interface Action {
        data class SelectTab(val tab: Tab) : Action
    }

    sealed interface Message {
        data class ViewAction(val action: Action) : Message
    }

    fun stack(tab: Tab) = when (tab) {
        Tab.Inventory -> inventory
        Tab.Settings -> settings
    }

    override fun update(state: State, message: Message): State = when (message) {
        is Message.ViewAction -> when (val action = message.action) {
            is Action.SelectTab -> state.copy(selected = action.tab)
        }
    }
}
