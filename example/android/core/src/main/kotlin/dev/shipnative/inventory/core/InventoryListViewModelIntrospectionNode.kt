package dev.shipnative.inventory.core

import dev.shipnative.inventory.core.InventoryListViewModel.Action
import dev.shipnative.introspection.IntrospectionAction
import dev.shipnative.introspection.IntrospectionInput
import dev.shipnative.introspection.IntrospectionNode
import dev.shipnative.introspection.JsonArray
import dev.shipnative.introspection.JsonNumber
import dev.shipnative.introspection.JsonObject
import dev.shipnative.introspection.JsonString
import dev.shipnative.introspection.JsonType
import dev.shipnative.introspection.JsonValue
import dev.shipnative.introspection.asString

class InventoryListViewModelIntrospectionNode(private val viewModel: InventoryListViewModel) : IntrospectionNode {
    override val name = "InventoryList"

    override val state: Map<String, JsonValue>
        get() = viewModel.state.value.let { state ->
            mapOf(
                "status" to JsonString(state.status.name.lowercase()),
                "products" to JsonArray(
                    state.products.map { product ->
                        JsonObject(
                            mapOf(
                                "id" to JsonString(product.id),
                                "name" to JsonString(product.name),
                                "stockCount" to JsonNumber(product.stockCount),
                            ),
                        )
                    },
                ),
                "sort" to JsonString(state.sort.key),
            )
        }

    override val actions: List<IntrospectionAction>
        get() = listOf(
            IntrospectionAction("Reload") {
                viewModel.send(Action.Reload)
            },
            IntrospectionAction("SelectProduct", SelectProductInput) {
                viewModel.send(Action.SelectProduct(it.id))
            },
            IntrospectionAction("ToggleSort") {
                viewModel.send(Action.ToggleSort)
            },
            IntrospectionAction("AddProduct") {
                viewModel.send(Action.AddProduct)
            },
        )
}

internal data class SelectProductInput(val id: String) {
    companion object : IntrospectionInput<SelectProductInput> {
        override val schema = mapOf("id" to JsonType.STRING)
        override fun decode(payload: JsonObject) = SelectProductInput(payload["id"].asString())
    }
}
