package org.vng.networkdominator.dto.request

data class FileRenameRequest(
    val path: String,
    val newName: String
)