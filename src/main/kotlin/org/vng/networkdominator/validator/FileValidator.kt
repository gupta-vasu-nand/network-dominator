package org.vng.networkdominator.validator

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.web.multipart.MultipartFile
import org.vng.networkdominator.exception.InvalidPathException
import org.vng.networkdominator.util.ValidationUtils

@Component
class FileValidator(
    @Value("\${file.max-size:1073741824}") private val maxFileSize: Long
) {

    fun validateUpload(files: List<MultipartFile>, targetPath: String) {
        if (!ValidationUtils.isValidPath(targetPath)) {
            throw InvalidPathException("Invalid target path: $targetPath")
        }

        files.forEach { file ->
            val filename = file.originalFilename ?: throw InvalidPathException("Filename cannot be null")

            if (!ValidationUtils.isValidFilename(filename)) {
                throw InvalidPathException("Invalid filename: $filename")
            }

            if (!ValidationUtils.isValidFileSize(file.size, maxFileSize)) {
                throw InvalidPathException("File too large: ${file.size} bytes (max: $maxFileSize)")
            }

            file.contentType?.let { contentType ->
                if (!ValidationUtils.isValidMimeType(contentType)) {
                    throw InvalidPathException("Invalid content type: $contentType")
                }
            }
        }
    }

    fun validatePath(path: String) {
        if (!ValidationUtils.isValidPath(path)) {
            throw InvalidPathException("Invalid path: $path")
        }
    }

    fun validateFilename(filename: String) {
        if (!ValidationUtils.isValidFilename(filename)) {
            throw InvalidPathException("Invalid filename: $filename")
        }
    }
}