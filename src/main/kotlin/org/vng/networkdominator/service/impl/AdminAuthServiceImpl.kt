package org.vng.networkdominator.service.impl

import org.springframework.beans.factory.annotation.Value
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.vng.networkdominator.service.AdminAuthService
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

@Service
class AdminAuthServiceImpl(
    @Value("\${admin.password-hash}") private val adminPasswordHash: String
) : AdminAuthService {

    private val passwordEncoder: PasswordEncoder = BCryptPasswordEncoder()
    private val activeSessions = ConcurrentHashMap<String, Long>()
    private val sessionTimeout = 3600000L // 1 hour

    override fun validatePassword(password: String): Boolean {
        return try {
            passwordEncoder.matches(password, adminPasswordHash)
        } catch (e: Exception) {
            false
        }
    }

    override fun generateSessionToken(): String {
        val token = UUID.randomUUID().toString()
        activeSessions[token] = System.currentTimeMillis()
        return token
    }

    override fun validateSessionToken(token: String): Boolean {
        val timestamp = activeSessions[token] ?: return false
        return if (System.currentTimeMillis() - timestamp < sessionTimeout) {
            activeSessions[token] = System.currentTimeMillis()
            true
        } else {
            activeSessions.remove(token)
            false
        }
    }

    override fun invalidateSession(token: String) {
        activeSessions.remove(token)
    }

    fun cleanupExpiredSessions() {
        val cutoff = System.currentTimeMillis() - sessionTimeout
        activeSessions.entries.removeIf { it.value < cutoff }
    }
}