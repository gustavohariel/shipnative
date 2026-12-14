package dev.shipnative.inventory.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DeepLinkTest {
    @Test
    fun parsesKnownLinks() {
        assertEquals(DeepLink.Product("1"), DeepLink.parse("inventory://products/1"))
        assertEquals(DeepLink.Product("abc-42"), DeepLink.parse("inventory://products/abc-42"))
        assertEquals(DeepLink.Settings, DeepLink.parse("inventory://settings"))
    }

    @Test
    fun rejectsEverythingElse() {
        listOf(
            "",
            "inventory://",
            "inventory://products",
            "inventory://products/",
            "inventory://products/1/edit",
            "inventory://settings/",
            "inventory://orders/1",
            "https://example.com/products/1",
            "inventory:/products/1",
        ).forEach { assertNull(DeepLink.parse(it), it) }
    }
}
