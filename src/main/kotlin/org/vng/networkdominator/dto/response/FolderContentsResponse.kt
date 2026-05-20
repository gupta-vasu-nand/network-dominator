package org.vng.networkdominator.dto.response

data class FolderContentsResponse(
    val currentPath: String,
    val folders: List<FolderInfo>,
    val files: List<FileInfo>,
    val totalSize: Long,
    val fileCount: Int,
    val folderCount: Int
) {
    data class FolderInfo(
        val name: String,
        val path: String,
        val lastModified: Long,
        val itemCount: Int
    )

    data class FileInfo(
        val filename: String,
        val path: String,
        val size: Long,
        val contentType: String,
        val lastModified: Long
    )
}