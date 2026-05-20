package org.vng.networkdominator.service.impl

import jakarta.servlet.http.HttpServletRequest
import mu.KotlinLogging
import org.springframework.stereotype.Service
import org.vng.networkdominator.dto.response.DeviceSessionResponse
import org.vng.networkdominator.dto.response.DeviceStatsResponse
import org.vng.networkdominator.service.DeviceTrackingService
import org.vng.networkdominator.util.DeviceUtils
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@Service
class DeviceTrackingServiceImpl : DeviceTrackingService {

    private val logger = KotlinLogging.logger {}
    private val sessions = ConcurrentHashMap<String, DeviceSession>()
    private val executor = Executors.newScheduledThreadPool(1)

    init {
        executor.scheduleAtFixedRate({ cleanupInactiveSessions() }, 60, 60, TimeUnit.SECONDS)
        logger.info { "Device tracking service initialized" }
    }

    override fun registerOrUpdateDevice(
        sessionId: String, clientIp: String, userAgent: String, request: HttpServletRequest
    ) {
        try {
            val deviceInfo = DeviceUtils.parseUserAgent(userAgent)
            val hostname = DeviceUtils.getHostnameWithTimeout(clientIp)

            sessions.compute(sessionId) { _, existing ->
                if (existing == null) {
                    logger.info {
                        "Device Connected - IP: $clientIp, Hostname: $hostname, " + "Device: ${deviceInfo.deviceName}, Browser: ${deviceInfo.browser}, " + "OS: ${deviceInfo.os}, Session: $sessionId"
                    }

                    DeviceSession(
                        sessionId = sessionId,
                        ipAddress = clientIp,
                        hostname = hostname,
                        deviceInfo = deviceInfo,
                        startTime = System.currentTimeMillis(),
                        lastActivity = System.currentTimeMillis()
                    )
                } else {
                    // Update existing session
                    existing.copy(
                        ipAddress = clientIp,
                        hostname = hostname,
                        deviceInfo = deviceInfo,
                        lastActivity = System.currentTimeMillis()
                    )
                }
            }
        } catch (e: Exception) {
            logger.error(e) { "Error registering device: $sessionId" }
        }
    }

    override fun updateLastActivity(sessionId: String) {
        sessions[sessionId]?.let {
            sessions[sessionId] = it.copy(lastActivity = System.currentTimeMillis())
        }
    }

    override fun updateStreamingProgress(data: Map<String, Any>) {
        try {
            val sessionId = (data["sessionId"] as? String) ?: return
            val operation = data["operation"] as? String
            val filePath = data["filePath"] as? String
            val progress = (data["progress"] as? Number)?.toInt() ?: 0
            val currentTime = (data["currentTime"] as? Number)?.toDouble()
            val duration = (data["duration"] as? Number)?.toDouble()

            sessions[sessionId]?.let { session ->
                sessions[sessionId] = session.copy(
                    currentOperation = operation,
                    currentFile = filePath,
                    progress = progress,
                    lastActivity = System.currentTimeMillis()
                )

                logger.debug {
                    "Streaming progress - Session: $sessionId, File: $filePath, " + "Progress: $progress%, Time: ${currentTime}s/${duration}s"
                }
            }
        } catch (e: Exception) {
            logger.error(e) { "Error updating streaming progress" }
        }
    }

    override fun getActiveDevices(): List<DeviceSessionResponse> {
        val cutoff = System.currentTimeMillis() - 60000 // 60 seconds

        val activeSessions = sessions.values.filter { it.lastActivity > cutoff }.map { session ->
            DeviceSessionResponse(
                sessionId = session.sessionId,
                deviceInfo = DeviceSessionResponse.DeviceInfo(
                    ipAddress = session.ipAddress,
                    hostname = session.hostname,
                    deviceName = session.deviceInfo.deviceName,
                    deviceType = session.deviceInfo.deviceType,
                    browser = session.deviceInfo.browser,
                    os = session.deviceInfo.os,
                    screenResolution = session.deviceInfo.screenResolution
                ),
                startTime = session.startTime,
                lastActivity = session.lastActivity,
                currentOperation = session.currentOperation,
                currentFile = session.currentFile,
                progress = session.progress,
                dataTransferred = session.dataTransferred
            )
        }.sortedByDescending { it.lastActivity }

        logger.debug { "Active devices count: ${activeSessions.size}" }
        return activeSessions
    }

    override fun getDeviceDetails(sessionId: String): DeviceSessionResponse? {
        return sessions[sessionId]?.let { session ->
            DeviceSessionResponse(
                sessionId = session.sessionId,
                deviceInfo = DeviceSessionResponse.DeviceInfo(
                    ipAddress = session.ipAddress,
                    hostname = session.hostname,
                    deviceName = session.deviceInfo.deviceName,
                    deviceType = session.deviceInfo.deviceType,
                    browser = session.deviceInfo.browser,
                    os = session.deviceInfo.os,
                    screenResolution = session.deviceInfo.screenResolution
                ),
                startTime = session.startTime,
                lastActivity = session.lastActivity,
                currentOperation = session.currentOperation,
                currentFile = session.currentFile,
                progress = session.progress,
                dataTransferred = session.dataTransferred
            )
        }
    }

    override fun getDeviceStats(sessionId: String): DeviceStatsResponse? {
        return sessions[sessionId]?.let { session ->
            DeviceStatsResponse(
                sessionId = session.sessionId,
                totalDataTransferred = session.dataTransferred,
                connectionDuration = System.currentTimeMillis() - session.startTime,
                streamCount = session.streamCount,
                downloadCount = session.downloadCount,
                uploadCount = session.uploadCount
            )
        }
    }

    override fun getTopDevices(limit: Int): List<DeviceSessionResponse> {
        return getActiveDevices().sortedByDescending { it.dataTransferred }.take(limit)
    }

    override fun recordTransfer(sessionId: String, bytes: Long, operation: String) {
        sessions[sessionId]?.let { session ->
            val updatedSession = session.copy(
                dataTransferred = session.dataTransferred + bytes,
                streamCount = if (operation == "stream") session.streamCount + 1 else session.streamCount,
                downloadCount = if (operation == "download") session.downloadCount + 1 else session.downloadCount,
                uploadCount = if (operation == "upload") session.uploadCount + 1 else session.uploadCount
            )
            sessions[sessionId] = updatedSession

            logger.debug {
                "Transfer recorded - Session: $sessionId, Operation: $operation, " + "Bytes: $bytes, Total: ${updatedSession.dataTransferred}"
            }
        }
    }

    private fun cleanupInactiveSessions() {
        val cutoff = System.currentTimeMillis() - 300000 // 5 minutes

        sessions.entries.removeIf { (sessionId, session) ->
            if (session.lastActivity < cutoff) {
                logger.info { "Device Disconnected - Session: $sessionId, IP: ${session.ipAddress}, Hostname: ${session.hostname}" }
                true
            } else {
                false
            }
        }

        logger.debug { "Active sessions after cleanup: ${sessions.size}" }
    }

    private data class DeviceSession(
        val sessionId: String,
        val ipAddress: String,
        val hostname: String,
        val deviceInfo: DeviceUtils.DeviceInfo,
        val startTime: Long,
        val lastActivity: Long,
        val currentOperation: String? = null,
        val currentFile: String? = null,
        val progress: Int = 0,
        val dataTransferred: Long = 0,
        val streamCount: Int = 0,
        val downloadCount: Int = 0,
        val uploadCount: Int = 0
    )
}