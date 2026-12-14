package dev.shipnative.inventory.core

import dev.shipnative.introspection.IntrospectionAction
import dev.shipnative.introspection.IntrospectionNode
import dev.shipnative.introspection.JsonArray
import dev.shipnative.introspection.JsonString
import dev.shipnative.introspection.JsonValue

/** Lends `goBack` to the route on top, which is its child. */
class StackNavigatorIntrospectionNode(private val viewModel: StackNavigator) : IntrospectionNode {
    override val name = "StackNavigator"

    override val state: Map<String, JsonValue>
        get() = mapOf("routes" to JsonArray(viewModel.state.value.routes.map { JsonString(it.introspectionNode().name) }))

    override val actions: List<IntrospectionAction>
        get() = listOf(
            IntrospectionAction("goBack") {
                viewModel.send(StackNavigator.Action.GoBack)
            },
        )

    override val child: IntrospectionNode?
        get() = viewModel.state.value.routes.lastOrNull()?.introspectionNode()
}

private fun Route.introspectionNode(): IntrospectionNode = when (this) {
    is Route.InventoryList -> InventoryListViewModelIntrospectionNode(viewModel)
    is Route.InventoryDetail -> InventoryDetailViewModelIntrospectionNode(viewModel)
    is Route.Settings -> SettingsViewModelIntrospectionNode(viewModel)
}
