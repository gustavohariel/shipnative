package dev.shipnative.inventory.core

import dev.shipnative.introspection.IntrospectionAction
import dev.shipnative.introspection.IntrospectionNode
import dev.shipnative.introspection.JsonArray
import dev.shipnative.introspection.JsonString
import dev.shipnative.introspection.JsonValue

/** Lends `dismiss`. Its child is the top presented route, or the tabs when nothing is presented. */
class ModalNavigatorIntrospectionNode(private val viewModel: ModalNavigator) : IntrospectionNode {
    override val name = "ModalNavigator"

    override val state: Map<String, JsonValue>
        get() = mapOf("routes" to JsonArray(viewModel.state.value.routes.map { JsonString(it.introspectionNode().name) }))

    override val actions: List<IntrospectionAction>
        get() = listOf(
            IntrospectionAction("dismiss") {
                viewModel.send(ModalNavigator.Action.Dismiss)
            },
        )

    override val child: IntrospectionNode
        get() = viewModel.state.value.routes.lastOrNull()?.introspectionNode() ?: TabNavigatorIntrospectionNode(viewModel.tabs)
}

private fun ModalRoute.introspectionNode(): IntrospectionNode = when (this) {
    is ModalRoute.NewProduct -> NewProductViewModelIntrospectionNode(viewModel)
}
