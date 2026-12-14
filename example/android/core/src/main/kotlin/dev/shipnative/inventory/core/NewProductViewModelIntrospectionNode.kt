package dev.shipnative.inventory.core

import dev.shipnative.inventory.core.NewProductViewModel.Action
import dev.shipnative.introspection.IntrospectionAction
import dev.shipnative.introspection.IntrospectionInput
import dev.shipnative.introspection.IntrospectionNode
import dev.shipnative.introspection.JsonObject
import dev.shipnative.introspection.JsonString
import dev.shipnative.introspection.JsonType
import dev.shipnative.introspection.JsonValue
import dev.shipnative.introspection.asString

class NewProductViewModelIntrospectionNode(private val viewModel: NewProductViewModel) : IntrospectionNode {
    override val name = "NewProduct"

    override val state: Map<String, JsonValue>
        get() = viewModel.state.value.let { state ->
            mapOf(
                "name" to JsonString(state.name),
                "status" to JsonString(state.status.name.lowercase()),
            )
        }

    override val actions: List<IntrospectionAction>
        get() = listOf(
            IntrospectionAction("SetName", SetNameInput) {
                viewModel.send(Action.SetName(it.name))
            },
            IntrospectionAction("Create") {
                viewModel.send(Action.Create)
            },
        )
}

internal data class SetNameInput(val name: String) {
    companion object : IntrospectionInput<SetNameInput> {
        override val schema = mapOf("name" to JsonType.STRING)
        override fun decode(payload: JsonObject) = SetNameInput(payload["name"].asString())
    }
}
