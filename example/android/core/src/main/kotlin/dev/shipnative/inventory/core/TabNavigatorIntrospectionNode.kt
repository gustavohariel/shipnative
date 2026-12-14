package dev.shipnative.inventory.core

import dev.shipnative.inventory.core.TabNavigator.Tab
import dev.shipnative.introspection.IntrospectionAction
import dev.shipnative.introspection.IntrospectionInput
import dev.shipnative.introspection.IntrospectionNode
import dev.shipnative.introspection.JsonArray
import dev.shipnative.introspection.JsonException
import dev.shipnative.introspection.JsonObject
import dev.shipnative.introspection.JsonString
import dev.shipnative.introspection.JsonType
import dev.shipnative.introspection.JsonValue
import dev.shipnative.introspection.asString

/** Lends `selectTab` to the selected tab's stack, which is its child. */
class TabNavigatorIntrospectionNode(private val viewModel: TabNavigator) : IntrospectionNode {
    override val name = "TabNavigator"

    override val state: Map<String, JsonValue>
        get() = viewModel.state.value.let { state ->
            mapOf(
                "tabs" to JsonArray(state.tabs.map { JsonString(it.key) }),
                "selected" to JsonString(state.selected.key),
            )
        }

    override val actions: List<IntrospectionAction>
        get() = listOf(
            IntrospectionAction("selectTab", SelectTabInput) {
                viewModel.send(TabNavigator.Action.SelectTab(it.tab))
            },
        )

    override val child: IntrospectionNode
        get() = StackNavigatorIntrospectionNode(viewModel.stack(viewModel.state.value.selected))
}

/** A tab that does not exist fails to decode, so the session refuses it. */
internal data class SelectTabInput(val tab: Tab) {
    companion object : IntrospectionInput<SelectTabInput> {
        override val schema = mapOf("tab" to JsonType.STRING)
        override fun decode(payload: JsonObject): SelectTabInput {
            val key = payload["tab"].asString()
            return SelectTabInput(Tab.entries.firstOrNull { it.key == key } ?: throw JsonException("no tab $key"))
        }
    }
}
