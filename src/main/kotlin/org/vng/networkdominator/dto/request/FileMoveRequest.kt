package org.vng.networkdominator.dto.request

data class FileMoveRequest(
    val sourcePath: String,
    val destinationPath: String
)