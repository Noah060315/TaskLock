package com.example.tasklock.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pluginStoreDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "tasklock_plugins"
)

class PluginStorePreferences(private val context: Context) {

    private val installedKey = stringSetPreferencesKey("installed_plugin_ids")

    val installedPluginIdsFlow: Flow<Set<String>> = context.pluginStoreDataStore.data.map { prefs ->
        prefs[installedKey] ?: emptySet()
    }

    suspend fun install(pluginId: String) {
        context.pluginStoreDataStore.edit { prefs ->
            val current = (prefs[installedKey] ?: emptySet()).toMutableSet()
            current.add(pluginId)
            prefs[installedKey] = current
        }
    }

    suspend fun uninstall(pluginId: String) {
        context.pluginStoreDataStore.edit { prefs ->
            val current = (prefs[installedKey] ?: emptySet()).toMutableSet()
            current.remove(pluginId)
            prefs[installedKey] = current
        }
    }
}
