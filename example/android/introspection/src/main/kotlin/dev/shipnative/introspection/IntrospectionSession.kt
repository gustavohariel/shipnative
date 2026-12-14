package dev.shipnative.introspection

/**
 * Answers `ls` and `do` against a tree of nodes. The focused node is the deepest one reached by
 * following `child` from the root; its ancestors lend it their actions. Call it on the thread
 * the ViewModels run on.
 */
class IntrospectionSession(private val root: IntrospectionNode) {
    /**
     * `{"cmd":"ls"}` or `{"cmd":"do","action":"SetQuantity","payload":{"quantity":40}}`.
     * The reply describes the focused node as it is once the action has run.
     */
    fun handle(request: JsonValue): Map<String, JsonValue> = try {
        val fields = (request as? JsonObject)?.fields.orEmpty()
        when (val cmd = fields["cmd"]) {
            JsonString("ls") -> {}
            JsonString("do") -> {
                val title = (fields["action"] as? JsonString)?.value ?: throw Refusal("do needs an action")
                perform(title, fields["payload"] ?: JsonObject(emptyMap()))
            }
            else -> throw Refusal("Unknown command ${cmd ?: JsonNull}")
        }
        val focused = path().last()
        mapOf(
            "ok" to JsonBool(true),
            "name" to JsonString(focused.name),
            "state" to JsonObject(focused.state),
            "actions" to describe(actions()),
        )
    } catch (refusal: Refusal) {
        mapOf(
            "ok" to JsonBool(false),
            "error" to JsonString(refusal.message),
            "actions" to describe(actions()),
        )
    }

    private fun path(): List<IntrospectionNode> = generateSequence(root) { it.child }.toList()

    /** The focused node's actions first, then the ones each ancestor lends, nearest first. */
    private fun actions(): List<IntrospectionAction> = path().reversed().flatMap { it.actions }

    private fun perform(title: String, payload: JsonValue) {
        val action = actions().firstOrNull { it.title == title }
            ?: throw Refusal("Unknown action ${JsonString(title)} on ${path().last().name}")
        val schema = action.input
        if (schema == null) {
            if (payload != JsonObject(emptyMap()) && payload != JsonNull) {
                throw Refusal("$title takes no payload, got $payload")
            }
            return action.perform(JsonObject(emptyMap()))
        }
        val expected = Refusal("$title expects ${describe(schema)}, got $payload")
        if (payload !is JsonObject ||
            payload.fields.keys != schema.keys ||
            payload.fields.any { (key, value) -> schema[key] != value.type }
        ) {
            throw expected
        }
        try {
            action.perform(payload)
        } catch (_: JsonException) {
            throw expected
        }
    }

    private fun describe(actions: List<IntrospectionAction>) = JsonArray(
        actions.map { action ->
            JsonObject(
                buildMap {
                    put("title", JsonString(action.title))
                    action.input?.let { put("input", describe(it)) }
                },
            )
        },
    )

    private fun describe(schema: Map<String, JsonType>) = JsonObject(schema.mapValues { JsonString(it.value.toString()) })

    private class Refusal(override val message: String) : Exception(message)
}
