package org.vng.networkdominator.controller

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.vng.networkdominator.dto.request.AuthRequest
import org.vng.networkdominator.dto.response.AuthResponse
import org.vng.networkdominator.service.AdminAuthService

@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val adminAuthService: AdminAuthService
) {

    @PostMapping("/login")
    fun login(@RequestBody request: AuthRequest): ResponseEntity<AuthResponse> {
        val isValid = adminAuthService.validatePassword(request.password)
        return if (isValid) {
            ResponseEntity.ok(AuthResponse(success = true, message = "Login successful"))
        } else {
            ResponseEntity.status(401).body(AuthResponse(success = false, message = "Invalid password"))
        }
    }

    @GetMapping("/status")
    fun status(
        @RequestHeader(
            value = "Authorization",
            required = false
        ) authHeader: String?
    ): ResponseEntity<AuthResponse> {
        val isAuthenticated = authHeader != null && authHeader.startsWith("Basic ")
        return ResponseEntity.ok(
            AuthResponse(
                success = isAuthenticated,
                message = if (isAuthenticated) "Authenticated" else "Not authenticated"
            )
        )
    }
}