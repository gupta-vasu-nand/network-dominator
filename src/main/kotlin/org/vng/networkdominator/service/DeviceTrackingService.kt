package org.vng.networkdominator.service

import jakarta.servlet.http.HttpServletRequest
import org.vng.networkdominator.dto.response.DeviceSessionResponse
import org.vng.networkdominator.dto.response.DeviceStatsResponse

interface DeviceTrackingService {
    fun registerOrUpdateDevice(sessionId: String, clientIp: String, userAgent: String, request: HttpServletRequest)
    fun updateLastActivity(sessionId: String)
    fun updateStreamingProgress(data: Map<String, Any>)
    fun getActiveDevices(): List<DeviceSessionResponse>
    fun getDeviceDetails(sessionId: String): DeviceSessionResponse?
    fun getDeviceStats(sessionId: String): DeviceStatsResponse?
    fun getTopDevices(limit: Int): List<DeviceSessionResponse>
    fun recordTransfer(sessionId: String, bytes: Long, operation: String)
}