package org.vng.networkdominator.dto.response

data class FileMetadataResponse(
    val filename: String,
    val path: String,
    val size: Long,
    val contentType: String,
    val lastModified: Long
)