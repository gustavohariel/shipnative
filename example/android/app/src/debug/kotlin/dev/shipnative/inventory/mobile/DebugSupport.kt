package dev.shipnative.inventory.mobile

import android.content.Context
import android.util.Log
import dev.shipnative.inventory.core.Fixture
import dev.shipnative.inventory.core.FixtureTransport
import dev.shipnative.inventory.core.HttpTransport
import dev.shipnative.inventory.core.InventoryCore
import dev.shipnative.inventory.core.InventoryCoreIntrospectionNode
import dev.shipnative.introspection.IntrospectionSession
import dev.shipnative.introspection.JsonException
import dev.shipnative.introspection.JsonNull
import dev.shipnative.introspection.JsonObject
import dev.shipnative.introspection.parseJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket

// Debug builds only; src/release has stand-ins with the same signatures.

fun bundledFixtureTransport(context: Context): HttpTransport =
    FixtureTransport(Fixture.parse(context.assets.open("Inventory.stockCount2.json").bufferedReader().use { it.readText() }))

/**
 * Speaks the CLI's `ls` and `do` on 127.0.0.1:8765 against the ViewModels on screen, so the
 * emulator updates as commands arrive: `adb forward tcp:8765 tcp:8765`, then
 * `bun run cli android --port 8765`.
 */
fun startDebugServer(core: InventoryCore) {
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        val server = try {
            ServerSocket(8765, 0, InetAddress.getLoopbackAddress())
        } catch (e: IOException) {
            Log.w("DebugServer", "Could not listen on 8765", e)
            return@launch
        }
        while (true) {
            val socket = server.accept()
            launch {
                socket.use {
                    val writer = it.getOutputStream().bufferedWriter()
                    it.getInputStream().bufferedReader().lineSequence().forEach { line ->
                        val reply = withContext(Dispatchers.Main) { handle(line, core) }
                        writer.write(reply + "\n")
                        writer.flush()
                    }
                }
            }
        }
    }
}

private fun handle(line: String, core: InventoryCore): String {
    val request = try {
        parseJson(line)
    } catch (_: JsonException) {
        JsonNull
    }
    return JsonObject(IntrospectionSession(InventoryCoreIntrospectionNode(core)).handle(request)).toString()
}
