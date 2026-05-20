package org.vng.networkdominator.controller

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.vng.networkdominator.dto.response.FileSystemInfoResponse
import org.vng.networkdominator.service.SystemService

@RestController
@RequestMapping("/api/system")
class SystemController(
    private val systemService: SystemService
) {

    @GetMapping("/info")
    fun getSystemInfo(): ResponseEntity<FileSystemInfoResponse> {
        val info = systemService.getFileSystemInfo()
        return ResponseEntity.ok(info)
    }

    @GetMapping("/health")
    fun healthCheck(): ResponseEntity<Map<String, String>> {
        return ResponseEntity.ok(mapOf("status" to "UP"))
    }
}