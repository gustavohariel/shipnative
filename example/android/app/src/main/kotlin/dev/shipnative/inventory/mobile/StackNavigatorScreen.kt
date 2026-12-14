package dev.shipnative.inventory.mobile

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.shipnative.inventory.core.Route
import dev.shipnative.inventory.core.StackNavigator

@Composable
fun StackNavigatorScreen(navigator: StackNavigator) {
    val state by navigator.state.collectAsState()
    val goBack = { navigator.send(StackNavigator.Action.GoBack) }
    BackHandler(enabled = state.routes.size > 1, onBack = goBack)
    when (val route = state.routes.lastOrNull()) {
        is Route.InventoryList -> InventoryListScreen(route.viewModel)
        is Route.InventoryDetail -> InventoryDetailScreen(route.viewModel, onBack = goBack)
        is Route.Settings -> SettingsScreen(route.viewModel)
        null -> {}
    }
}
