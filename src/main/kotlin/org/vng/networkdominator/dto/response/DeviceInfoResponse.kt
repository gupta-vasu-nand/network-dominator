package org.vng.networkdominator.dto.response

data class DeviceInfoResponse(
    val totalDevices: Int,
    val activeDevices: Int,
    val totalDataTransferred: Long,
    val totalDataFormatted: String,
    val devices: List<DeviceSummary>
) {
    data class DeviceSummary(
        val sessionId: String,
        val ipAddress: String,
        val hostname: String,
        val deviceName: String,
        val deviceType: String,
        val isActive: Boolean,
        val currentOperation: String?
    )
}