package com.example.downloadorganizer.ui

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.downloadorganizer.data.FileCategory
import com.example.downloadorganizer.security.VirusTotalResult
import com.example.downloadorganizer.security.ZipInspection
import java.io.File
import java.text.DateFormat
import java.util.Date

private data class TimeOption(val label: String, val hours: Int)

private val ageOptions = listOf(
    TimeOption("1 hour", 1),
    TimeOption("6 hours", 6),
    TimeOption("1 day", 24),
    TimeOption("3 days", 72),
    TimeOption("7 days", 168),
    TimeOption("14 days", 336),
    TimeOption("30 days", 720)
)

private val intervalOptions = listOf(
    TimeOption("1h", 1),
    TimeOption("6h", 6),
    TimeOption("12h", 12),
    TimeOption("24h", 24)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MainScreen(
    uiState: MainUiState,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onToggleAutoOrganize: (Boolean) -> Unit,
    onSelectAgeThreshold: (Int) -> Unit,
    onSelectCheckInterval: (Int) -> Unit,
    onToggleCategory: (FileCategory, Boolean) -> Unit,
    onOrganizeNow: () -> Unit,
    onSaveVirusTotalApiKey: (String) -> Unit,
    onScanAndReadZip: (File) -> Unit,
    onDismissZipInspection: () -> Unit,
    onDismissMessage: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissMessage()
    }

    uiState.activeZipInspection?.let { inspection ->
        ZipContentsDialog(
            inspection = inspection,
            onDismiss = onDismissZipInspection
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Download Organizer") },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Refresh file preview"
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!uiState.hasStoragePermission) {
                item {
                    PermissionBanner(onGrantClick = onRequestPermission)
                }
            }

            item {
                StatusCard(
                    uiState = uiState,
                    onToggleAutoOrganize = onToggleAutoOrganize,
                    onOrganizeNow = onOrganizeNow
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Move files older than",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ageOptions.forEach { option ->
                            FilterChip(
                                selected = uiState.settings.ageThresholdHours == option.hours,
                                onClick = { onSelectAgeThreshold(option.hours) },
                                label = { Text(option.label) }
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Auto-check every",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        intervalOptions.forEach { option ->
                            FilterChip(
                                selected = uiState.settings.checkIntervalHours == option.hours,
                                onClick = { onSelectCheckInterval(option.hours) },
                                label = { Text(option.label) }
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Folders & file types",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            items(FileCategory.entries) { category ->
                val enabled = category in uiState.settings.enabledCategories
                val pendingCount = uiState.previewCounts[category] ?: 0
                CategoryRow(
                    category = category,
                    enabled = enabled,
                    pendingCount = pendingCount,
                    onToggle = { onToggleCategory(category, it) }
                )
            }

            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Safe ZIP Inspector (VirusTotal)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            item {
                VirusTotalKeyCard(
                    savedKey = uiState.settings.virusTotalApiKey,
                    onSaveKey = onSaveVirusTotalApiKey
                )
            }

            if (uiState.hasStoragePermission) {
                if (uiState.zipFiles.isEmpty()) {
                    item {
                        Text(
                            text = "No .zip files found in Downloads or Downloads/Archives.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(uiState.zipFiles, key = { it.absolutePath }) { zipFile ->
                        ZipFileRow(
                            file = zipFile,
                            isScanning = uiState.scanningZipPath == zipFile.absolutePath,
                            scanResult = uiState.zipScanResults[zipFile.absolutePath],
                            onScanAndRead = { onScanAndReadZip(zipFile) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VirusTotalKeyCard(
    savedKey: String,
    onSaveKey: (String) -> Unit
) {
    var keyInput by remember(savedKey) { mutableStateOf(savedKey) }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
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
                    imageVector = Icons.Outlined.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "VirusTotal API key",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = "ZIP files are checked with VirusTotal (SHA-256 first, upload if missing up to 32 MB) before their contents are read.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = keyInput,
                onValueChange = { keyInput = it },
                label = { Text("Paste VirusTotal API key") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = { onSaveKey(keyInput) },
                    enabled = keyInput.isNotBlank() && keyInput.trim() != savedKey
                ) {
                    Text(if (savedKey.isBlank()) "Save Key" else "Update Key")
                }
            }
        }
    }
}

@Composable
private fun ZipFileRow(
    file: File,
    isScanning: Boolean,
    scanResult: VirusTotalResult?,
    onScanAndRead: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = null,
                tint = when (scanResult) {
                    is VirusTotalResult.Clean -> MaterialTheme.colorScheme.primary
                    is VirusTotalResult.Flagged -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                val statusText = when (scanResult) {
                    is VirusTotalResult.Clean ->
                        "Clean (${scanResult.total} engines)"
                    is VirusTotalResult.Flagged ->
                        "Blocked: ${scanResult.malicious} malicious, ${scanResult.suspicious} suspicious"
                    is VirusTotalResult.UploadedForScan ->
                        "Scanning on VirusTotal… tap again shortly"
                    is VirusTotalResult.NotFound ->
                        "Not yet scanned on VirusTotal"
                    is VirusTotalResult.Error ->
                        scanResult.message
                    null ->
                        "${formatBytes(file.length())} · Not scanned yet"
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (scanResult is VirusTotalResult.Flagged) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onScanAndRead,
                enabled = !isScanning
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(if (scanResult is VirusTotalResult.Clean) "View" else "Scan & View")
                }
            }
        }
    }
}

@Composable
private fun ZipContentsDialog(
    inspection: ZipInspection,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(inspection.file.name) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
            ) {
                Text(
                    text = "Verified clean by VirusTotal (${inspection.entries.size} item(s)" +
                        if (inspection.truncated) ", truncated)" else ")",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(inspection.entries) { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (entry.isDirectory) "📁 ${entry.name}" else entry.name,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            if (!entry.isDirectory) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = formatBytes(entry.sizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun PermissionBanner(onGrantClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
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
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Storage permission required",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = "Allow access to your Downloads folder so the app can sort and move files automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Button(onClick = onGrantClick) {
                Text("Grant Access")
            }
        }
    }
}

@Composable
private fun StatusCard(
    uiState: MainUiState,
    onToggleAutoOrganize: (Boolean) -> Unit,
    onOrganizeNow: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-organize Downloads",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (uiState.settings.autoOrganizeEnabled) {
                            "Scheduled every ${uiState.settings.checkIntervalHours}h"
                        } else {
                            "Paused"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = uiState.settings.autoOrganizeEnabled,
                    onCheckedChange = onToggleAutoOrganize,
                    enabled = uiState.hasStoragePermission
                )
            }

            if (uiState.hasStoragePermission) {
                Text(
                    text = "${uiState.totalPendingFiles} file(s) ready to move",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (uiState.settings.lastRunTimestamp > 0L) {
                val formatted = DateFormat.getDateTimeInstance(
                    DateFormat.SHORT,
                    DateFormat.SHORT
                ).format(Date(uiState.settings.lastRunTimestamp))
                Text(
                    text = "Last run: $formatted (${uiState.settings.lastMovedCount} moved)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = onOrganizeNow,
                enabled = uiState.hasStoragePermission && !uiState.isOrganizing,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.isOrganizing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Organizing...")
                } else {
                    Icon(
                        imageVector = Icons.Outlined.CleaningServices,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Organize Now")
                }
            }
        }
    }
}

@Composable
private fun CategoryRow(
    category: FileCategory,
    enabled: Boolean,
    pendingCount: Int,
    onToggle: (Boolean) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = categoryIcon(category),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Downloads/${category.folderName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(2.dp))
                val extPreview = category.extensions.take(5).joinToString(", ") +
                    if (category.extensions.size > 5) ", ..." else ""
                Text(
                    text = if (pendingCount > 0) "$pendingCount ready · $extPreview" else extPreview,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggle
            )
        }
    }
}

private fun categoryIcon(category: FileCategory): ImageVector = when (category) {
    FileCategory.IMAGES -> Icons.Outlined.Image
    FileCategory.VIDEOS -> Icons.Outlined.VideoFile
    FileCategory.DOCUMENTS -> Icons.Outlined.Description
    FileCategory.AUDIO -> Icons.Outlined.AudioFile
    FileCategory.ARCHIVES -> Icons.Outlined.Archive
    FileCategory.INSTALLERS -> Icons.Outlined.InstallMobile
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> "%.1f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}
