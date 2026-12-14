package dev.shipnative.inventory.core

/**
 * Who is using the app. The root reads it from the secrets when it is built and writes it on sign
 * in and sign out, so it survives a relaunch.
 */
sealed interface Session {
    data object SignedOut : Session
    data class SignedIn(val token: String, val email: String) : Session

    fun save(secrets: SecretStorage) {
        when (this) {
            SignedOut -> {
                secrets.remove(TOKEN_KEY)
                secrets.remove(EMAIL_KEY)
            }
            is SignedIn -> {
                secrets.set(TOKEN_KEY, token)
                secrets.set(EMAIL_KEY, email)
            }
        }
    }

    companion object {
        private const val TOKEN_KEY = "session.token"
        private const val EMAIL_KEY = "session.email"

        fun read(secrets: SecretStorage): Session {
            val token = secrets.string(TOKEN_KEY)
            val email = secrets.string(EMAIL_KEY)
            return if (token != null && email != null) SignedIn(token, email) else SignedOut
        }
    }
}
