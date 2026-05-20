package org.vng.networkdominator.util

object ValidationUtils {

    private val INVALID_FILENAME_CHARS = Regex("[<>:\"/\\\\|?*]")
    private val INVALID_PATH_CHARS = Regex("[<>:\"|?*]")
    private val MAX_FILENAME_LENGTH = 255
    private val MAX_PATH_LENGTH = 4096

    fun isValidFilename(filename: String): Boolean {
        if (filename.isEmpty() || filename.length > MAX_FILENAME_LENGTH) return false
        if (filename == "." || filename == "..") return false
        if (INVALID_FILENAME_CHARS.containsMatchIn(filename)) return false
        return true
    }

    fun isValidPath(path: String): Boolean {
        if (path.length > MAX_PATH_LENGTH) return false
        if (INVALID_PATH_CHARS.containsMatchIn(path)) return false

        val parts = path.split('/', '\\')
        for (part in parts) {
            if (part == "..") return false
            if (part.isNotEmpty() && !isValidFilename(part)) return false
        }
        return true
    }

    fun isValidFileSize(size: Long, maxSize: Long): Boolean {
        return size >= 0 && size <= maxSize
    }

    fun isValidMimeType(mimeType: String): Boolean {
        return mimeType.matches(Regex("^[a-z]+/[a-z0-9.+\\-]+$", RegexOption.IGNORE_CASE))
    }

    fun sanitizePath(path: String): String {
        return path
            .replace("\\", "/")
            .replace("/+".toRegex(), "/")
            .trim('/')
            .split('/')
            .filter { it.isNotEmpty() && it != "." && it != ".." }
            .joinToString("/")
    }
}