package org.vng.networkdominator.controller

import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.vng.networkdominator.service.PreviewService

@RestController
@RequestMapping("/api/preview")
class PreviewController(
    private val previewService: PreviewService
) {

    @GetMapping("/image")
    fun previewImage(
        @RequestParam("path") path: String,
        @RequestParam(value = "width", defaultValue = "800") width: Int,
        @RequestParam(value = "height", defaultValue = "600") height: Int
    ): ResponseEntity<ByteArray> {
        val preview = previewService.generateImagePreview(path, width, height)
        return if (preview != null) {
            ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .body(preview)
        } else {
            ResponseEntity.status(HttpStatus.NOT_FOUND).build()
        }
    }

    @GetMapping("/document")
    fun previewDocument(@RequestParam("path") path: String): ResponseEntity<String> {
        val html = previewService.generateDocumentPreview(path)
        return if (html != null) {
            ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(html)
        } else {
            ResponseEntity.status(HttpStatus.NOT_FOUND).build()
        }
    }

    @GetMapping("/code")
    fun previewCode(@RequestParam("path") path: String): ResponseEntity<String> {
        val highlighted = previewService.generateCodePreview(path)
        return if (highlighted != null) {
            ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(highlighted)
        } else {
            ResponseEntity.status(HttpStatus.NOT_FOUND).build()
        }
    }
}