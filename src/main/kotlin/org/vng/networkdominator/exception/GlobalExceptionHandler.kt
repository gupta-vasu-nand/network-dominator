package org.vng.networkdominator.exception

import mu.KotlinLogging
import org.apache.catalina.connector.ClientAbortException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.context.request.async.AsyncRequestNotUsableException
import java.nio.file.AccessDeniedException

@RestControllerAdvice
class GlobalExceptionHandler {

    private val logger = KotlinLogging.logger {}

    @ExceptionHandler(ClientAbortException::class)
    fun handleClientAbort(ex: ClientAbortException): ResponseEntity<*>? {
        logger.debug { "Client aborted connection: ${ex.message}" }
        return null // Return null to avoid writing to closed connection
    }

    @ExceptionHandler(AsyncRequestNotUsableException::class)
    fun handleAsyncNotUsable(ex: AsyncRequestNotUsableException): ResponseEntity<*>? {
        logger.debug { "Async request not usable: ${ex.message}" }
        return null
    }

    @ExceptionHandler(FileNotFoundException::class)
    fun handleFileNotFound(ex: FileNotFoundException): ResponseEntity<ErrorResponse> {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(ErrorResponse("FILE_NOT_FOUND", ex.message ?: "File not found"))
    }

    @ExceptionHandler(FolderNotFoundException::class)
    fun handleFolderNotFound(ex: FolderNotFoundException): ResponseEntity<ErrorResponse> {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(ErrorResponse("FOLDER_NOT_FOUND", ex.message ?: "Folder not found"))
    }

    @ExceptionHandler(PathTraversalException::class)
    fun handlePathTraversal(ex: PathTraversalException): ResponseEntity<ErrorResponse> {
        logger.warn { "Path traversal attempt: ${ex.message}" }
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body(ErrorResponse("PATH_TRAVERSAL", "Invalid path"))
    }

    @ExceptionHandler(AccessDeniedException::class)
    fun handleAccessDenied(ex: AccessDeniedException): ResponseEntity<ErrorResponse> {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body(ErrorResponse("ACCESS_DENIED", "Access denied"))
    }

    @ExceptionHandler(Exception::class)
    fun handleGeneric(ex: Exception): ResponseEntity<ErrorResponse> {
        logger.error(ex) { "Unhandled exception" }
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ErrorResponse("INTERNAL_ERROR", "An internal error occurred"))
    }

    data class ErrorResponse(val code: String, val message: String)
}