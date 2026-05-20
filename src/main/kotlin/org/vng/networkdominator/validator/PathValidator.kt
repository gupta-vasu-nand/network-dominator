package org.vng.networkdominator.validator

import org.springframework.stereotype.Component
import org.vng.networkdominator.exception.InvalidPathException
import org.vng.networkdominator.exception.PathTraversalException
import java.nio.file.Path
import kotlin.io.path.*

@Component
class PathValidator {

    fun validateAndResolve(path: String, storageRoot: Path): Path {
        val sanitized = path
            .replace("\\", "/")
            .replace("/+".toRegex(), "/")
            .trim('/')

        if (sanitized.contains("..")) {
            throw PathTraversalException("Path traversal detected: $path")
        }

        val resolved = storageRoot.resolve(sanitized).normalize()

        if (!resolved.startsWith(storageRoot)) {
            throw PathTraversalException("Path outside storage root: $path")
        }

        return resolved
    }

    fun validateFolderPath(path: String) {
        if (path.contains("..")) {
            throw InvalidPathException("Path cannot contain '..'")
        }
        if (path.contains("//")) {
            throw InvalidPathException("Path cannot contain double slashes")
        }
        if (path.startsWith("/") || path.startsWith("\\")) {
            throw InvalidPathException("Path cannot start with slash")
        }
    }

    fun validateFileName(filename: String) {
        val invalidChars = setOf('<', '>', ':', '"', '/', '\\', '|', '?', '*')

        if (filename.isEmpty()) {
            throw InvalidPathException("Filename cannot be empty")
        }
        if (filename == "." || filename == "..") {
            throw InvalidPathException("Invalid filename: $filename")
        }
        if (filename.length > 255) {
            throw InvalidPathException("Filename too long (max 255 characters)")
        }
        if (filename.any { it in invalidChars }) {
            throw InvalidPathException("Filename contains invalid characters")
        }
    }

    fun validateNewFolderPath(parentPath: String, folderName: String): String {
        validateFolderPath(parentPath)
        validateFileName(folderName)

        return if (parentPath.isEmpty()) {
            folderName
        } else {
            "$parentPath/$folderName"
        }
    }
}