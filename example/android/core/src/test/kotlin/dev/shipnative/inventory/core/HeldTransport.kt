package dev.shipnative.inventory.core

import kotlinx.coroutines.CompletableDeferred

/** Holds every request until the test answers it, so the test decides when each one returns. */
class HeldTransport : HttpTransport {
    private val held = mutableListOf<Pair<HttpRequest, CompletableDeferred<HttpResponse>>>()

    override suspend fun send(request: HttpRequest): HttpResponse {
        val reply = CompletableDeferred<HttpResponse>()
        held += request to reply
        return reply.await()
    }

    /** Answers `METHOD /path`, which must have been sent. */
    fun respond(key: String, status: Int, body: String = "") {
        val index = held.indexOfFirst { (request) -> "${request.method} ${request.path}" == key }
        check(index >= 0) { "$key was not sent; held: ${held.map { (request) -> "${request.method} ${request.path}" }}" }
        held.removeAt(index).second.complete(HttpResponse(status, body))
    }
}

class MemoryStorage(values: Map<String, String> = emptyMap()) : SecretStorage {
    private val values = values.toMutableMap()

    override fun string(key: String) = values[key]

    override fun set(key: String, value: String) {
        values[key] = value
    }

    override fun remove(key: String) {
        values.remove(key)
    }
}
