package dev.shipnative.inventory.mobile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.shipnative.inventory.core.InventoryListViewModel
import dev.shipnative.inventory.core.InventoryListViewModel.Action
import dev.shipnative.inventory.core.InventoryListViewModel.Sort
import dev.shipnative.inventory.core.InventoryListViewModel.Status

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryListScreen(viewModel: InventoryListViewModel) {
    val state by viewModel.state.collectAsState()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Inventory") },
                actions = {
                    TextButton(onClick = { viewModel.send(Action.ToggleSort) }) {
                        Text(if (state.sort == Sort.Name) "Sort by stock" else "Sort by name")
                    }
                    TextButton(onClick = { viewModel.send(Action.AddProduct) }) { Text("Add") }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            LazyColumn {
                items(state.products, key = { it.id }) { product ->
                    ListItem(
                        headlineContent = { Text(product.name) },
                        trailingContent = { Text("${product.stockCount}") },
                        modifier = Modifier.clickable { viewModel.send(Action.SelectProduct(product.id)) },
                    )
                }
            }
            when {
                state.status == Status.Loading && state.products.isEmpty() ->
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                state.status == Status.Failed ->
                    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Couldn't load products")
                        Button(onClick = { viewModel.send(Action.Reload) }) { Text("Retry") }
                    }
            }
        }
    }
}
