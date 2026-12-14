package dev.shipnative.inventory.mobile

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.shipnative.inventory.core.ModalNavigator
import dev.shipnative.inventory.core.ModalRoute

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModalNavigatorScreen(navigator: ModalNavigator) {
    val state by navigator.state.collectAsState()
    val dismiss = { navigator.send(ModalNavigator.Action.Dismiss) }
    TabNavigatorScreen(navigator.tabs)
    // Swiping the sheet away or pressing Back becomes `dismiss`.
    when (val route = state.routes.lastOrNull()) {
        is ModalRoute.NewProduct -> ModalBottomSheet(onDismissRequest = dismiss) {
            NewProductScreen(route.viewModel, onCancel = dismiss)
        }
        null -> {}
    }
}
