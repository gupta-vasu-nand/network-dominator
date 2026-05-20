package org.vng.networkdominator.controller

import jakarta.servlet.http.HttpServletRequest
import org.springframework.core.io.InputStreamResource
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import org.vng.networkdominator.dto.request.FileCopyRequest
import org.vng.networkdominator.dto.request.FileMoveRequest
import org.vng.networkdominator.dto.request.FileRenameRequest
import org.vng.networkdominator.dto.response.FileMetadataResponse
import org.vng.networkdominator.dto.response.FileUploadResponse
import org.vng.networkdominator.service.AdminAuditLogger
import org.vng.networkdominator.service.FileService
import org.vng.networkdominator.service.TransferLogger
import java.io.FileInputStream
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

@RestController
@RequestMapping("/api/files")
class FileController(
    private val fileService: FileService,
    private val transferLogger: TransferLogger,
    private val adminAuditLogger: AdminAuditLogger
) {

    @PostMapping("/upload")
    fun uploadFiles(
        @RequestParam("file") files: List<MultipartFile>,
        @RequestParam(value = "path", required = false) targetPath: String?,
        request: HttpServletRequest
    ): ResponseEntity<FileUploadResponse> {
        val clientIp = request.getAttribute("clientIp") as? String ?: "unknown"
        val startTime = System.currentTimeMillis()

        val uploadedFiles = fileService.saveFiles(files, targetPath ?: "")

        val duration = System.currentTimeMillis() - startTime
        val totalSize = files.sumOf { it.size }
        transferLogger.logUpload(clientIp, uploadedFiles.joinToString { it.filename }, totalSize, duration)
        adminAuditLogger.logAction("admin", "UPLOAD", targetPath ?: "/", "SUCCESS", clientIp)

        return ResponseEntity.ok(FileUploadResponse(
            success = true,
            files = uploadedFiles,
            message = "Uploaded ${uploadedFiles.size} file(s)"
        ))
    }

    @GetMapping("/{path:.+}")
    fun downloadFile(@PathVariable("path") path: String): ResponseEntity<InputStreamResource> {
        val (filePath, metadata) = fileService.getFileForDownload(path)
        val resource = InputStreamResource(FileInputStream(filePath.toFile()))

        val encodedFilename = URLEncoder.encode(metadata.filename, StandardCharsets.UTF_8.toString())
            .replace("+", "%20")

        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(metadata.contentType))
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''$encodedFilename")
            .header(HttpHeaders.CONTENT_LENGTH, metadata.size.toString())
            .body(resource)
    }

    @DeleteMapping("/{path:.+}")
    fun deleteFile(
        @PathVariable("path") path: String,
        request: HttpServletRequest
    ): ResponseEntity<Map<String, Any>> {
        val clientIp = request.getAttribute("clientIp") as? String ?: "unknown"

        fileService.deleteFile(path)
        adminAuditLogger.logAction("admin", "DELETE", path, "SUCCESS", clientIp)

        return ResponseEntity.ok(mapOf("success" to true, "message" to "File deleted"))
    }

    @PutMapping("/move")
    fun moveFile(
        @RequestBody request: FileMoveRequest,
        httpRequest: HttpServletRequest
    ): ResponseEntity<Map<String, Any>> {
        val clientIp = httpRequest.getAttribute("clientIp") as? String ?: "unknown"

        fileService.moveFile(request.sourcePath, request.destinationPath)
        adminAuditLogger.logAction("admin", "MOVE", "${request.sourcePath} -> ${request.destinationPath}", "SUCCESS", clientIp)

        return ResponseEntity.ok(mapOf("success" to true, "message" to "File moved"))
    }

    @PutMapping("/copy")
    fun copyFile(
        @RequestBody request: FileCopyRequest,
        httpRequest: HttpServletRequest
    ): ResponseEntity<Map<String, Any>> {
        val clientIp = httpRequest.getAttribute("clientIp") as? String ?: "unknown"

        fileService.copyFile(request.sourcePath, request.destinationPath)
        adminAuditLogger.logAction("admin", "COPY", "${request.sourcePath} -> ${request.destinationPath}", "SUCCESS", clientIp)

        return ResponseEntity.ok(mapOf("success" to true, "message" to "File copied"))
    }

    @PutMapping("/rename")
    fun renameFile(
        @RequestBody request: FileRenameRequest,
        httpRequest: HttpServletRequest
    ): ResponseEntity<Map<String, Any>> {
        val clientIp = httpRequest.getAttribute("clientIp") as? String ?: "unknown"

        fileService.renameFile(request.path, request.newName)
        adminAuditLogger.logAction("admin", "RENAME", "${request.path} -> ${request.newName}", "SUCCESS", clientIp)

        return ResponseEntity.ok(mapOf("success" to true, "message" to "File renamed"))
    }

    @GetMapping("/{path:.+}/metadata")
    fun getFileMetadata(@PathVariable("path") path: String): ResponseEntity<FileMetadataResponse> {
        val metadata = fileService.getFileMetadata(path)
        return ResponseEntity.ok(metadata)
    }
}