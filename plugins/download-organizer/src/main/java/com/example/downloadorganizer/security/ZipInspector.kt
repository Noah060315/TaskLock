package com.example.downloadorganizer.security

import com.example.downloadorganizer.data.FileCategory
import com.example.downloadorganizer.worker.FileOrganizer
import java.io.File
import java.util.zip.ZipFile

data class ZipEntryInfo(
    val name: String,
    val sizeBytes: Long,
    val compressedBytes: Long,
    val isDirectory: Boolean
)

data class ZipInspection(
    val file: File,
    val entries: List<ZipEntryInfo>,
    val truncated: Boolean
)

object ZipInspector {

    private const val MAX_ENTRIES = 500

    /**
     * Lists .zip files in Downloads and Downloads/Archives, sorted newest first.
     */
    fun findZipFiles(): List<File> {
        val downloadsDir = FileOrganizer.getDownloadsDirectory()
        val archivesDir = File(downloadsDir, FileCategory.ARCHIVES.folderName)
        val dirs = listOf(downloadsDir, archivesDir)

        return dirs
            .filter { it.exists() && it.isDirectory }
            .flatMap { dir ->
                dir.listFiles()?.filter {
                    it.isFile && it.extension.equals("zip", ignoreCase = true)
                }.orEmpty()
            }
            .sortedByDescending { it.lastModified() }
    }

    /**
     * Reads ZIP entry metadata without extracting any files to disk.
     * Should only be called after VirusTotal confirms the file is clean.
     */
    fun readEntries(zipFile: File): Result<ZipInspection> {
        return runCatching {
            ZipFile(zipFile).use { zf ->
                val list = mutableListOf<ZipEntryInfo>()
                var truncated = false
                val enumEntries = zf.entries()
                while (enumEntries.hasMoreElements()) {
                    if (list.size >= MAX_ENTRIES) {
                        truncated = true
                        break
                    }
                    val entry = enumEntries.nextElement()
                    list.add(
                        ZipEntryInfo(
                            name = entry.name,
                            sizeBytes = entry.size.coerceAtLeast(0L),
                            compressedBytes = entry.compressedSize.coerceAtLeast(0L),
                            isDirectory = entry.isDirectory
                        )
                    )
                }
                ZipInspection(
                    file = zipFile,
                    entries = list,
                    truncated = truncated
                )
            }
        }
    }
}
