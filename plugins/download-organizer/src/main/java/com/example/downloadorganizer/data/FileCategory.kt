package com.example.downloadorganizer.data

enum class FileCategory(
    val displayName: String,
    val folderName: String,
    val extensions: Set<String>
) {
    IMAGES(
        displayName = "Images",
        folderName = "Images",
        extensions = setOf(
            "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif", "svg", "ico", "tiff"
        )
    ),
    VIDEOS(
        displayName = "Videos",
        folderName = "Videos",
        extensions = setOf(
            "mp4", "mkv", "mov", "avi", "webm", "wmv", "flv", "m4v", "3gp", "ts"
        )
    ),
    DOCUMENTS(
        displayName = "Documents",
        folderName = "Documents",
        extensions = setOf(
            "pdf", "doc", "docx", "txt", "rtf", "odt",
            "xls", "xlsx", "csv", "ods",
            "ppt", "pptx", "odp", "md", "epub"
        )
    ),
    AUDIO(
        displayName = "Audio",
        folderName = "Audio",
        extensions = setOf(
            "mp3", "wav", "flac", "aac", "ogg", "m4a", "wma", "opus", "mid", "midi"
        )
    ),
    ARCHIVES(
        displayName = "Archives",
        folderName = "Archives",
        extensions = setOf(
            "zip", "rar", "7z", "tar", "gz", "bz2", "xz", "tgz", "iso"
        )
    ),
    INSTALLERS(
        displayName = "Installers / APKs",
        folderName = "Installers",
        extensions = setOf(
            "apk", "apks", "xapk", "aab", "exe", "msi", "dmg", "pkg", "deb", "rpm", "appimage"
        )
    );

    companion object {
        fun fromExtension(extension: String): FileCategory? {
            val normalized = extension.lowercase()
            return entries.firstOrNull { normalized in it.extensions }
        }
    }
}
