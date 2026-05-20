package org.vng.networkdominator.dto.request

data class FolderCreateRequest(
    val path: String,
    val createParents: Boolean = false
)