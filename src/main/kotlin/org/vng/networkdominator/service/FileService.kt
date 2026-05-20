package org.vng.networkdominator.service

import org.springframework.web.multipart.MultipartFile
import org.vng.networkdominator.dto.response.FileMetadataResponse
import org.vng.networkdominator.dto.response.FileUploadResponse
import java.nio.file.Path

interface FileService {
    fun saveFiles(files: List<MultipartFile>, targetPath: String): List<FileUploadResponse.UploadedFile>
    fun getFileForDownload(path: String): Pair<Path, FileMetadataResponse>
    fun deleteFile(path: String)
    fun moveFile(sourcePath: String, destinationPath: String)
    fun copyFile(sourcePath: String, destinationPath: String)
    fun renameFile(path: String, newName: String)
    fun getFileMetadata(path: String): FileMetadataResponse
}