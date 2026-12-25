package com.example.downloadorganizer.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.downloadorganizer.data.OrganizerPreferences
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class OrganizeDownloadsWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = OrganizerPreferences(applicationContext)
        val settings = prefs.settingsFlow.first()

        if (!settings.autoOrganizeEnabled) {
            return Result.success()
        }

        val result = FileOrganizer.organize(
            ageThresholdHours = settings.ageThresholdHours,
            enabledCategories = settings.enabledCategories
        )

        prefs.recordRunResult(
            timestamp = System.currentTimeMillis(),
            movedCount = result.movedCount
        )

        if (result.movedCount > 0) {
            postSummaryNotification(result.movedCount)
        }

        return Result.success()
    }

    private fun postSummaryNotification(movedCount: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Download Organizer",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Notifications when downloads are automatically organized"
        }
        manager.createNotificationChannel(channel)

        val message = if (movedCount == 1) {
            "Moved 1 file into its folder."
        } else {
            "Moved $movedCount files into their folders."
        }

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_sort_by_size)
            .setContentTitle("Downloads organized")
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
    }

    companion object {
        private const val WORK_NAME = "organize_downloads_periodic"
        private const val CHANNEL_ID = "download_organizer_channel"
        private const val NOTIFICATION_ID = 1001

        fun schedule(context: Context, intervalHours: Int) {
            val request = PeriodicWorkRequestBuilder<OrganizeDownloadsWorker>(
                intervalHours.toLong().coerceAtLeast(1L),
                TimeUnit.HOURS
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
