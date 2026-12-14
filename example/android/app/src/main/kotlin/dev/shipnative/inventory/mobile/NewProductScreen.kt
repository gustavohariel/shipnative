package dev.shipnative.inventory.mobile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.shipnative.inventory.core.NewProductViewModel
import dev.shipnative.inventory.core.NewProductViewModel.Action
import dev.shipnative.inventory.core.NewProductViewModel.Status

@Composable
fun NewProductScreen(viewModel: NewProductViewModel, onCancel: () -> Unit) {
    val state by viewModel.state.collectAsState()
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("New product", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = state.name,
            onValueChange = { viewModel.send(Action.SetName(it)) },
            label = { Text("Name") },
        )
        if (state.status == Status.Failed) Text("Could not create the product")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onCancel) { Text("Cancel") }
            Button(onClick = { viewModel.send(Action.Create) }) { Text("Create") }
        }
    }
}
