package dev.shipnative.inventory.core

// What Core needs from the host. The app passes real implementations, the CLI passes fixtures.

data class HttpRequest(
    val method: String,
    val path: String,
    val body: String? = null,
    val headers: Map<String, String> = emptyMap(),
)

data class HttpResponse(val status: Int, val body: String = "")

interface HttpTransport {
    /** Throws an IOException when there is no response. */
    suspend fun send(request: HttpRequest): HttpResponse
}

interface Storage {
    fun string(key: String): String?
    fun set(key: String, value: String)
    fun remove(key: String)
}

/** Storage the device encrypts and leaves out of backups: the Android Keystore in the app. The session lives here. */
interface SecretStorage : Storage
