package org.vng.networkdominator.service

interface AdminAuthService {
    fun validatePassword(password: String): Boolean
    fun generateSessionToken(): String
    fun validateSessionToken(token: String): Boolean
    fun invalidateSession(token: String)
}