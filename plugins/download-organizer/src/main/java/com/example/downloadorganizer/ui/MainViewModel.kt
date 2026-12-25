package com.example.downloadorganizer.ui

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.Environment
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.downloadorganizer.data.FileCategory
import com.example.downloadorganizer.data.OrganizerPreferences
import com.example.downloadorganizer.data.OrganizerSettings
import com.example.downloadorganizer.security.VirusTotalClient
import com.example.downloadorganizer.security.VirusTotalResult
import com.example.downloadorganizer.security.ZipInspection
import com.example.downloadorganizer.security.ZipInspector
import com.example.downloadorganizer.worker.FileOrganizer
import com.example.downloadorganizer.worker.OrganizeDownloadsWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class MainUiState(
    val settings: OrganizerSettings = OrganizerSettings(),
    val hasStoragePermission: Boolean = false,
    val previewCounts: Map<FileCategory, Int> = emptyMap(),
    val zipFiles: List<File> = emptyList(),
    val scanningZipPath: String? = null,
    val zipScanResults: Map<String, VirusTotalResult> = emptyMap(),
    val activeZipInspection: ZipInspection? = null,
    val isOrganizing: Boolean = false,
    val statusMessage: String? = null
) {
    val totalPendingFiles: Int get() = previewCounts.values.sum()
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = OrganizerPreferences(application)
    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        refreshPermissionState()
        viewModelScope.launch {
            prefs.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
                refreshPreview()
            }
        }
    }

    fun refreshPermissionState() {
        val granted = hasAllFilesAccess(getApplication())
        _uiState.update { it.copy(hasStoragePermission = granted) }
        if (granted) {
            refreshPreview()
        }
    }

    fun refreshPreview() {
        if (!_uiState.value.hasStoragePermission) {
            _uiState.update { it.copy(previewCounts = emptyMap(), zipFiles = emptyList()) }
            return
        }
        val settings = _uiState.value.settings
        viewModelScope.launch {
            val (counts, zips) = withContext(Dispatchers.IO) {
                FileOrganizer.previewEligibleFiles(
                    ageThresholdHours = settings.ageThresholdHours,
                    enabledCategories = settings.enabledCategories
                ) to ZipInspector.findZipFiles()
            }
            _uiState.update { it.copy(previewCounts = counts, zipFiles = zips) }
        }
    }

    fun setAutoOrganizeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setAutoOrganizeEnabled(enabled)
            if (enabled) {
                OrganizeDownloadsWorker.schedule(
                    getApplication(),
                    _uiState.value.settings.checkIntervalHours
                )
            } else {
                OrganizeDownloadsWorker.cancel(getApplication())
            }
        }
    }

    fun setAgeThresholdHours(hours: Int) {
        viewModelScope.launch {
            prefs.setAgeThresholdHours(hours)
        }
    }

    fun setCheckIntervalHours(hours: Int) {
        viewModelScope.launch {
            prefs.setCheckIntervalHours(hours)
            if (_uiState.value.settings.autoOrganizeEnabled) {
                OrganizeDownloadsWorker.schedule(getApplication(), hours)
            }
        }
    }

    fun setCategoryEnabled(category: FileCategory, enabled: Boolean) {
        viewModelScope.launch {
            prefs.setCategoryEnabled(category, enabled)
        }
    }

    fun saveVirusTotalApiKey(apiKey: String) {
        viewModelScope.launch {
            prefs.setVirusTotalApiKey(apiKey)
            _uiState.update { it.copy(statusMessage = "VirusTotal API key saved.") }
        }
    }

    fun scanAndReadZip(zipFile: File) {
        if (_uiState.value.scanningZipPath != null) return
        val apiKey = _uiState.value.settings.virusTotalApiKey
        if (apiKey.isBlank()) {
            _uiState.update {
                it.copy(statusMessage = "Add your VirusTotal API key before scanning ZIP files.")
            }
            return
        }

        _uiState.update { it.copy(scanningZipPath = zipFile.absolutePath, statusMessage = null) }

        viewModelScope.launch {
            val scanResult = withContext(Dispatchers.IO) {
                VirusTotalClient.scanFile(zipFile, apiKey, uploadIfMissing = true)
            }

            _uiState.update { state ->
                state.copy(
                    scanningZipPath = null,
                    zipScanResults = state.zipScanResults + (zipFile.absolutePath to scanResult)
                )
            }

            when (scanResult) {
                is VirusTotalResult.Clean -> {
                    val inspection = withContext(Dispatchers.IO) {
                        ZipInspector.readEntries(zipFile)
                    }
                    inspection.fold(
                        onSuccess = { data ->
                            _uiState.update { it.copy(activeZipInspection = data) }
                        },
                        onFailure = { error ->
                            _uiState.update {
                                it.copy(statusMessage = "Clean, but couldn't read ZIP: ${error.message}")
                            }
                        }
                    )
                }
                is VirusTotalResult.Flagged -> {
                    _uiState.update {
                        it.copy(
                            statusMessage = "Blocked! ${scanResult.malicious} malicious / ${scanResult.suspicious} suspicious detection(s)."
                        )
                    }
                }
                is VirusTotalResult.UploadedForScan -> {
                    _uiState.update {
                        it.copy(
                            statusMessage = "Uploaded to VirusTotal for scanning. Wait a moment and tap Scan & View again."
                        )
                    }
                }
                is VirusTotalResult.NotFound -> {
                    val msg = if (scanResult.fileTooLargeToUpload) {
                        "No VirusTotal report found (file exceeds 32 MB direct upload limit)."
                    } else {
                        "No VirusTotal report found for this ZIP yet."
                    }
                    _uiState.update { it.copy(statusMessage = msg) }
                }
                is VirusTotalResult.Error -> {
                    _uiState.update { it.copy(statusMessage = scanResult.message) }
                }
            }
        }
    }

    fun dismissZipInspection() {
        _uiState.update { it.copy(activeZipInspection = null) }
    }

    fun organizeNow() {
        if (_uiState.value.isOrganizing || !_uiState.value.hasStoragePermission) return
        val settings = _uiState.value.settings
        _uiState.update { it.copy(isOrganizing = true, statusMessage = null) }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                FileOrganizer.organize(
                    ageThresholdHours = settings.ageThresholdHours,
                    enabledCategories = settings.enabledCategories
                )
            }
            prefs.recordRunResult(
                timestamp = System.currentTimeMillis(),
                movedCount = result.movedCount
            )
            val message = when {
                result.movedCount == 0 && result.failedCount == 0 ->
                    "No files matched your time period and categories."
                result.failedCount > 0 ->
                    "Moved ${result.movedCount} file(s), ${result.failedCount} failed."
                result.movedCount == 1 ->
                    "Moved 1 file into its folder."
                else ->
                    "Moved ${result.movedCount} files into their folders."
            }
            _uiState.update {
                it.copy(isOrganizing = false, statusMessage = message)
            }
            refreshPreview()
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun hasAllFilesAccess(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            val read = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.READ_EXTERNAL_STORAGE
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            val write = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            read && write
        }
    }
}
