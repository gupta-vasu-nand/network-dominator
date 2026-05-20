package org.vng.networkdominator.dto.request

data class FolderRenameRequest(
    val path: String,
    val newName: String
)