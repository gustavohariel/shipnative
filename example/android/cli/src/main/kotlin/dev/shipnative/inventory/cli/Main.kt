// Runs InventoryCore headless on the JVM. One JSON request per line on stdin, one reply per line on
// stdout. Besides the session's `ls` and `do`, it answers `launch` (rebuild the core from named
// fixtures) and `relaunch` (rebuild it, keeping storage and secrets, as when the user reopens the app).
package dev.shipnative.inventory.cli

import dev.shipnative.inventory.core.Fixture
import dev.shipnative.inventory.core.FixtureTransport
import dev.shipnative.inventory.core.InventoryCore
import dev.shipnative.inventory.core.InventoryCoreIntrospectionNode
import dev.shipnative.introspection.IntrospectionSession
import dev.shipnative.introspection.JsonArray
import dev.shipnative.introspection.JsonBool
import dev.shipnative.introspection.JsonException
import dev.shipnative.introspection.JsonNumber
import dev.shipnative.introspection.JsonObject
import dev.shipnative.introspection.JsonString
import dev.shipnative.introspection.JsonValue
import dev.shipnative.introspection.parseJson
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import java.io.File
import java.util.concurrent.Executors

class Host(private val fixturesDirectory: File, private val dispatcher: CoroutineDispatcher) {
    private var transport: FixtureTransport? = null
    private var storage = InMemoryStorage()
    private var secrets = InMemoryStorage()
    private var core: InventoryCore? = null

    fun handle(line: String): String {
        val reply = try {
            var request = try {
                parseJson(line)
            } catch (_: JsonException) {
                throw CliException("Not a JSON request: $line")
            }
            when ((request as? JsonObject)?.fields?.get("cmd")) {
                JsonString("launch") -> {
                    launch(request.fields["fixtures"] ?: JsonArray(emptyList()))
                    request = LS
                }
                JsonString("relaunch") -> {
                    relaunch()
                    request = LS
                }
                else -> {}
            }
            val core = core ?: throw CliException("""Send {"cmd":"launch","fixtures":[...]} first""")
            IntrospectionSession(InventoryCoreIntrospectionNode(core)).handle(request)
        } catch (e: Exception) {
            mapOf("ok" to JsonBool(false), "error" to JsonString(e.message ?: e.toString()))
        }
        return JsonObject(reply + ("networkViolations" to JsonNumber(NetworkGuard.violations))).toString()
    }

    private fun launch(fixtures: JsonValue) {
        val names = (fixtures as? JsonArray)?.items ?: throw CliException("fixtures is a list of names")
        val fixture = names.filterIsInstance<JsonString>().fold(Fixture()) { merged, (name) ->
            val file = File(fixturesDirectory, "$name.json")
            if (!file.isFile) throw CliException("No fixture named $name in ${fixturesDirectory.path}")
            merged.merging(Fixture.parse(file.readText()))
        }
        NetworkGuard.reset()
        // A request with no matching canned response would have gone to the network, so it counts too.
        transport = FixtureTransport(fixture) { NetworkGuard.record(it) }
        storage = InMemoryStorage(fixture.storage)
        secrets = InMemoryStorage(fixture.secrets)
        relaunch()
    }

    private fun relaunch() {
        val transport = transport ?: throw CliException("Nothing to relaunch; send launch first")
        core = InventoryCore(transport, storage, secrets, dispatcher)
    }

    private companion object {
        val LS = JsonObject(mapOf("cmd" to JsonString("ls")))
    }
}

class CliException(message: String) : Exception(message)

fun main() {
    NetworkGuard.install()
    val thread = Executors.newSingleThreadExecutor { Thread(it, "core").apply { isDaemon = true } }
    val dispatcher = thread.asCoroutineDispatcher()
    val host = Host(File(System.getenv("FIXTURES_DIR") ?: "fixtures"), dispatcher)
    // Between requests the core thread is free, so async work (a load, a save) finishes.
    while (true) {
        val line = readlnOrNull() ?: break
        println(runBlocking(dispatcher) { host.handle(line) })
        System.out.flush()
    }
}
