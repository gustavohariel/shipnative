package dev.shipnative.inventory.mobile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.shipnative.inventory.core.InventoryCore
import dev.shipnative.inventory.core.InventoryCore.Screen

@Composable
fun RootScreen(core: InventoryCore) {
    val state by core.state.collectAsState()
    when (val screen = state.screen) {
        is Screen.SignedOut -> SignInScreen(screen.viewModel)
        is Screen.SignedIn -> ModalNavigatorScreen(screen.home.modal)
        null -> {}
    }
}
