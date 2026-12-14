package dev.shipnative.inventory.core

import dev.shipnative.introspection.JsonArray
import dev.shipnative.introspection.JsonException
import dev.shipnative.introspection.JsonObject
import dev.shipnative.introspection.JsonValue
import dev.shipnative.introspection.asInt
import dev.shipnative.introspection.asObject
import dev.shipnative.introspection.asString
import dev.shipnative.introspection.parseJson
import java.io.IOException

/**
 * What would come from outside the process, read from `fixtures/<Name>.json`:
 *
 *     {
 *       "http": {
 *         "GET /products": {"status": 200, "body": [...]},
 *         "PUT /products/1": [{"status": 503}, {"status": 200}],
 *         "POST /products": {"request": {"headers": {"Authorization": "Bearer t0k3n"}, "body": {"name": "Tea"}}, "status": 201}
 *       },
 *       "storage": {"inventory.sort": "stock"},
 *       "secrets": {"session.token": "token-ana", "session.email": "ana@example.com"}
 *     }
 *
 * A list of responses is served in order and its last one repeats. A response with a `request` is
 * served only to a request that carries those headers and a body equal to that JSON.
 */
class Fixture(
    val responses: Map<String, List<CannedResponse>> = emptyMap(),
    val storage: Map<String, String> = emptyMap(),
    val secrets: Map<String, String> = emptyMap(),
) {
    /** [other] wins wherever both define the same request, storage key or secret. */
    fun merging(other: Fixture) = Fixture(responses + other.responses, storage + other.storage, secrets + other.secrets)

    companion object {
        fun parse(json: String): Fixture {
            val root = parseJson(json) as? JsonObject ?: throw JsonException("A fixture is a JSON object")
            val http = root.fields["http"]?.asObject()?.fields.orEmpty()
            return Fixture(
                responses = http.mapValues { (key, value) ->
                    (if (value is JsonArray) value.items else listOf(value)).map { entry ->
                        val response = entry.asObject()
                        val status = response.fields["status"]?.asInt() ?: throw JsonException("$key needs a status")
                        val request = response.fields["request"]?.asObject()?.fields.orEmpty()
                        CannedResponse(
                            headers = request["headers"]?.asObject()?.fields.orEmpty().mapValues { it.value.asString() },
                            body = request["body"],
                            response = HttpResponse(status, response.fields["body"]?.toString().orEmpty()),
                        )
                    }
                },
                storage = root.fields["storage"]?.asObject()?.fields.orEmpty().mapValues { it.value.asString() },
                secrets = root.fields["secrets"]?.asObject()?.fields.orEmpty().mapValues { it.value.asString() },
            )
        }
    }
}

/** A response, and what the request must carry to get it. Unlisted headers and an unlisted body match anything. */
class CannedResponse(val headers: Map<String, String>, val body: JsonValue?, val response: HttpResponse) {
    /** Null when [request] carries everything listed, otherwise what differs. */
    internal fun difference(request: HttpRequest): String? {
        val differences = headers.toSortedMap().mapNotNull { (name, expected) ->
            val sent = request.headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value
            if (sent == expected) null else "header $name was ${sent?.let { "\"$it\"" } ?: "missing"}, expected \"$expected\""
        }.toMutableList()
        if (body != null) {
            val sent = request.body?.let {
                try {
                    parseJson(it)
                } catch (_: JsonException) {
                    null
                }
            }
            if (sent != body) differences += "body was ${sent ?: request.body ?: "empty"}, expected $body"
        }
        return differences.joinToString("; ").ifEmpty { null }
    }
}

/**
 * Serves a fixture's responses. A request it has no matching response for gets an IOException, and
 * [onUnmatched] is told what was wrong.
 */
class FixtureTransport(fixture: Fixture, private val onUnmatched: (String) -> Unit = {}) : HttpTransport {
    private val responses = fixture.responses.toMutableMap()

    override suspend fun send(request: HttpRequest): HttpResponse {
        val key = "${request.method} ${request.path}"
        val queue = responses[key].orEmpty()
        val canned = queue.firstOrNull() ?: unmatched("no fixture for $key")
        canned.difference(request)?.let { unmatched("$key: $it") }
        if (queue.size > 1) responses[key] = queue.drop(1)
        return canned.response
    }

    private fun unmatched(description: String): Nothing {
        onUnmatched(description)
        throw IOException(description)
    }
}
