package dev.shipnative.inventory.core

import dev.shipnative.introspection.JsonNumber
import dev.shipnative.introspection.JsonObject
import dev.shipnative.introspection.JsonString
import dev.shipnative.introspection.asInt
import dev.shipnative.introspection.asList
import dev.shipnative.introspection.asObject
import dev.shipnative.introspection.asString
import dev.shipnative.introspection.parseJson
import java.io.IOException

data class Product(val id: String, val name: String, val stockCount: Int)

// Every failure is an IOException, so callers catch that and never a coroutine's cancellation.

internal interface SessionService {
    suspend fun signIn(email: String, password: String): Session.SignedIn
}

internal interface InventoryService {
    suspend fun products(): List<Product>
    suspend fun save(productId: String, stockCount: Int)
    suspend fun create(name: String)
}

class HttpStatusException(request: HttpRequest, status: Int) :
    IOException("${request.method} ${request.path} returned $status")

/** Signed out it has no token and is used only to sign in. Signed in, every request carries the token. */
internal class InventoryApi(private val transport: HttpTransport, private val token: String? = null) :
    SessionService, InventoryService {
    override suspend fun signIn(email: String, password: String): Session.SignedIn {
        val body = JsonObject(mapOf("email" to JsonString(email), "password" to JsonString(password))).toString()
        val session = parseJson(send(HttpRequest("POST", "/session", body)).body).asObject()
        return Session.SignedIn(session["token"].asString(), session["email"].asString())
    }

    override suspend fun products(): List<Product> =
        parseJson(send(HttpRequest("GET", "/products")).body).asList().map {
            val product = it.asObject()
            Product(product["id"].asString(), product["name"].asString(), product["stockCount"].asInt())
        }

    override suspend fun save(productId: String, stockCount: Int) {
        val body = JsonObject(mapOf("stockCount" to JsonNumber(stockCount))).toString()
        send(HttpRequest("PUT", "/products/$productId", body))
    }

    override suspend fun create(name: String) {
        val body = JsonObject(mapOf("name" to JsonString(name))).toString()
        send(HttpRequest("POST", "/products", body))
    }

    private suspend fun send(request: HttpRequest): HttpResponse {
        val authorized = if (token == null) request else request.copy(headers = request.headers + ("Authorization" to "Bearer $token"))
        val response = transport.send(authorized)
        if (response.status !in 200..299) throw HttpStatusException(authorized, response.status)
        return response
    }
}
