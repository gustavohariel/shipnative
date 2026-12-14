package dev.shipnative.inventory.mobile

import android.app.Application
import dev.shipnative.inventory.core.InventoryCore
import kotlinx.coroutines.Dispatchers

/** Owns the core, so it outlives activity recreation. */
class InventoryApplication : Application() {
    lateinit var core: InventoryCore
        private set

    override fun onCreate() {
        super.onCreate()
        val transport = if (BuildConfig.API_BASE_URL.isNotEmpty()) {
            UrlConnectionTransport(BuildConfig.API_BASE_URL)
        } else {
            bundledFixtureTransport(this)
        }
        core = InventoryCore(transport, SharedPreferencesStorage(this), KeystoreStorage(this), Dispatchers.Main)
        startDebugServer(core)
    }
}
