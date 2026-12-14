package dev.shipnative.inventory.core

import kotlinx.coroutines.runBlocking
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private val fixture = Fixture.parse(
    """
    {"http": {"PUT /products/1": [
      {"request": {"headers": {"Authorization": "Bearer t0k3n"}, "body": {"stockCount": 40, "note": "a/b"}}, "status": 204},
      {"status": 500}
    ]}}
    """,
)

private fun put(headers: Map<String, String>, body: String) = HttpRequest("PUT", "/products/1", body, headers)

/** What the request carried: header names in any case, other headers, keys in any order. */
private val matching = put(mapOf("authorization" to "Bearer t0k3n", "Accept" to "*/*"), """{"note":"a/b","stockCount":40}""")

class FixtureTest {
    @Test
    fun aRequestThatCarriesWhatTheFixtureListsGetsItsResponse() = runBlocking {
        val transport = FixtureTransport(fixture)
        assertEquals(204, transport.send(matching).status)
        assertEquals(500, transport.send(matching).status)
    }

    @Test
    fun aRequestThatDiffersIsRefusedAndNamesTheDifference() = runBlocking {
        val cases = listOf(
            Triple(
                mapOf("Authorization" to "Bearer other"),
                """{"stockCount":40,"note":"a/b"}""",
                """PUT /products/1: header Authorization was "Bearer other", expected "Bearer t0k3n"""",
            ),
            Triple(
                emptyMap(),
                """{"stockCount":40,"note":"a/b"}""",
                """PUT /products/1: header Authorization was missing, expected "Bearer t0k3n"""",
            ),
            Triple(
                mapOf("Authorization" to "Bearer t0k3n"),
                """{"stockCount":2,"note":"a/b"}""",
                """PUT /products/1: body was {"note":"a/b","stockCount":2}, expected {"note":"a/b","stockCount":40}""",
            ),
        )
        for ((headers, body, difference) in cases) {
            val reported = mutableListOf<String>()
            val transport = FixtureTransport(fixture) { reported += it }

            assertFailsWith<IOException> { transport.send(put(headers, body)) }
            assertEquals(listOf(difference), reported)
            // the refused request used up nothing
            assertEquals(204, transport.send(matching).status)
        }
    }

    @Test
    fun aRequestWithNoFixtureIsRefused() = runBlocking {
        val reported = mutableListOf<String>()
        val transport = FixtureTransport(fixture) { reported += it }

        assertFailsWith<IOException> { transport.send(HttpRequest("GET", "/products")) }
        assertEquals(listOf("no fixture for GET /products"), reported)
    }
}
