package org.vng.networkdominator.dto.response

data class FolderInfoResponse(
    val name: String,
    val path: String,
    val size: Long,
    val sizeFormatted: String,
    val fileCount: Int,
    val folderCount: Int,
    val totalItems: Int,
    val createdTime: Long,
    val lastModified: Long,
    val parentPath: String?,
    val children: List<FolderChild>? = null
) {
    data class FolderChild(
        val name: String,
        val type: String, // "file" or "folder"
        val size: Long?,
        val sizeFormatted: String?
    )
}