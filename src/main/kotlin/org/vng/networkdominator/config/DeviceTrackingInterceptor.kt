package org.vng.networkdominator.config

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import mu.KotlinLogging
import org.springframework.stereotype.Component
import org.springframework.web.servlet.HandlerInterceptor
import org.vng.networkdominator.service.DeviceTrackingService
import org.vng.networkdominator.util.DeviceUtils

@Component
class DeviceTrackingInterceptor(
    private val deviceTrackingService: DeviceTrackingService
) : HandlerInterceptor {

    private val logger = KotlinLogging.logger {}

    override fun preHandle(request: HttpServletRequest, response: HttpServletResponse, handler: Any): Boolean {
        try {
            val sessionId =
                request.getHeader("X-Session-Id") ?: request.getParameter("_sid") ?: request.getSession(true).id

            val clientIp = DeviceUtils.getClientIpAddress(request)
            val userAgent = request.getHeader("User-Agent") ?: "Unknown"

            logger.debug { "Request from IP: $clientIp, Session: $sessionId, Path: ${request.requestURI}" }

            deviceTrackingService.registerOrUpdateDevice(sessionId, clientIp, userAgent, request)

            request.setAttribute("deviceSessionId", sessionId)
            request.setAttribute("clientIp", clientIp)
        } catch (e: Exception) {
            logger.error(e) { "Error in device tracking interceptor" }
        }

        return true
    }

    override fun afterCompletion(
        request: HttpServletRequest, response: HttpServletResponse, handler: Any, ex: Exception?
    ) {
        try {
            val sessionId = request.getAttribute("deviceSessionId") as? String
            if (sessionId != null) {
                deviceTrackingService.updateLastActivity(sessionId)
            }
        } catch (e: Exception) {
            logger.error(e) { "Error updating last activity" }
        }
    }
}