package dev.shipnative.inventory.core

import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class SessionTest {
    @Test
    fun theSessionIsKeptWithTheSecretsAndNotInStorage() {
        val transport = HeldTransport()
        val storage = MemoryStorage()
        val secrets = MemoryStorage()
        val core = InventoryCore(transport, storage, secrets, Dispatchers.Unconfined)
        val signIn = assertIs<InventoryCore.Screen.SignedOut>(core.state.value.screen).viewModel

        signIn.send(SignInViewModel.Action.Submit)
        transport.respond("POST /session", 200, """{"token": "token-ana", "email": "ana@example.com"}""")
        transport.respond("GET /products", 200, "[]")

        assertEquals("token-ana", secrets.string("session.token"))
        assertNull(storage.string("session.token"))
        assertNull(storage.string("session.email"))

        val relaunched = InventoryCore(transport, storage, secrets, Dispatchers.Unconfined)
        assertIs<InventoryCore.Screen.SignedIn>(relaunched.state.value.screen)
    }
}
