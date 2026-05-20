package org.vng.networkdominator.service

import org.vng.networkdominator.dto.response.FolderContentsResponse
import org.vng.networkdominator.dto.response.FolderTreeResponse

interface FolderService {
    fun getFolderContents(path: String, page: Int, size: Int): FolderContentsResponse
    fun createFolder(path: String, createParents: Boolean)
    fun deleteFolder(path: String)
    fun moveFolder(sourcePath: String, destinationPath: String)
    fun renameFolder(path: String, newName: String)
    fun getFolderTree(): List<FolderTreeResponse>
    fun getFolderStats(path: String): Map<String, Any>
}