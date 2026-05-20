package org.vng.networkdominator.service.impl

import mu.KotlinLogging
import org.springframework.stereotype.Service
import org.vng.networkdominator.dto.response.FolderContentsResponse
import org.vng.networkdominator.dto.response.FolderTreeResponse
import org.vng.networkdominator.exception.FolderNotFoundException
import org.vng.networkdominator.service.FolderService
import org.vng.networkdominator.util.FileUtils
import org.vng.networkdominator.util.PathUtils
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.*
import kotlin.streams.toList

@Service
class FolderServiceImpl(
    private val storagePath: Path
) : FolderService {

    private val logger = KotlinLogging.logger {}

    override fun getFolderContents(path: String, page: Int, size: Int): FolderContentsResponse {
        val folderPath = if (path.isEmpty()) storagePath else PathUtils.normalizeAndResolve(path, storagePath)

        if (!folderPath.exists()) {
            throw FolderNotFoundException("Folder not found: $path")
        }

        val allItems = folderPath.listDirectoryEntries()
        val folders = allItems.filter { it.isDirectory() }.map { pathToFolderInfo(it) }
        val files = allItems.filter { it.isRegularFile() }.map { pathToFileInfo(it) }

        val totalSize = files.sumOf { it.size }

        return FolderContentsResponse(
            currentPath = storagePath.relativize(folderPath).toString().replace("\\", "/"),
            folders = folders,
            files = files,
            totalSize = totalSize,
            fileCount = files.size,
            folderCount = folders.size
        )
    }

    override fun createFolder(path: String, createParents: Boolean) {
        val folderPath = PathUtils.normalizeAndResolve(path, storagePath)

        if (createParents) {
            folderPath.createDirectories()
        } else {
            Files.createDirectory(folderPath)
        }

        logger.info { "Folder created: $folderPath" }
    }

    override fun deleteFolder(path: String) {
        val folderPath = PathUtils.normalizeAndResolve(path, storagePath)

        if (!folderPath.exists()) {
            throw FolderNotFoundException("Folder not found: $path")
        }

        folderPath.toFile().deleteRecursively()
        logger.info { "Folder deleted: $folderPath" }
    }

    override fun moveFolder(sourcePath: String, destinationPath: String) {
        val source = PathUtils.normalizeAndResolve(sourcePath, storagePath)
        val destination = PathUtils.normalizeAndResolve(destinationPath, storagePath)

        if (!source.exists()) {
            throw FolderNotFoundException("Source folder not found: $sourcePath")
        }

        destination.parent?.createDirectories()
        Files.move(source, destination, java.nio.file.StandardCopyOption.REPLACE_EXISTING)
        logger.info { "Folder moved: $source -> $destination" }
    }

    override fun renameFolder(path: String, newName: String) {
        val folderPath = PathUtils.normalizeAndResolve(path, storagePath)

        if (!folderPath.exists()) {
            throw FolderNotFoundException("Folder not found: $path")
        }

        val sanitizedName = FileUtils.sanitizeFilename(newName)
        val newPath = folderPath.parent.resolve(sanitizedName)

        Files.move(folderPath, newPath, java.nio.file.StandardCopyOption.REPLACE_EXISTING)
        logger.info { "Folder renamed: $folderPath -> $newPath" }
    }

    override fun getFolderTree(): List<FolderTreeResponse> {
        return buildFolderTree(storagePath, "")
    }

    override fun getFolderStats(path: String): Map<String, Any> {
        val folderPath = if (path.isEmpty()) storagePath else PathUtils.normalizeAndResolve(path, storagePath)

        if (!folderPath.exists()) {
            throw FolderNotFoundException("Folder not found: $path")
        }

        val allFiles = Files.walk(folderPath).filter { it.isRegularFile() }.toList()
        val totalSize = allFiles.sumOf { it.fileSize() }

        return mapOf(
            "path" to storagePath.relativize(folderPath).toString().replace("\\", "/"),
            "fileCount" to allFiles.size,
            "folderCount" to Files.walk(folderPath).filter { it.isDirectory() }.count() - 1,
            "totalSize" to totalSize,
            "totalSizeFormatted" to FileUtils.formatFileSize(totalSize)
        )
    }

    private fun buildFolderTree(currentPath: Path, relativePath: String): List<FolderTreeResponse> {
        return currentPath.listDirectoryEntries()
            .filter { it.isDirectory() }
            .map { folder ->
                val relPath = if (relativePath.isEmpty()) folder.name else "$relativePath/${folder.name}"
                FolderTreeResponse(
                    name = folder.name,
                    path = relPath,
                    fileCount = Files.walk(folder).filter { it.isRegularFile() }.count().toInt(),
                    children = buildFolderTree(folder, relPath)
                )
            }
    }

    private fun pathToFolderInfo(path: Path): FolderContentsResponse.FolderInfo {
        return FolderContentsResponse.FolderInfo(
            name = path.name,
            path = storagePath.relativize(path).toString().replace("\\", "/"),
            lastModified = path.getLastModifiedTime().toMillis(),
            itemCount = path.listDirectoryEntries().size
        )
    }

    private fun pathToFileInfo(path: Path): FolderContentsResponse.FileInfo {
        return FolderContentsResponse.FileInfo(
            filename = path.name,
            path = storagePath.relativize(path).toString().replace("\\", "/"),
            size = path.fileSize(),
            contentType = Files.probeContentType(path) ?: "application/octet-stream",
            lastModified = path.getLastModifiedTime().toMillis()
        )
    }
}