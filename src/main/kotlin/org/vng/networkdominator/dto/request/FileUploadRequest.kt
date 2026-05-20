package org.vng.networkdominator.dto.request

import org.springframework.web.multipart.MultipartFile

data class FileUploadRequest(
    val files: List<MultipartFile>,
    val path: String? = null
)