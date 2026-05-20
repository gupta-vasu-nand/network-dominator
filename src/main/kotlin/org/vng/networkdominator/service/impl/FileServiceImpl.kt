package org.vng.networkdominator.service.impl

import mu.KotlinLogging
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import org.vng.networkdominator.dto.response.FileMetadataResponse
import org.vng.networkdominator.dto.response.FileUploadResponse
import org.vng.networkdominator.exception.FileNotFoundException
import org.vng.networkdominator.exception.PathTraversalException
import org.vng.networkdominator.service.FileService
import org.vng.networkdominator.util.FileUtils
import org.vng.networkdominator.util.PathUtils
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.io.path.*

@Service
class FileServiceImpl(
    private val storagePath: Path
) : FileService {

    private val logger = KotlinLogging.logger {}

    override fun saveFiles(files: List<MultipartFile>, targetPath: String): List<FileUploadResponse.UploadedFile> {
        val targetDir = PathUtils.normalizeAndResolve(targetPath, storagePath)

        if (!targetDir.exists()) {
            targetDir.createDirectories()
        }

        return files.map { file ->
            val originalFilename = file.originalFilename ?: "unnamed"
            val sanitizedFilename = FileUtils.sanitizeFilename(originalFilename)
            val destination = targetDir.resolve(sanitizedFilename)

            file.inputStream.use { input ->
                Files.copy(input, destination, StandardCopyOption.REPLACE_EXISTING)
            }

            logger.info { "File saved: $destination" }

            FileUploadResponse.UploadedFile(
                filename = sanitizedFilename,
                path = storagePath.relativize(destination).toString().replace("\\", "/"),
                size = destination.fileSize(),
                contentType = file.contentType ?: "application/octet-stream"
            )
        }
    }

    override fun getFileForDownload(path: String): Pair<Path, FileMetadataResponse> {
        val filePath = PathUtils.normalizeAndResolve(path, storagePath)

        if (!filePath.exists() || !filePath.isRegularFile()) {
            throw FileNotFoundException("File not found: $path")
        }

        val metadata = FileMetadataResponse(
            filename = filePath.name,
            path = storagePath.relativize(filePath).toString().replace("\\", "/"),
            size = filePath.fileSize(),
            contentType = Files.probeContentType(filePath) ?: "application/octet-stream",
            lastModified = filePath.getLastModifiedTime().toMillis()
        )

        return Pair(filePath, metadata)
    }

    override fun deleteFile(path: String) {
        val filePath = PathUtils.normalizeAndResolve(path, storagePath)

        if (!filePath.exists()) {
            throw FileNotFoundException("File not found: $path")
        }

        Files.delete(filePath)
        logger.info { "File deleted: $filePath" }
    }

    override fun moveFile(sourcePath: String, destinationPath: String) {
        val source = PathUtils.normalizeAndResolve(sourcePath, storagePath)
        val destination = PathUtils.normalizeAndResolve(destinationPath, storagePath)

        if (!source.exists()) {
            throw FileNotFoundException("Source file not found: $sourcePath")
        }

        destination.parent?.createDirectories()
        Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING)
        logger.info { "File moved: $source -> $destination" }
    }

    override fun copyFile(sourcePath: String, destinationPath: String) {
        val source = PathUtils.normalizeAndResolve(sourcePath, storagePath)
        val destination = PathUtils.normalizeAndResolve(destinationPath, storagePath)

        if (!source.exists()) {
            throw FileNotFoundException("Source file not found: $sourcePath")
        }

        destination.parent?.createDirectories()
        Files.copy(source, destination, StandardCopyOption.REPLACE_EXISTING)
        logger.info { "File copied: $source -> $destination" }
    }

    override fun renameFile(path: String, newName: String) {
        val filePath = PathUtils.normalizeAndResolve(path, storagePath)

        if (!filePath.exists()) {
            throw FileNotFoundException("File not found: $path")
        }

        val sanitizedName = FileUtils.sanitizeFilename(newName)
        val newPath = filePath.parent.resolve(sanitizedName)

        Files.move(filePath, newPath, StandardCopyOption.REPLACE_EXISTING)
        logger.info { "File renamed: $filePath -> $newPath" }
    }

    override fun getFileMetadata(path: String): FileMetadataResponse {
        val filePath = PathUtils.normalizeAndResolve(path, storagePath)

        if (!filePath.exists()) {
            throw FileNotFoundException("File not found: $path")
        }

        return FileMetadataResponse(
            filename = filePath.name,
            path = storagePath.relativize(filePath).toString().replace("\\", "/"),
            size = filePath.fileSize(),
            contentType = Files.probeContentType(filePath) ?: "application/octet-stream",
            lastModified = filePath.getLastModifiedTime().toMillis()
        )
    }
}