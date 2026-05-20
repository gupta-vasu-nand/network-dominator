package org.vng.networkdominator.controller

import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.vng.networkdominator.dto.response.MediaInfoResponse
import org.vng.networkdominator.service.StreamingService
import org.vng.networkdominator.service.TransferLogger

@RestController
@RequestMapping("/api")
class MediaController(
    private val streamingService: StreamingService,
    private val transferLogger: TransferLogger
) {

    @GetMapping("/stream")
    fun streamMedia(
        @RequestParam("path") path: String,
        request: HttpServletRequest
    ): ResponseEntity<*> {
        val rangeHeader = request.getHeader("Range")
        val clientIp = request.getAttribute("clientIp") as? String ?: "unknown"
        val sessionId = request.getAttribute("deviceSessionId") as? String ?: "unknown"

        return streamingService.streamFile(path, rangeHeader, clientIp, sessionId)
    }

    @GetMapping("/media")
    fun getAllMedia(): ResponseEntity<List<MediaInfoResponse>> {
        val media = streamingService.getAllMediaFiles()
        return ResponseEntity.ok(media)
    }

    @GetMapping("/media/info")
    fun getMediaInfo(@RequestParam("path") path: String): ResponseEntity<MediaInfoResponse> {
        val info = streamingService.getMediaInfo(path)
        return ResponseEntity.ok(info)
    }

    @GetMapping("/thumbnail")
    fun getThumbnail(@RequestParam("path") path: String): ResponseEntity<ByteArray> {
        val thumbnail = streamingService.generateThumbnail(path)
        return if (thumbnail != null) {
            ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.IMAGE_JPEG)
                .body(thumbnail)
        } else {
            ResponseEntity.status(HttpStatus.NOT_FOUND).build()
        }
    }
}