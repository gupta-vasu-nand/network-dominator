package org.vng.networkdominator.controller

import mu.KotlinLogging
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.vng.networkdominator.dto.response.DeviceSessionResponse
import org.vng.networkdominator.dto.response.DeviceStatsResponse
import org.vng.networkdominator.service.DeviceTrackingService

@RestController
@RequestMapping("/api/devices")
class DeviceController(
    private val deviceTrackingService: DeviceTrackingService
) {

    private val logger = KotlinLogging.logger {}

    @GetMapping("/active")
    fun getActiveDevices(): ResponseEntity<List<DeviceSessionResponse>> {
        logger.debug { "Getting active devices" }
        val devices = deviceTrackingService.getActiveDevices()
        logger.info { "Returning ${devices.size} active devices" }
        return ResponseEntity.ok(devices)
    }

    @GetMapping("/{sessionId}")
    fun getDeviceDetails(@PathVariable sessionId: String): ResponseEntity<DeviceSessionResponse> {
        logger.debug { "Getting device details for session: $sessionId" }
        val device = deviceTrackingService.getDeviceDetails(sessionId)
        return if (device != null) {
            ResponseEntity.ok(device)
        } else {
            logger.warn { "Device not found: $sessionId" }
            ResponseEntity.notFound().build()
        }
    }

    @GetMapping("/stats/{sessionId}")
    fun getDeviceStats(@PathVariable sessionId: String): ResponseEntity<DeviceStatsResponse> {
        logger.debug { "Getting device stats for session: $sessionId" }
        val stats = deviceTrackingService.getDeviceStats(sessionId)
        return if (stats != null) {
            ResponseEntity.ok(stats)
        } else {
            ResponseEntity.notFound().build()
        }
    }

    @GetMapping("/top")
    fun getTopDevices(@RequestParam(defaultValue = "10") limit: Int): ResponseEntity<List<DeviceSessionResponse>> {
        logger.debug { "Getting top $limit devices" }
        val topDevices = deviceTrackingService.getTopDevices(limit)
        return ResponseEntity.ok(topDevices)
    }

    @PostMapping("/heartbeat")
    fun updateHeartbeat(@RequestBody heartbeat: Map<String, Any>): ResponseEntity<Map<String, String>> {
        logger.debug { "Received heartbeat: $heartbeat" }
        deviceTrackingService.updateStreamingProgress(heartbeat)
        return ResponseEntity.ok(mapOf("status" to "ok"))
    }
}