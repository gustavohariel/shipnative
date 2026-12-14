package dev.shipnative.inventory.core

import dev.shipnative.inventory.core.InventoryDetailViewModel.Action
import dev.shipnative.introspection.IntrospectionAction
import dev.shipnative.introspection.IntrospectionInput
import dev.shipnative.introspection.IntrospectionNode
import dev.shipnative.introspection.JsonBool
import dev.shipnative.introspection.JsonNumber
import dev.shipnative.introspection.JsonObject
import dev.shipnative.introspection.JsonString
import dev.shipnative.introspection.JsonType
import dev.shipnative.introspection.JsonValue
import dev.shipnative.introspection.asInt

class InventoryDetailViewModelIntrospectionNode(private val viewModel: InventoryDetailViewModel) : IntrospectionNode {
    override val name = "InventoryDetail"

    override val state: Map<String, JsonValue>
        get() = viewModel.state.value.let { state ->
            mapOf(
                "productId" to JsonString(state.productId),
                "stockCount" to JsonNumber(state.stockCount),
                "isSaved" to JsonBool(state.isSaved),
                "saveFailed" to JsonBool(state.saveFailed),
            )
        }

    override val actions: List<IntrospectionAction>
        get() = listOf(
            IntrospectionAction("Increment") {
                viewModel.send(Action.Increment)
            },
            IntrospectionAction("Decrement") {
                viewModel.send(Action.Decrement)
            },
            IntrospectionAction("Save") {
                viewModel.send(Action.Save)
            },
            IntrospectionAction("SetQuantity", SetQuantityInput) {
                viewModel.send(Action.SetQuantity(it.quantity))
            },
        )
}

internal data class SetQuantityInput(val quantity: Int) {
    companion object : IntrospectionInput<SetQuantityInput> {
        override val schema = mapOf("quantity" to JsonType.NUMBER)
        override fun decode(payload: JsonObject) = SetQuantityInput(payload["quantity"].asInt())
    }
}
