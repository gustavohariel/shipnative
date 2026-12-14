package dev.shipnative.inventory.mobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import dev.shipnative.inventory.core.InventoryCore

class MainActivity : ComponentActivity() {
    private val core get() = (application as InventoryApplication).core

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // A recreated activity has already handed its link to the core, and Recents relaunches the
        // task with the intent that first started it.
        val launchedFromHistory = (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0
        if (savedInstanceState == null && !launchedFromHistory) openLink(intent)
        setContent {
            MaterialTheme {
                RootScreen(core)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openLink(intent)
    }

    private fun openLink(intent: Intent) {
        intent.data?.let { core.send(InventoryCore.Action.OpenLink(it.toString())) }
    }
}
