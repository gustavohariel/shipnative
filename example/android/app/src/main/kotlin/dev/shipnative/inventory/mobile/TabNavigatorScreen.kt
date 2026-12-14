package dev.shipnative.inventory.mobile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import dev.shipnative.inventory.core.TabNavigator

@Composable
fun TabNavigatorScreen(navigator: TabNavigator) {
    val state by navigator.state.collectAsState()
    Scaffold(
        bottomBar = {
            NavigationBar {
                state.tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == state.selected,
                        onClick = { navigator.send(TabNavigator.Action.SelectTab(tab)) },
                        icon = {},
                        label = { Text(tab.name) },
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).consumeWindowInsets(padding)) {
            StackNavigatorScreen(navigator.stack(state.selected))
        }
    }
}
