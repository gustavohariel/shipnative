package dev.shipnative.inventory.core

/** A link the app can follow: `inventory://products/<id>` or `inventory://settings`. */
sealed interface DeepLink {
    data class Product(val id: String) : DeepLink
    data object Settings : DeepLink

    companion object {
        private const val SCHEME = "inventory://"

        /** Null for anything that is not one of the links above. */
        fun parse(url: String): DeepLink? {
            if (!url.startsWith(SCHEME)) return null
            val parts = url.removePrefix(SCHEME).split("/")
            return when {
                parts == listOf("settings") -> Settings
                parts.size == 2 && parts[0] == "products" && parts[1].isNotEmpty() -> Product(parts[1])
                else -> null
            }
        }
    }
}
