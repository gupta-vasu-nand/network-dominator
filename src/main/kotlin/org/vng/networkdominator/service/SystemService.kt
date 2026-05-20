package org.vng.networkdominator.service

import org.vng.networkdominator.dto.response.FileSystemInfoResponse

interface SystemService {
    fun getFileSystemInfo(): FileSystemInfoResponse
}