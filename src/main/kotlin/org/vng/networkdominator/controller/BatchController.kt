package org.vng.networkdominator.controller

import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.vng.networkdominator.dto.request.BatchOperationRequest
import org.vng.networkdominator.dto.response.BatchOperationResponse
import org.vng.networkdominator.service.AdminAuditLogger
import org.vng.networkdominator.service.FileService
import org.vng.networkdominator.service.FolderService

@RestController
@RequestMapping("/api/batch")
class BatchController(
    private val fileService: FileService,
    private val folderService: FolderService,
    private val adminAuditLogger: AdminAuditLogger
) {

    @PostMapping("/delete")
    fun batchDelete(
        @RequestBody request: BatchOperationRequest,
        httpRequest: HttpServletRequest
    ): ResponseEntity<BatchOperationResponse> {
        val clientIp = httpRequest.getAttribute("clientIp") as? String ?: "unknown"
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
            } catch (e: Exception) {
                results.add(BatchOperationResponse.OperationResult(path, false, e.message ?: "Unknown error"))
                adminAuditLogger.logAction("admin", "BATCH_DELETE", path, "FAILED", clientIp)
            }
        }

        return ResponseEntity.ok(BatchOperationResponse(
            success = results.all { it.success },
            results = results,
            message = "Processed ${results.size} items"
        ))
    }

    @PostMapping("/move")
    fun batchMove(
        @RequestBody request: BatchOperationRequest,
        httpRequest: HttpServletRequest
    ): ResponseEntity<BatchOperationResponse> {
        val clientIp = httpRequest.getAttribute("clientIp") as? String ?: "unknown"
        val results = mutableListOf<BatchOperationResponse.OperationResult>()

        request.paths.forEach { path ->
            try {
                val destPath = request.destinationPath?.let { "$it/${path.substringAfterLast('/')}" } ?: path.substringAfterLast('/')
                if (request.isDirectory == true) {
                    folderService.moveFolder(path, destPath)
                } else {
                    fileService.moveFile(path, destPath)
                }
                results.add(BatchOperationResponse.OperationResult(path, true, "Moved"))
                adminAuditLogger.logAction("admin", "BATCH_MOVE", "$path -> $destPath", "SUCCESS", clientIp)
            } catch (e: Exception) {
                results.add(BatchOperationResponse.OperationResult(path, false, e.message ?: "Unknown error"))
                adminAuditLogger.logAction("admin", "BATCH_MOVE", path, "FAILED", clientIp)
            }
        }

        return ResponseEntity.ok(BatchOperationResponse(
            success = results.all { it.success },
            results = results,
            message = "Processed ${results.size} items"
        ))
    }

    @PostMapping("/copy")
    fun batchCopy(
        @RequestBody request: BatchOperationRequest,
        httpRequest: HttpServletRequest
    ): ResponseEntity<BatchOperationResponse> {
        val clientIp = httpRequest.getAttribute("clientIp") as? String ?: "unknown"
        val results = mutableListOf<BatchOperationResponse.OperationResult>()

        request.paths.forEach { path ->
            try {
                val destPath = request.destinationPath?.let { "$it/${path.substringAfterLast('/')}" } ?: "${path}_copy"
                fileService.copyFile(path, destPath)
                results.add(BatchOperationResponse.OperationResult(path, true, "Copied"))
                adminAuditLogger.logAction("admin", "BATCH_COPY", "$path -> $destPath", "SUCCESS", clientIp)
            } catch (e: Exception) {
                results.add(BatchOperationResponse.OperationResult(path, false, e.message ?: "Unknown error"))
                adminAuditLogger.logAction("admin", "BATCH_COPY", path, "FAILED", clientIp)
            }
        }

        return ResponseEntity.ok(BatchOperationResponse(
            success = results.all { it.success },
            results = results,
            message = "Processed ${results.size} items"
        ))
    }
}