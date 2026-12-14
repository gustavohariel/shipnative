package dev.shipnative.inventory.core

import dev.shipnative.introspection.IntrospectionAction
import dev.shipnative.introspection.IntrospectionNode
import dev.shipnative.introspection.JsonString
import dev.shipnative.introspection.JsonValue

class SettingsViewModelIntrospectionNode(private val viewModel: SettingsViewModel) : IntrospectionNode {
    override val name = "Settings"

    override val state: Map<String, JsonValue>
        get() = mapOf("email" to JsonString(viewModel.state.value.email))

    override val actions: List<IntrospectionAction>
        get() = listOf(
            IntrospectionAction("SignOut") {
                viewModel.send(SettingsViewModel.Action.SignOut)
            },
        )
}
