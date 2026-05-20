package org.vng.networkdominator.dto.response

data class FileUploadResponse(
    val success: Boolean,
    val files: List<UploadedFile>,
    val message: String
) {
    data class UploadedFile(
        val filename: String,
        val path: String,
        val size: Long,
        val contentType: String
    )
}