package org.vng.networkdominator.service.impl

import mu.KotlinLogging
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Service
import org.vng.networkdominator.dto.request.BatchOperationRequest
import org.vng.networkdominator.dto.response.BatchOperationResponse
import org.vng.networkdominator.service.AdminAuditLogger
import org.vng.networkdominator.service.BatchService
import org.vng.networkdominator.service.FileService
import org.vng.networkdominator.service.FolderService
import org.vng.networkdominator.util.PathUtils
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.io.path.*

@Service
class BatchServiceImpl(
    private val fileService: FileService,
    private val folderService: FolderService,
    private val adminAuditLogger: AdminAuditLogger,
    private val storagePath: Path
) : BatchService {

    private val logger = KotlinLogging.logger {}

    override fun batchDelete(request: BatchOperationRequest, clientIp: String): BatchOperationResponse {
        val results = mutableListOf<BatchOperationResponse.OperationResult>()

        request.paths.forEach { path ->
            try {
                if (request.isDirectory == true) {
                    folderService.deleteFolder(path)
                } else {
                    fileService.deleteFile(path)
                }
                results.add(BatchOperationResponse.OperationResult(path, true, "Deleted"))
                adminAuditLogger.logAction("admin", "BATCH_DELETE", path, "SUCCESS", clientIp)
                logger.info { "Batch deleted: $path" }
            } catch (e: Exception) {
                results.add(BatchOperationResponse.OperationResult(path, false, e.message ?: "Unknown error"))
                adminAuditLogger.logAction("admin", "BATCH_DELETE", path, "FAILED: ${e.message}", clientIp)
                logger.error { "Batch delete failed for $path: ${e.message}" }
            }
        }

        return BatchOperationResponse(
            success = results.all { it.success },
            results = results,
            message = "Processed ${results.size} items (${results.count { it.success }} succeeded, ${results.count { !it.success }} failed)"
        )
    }

    override fun batchMove(request: BatchOperationRequest, clientIp: String): BatchOperationResponse {
        val results = mutableListOf<BatchOperationResponse.OperationResult>()
        val destFolder = request.destinationPath ?: ""

        request.paths.forEach { path ->
            try {
                val fileName = path.substringAfterLast('/')
                val destPath = if (destFolder.isEmpty()) fileName else "$destFolder/$fileName"

                if (request.isDirectory == true) {
                    folderService.moveFolder(path, destPath)
                } else {
                    fileService.moveFile(path, destPath)
                }
                results.add(BatchOperationResponse.OperationResult(path, true, "Moved to $destFolder"))
                adminAuditLogger.logAction("admin", "BATCH_MOVE", "$path -> $destPath", "SUCCESS", clientIp)
                logger.info { "Batch moved: $path -> $destPath" }
            } catch (e: Exception) {
                results.add(BatchOperationResponse.OperationResult(path, false, e.message ?: "Unknown error"))
                adminAuditLogger.logAction("admin", "BATCH_MOVE", path, "FAILED: ${e.message}", clientIp)
                logger.error { "Batch move failed for $path: ${e.message}" }
            }
        }

        return BatchOperationResponse(
            success = results.all { it.success },
            results = results,
            message = "Processed ${results.size} items"
        )
    }

    override fun batchCopy(request: BatchOperationRequest, clientIp: String): BatchOperationResponse {
        val results = mutableListOf<BatchOperationResponse.OperationResult>()
        val destFolder = request.destinationPath ?: ""

        request.paths.forEach { path ->
            try {
                val fileName = path.substringAfterLast('/')
                val destPath = if (destFolder.isEmpty()) "${fileName}_copy" else "$destFolder/$fileName"

                // Only files are supported for copy in batch
                if (request.isDirectory != true) {
                    fileService.copyFile(path, destPath)
                    results.add(BatchOperationResponse.OperationResult(path, true, "Copied to $destFolder"))
                    adminAuditLogger.logAction("admin", "BATCH_COPY", "$path -> $destPath", "SUCCESS", clientIp)
                    logger.info { "Batch copied: $path -> $destPath" }
                } else {
                    results.add(BatchOperationResponse.OperationResult(path, false, "Folder copy not supported"))
                }
            } catch (e: Exception) {
                results.add(BatchOperationResponse.OperationResult(path, false, e.message ?: "Unknown error"))
                adminAuditLogger.logAction("admin", "BATCH_COPY", path, "FAILED: ${e.message}", clientIp)
                logger.error { "Batch copy failed for $path: ${e.message}" }
            }
        }

        return BatchOperationResponse(
            success = results.all { it.success },
            results = results,
            message = "Processed ${results.size} items"
        )
    }

    @Async("batchTaskExecutor")
    override fun batchDownload(paths: List<String>, outputStream: OutputStream) {
        ZipOutputStream(outputStream).use { zipOut ->
            paths.forEach { path ->
                try {
                    val resolvedPath = PathUtils.normalizeAndResolve(path, storagePath)
                    if (resolvedPath.exists()) {
                        if (resolvedPath.isDirectory()) {
                            addFolderToZip(resolvedPath, path, zipOut)
                        } else {
                            addFileToZip(resolvedPath, path, zipOut)
                        }
                    }
                } catch (e: Exception) {
                    logger.error { "Failed to add $path to zip: ${e.message}" }
                }
            }
        }
    }

    private fun addFileToZip(filePath: Path, entryName: String, zipOut: ZipOutputStream) {
        zipOut.putNextEntry(ZipEntry(entryName))
        Files.copy(filePath, zipOut)
        zipOut.closeEntry()
    }

    private fun addFolderToZip(folderPath: Path, baseName: String, zipOut: ZipOutputStream) {
        Files.walk(folderPath).use { stream ->
            stream.filter { !it.isDirectory() }.forEach { file ->
                val relativePath = folderPath.relativize(file).toString().replace("\\", "/")
                val entryName = "$baseName/$relativePath"
                addFileToZip(file, entryName, zipOut)
            }
        }
    }
}