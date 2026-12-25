package com.example.downloadorganizer.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "organizer_prefs")

data class OrganizerSettings(
    val autoOrganizeEnabled: Boolean = false,
    val ageThresholdHours: Int = 24,
    val checkIntervalHours: Int = 6,
    val enabledCategories: Set<FileCategory> = FileCategory.entries.toSet(),
    val lastRunTimestamp: Long = 0L,
    val lastMovedCount: Int = 0,
    val virusTotalApiKey: String = ""
)

class OrganizerPreferences(private val context: Context) {

    private object Keys {
        val AUTO_ENABLED = booleanPreferencesKey("auto_organize_enabled")
        val AGE_THRESHOLD_HOURS = intPreferencesKey("age_threshold_hours")
        val CHECK_INTERVAL_HOURS = intPreferencesKey("check_interval_hours")
        val ENABLED_CATEGORIES = stringSetPreferencesKey("enabled_categories")
        val LAST_RUN_TIMESTAMP = longPreferencesKey("last_run_timestamp")
        val LAST_MOVED_COUNT = intPreferencesKey("last_moved_count")
        val VIRUSTOTAL_API_KEY = androidx.datastore.preferences.core.stringPreferencesKey("virustotal_api_key")
    }

    val settingsFlow: Flow<OrganizerSettings> = context.dataStore.data.map { prefs ->
        val rawCategories = prefs[Keys.ENABLED_CATEGORIES]
        val categories = if (rawCategories == null) {
            FileCategory.entries.toSet()
        } else {
            rawCategories.mapNotNull { name ->
                FileCategory.entries.firstOrNull { it.name == name }
            }.toSet()
        }

        OrganizerSettings(
            autoOrganizeEnabled = prefs[Keys.AUTO_ENABLED] ?: false,
            ageThresholdHours = prefs[Keys.AGE_THRESHOLD_HOURS] ?: 24,
            checkIntervalHours = prefs[Keys.CHECK_INTERVAL_HOURS] ?: 6,
            enabledCategories = categories,
            lastRunTimestamp = prefs[Keys.LAST_RUN_TIMESTAMP] ?: 0L,
            lastMovedCount = prefs[Keys.LAST_MOVED_COUNT] ?: 0,
            virusTotalApiKey = prefs[Keys.VIRUSTOTAL_API_KEY] ?: ""
        )
    }

    suspend fun setAutoOrganizeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_ENABLED] = enabled }
    }

    suspend fun setAgeThresholdHours(hours: Int) {
        context.dataStore.edit { it[Keys.AGE_THRESHOLD_HOURS] = hours }
    }

    suspend fun setCheckIntervalHours(hours: Int) {
        context.dataStore.edit { it[Keys.CHECK_INTERVAL_HOURS] = hours }
    }

    suspend fun setCategoryEnabled(category: FileCategory, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.ENABLED_CATEGORIES]
                ?: FileCategory.entries.map { it.name }.toSet()).toMutableSet()
            if (enabled) {
                current.add(category.name)
            } else {
                current.remove(category.name)
            }
            prefs[Keys.ENABLED_CATEGORIES] = current
        }
    }

    suspend fun recordRunResult(timestamp: Long, movedCount: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_RUN_TIMESTAMP] = timestamp
            prefs[Keys.LAST_MOVED_COUNT] = movedCount
        }
    }

    suspend fun setVirusTotalApiKey(apiKey: String) {
        context.dataStore.edit { it[Keys.VIRUSTOTAL_API_KEY] = apiKey.trim() }
    }
}
