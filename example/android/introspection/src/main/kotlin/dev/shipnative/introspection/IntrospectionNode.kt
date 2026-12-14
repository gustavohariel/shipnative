package dev.shipnative.introspection

interface IntrospectionNode {
    val name: String
    val state: Map<String, JsonValue>
    val actions: List<IntrospectionAction>
    val child: IntrospectionNode? get() = null
}

/** The payload type of an action. `schema` maps each field to its JSON type, written by hand. */
interface IntrospectionInput<Input> {
    val schema: Map<String, JsonType>

    /** Throws [JsonException] when a field does not fit, e.g. 40.5 for an Int. */
    fun decode(payload: JsonObject): Input
}

class IntrospectionAction private constructor(
    val title: String,
    val input: Map<String, JsonType>?,
    internal val perform: (JsonObject) -> Unit,
) {
    constructor(title: String, perform: () -> Unit) : this(title, null, { perform() })

    companion object {
        operator fun <Input> invoke(title: String, input: IntrospectionInput<Input>, perform: (Input) -> Unit) =
            IntrospectionAction(title, input.schema) { perform(input.decode(it)) }
    }
}
