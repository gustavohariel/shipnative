package dev.shipnative.inventory.core

import dev.shipnative.inventory.core.SignInViewModel.Action
import dev.shipnative.introspection.IntrospectionAction
import dev.shipnative.introspection.IntrospectionInput
import dev.shipnative.introspection.IntrospectionNode
import dev.shipnative.introspection.JsonNumber
import dev.shipnative.introspection.JsonObject
import dev.shipnative.introspection.JsonString
import dev.shipnative.introspection.JsonType
import dev.shipnative.introspection.JsonValue
import dev.shipnative.introspection.asString

class SignInViewModelIntrospectionNode(private val viewModel: SignInViewModel) : IntrospectionNode {
    override val name = "SignIn"

    override val state: Map<String, JsonValue>
        get() = viewModel.state.value.let { state ->
            mapOf(
                "email" to JsonString(state.email),
                "passwordLength" to JsonNumber(state.password.length),
                "status" to JsonString(state.status.name.lowercase()),
            )
        }

    override val actions: List<IntrospectionAction>
        get() = listOf(
            IntrospectionAction("SetEmail", SetEmailInput) {
                viewModel.send(Action.SetEmail(it.email))
            },
            IntrospectionAction("SetPassword", SetPasswordInput) {
                viewModel.send(Action.SetPassword(it.password))
            },
            IntrospectionAction("Submit") {
                viewModel.send(Action.Submit)
            },
        )
}

internal data class SetEmailInput(val email: String) {
    companion object : IntrospectionInput<SetEmailInput> {
        override val schema = mapOf("email" to JsonType.STRING)
        override fun decode(payload: JsonObject) = SetEmailInput(payload["email"].asString())
    }
}

internal data class SetPasswordInput(val password: String) {
    companion object : IntrospectionInput<SetPasswordInput> {
        override val schema = mapOf("password" to JsonType.STRING)
        override fun decode(payload: JsonObject) = SetPasswordInput(payload["password"].asString())
    }
}
