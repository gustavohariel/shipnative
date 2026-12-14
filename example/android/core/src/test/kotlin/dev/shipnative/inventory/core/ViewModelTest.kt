package dev.shipnative.inventory.core

import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals

class Toggle : ViewModel<Toggle.State, Toggle.Action, Toggle.Message>(State(), Dispatchers.Unconfined, Message::ViewAction) {
    data class State(val isOn: Boolean = false, val log: List<String> = emptyList())

    sealed interface Action {
        data object Flip : Action
    }

    sealed interface Message {
        data class ViewAction(val action: Action) : Message
        data object Confirmed : Message
    }

    override fun update(state: State, message: Message): State = when (message) {
        is Message.ViewAction -> state.copy(isOn = !state.isOn, log = state.log + "flip")
        Message.Confirmed -> state.copy(log = state.log + "confirmed")
    }
}

class ViewModelTest {
    @Test
    fun sendActionReachesUpdateAsAViewAction() {
        val toggle = Toggle()
        toggle.send(Toggle.Action.Flip)
        assertEquals(true, toggle.state.value.isOn)
        toggle.send(Toggle.Action.Flip)
        assertEquals(Toggle.State(isOn = false, log = listOf("flip", "flip")), toggle.state.value)
    }

    @Test
    fun messagesGoThroughUpdateInTheOrderSent() {
        val toggle = Toggle()
        toggle.send(Toggle.Action.Flip)
        toggle.send(Toggle.Message.Confirmed)
        assertEquals(listOf("flip", "confirmed"), toggle.state.value.log)
    }
}
