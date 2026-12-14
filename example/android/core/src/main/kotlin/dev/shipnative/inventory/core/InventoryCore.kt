package dev.shipnative.inventory.core

import kotlinx.coroutines.CoroutineDispatcher

/**
 * The app root. The app and the CLI build it with their own transport, storage, secrets and dispatcher. It
 * owns the session: signed out it shows SignIn, signed in it shows Home, and every deep link enters here.
 */
class InventoryCore(
    private val transport: HttpTransport,
    private val storage: Storage,
    private val secrets: SecretStorage,
    private val dispatcher: CoroutineDispatcher,
) : ViewModel<InventoryCore.State, InventoryCore.Action, InventoryCore.Message>(State(), dispatcher, Message::ViewAction) {
    sealed interface Screen {
        data class SignedOut(val viewModel: SignInViewModel) : Screen
        data class SignedIn(val home: Home) : Screen
    }

    data class State(
        /** Null only until `init` has read the stored session. */
        val screen: Screen? = null,
        /** A link opened while signed out, followed after sign in. */
        val pendingLink: DeepLink? = null,
    )

    sealed interface Action {
        data class OpenLink(val url: String) : Action
    }

    sealed interface Message {
        data class ViewAction(val action: Action) : Message
        data object Launched : Message
        data class SessionChanged(val session: Session) : Message
    }

    init {
        send(Message.Launched)
    }

    override fun update(state: State, message: Message): State = when (message) {
        is Message.ViewAction -> when (val action = message.action) {
            is Action.OpenLink -> {
                val link = DeepLink.parse(action.url)
                val screen = state.screen
                when {
                    link == null -> state
                    screen is Screen.SignedIn -> {
                        screen.home.follow(link)
                        state
                    }
                    else -> state.copy(pendingLink = link)
                }
            }
        }
        Message.Launched -> show(Session.read(secrets), state)
        is Message.SessionChanged -> {
            message.session.save(secrets)
            (state.screen as? Screen.SignedIn)?.home?.close()
            show(message.session, state)
        }
    }

    private fun show(session: Session, state: State): State = when (session) {
        Session.SignedOut -> {
            val signIn = SignInViewModel(InventoryApi(transport), dispatcher) { send(Message.SessionChanged(it)) }
            state.copy(screen = Screen.SignedOut(signIn))
        }
        is Session.SignedIn -> {
            val home = Home(InventoryApi(transport, session.token), storage, session.email, dispatcher) {
                send(Message.SessionChanged(Session.SignedOut))
            }
            state.pendingLink?.let(home::follow)
            state.copy(screen = Screen.SignedIn(home), pendingLink = null)
        }
    }
}
