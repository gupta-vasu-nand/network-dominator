package org.vng.networkdominator.service

interface PreviewService {
    fun generateImagePreview(path: String, width: Int, height: Int): ByteArray?
    fun generateDocumentPreview(path: String): String?
    fun generateCodePreview(path: String): String?
}