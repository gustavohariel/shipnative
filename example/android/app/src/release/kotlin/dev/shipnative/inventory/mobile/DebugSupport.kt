package dev.shipnative.inventory.mobile

import android.content.Context
import dev.shipnative.inventory.core.HttpTransport
import dev.shipnative.inventory.core.InventoryCore

fun bundledFixtureTransport(context: Context): HttpTransport =
    error("Release builds need an API base URL: set inventoryApiBaseUrl in gradle.properties")

fun startDebugServer(core: InventoryCore) = Unit
