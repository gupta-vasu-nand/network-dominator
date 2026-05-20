package org.vng.networkdominator.dto.request

data class FileCopyRequest(
    val sourcePath: String,
    val destinationPath: String
)