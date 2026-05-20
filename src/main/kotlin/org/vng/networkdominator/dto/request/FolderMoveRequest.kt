package org.vng.networkdominator.dto.request

data class FolderMoveRequest(
    val sourcePath: String,
    val destinationPath: String
)