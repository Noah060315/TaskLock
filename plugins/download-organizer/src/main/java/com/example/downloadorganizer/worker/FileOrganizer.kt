package com.example.downloadorganizer.worker

import android.os.Environment
import com.example.downloadorganizer.data.FileCategory
import java.io.File

data class OrganizeResult(
    val movedCount: Int,
    val failedCount: Int,
    val movedByCategory: Map<FileCategory, Int>
)

object FileOrganizer {

    private val tempExtensions = setOf("tmp", "crdownload", "part", "download", "pending")

    fun getDownloadsDirectory(): File {
        return Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
    }

    fun previewEligibleFiles(
        ageThresholdHours: Int,
        enabledCategories: Set<FileCategory>,
        nowMillis: Long = System.currentTimeMillis()
    ): Map<FileCategory, Int> {
        val downloadsDir = getDownloadsDirectory()
        if (!downloadsDir.exists() || !downloadsDir.isDirectory) return emptyMap()

        val cutoffMillis = nowMillis - ageThresholdHours * 60L * 60L * 1000L
        val counts = mutableMapOf<FileCategory, Int>()

        downloadsDir.listFiles()?.forEach { file ->
            val category = resolveEligibleCategory(file, cutoffMillis, enabledCategories)
            if (category != null) {
                counts[category] = (counts[category] ?: 0) + 1
            }
        }
        return counts
    }

    fun organize(
        ageThresholdHours: Int,
        enabledCategories: Set<FileCategory>,
        nowMillis: Long = System.currentTimeMillis()
    ): OrganizeResult {
        val downloadsDir = getDownloadsDirectory()
        if (!downloadsDir.exists() || !downloadsDir.isDirectory) {
            return OrganizeResult(0, 0, emptyMap())
        }

        val cutoffMillis = nowMillis - ageThresholdHours * 60L * 60L * 1000L
        var movedCount = 0
        var failedCount = 0
        val movedByCategory = mutableMapOf<FileCategory, Int>()

        downloadsDir.listFiles()?.forEach { file ->
            val category = resolveEligibleCategory(file, cutoffMillis, enabledCategories) ?: return@forEach
            val targetDir = File(downloadsDir, category.folderName)
            if (!targetDir.exists() && !targetDir.mkdirs()) {
                failedCount++
                return@forEach
            }

            val destination = uniqueDestinationFile(targetDir, file.name)
            if (moveFileSafely(file, destination)) {
                movedCount++
                movedByCategory[category] = (movedByCategory[category] ?: 0) + 1
            } else {
                failedCount++
            }
        }

        return OrganizeResult(movedCount, failedCount, movedByCategory)
    }

    private fun resolveEligibleCategory(
        file: File,
        cutoffMillis: Long,
        enabledCategories: Set<FileCategory>
    ): FileCategory? {
        if (!file.isFile) return null
        if (file.name.startsWith(".")) return null
        if (file.lastModified() > cutoffMillis) return null

        val extension = file.extension.lowercase()
        if (extension.isEmpty() || extension in tempExtensions) return null

        val category = FileCategory.fromExtension(extension) ?: return null
        return if (category in enabledCategories) category else null
    }

    private fun uniqueDestinationFile(targetDir: File, originalName: String): File {
        var candidate = File(targetDir, originalName)
        if (!candidate.exists()) return candidate

        val dotIndex = originalName.lastIndexOf('.')
        val baseName = if (dotIndex > 0) originalName.substring(0, dotIndex) else originalName
        val ext = if (dotIndex > 0) originalName.substring(dotIndex) else ""

        var counter = 1
        while (candidate.exists()) {
            candidate = File(targetDir, "$baseName ($counter)$ext")
            counter++
        }
        return candidate
    }

    private fun moveFileSafely(source: File, destination: File): Boolean {
        if (source.renameTo(destination)) return true
        return try {
            source.copyTo(destination, overwrite = false)
            if (destination.exists() && destination.length() == source.length()) {
                source.delete()
            } else {
                destination.delete()
                false
            }
        } catch (_: Exception) {
            if (destination.exists()) destination.delete()
            false
        }
    }
}
