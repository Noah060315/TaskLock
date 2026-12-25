package com.example.tasklock.pluginapi

import android.content.Context
import androidx.compose.runtime.Composable

enum class PluginCategory(val label: String) {
    FILES("Files"),
    AUTOMATION("Automation"),
    SECURITY("Security"),
    UTILITIES("Utilities")
}

data class PluginMetadata(
    val id: String,
    val name: String,
    val description: String,
    val category: PluginCategory,
    val version: String,
    val author: String = "TaskLock",
    val requiresStoragePermission: Boolean = false
)

/**
 * Contract for any modular plugin that can be installed, enabled, and opened inside TaskLock.
 */
interface TaskPlugin {
    val metadata: PluginMetadata

    /**
     * Called when the user uninstalls or disables the plugin from the TaskLock hub.
     * Plugins should cancel any background work they scheduled.
     */
    fun onUninstall(context: Context) {}

    /**
     * Renders the plugin's main Jetpack Compose screen inside TaskLock.
     */
    @Composable
    fun Content(
        onBack: () -> Unit,
        onRequestStoragePermission: () -> Unit,
        hasStoragePermission: Boolean
    )
}
