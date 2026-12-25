package com.example.tasklock.plugins

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.downloadorganizer.DownloadOrganizerPlugin
import com.example.tasklock.pluginapi.PluginCategory
import com.example.tasklock.pluginapi.PluginMetadata
import com.example.tasklock.pluginapi.TaskPlugin

/**
 * Central registry of all plugins available to install in TaskLock.
 * To add a new plugin module, implement [TaskPlugin] and register it here.
 */
object PluginRegistry {
    val allPlugins: List<TaskPlugin> = listOf(
        DownloadOrganizerPlugin(),
        ComingSoonPlugin(
            PluginMetadata(
                id = "duplicate_finder",
                name = "Duplicate Finder",
                description = "Scan folders for identical files by SHA-256 hash and safely remove extra copies.",
                category = PluginCategory.FILES,
                version = "0.1.0",
                requiresStoragePermission = true
            )
        ),
        ComingSoonPlugin(
            PluginMetadata(
                id = "scheduled_reminders",
                name = "Task Scheduler",
                description = "Run recurring device maintenance checks and custom task reminders on a schedule.",
                category = PluginCategory.AUTOMATION,
                version = "0.1.0"
            )
        ),
        ComingSoonPlugin(
            PluginMetadata(
                id = "clipboard_vault",
                name = "Clipboard Vault",
                description = "Keep a local, searchable history of copied links and snippets.",
                category = PluginCategory.UTILITIES,
                version = "0.1.0"
            )
        )
    )
}

private class ComingSoonPlugin(override val metadata: PluginMetadata) : TaskPlugin {
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content(
        onBack: () -> Unit,
        onRequestStoragePermission: () -> Unit,
        hasStoragePermission: Boolean
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(metadata.name) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to TaskLock"
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${metadata.name} plugin is installed!",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "This module is a template ready to be implemented inside its own Gradle plugin module.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}
