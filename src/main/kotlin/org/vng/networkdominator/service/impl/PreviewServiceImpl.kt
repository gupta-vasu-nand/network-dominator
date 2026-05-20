package org.vng.networkdominator.service.impl

import net.coobird.thumbnailator.Thumbnails
import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.text.PDFTextStripper
import org.springframework.stereotype.Service
import org.vng.networkdominator.service.PreviewService
import org.vng.networkdominator.util.PathUtils
import java.io.ByteArrayOutputStream
import java.nio.file.Path
import kotlin.io.path.*

@Service
class PreviewServiceImpl(
    private val storagePath: Path
) : PreviewService {

    override fun generateImagePreview(path: String, width: Int, height: Int): ByteArray? {
        val filePath = PathUtils.normalizeAndResolve(path, storagePath)
        if (!filePath.exists()) return null

        return try {
            val outputStream = ByteArrayOutputStream()
            Thumbnails.of(filePath.toFile())
                .size(width, height)
                .keepAspectRatio(true)
                .outputFormat("jpg")
                .toOutputStream(outputStream)
            outputStream.toByteArray()
        } catch (e: Exception) {
            null
        }
    }

    override fun generateDocumentPreview(path: String): String? {
        val filePath = PathUtils.normalizeAndResolve(path, storagePath)
        if (!filePath.exists()) return null

        return try {
            when (filePath.extension.lowercase()) {
                "pdf" -> generatePdfPreview(filePath)
                "txt", "md" -> generateTextPreview(filePath)
                else -> null
            }
        } catch (e: Exception) {
            null
        }
    }

    override fun generateCodePreview(path: String): String? {
        val filePath = PathUtils.normalizeAndResolve(path, storagePath)
        if (!filePath.exists()) return null

        return try {
            val content = filePath.readText()
            val extension = filePath.extension.lowercase()
            val language = getLanguageFromExtension(extension)

            """
            <!DOCTYPE html>
            <html>
            <head>
                <style>
                    body {
                        margin: 0;
                        padding: 20px;
                        background: #0d0d0d;
                        color: #d4d4d4;
                        font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
                        font-size: 14px;
                        line-height: 1.6;
                    }
                    .keyword { color: #569cd6; }
                    .string { color: #ce9178; }
                    .comment { color: #6a9955; }
                    .function { color: #dcdcaa; }
                    .number { color: #b5cea8; }
                    pre {
                        margin: 0;
                        white-space: pre-wrap;
                        word-wrap: break-word;
                    }
                </style>
            </head>
            <body>
                <pre>${escapeHtml(content)}</pre>
            </body>
            </html>
            """.trimIndent()
        } catch (e: Exception) {
            null
        }
    }

    private fun generatePdfPreview(filePath: Path): String? {
        return try {
            // Use Loader.loadPDF instead of PDDocument.load (deprecated in PDFBox 3.x)
            Loader.loadPDF(filePath.toFile()).use { document ->
                val stripper = PDFTextStripper()
                stripper.startPage = 1
                stripper.endPage = minOf(3, document.numberOfPages)
                val text = stripper.getText(document)

                """
                <!DOCTYPE html>
                <html>
                <head>
                    <style>
                        body {
                            margin: 0;
                            padding: 20px;
                            background: var(--bg-main);
                            color: var(--text-main);
                            font-family: system-ui, sans-serif;
                        }
                        pre {
                            white-space: pre-wrap;
                            word-wrap: break-word;
                        }
                    </style>
                </head>
                <body>
                    <pre>${escapeHtml(text)}</pre>
                </body>
                </html>
                """.trimIndent()
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun generateTextPreview(filePath: Path): String {
        val content = filePath.readText()
        return """
        <!DOCTYPE html>
        <html>
        <head>
            <style>
                body {
                    margin: 0;
                    padding: 20px;
                    background: var(--bg-main);
                    color: var(--text-main);
                    font-family: system-ui, sans-serif;
                }
                pre {
                    white-space: pre-wrap;
                    word-wrap: break-word;
                }
            </style>
        </head>
        <body>
            <pre>${escapeHtml(content)}</pre>
        </body>
        </html>
        """.trimIndent()
    }

    private fun getLanguageFromExtension(ext: String): String {
        return when (ext) {
            "kt", "kts" -> "kotlin"
            "java" -> "java"
            "js" -> "javascript"
            "ts" -> "typescript"
            "py" -> "python"
            "html", "htm" -> "html"
            "css" -> "css"
            "json" -> "json"
            "xml" -> "xml"
            "cpp", "c", "h", "hpp" -> "cpp"
            "go" -> "go"
            "rs" -> "rust"
            "php" -> "php"
            "rb" -> "ruby"
            "swift" -> "swift"
            "sql" -> "sql"
            "yaml", "yml" -> "yaml"
            "md", "markdown" -> "markdown"
            else -> "plaintext"
        }
    }

    private fun escapeHtml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }
}