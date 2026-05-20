package org.vng.networkdominator.dto.response

data class FileSystemInfoResponse(
    val totalSpace: Long,
    val usedSpace: Long,
    val freeSpace: Long,
    val totalSpaceFormatted: String,
    val usedSpaceFormatted: String,
    val freeSpaceFormatted: String,
    val usagePercentage: Double
)