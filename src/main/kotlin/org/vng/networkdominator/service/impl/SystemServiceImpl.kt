package org.vng.networkdominator.service.impl

import org.springframework.stereotype.Service
import org.vng.networkdominator.dto.response.FileSystemInfoResponse
import org.vng.networkdominator.service.SystemService
import org.vng.networkdominator.util.FileUtils
import java.nio.file.FileStore
import java.nio.file.Files
import java.nio.file.Path

@Service
class SystemServiceImpl(
    private val storagePath: Path
) : SystemService {

    override fun getFileSystemInfo(): FileSystemInfoResponse {
        val fileStore: FileStore = Files.getFileStore(storagePath)

        val totalSpace = fileStore.totalSpace
        val usableSpace = fileStore.usableSpace
        val usedSpace = totalSpace - usableSpace

        val usagePercentage = if (totalSpace > 0) {
            (usedSpace.toDouble() / totalSpace.toDouble()) * 100.0
        } else {
            0.0
        }

        return FileSystemInfoResponse(
            totalSpace = totalSpace,
            usedSpace = usedSpace,
            freeSpace = usableSpace,
            totalSpaceFormatted = FileUtils.formatFileSize(totalSpace),
            usedSpaceFormatted = FileUtils.formatFileSize(usedSpace),
            freeSpaceFormatted = FileUtils.formatFileSize(usableSpace),
            usagePercentage = String.format("%.1f", usagePercentage).toDouble()
        )
    }
}