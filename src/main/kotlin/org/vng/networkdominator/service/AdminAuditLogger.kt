package org.vng.networkdominator.service

import mu.KotlinLogging
import org.springframework.stereotype.Service

@Service
class AdminAuditLogger {

    private val logger = KotlinLogging.logger {}

    fun logAction(username: String, operation: String, path: String, result: String, clientIp: String) {
        logger.info {
            "Admin Action - User: $username, Operation: $operation, Path: $path, Result: $result, IP: $clientIp"
        }
    }
}