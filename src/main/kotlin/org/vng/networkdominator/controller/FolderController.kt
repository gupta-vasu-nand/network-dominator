package org.vng.networkdominator.controller

import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.vng.networkdominator.dto.request.FolderCreateRequest
import org.vng.networkdominator.dto.request.FolderMoveRequest
import org.vng.networkdominator.dto.request.FolderRenameRequest
import org.vng.networkdominator.dto.response.FolderContentsResponse
import org.vng.networkdominator.dto.response.FolderTreeResponse
import org.vng.networkdominator.service.AdminAuditLogger
import org.vng.networkdominator.service.FolderService

@RestController
@RequestMapping("/api/folders")
class FolderController(
    private val folderService: FolderService,
    private val adminAuditLogger: AdminAuditLogger
) {

    @GetMapping("/contents")
    fun getFolderContents(
        @RequestParam(value = "path", defaultValue = "") path: String,
        @RequestParam(value = "page", defaultValue = "0") page: Int,
        @RequestParam(value = "size", defaultValue = "100") size: Int
    ): ResponseEntity<FolderContentsResponse> {
        val contents = folderService.getFolderContents(path, page, size)
        return ResponseEntity.ok(contents)
    }

    @PostMapping
    fun createFolder(
        @RequestBody request: FolderCreateRequest,
        httpRequest: HttpServletRequest
    ): ResponseEntity<Map<String, Any>> {
        val clientIp = httpRequest.getAttribute("clientIp") as? String ?: "unknown"

        folderService.createFolder(request.path, request.createParents)
        adminAuditLogger.logAction("admin", "CREATE_FOLDER", request.path, "SUCCESS", clientIp)

        return ResponseEntity.ok(mapOf("success" to true, "message" to "Folder created"))
    }

    @DeleteMapping("/{path:.+}")
    fun deleteFolder(
        @PathVariable("path") path: String,
        httpRequest: HttpServletRequest
    ): ResponseEntity<Map<String, Any>> {
        val clientIp = httpRequest.getAttribute("clientIp") as? String ?: "unknown"

        folderService.deleteFolder(path)
        adminAuditLogger.logAction("admin", "DELETE_FOLDER", path, "SUCCESS", clientIp)

        return ResponseEntity.ok(mapOf("success" to true, "message" to "Folder deleted"))
    }

    @PutMapping("/move")
    fun moveFolder(
        @RequestBody request: FolderMoveRequest,
        httpRequest: HttpServletRequest
    ): ResponseEntity<Map<String, Any>> {
        val clientIp = httpRequest.getAttribute("clientIp") as? String ?: "unknown"

        folderService.moveFolder(request.sourcePath, request.destinationPath)
        adminAuditLogger.logAction(
            "admin",
            "MOVE_FOLDER",
            "${request.sourcePath} -> ${request.destinationPath}",
            "SUCCESS",
            clientIp
        )

        return ResponseEntity.ok(mapOf("success" to true, "message" to "Folder moved"))
    }

    @PutMapping("/rename")
    fun renameFolder(
        @RequestBody request: FolderRenameRequest,
        httpRequest: HttpServletRequest
    ): ResponseEntity<Map<String, Any>> {
        val clientIp = httpRequest.getAttribute("clientIp") as? String ?: "unknown"

        folderService.renameFolder(request.path, request.newName)
        adminAuditLogger.logAction(
            "admin",
            "RENAME_FOLDER",
            "${request.path} -> ${request.newName}",
            "SUCCESS",
            clientIp
        )

        return ResponseEntity.ok(mapOf("success" to true, "message" to "Folder renamed"))
    }

    @GetMapping("/tree")
    fun getFolderTree(): ResponseEntity<List<FolderTreeResponse>> {
        val tree = folderService.getFolderTree()
        return ResponseEntity.ok(tree)
    }

    @GetMapping("/stats")
    fun getFolderStats(
        @RequestParam(
            value = "path",
            defaultValue = ""
        ) path: String
    ): ResponseEntity<Map<String, Any>> {
        val stats = folderService.getFolderStats(path)
        return ResponseEntity.ok(stats)
    }
}