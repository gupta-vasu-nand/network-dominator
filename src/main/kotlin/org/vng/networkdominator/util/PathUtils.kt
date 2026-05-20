package org.vng.networkdominator.util

import org.vng.networkdominator.exception.PathTraversalException
import java.nio.file.Path
import java.nio.file.Paths

object PathUtils {

    fun normalizeAndResolve(path: String, storageRoot: Path): Path {
        val normalizedPath = normalizePathString(path)
        val resolved = storageRoot.resolve(normalizedPath).normalize()

        if (!resolved.startsWith(storageRoot)) {
            throw PathTraversalException("Path traversal detected: $path")
        }

        return resolved
    }

    fun normalizePathString(path: String): String {
        return path
            .replace("\\", "/")
            .replace("/+".toRegex(), "/")
            .trim('/')
    }

    fun getRelativePath(fullPath: Path, storageRoot: Path): String {
        return storageRoot.relativize(fullPath).toString().replace("\\", "/")
    }
}