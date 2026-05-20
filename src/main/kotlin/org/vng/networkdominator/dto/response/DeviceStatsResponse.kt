package org.vng.networkdominator.dto.response

data class DeviceStatsResponse(
    val sessionId: String,
    val totalDataTransferred: Long,
    val connectionDuration: Long,
    val streamCount: Int,
    val downloadCount: Int,
    val uploadCount: Int
)