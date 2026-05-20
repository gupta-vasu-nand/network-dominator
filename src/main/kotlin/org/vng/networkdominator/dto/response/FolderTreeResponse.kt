package org.vng.networkdominator.dto.response

data class FolderTreeResponse(
    val name: String,
    val path: String,
    val fileCount: Int,
    val children: List<FolderTreeResponse> = emptyList()
)