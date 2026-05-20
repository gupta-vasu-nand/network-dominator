package org.vng.networkdominator.util

object FileUtils {

    fun sanitizeFilename(filename: String): String {
        return filename
            .replace("[<>:\"/\\\\|?*]".toRegex(), "_")
            .replace("\\s+".toRegex(), " ")
            .trim()
            .take(255)
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"

        val units = arrayOf("B", "KB", "MB", "GB", "TB", "PB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()

        return String.format("%.1f %s", bytes / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
    }

    fun getFileExtension(filename: String): String {
        val lastDot = filename.lastIndexOf('.')
        return if (lastDot > 0 && lastDot < filename.length - 1) {
            filename.substring(lastDot + 1).lowercase()
        } else {
            ""
        }
    }

    fun isVideoFile(filename: String): Boolean {
        val ext = getFileExtension(filename)
        return ext in setOf("mp4", "mkv", "avi", "mov", "wmv", "flv", "webm", "m4v", "mpg", "mpeg")
    }

    fun isAudioFile(filename: String): Boolean {
        val ext = getFileExtension(filename)
        return ext in setOf("mp3", "wav", "flac", "aac", "ogg", "m4a", "opus", "wma")
    }

    fun isImageFile(filename: String): Boolean {
        val ext = getFileExtension(filename)
        return ext in setOf("jpg", "jpeg", "png", "gif", "bmp", "webp", "svg", "ico")
    }

    fun isDocumentFile(filename: String): Boolean {
        val ext = getFileExtension(filename)
        return ext in setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "rtf", "odt")
    }
}