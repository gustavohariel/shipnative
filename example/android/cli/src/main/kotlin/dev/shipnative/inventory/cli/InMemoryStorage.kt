package dev.shipnative.inventory.cli

import dev.shipnative.inventory.core.SecretStorage

class InMemoryStorage(values: Map<String, String> = emptyMap()) : SecretStorage {
    private val values = values.toMutableMap()

    override fun string(key: String) = values[key]

    override fun set(key: String, value: String) {
        values[key] = value
    }

    override fun remove(key: String) {
        values.remove(key)
    }
}
