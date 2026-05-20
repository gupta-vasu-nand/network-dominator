package org.vng.networkdominator.dto.response

data class MediaInfoResponse(
    val filename: String,
    val path: String,
    val size: Long,
    val contentType: String,
    val mediaType: String,
    val duration: Long?,
    val bitrate: Long?
)