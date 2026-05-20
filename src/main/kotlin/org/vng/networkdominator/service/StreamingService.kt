package org.vng.networkdominator.service

import org.springframework.http.ResponseEntity
import org.vng.networkdominator.dto.response.MediaInfoResponse

interface StreamingService {
    fun streamFile(path: String, rangeHeader: String?, clientIp: String, sessionId: String): ResponseEntity<*>
    fun getAllMediaFiles(): List<MediaInfoResponse>
    fun getMediaInfo(path: String): MediaInfoResponse
    fun generateThumbnail(path: String): ByteArray?
}