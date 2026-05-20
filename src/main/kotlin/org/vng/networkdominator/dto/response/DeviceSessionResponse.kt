package org.vng.networkdominator.dto.response

data class DeviceSessionResponse(
    val sessionId: String,
    val deviceInfo: DeviceInfo,
    val startTime: Long,
    val lastActivity: Long,
    val currentOperation: String?,
    val currentFile: String?,
    val progress: Int,
    val dataTransferred: Long
) {
    data class DeviceInfo(
        val ipAddress: String,
        val hostname: String,
        val deviceName: String,
        val deviceType: String,
        val browser: String,
        val os: String,
        val screenResolution: String
    )
}