package com.example.tasklock

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.example.tasklock.data.PluginStorePreferences
import com.example.tasklock.pluginapi.TaskPlugin
import com.example.tasklock.plugins.PluginRegistry
import com.example.tasklock.ui.TaskLockHubScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var hasStoragePermissionState by mutableStateOf(false)

    private val legacyPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasStoragePermissionState = checkStoragePermission()
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* optional */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hasStoragePermissionState = checkStoragePermission()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        val store = PluginStorePreferences(applicationContext)

        setContent {
            val darkTheme = isSystemInDarkTheme()
            val colorScheme = when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                    if (darkTheme) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this)
                darkTheme -> darkColorScheme()
                else -> lightColorScheme()
            }

            MaterialTheme(colorScheme = colorScheme) {
                val installedIds by store.installedPluginIdsFlow.collectAsState(initial = emptySet())
                var activePlugin by remember { mutableStateOf<TaskPlugin?>(null) }
                val scope = rememberCoroutineScope()

                val current = activePlugin
                if (current != null) {
                    current.Content(
                        onBack = { activePlugin = null },
                        onRequestStoragePermission = ::requestStorageAccess,
                        hasStoragePermission = hasStoragePermissionState
                    )
                } else {
                    TaskLockHubScreen(
                        allPlugins = PluginRegistry.allPlugins,
                        installedIds = installedIds,
                        onInstall = { plugin ->
                            scope.launch { store.install(plugin.metadata.id) }
                        },
                        onUninstall = { plugin ->
                            plugin.onUninstall(applicationContext)
                            scope.launch { store.uninstall(plugin.metadata.id) }
                        },
                        onOpen = { plugin -> activePlugin = plugin }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hasStoragePermissionState = checkStoragePermission()
    }

    private fun checkStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            val read = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            val write = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            read && write
        }
    }

    private fun requestStorageAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        } else {
            legacyPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                )
            )
        }
    }
}
