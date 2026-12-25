package com.example.tasklock.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.tasklock.pluginapi.PluginCategory
import com.example.tasklock.pluginapi.TaskPlugin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskLockHubScreen(
    allPlugins: List<TaskPlugin>,
    installedIds: Set<String>,
    onInstall: (TaskPlugin) -> Unit,
    onUninstall: (TaskPlugin) -> Unit,
    onOpen: (TaskPlugin) -> Unit
) {
    var selectedCategory by remember { mutableStateOf<PluginCategory?>(null) }

    val filtered = if (selectedCategory == null) {
        allPlugins
    } else {
        allPlugins.filter { it.metadata.category == selectedCategory }
    }

    val installedPlugins = filtered.filter { it.metadata.id in installedIds }
    val availablePlugins = filtered.filter { it.metadata.id !in installedIds }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("TaskLock", fontWeight = FontWeight.Bold)
                        Text(
                            text = "Modular task plugins",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All") }
                    )
                    PluginCategory.entries.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category.label) }
                        )
                    }
                }
            }

            if (installedPlugins.isNotEmpty()) {
                item {
                    SectionTitle("Installed (${installedPlugins.size})")
                }
                items(installedPlugins, key = { it.metadata.id }) { plugin ->
                    PluginCard(
                        plugin = plugin,
                        isInstalled = true,
                        onPrimaryAction = { onOpen(plugin) },
                        onSecondaryAction = { onUninstall(plugin) }
                    )
                }
            }

            if (availablePlugins.isNotEmpty()) {
                item {
                    SectionTitle("Available to Install (${availablePlugins.size})")
                }
                items(availablePlugins, key = { it.metadata.id }) { plugin ->
                    PluginCard(
                        plugin = plugin,
                        isInstalled = false,
                        onPrimaryAction = { onInstall(plugin) },
                        onSecondaryAction = null
                    )
                }
            }

            if (installedPlugins.isEmpty() && availablePlugins.isEmpty()) {
                item {
                    Text(
                        text = "No plugins in this category yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun PluginCard(
    plugin: TaskPlugin,
    isInstalled: Boolean,
    onPrimaryAction: () -> Unit,
    onSecondaryAction: (() -> Unit)?
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isInstalled) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = categoryIcon(plugin.metadata.category),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = plugin.metadata.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${plugin.metadata.category.label} · v${plugin.metadata.version}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = plugin.metadata.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (onSecondaryAction != null) {
                    OutlinedButton(onClick = onSecondaryAction) {
                        Text("Uninstall")
                    }
                    Spacer(Modifier.width(8.dp))
                }
                Button(onClick = onPrimaryAction) {
                    Text(if (isInstalled) "Open" else "Install")
                }
            }
        }
    }
}

private fun categoryIcon(category: PluginCategory): ImageVector = when (category) {
    PluginCategory.FILES -> Icons.Outlined.FolderCopy
    PluginCategory.AUTOMATION -> Icons.Outlined.AutoAwesome
    PluginCategory.SECURITY -> Icons.Outlined.Security
    PluginCategory.UTILITIES -> Icons.Outlined.Extension
}
