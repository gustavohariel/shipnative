package dev.shipnative.inventory.mobile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.shipnative.inventory.core.InventoryDetailViewModel
import dev.shipnative.inventory.core.InventoryDetailViewModel.Action

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryDetailScreen(viewModel: InventoryDetailViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Product ${state.productId}") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            OutlinedTextField(
                value = state.stockCount.toString(),
                onValueChange = { text -> text.toIntOrNull()?.let { viewModel.send(Action.SetQuantity(it)) } },
                label = { Text("In stock") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { viewModel.send(Action.Decrement) }) { Text("−") }
                OutlinedButton(onClick = { viewModel.send(Action.Increment) }) { Text("+") }
            }
            Button(onClick = { viewModel.send(Action.Save) }) { Text("Save") }
            if (state.isSaved) Text("Saved")
            if (state.saveFailed) Text("Could not save")
        }
    }
}
