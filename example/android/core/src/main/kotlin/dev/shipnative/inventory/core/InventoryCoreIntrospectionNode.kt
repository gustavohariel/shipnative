package dev.shipnative.inventory.core

import dev.shipnative.introspection.IntrospectionAction
import dev.shipnative.introspection.IntrospectionInput
import dev.shipnative.introspection.IntrospectionNode
import dev.shipnative.introspection.JsonObject
import dev.shipnative.introspection.JsonType
import dev.shipnative.introspection.JsonValue
import dev.shipnative.introspection.asString

/** Lends `openLink`, so the CLI can do what the OS does when it hands the app a link. */
class InventoryCoreIntrospectionNode(private val core: InventoryCore) : IntrospectionNode {
    override val name = "InventoryCore"
    override val state = emptyMap<String, JsonValue>()

    override val actions: List<IntrospectionAction>
        get() = listOf(
            IntrospectionAction("openLink", OpenLinkInput) {
                core.send(InventoryCore.Action.OpenLink(it.url))
            },
        )

    override val child: IntrospectionNode?
        get() = when (val screen = core.state.value.screen) {
            is InventoryCore.Screen.SignedOut -> SignInViewModelIntrospectionNode(screen.viewModel)
            is InventoryCore.Screen.SignedIn -> ModalNavigatorIntrospectionNode(screen.home.modal)
            null -> null
        }
}

internal data class OpenLinkInput(val url: String) {
    companion object : IntrospectionInput<OpenLinkInput> {
        override val schema = mapOf("url" to JsonType.STRING)
        override fun decode(payload: JsonObject) = OpenLinkInput(payload["url"].asString())
    }
}
