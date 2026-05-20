package org.vng.networkdominator.util

import java.nio.file.Path
import kotlin.io.path.extension

object MediaUtils {

    fun isMediaFile(path: Path): Boolean {
        return isVideoFile(path) || isAudioFile(path) || isImageFile(path)
    }

    fun isVideoFile(path: Path): Boolean {
        return FileUtils.isVideoFile(path.fileName.toString())
    }

    fun isAudioFile(path: Path): Boolean {
        return FileUtils.isAudioFile(path.fileName.toString())
    }

    fun isImageFile(path: Path): Boolean {
        return FileUtils.isImageFile(path.fileName.toString())
    }

    fun getMediaType(path: Path): String {
        return when {
            isVideoFile(path) -> "video"
            isAudioFile(path) -> "audio"
            isImageFile(path) -> "image"
            else -> "unknown"
        }
    }

    fun getDuration(path: Path): Long? {
        // Stub implementation - would use JAFFree in production
        return null
    }

    fun getBitrate(path: Path): Long? {
        // Stub implementation - would use JAFFree in production
        return null
    }

    fun extractVideoThumbnail(path: Path): ByteArray? {
        // Stub implementation - would use Thumbnailator/FFmpeg in production
        return null
    }
}