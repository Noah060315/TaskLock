package com.example.downloadorganizer

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.downloadorganizer.ui.MainScreen
import com.example.downloadorganizer.ui.MainViewModel
import com.example.downloadorganizer.worker.OrganizeDownloadsWorker
import com.example.tasklock.pluginapi.PluginCategory
import com.example.tasklock.pluginapi.PluginMetadata
import com.example.tasklock.pluginapi.TaskPlugin

class DownloadOrganizerPlugin : TaskPlugin {

    override val metadata: PluginMetadata = PluginMetadata(
        id = "download_organizer",
        name = "Download Organizer",
        description = "Auto-sort Downloads into folders by file type after a chosen time period, with VirusTotal-verified ZIP inspection.",
        category = PluginCategory.FILES,
        version = "1.0.0",
        author = "TaskLock",
        requiresStoragePermission = true
    )

    override fun onUninstall(context: Context) {
        OrganizeDownloadsWorker.cancel(context)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content(
        onBack: () -> Unit,
        onRequestStoragePermission: () -> Unit,
        hasStoragePermission: Boolean
    ) {
        val viewModel: MainViewModel = viewModel()
        val uiState by viewModel.uiState.collectAsState()

        LaunchedEffect(hasStoragePermission) {
            viewModel.refreshPermissionState()
        }

        Column(modifier = Modifier.fillMaxSize()) {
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
            MainScreen(
                uiState = uiState,
                onRequestPermission = onRequestStoragePermission,
                onRefresh = viewModel::refreshPreview,
                onToggleAutoOrganize = viewModel::setAutoOrganizeEnabled,
                onSelectAgeThreshold = viewModel::setAgeThresholdHours,
                onSelectCheckInterval = viewModel::setCheckIntervalHours,
                onToggleCategory = viewModel::setCategoryEnabled,
                onOrganizeNow = viewModel::organizeNow,
                onSaveVirusTotalApiKey = viewModel::saveVirusTotalApiKey,
                onScanAndReadZip = viewModel::scanAndReadZip,
                onDismissZipInspection = viewModel::dismissZipInspection,
                onDismissMessage = viewModel::clearStatusMessage
            )
        }
    }
}
