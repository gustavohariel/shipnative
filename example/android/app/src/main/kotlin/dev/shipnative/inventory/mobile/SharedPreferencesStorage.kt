package dev.shipnative.inventory.mobile

import android.content.Context
import dev.shipnative.inventory.core.Storage

class SharedPreferencesStorage(context: Context) : Storage {
    private val preferences = context.getSharedPreferences("inventory", Context.MODE_PRIVATE)

    override fun string(key: String): String? = preferences.getString(key, null)

    override fun set(key: String, value: String) {
        preferences.edit().putString(key, value).apply()
    }

    override fun remove(key: String) {
        preferences.edit().remove(key).apply()
    }
}
