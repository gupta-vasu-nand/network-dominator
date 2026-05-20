package org.vng.networkdominator.service

import mu.KotlinLogging
import org.springframework.stereotype.Service

@Service
class TransferLogger {

    private val logger = KotlinLogging.logger {}

    fun logUpload(clientIp: String, filename: String, size: Long, duration: Long) {
        logger.info {
            "File Upload - Device: $clientIp, File: $filename, Size: ${formatSize(size)}, Duration: ${duration}ms"
        }
    }

    fun logDownload(clientIp: String, filename: String, size: Long, duration: Long) {
        logger.info {
            "File Download - Device: $clientIp, File: $filename, Size: ${formatSize(size)}, Duration: ${duration}ms"
        }
    }

    fun logStream(
        clientIp: String,
        sessionId: String,
        filePath: String,
        bytesTransferred: Long,
        startTime: Long,
        endTime: Long
    ) {
        val duration = endTime - startTime
        logger.info {
            "Media Stream - Device: $clientIp, Session: $sessionId, File: $filePath, " +
                    "Bytes: ${formatSize(bytesTransferred)}, Duration: ${duration}ms"
        }
    }

    private fun formatSize(bytes: Long): String {
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var size = bytes.toDouble()
        var unitIndex = 0

        while (size >= 1024 && unitIndex < units.size - 1) {
            size /= 1024
            unitIndex++
        }

        return String.format("%.2f %s", size, units[unitIndex])
    }
}