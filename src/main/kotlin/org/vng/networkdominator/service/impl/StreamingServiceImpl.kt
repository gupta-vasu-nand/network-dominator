package org.vng.networkdominator.service.impl

import mu.KotlinLogging
import org.springframework.core.io.InputStreamResource
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Service
import org.vng.networkdominator.dto.response.MediaInfoResponse
import org.vng.networkdominator.exception.FileNotFoundException
import org.vng.networkdominator.service.StreamingService
import org.vng.networkdominator.service.TransferLogger
import org.vng.networkdominator.util.MediaUtils
import org.vng.networkdominator.util.PathUtils
import java.io.RandomAccessFile
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.*

@Service
class StreamingServiceImpl(
    private val storagePath: Path, private val transferLogger: TransferLogger
) : StreamingService {

    private val logger = KotlinLogging.logger {}
    private val chunkSize = 65536L // 64KB

    override fun streamFile(
        path: String, rangeHeader: String?, clientIp: String, sessionId: String
    ): ResponseEntity<Any> {
        val filePath = PathUtils.normalizeAndResolve(path, storagePath)

        if (!filePath.exists() || !filePath.isRegularFile()) {
            throw FileNotFoundException("File not found: $path")
        }

        val fileSize = filePath.fileSize()
        val contentType = Files.probeContentType(filePath) ?: "application/octet-stream"

        if (rangeHeader == null) {
            // Full file request
            val resource = InputStreamResource(filePath.inputStream())
            @Suppress("UNCHECKED_CAST") return ResponseEntity.ok().contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_LENGTH, fileSize.toString()).body(resource) as ResponseEntity<Any>
        }

        // Parse Range header
        val ranges = parseRangeHeader(rangeHeader, fileSize)
        if (ranges.isEmpty()) {
            @Suppress("UNCHECKED_CAST") return ResponseEntity.status(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE)
                .header(HttpHeaders.CONTENT_RANGE, "bytes */$fileSize").build()
        }

        val (start, end) = ranges.first()
        val contentLength = end - start + 1

        val raf = RandomAccessFile(filePath.toFile(), "r")
        raf.seek(start)

        val bytes = ByteArray(contentLength.toInt())
        raf.read(bytes)
        raf.close()

        val startTime = System.currentTimeMillis()
        transferLogger.logStream(clientIp, sessionId, path, contentLength, startTime, startTime)

        @Suppress("UNCHECKED_CAST") return ResponseEntity.status(HttpStatus.PARTIAL_CONTENT)
            .contentType(MediaType.parseMediaType(contentType))
            .header(HttpHeaders.CONTENT_RANGE, "bytes $start-$end/$fileSize")
            .header(HttpHeaders.CONTENT_LENGTH, contentLength.toString()).header(HttpHeaders.ACCEPT_RANGES, "bytes")
            .body(bytes) as ResponseEntity<Any>
    }

    override fun getAllMediaFiles(): List<MediaInfoResponse> {
        return Files.walk(storagePath).filter { it.isRegularFile() }.filter { MediaUtils.isMediaFile(it) }.map { file ->
            MediaInfoResponse(
                filename = file.name,
                path = storagePath.relativize(file).toString().replace("\\", "/"),
                size = file.fileSize(),
                contentType = Files.probeContentType(file) ?: "application/octet-stream",
                mediaType = MediaUtils.getMediaType(file),
                duration = MediaUtils.getDuration(file),
                bitrate = MediaUtils.getBitrate(file)
            )
        }.toList()
    }

    override fun getMediaInfo(path: String): MediaInfoResponse {
        val filePath = PathUtils.normalizeAndResolve(path, storagePath)

        if (!filePath.exists()) {
            throw FileNotFoundException("File not found: $path")
        }

        return MediaInfoResponse(
            filename = filePath.name,
            path = storagePath.relativize(filePath).toString().replace("\\", "/"),
            size = filePath.fileSize(),
            contentType = Files.probeContentType(filePath) ?: "application/octet-stream",
            mediaType = MediaUtils.getMediaType(filePath),
            duration = MediaUtils.getDuration(filePath),
            bitrate = MediaUtils.getBitrate(filePath)
        )
    }

    override fun generateThumbnail(path: String): ByteArray? {
        val filePath = PathUtils.normalizeAndResolve(path, storagePath)

        if (!filePath.exists() || !MediaUtils.isVideoFile(filePath)) {
            return null
        }

        return MediaUtils.extractVideoThumbnail(filePath)
    }

    private fun parseRangeHeader(rangeHeader: String, fileSize: Long): List<Pair<Long, Long>> {
        val ranges = mutableListOf<Pair<Long, Long>>()

        if (!rangeHeader.startsWith("bytes=")) {
            return emptyList()
        }

        val rangeValue = rangeHeader.substring(6)
        val parts = rangeValue.split(",")

        for (part in parts) {
            val trimmed = part.trim()
            when {
                trimmed.startsWith("-") -> {
                    // bytes=-suffix
                    val suffix = trimmed.substring(1).toLongOrNull() ?: continue
                    val start = (fileSize - suffix).coerceAtLeast(0)
                    ranges.add(Pair(start, fileSize - 1))
                }

                trimmed.endsWith("-") -> {
                    // bytes=start-
                    val start = trimmed.dropLast(1).toLongOrNull() ?: continue
                    ranges.add(Pair(start, fileSize - 1))
                }

                trimmed.contains("-") -> {
                    // bytes=start-end
                    val (startStr, endStr) = trimmed.split("-")
                    val start = startStr.toLongOrNull() ?: continue
                    val end = endStr.toLongOrNull() ?: continue
                    ranges.add(Pair(start, end.coerceAtMost(fileSize - 1)))
                }
            }
        }

        return ranges.filter { it.first <= it.second && it.second < fileSize }
    }
}