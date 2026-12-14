package dev.shipnative.introspection

import kotlin.test.Test
import kotlin.test.assertEquals

class Counter {
    var count = 0
    var backs = 0
}

data class SetInput(val value: Int) {
    companion object : IntrospectionInput<SetInput> {
        override val schema = mapOf("value" to JsonType.NUMBER)
        override fun decode(payload: JsonObject) = SetInput(payload["value"].asInt())
    }
}

class CounterNode(private val counter: Counter) : IntrospectionNode {
    override val name = "Counter"
    override val state get() = mapOf("count" to JsonNumber(counter.count))
    override val actions
        get() = listOf(
            IntrospectionAction("Increment") { counter.count += 1 },
            IntrospectionAction("Set", SetInput) { counter.count = it.value },
        )
}

class ContainerNode(private val counter: Counter) : IntrospectionNode {
    override val name = "Container"
    override val state = emptyMap<String, JsonValue>()
    override val actions get() = listOf(IntrospectionAction("goBack") { counter.backs += 1 })
    override val child get() = CounterNode(counter)
}

class IntrospectionSessionTest {
    private val counter = Counter()
    private val session = IntrospectionSession(ContainerNode(counter))
    private val actions = parseJson("""[{"title":"Increment"},{"input":{"value":"number"},"title":"Set"},{"title":"goBack"}]""")

    private fun request(json: String) = session.handle(parseJson(json))

    @Test
    fun lsFocusesTheDeepestNodeAndListsLentActionsLast() {
        assertEquals(
            mapOf(
                "ok" to JsonBool(true),
                "name" to JsonString("Counter"),
                "state" to JsonObject(mapOf("count" to JsonNumber(0))),
                "actions" to actions,
            ),
            request("""{"cmd":"ls"}"""),
        )
    }

    @Test
    fun doRunsTheActionAndRepliesWithFreshState() {
        assertEquals("""{"count":40}""", request("""{"cmd":"do","action":"Set","payload":{"value":40}}""")["state"].toString())
        assertEquals("""{"count":41}""", request("""{"cmd":"do","action":"Increment"}""")["state"].toString())
        request("""{"cmd":"do","action":"goBack"}""")
        assertEquals(1, counter.backs)
    }

    @Test
    fun unknownActionIsRefusedWithTheAvailableOnes() {
        assertEquals(
            mapOf(
                "ok" to JsonBool(false),
                "error" to JsonString("""Unknown action "Fly" on Counter"""),
                "actions" to actions,
            ),
            request("""{"cmd":"do","action":"Fly"}"""),
        )
    }

    @Test
    fun malformedPayloadNeverReachesTheAction() {
        for (payload in listOf("""{"value":"40"}""", """{"value":40.5}""", "{}", """{"extra":true,"value":40}""", "[]")) {
            val reply = request("""{"cmd":"do","action":"Set","payload":$payload}""")
            assertEquals(JsonString("""Set expects {"value":"number"}, got $payload"""), reply["error"])
        }
        assertEquals(0, counter.count)
    }

    @Test
    fun actionWithoutInputRefusesAPayload() {
        val reply = request("""{"cmd":"do","action":"Increment","payload":{"by":2}}""")
        assertEquals(JsonString("""Increment takes no payload, got {"by":2}"""), reply["error"])
        assertEquals(0, counter.count)
    }
}
