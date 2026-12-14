package dev.shipnative.inventory.cli

import java.io.IOException
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI
import java.util.concurrent.atomic.AtomicInteger

/**
 * Blocks every real network connection in this process and counts the attempts. Every reply
 * carries the count, and the test SDK fails the test when it is not zero, even if the app recovered.
 */
object NetworkGuard : ProxySelector() {
    private val count = AtomicInteger()

    val violations get() = count.get()

    fun install() = setDefault(this)

    fun reset() = count.set(0)

    fun record(attempt: String) {
        count.incrementAndGet()
        System.err.println("InventoryCLI: $attempt")
    }

    override fun select(uri: URI): List<Proxy> {
        record("blocked $uri")
        throw IOException("The CLI never reaches the network: $uri")
    }

    override fun connectFailed(uri: URI, address: SocketAddress, error: IOException) {}
}
